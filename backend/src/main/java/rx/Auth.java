package rx;

import com.nimbusds.jose.*;
import com.nimbusds.jose.crypto.*;
import com.nimbusds.jwt.*;
import jakarta.servlet.http.HttpServletResponse;
import java.security.MessageDigest;
import java.time.*;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.*;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/auth")
class Auth {

  private final String dummy = new BCryptPasswordEncoder().encode(
    UUID.randomUUID().toString()
  );

  final JdbcTemplate db;
  final BCryptPasswordEncoder passwords;
  final JavaMailSender mail;

  @Value("${JWT_SECRET}")
  String key;

  @Value("${app.secure:true}")
  boolean secure;

  final SourceLimit source;

  Auth(
    JdbcTemplate db,
    BCryptPasswordEncoder p,
    JavaMailSender mail,
    SourceLimit source
  ) {
    this.source = source;
    this.db = db;
    passwords = p;
    this.mail = mail;
  }

  String digest(String s) throws Exception {
    return HexFormat.of().formatHex(
      MessageDigest.getInstance("SHA-256").digest(s.getBytes())
    );
  }

  String issue(String email, String kind, int seconds) throws Exception {
    String raw = UUID.randomUUID().toString() + UUID.randomUUID();
    db.update(
      "insert into tokens values(?,?,?,?)",
      digest(raw),
      email,
      kind,
      OffsetDateTime.now().plusSeconds(seconds)
    );
    return raw;
  }

  String consume(String token, String kind) throws Exception {
    return db
      .queryForList(
        "delete from tokens where id=? and kind=? and expires>now() returning email",
        String.class,
        digest(token),
        kind
      )
      .stream()
      .findFirst()
      .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
  }

  void cookie(HttpServletResponse res, String value, int age) {
    res.addHeader(
      "Set-Cookie",
      ResponseCookie.from("rx", value)
        .httpOnly(true)
        .secure(secure)
        .sameSite("Strict")
        .path("/api/v1/auth")
        .maxAge(age)
        .build()
        .toString()
    );
  }

  @PostMapping("/{op}")
  @Transactional(rollbackFor = Exception.class)
  Map<String, String> auth(
    @PathVariable String op,
    @RequestHeader("X-Resolve") String header,
    @RequestBody Map<String, String> input,
    @CookieValue(defaultValue = "") String rx,
    HttpServletResponse res,
    jakarta.servlet.http.HttpServletRequest request
  ) throws Exception {
    if (!header.equals("1")) throw new ResponseStatusException(
      HttpStatus.FORBIDDEN
    );
    if (input.values().stream().anyMatch(Objects::isNull)) throw new ResponseStatusException(
      HttpStatus.BAD_REQUEST
    );
    String email = input.getOrDefault("email", "").toLowerCase(Locale.ROOT),
      pass = input.getOrDefault("password", "");
    if (
      pass.getBytes().length > 72 || email.length() > 200
    ) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
    if (op.equals("reset")) {
      if (pass.length() < 12) throw new ResponseStatusException(
        HttpStatus.BAD_REQUEST
      );
      email = consume(input.getOrDefault("code", ""), "reset");
      db.update(
        "update users set hash=?,epoch=epoch+1 where email=?",
        passwords.encode(pass),
        email
      );
      db.update("delete from tokens where email=?", email);
      return Map.of();
    }
    if (op.equals("logout")) {
      db.update("delete from tokens where id=?", digest(rx));
      cookie(res, "", 0);
      return Map.of();
    }
    if (op.equals("refresh")) {
      if (rx.isBlank()) {
        res.setStatus(HttpStatus.NO_CONTENT.value());
        return Map.of();
      }
      email = consume(rx, "refresh");
    } else {
      if (
        !Set.of("login", "forgot").contains(op)
      ) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
      Desk.check(source.allowed(request.getRemoteAddr()), 429);
      db.queryForList("select pg_advisory_xact_lock(3,hashtext(?))", email);
      if (
        db.queryForObject(
          "select count(*) from audit where actor=? and action in ('failed','forgot') and created>now()-interval '5 minutes'",
          Integer.class,
          email
        ) >= 8
      ) throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS);
      var hashes = db.queryForList(
        "select hash from users where email=?",
        String.class,
        email
      );
      if (op.equals("forgot")) {
        db.update("insert into audit(actor,action) values(?,'forgot')", email);
        if (!hashes.isEmpty()) {
          var m = new SimpleMailMessage();
          m.setTo(email);
          m.setFrom("support@rx.test");
          m.setSubject("ResolveX reset code");
          m.setText(issue(email, "reset", 900));
          mail.send(m);
        }
        return Map.of();
      }
      boolean ok =
        passwords.matches(
          pass,
          hashes.isEmpty() || hashes.getFirst().equals("!")
            ? dummy
            : hashes.getFirst()
        ) &&
        !hashes.isEmpty() &&
        !hashes.getFirst().equals("!");
      db.update(
        "insert into audit(actor,action) values(?,?)",
        email,
        ok ? "login" : "failed"
      );
      if (!ok) {
        res.setStatus(401);
        return Map.of();
      }
    }
    if (op.equals("login")) source.success(request.getRemoteAddr());
    String session = issue(email, "refresh", 604800);
    var jwt = new SignedJWT(
      new JWSHeader(JWSAlgorithm.HS256),
      new JWTClaimsSet.Builder()
        .subject(email)
        .jwtID(digest(session))
        .expirationTime(Date.from(Instant.now().plusSeconds(600)))
        .claim(
          "epoch",
          db.queryForObject(
            "select epoch from users where email=?",
            Integer.class,
            email
          )
        )
        .build()
    );
    jwt.sign(new MACSigner(key));
    cookie(res, session, 604800);
    return Map.of("token", jwt.serialize());
  }
}
