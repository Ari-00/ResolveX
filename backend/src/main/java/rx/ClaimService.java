package rx;

import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@Service
class ClaimService {

  record Offer(
    UUID id,
    String number,
    String category,
    int priority,
    int version
  ) {}

  private final Access access;
  private final Automation bot;
  private final JdbcTemplate db;
  private final Analytics analytics;

  ClaimService(
    Access access,
    Automation bot,
    JdbcTemplate db,
    Analytics analytics
  ) {
    this.access = access;
    this.bot = bot;
    this.db = db;
    this.analytics = analytics;
  }

  private Desk.User engineer(Jwt jwt) {
    var who = access.current(jwt);
    Desk.check("ENGINEER".equals(who.role()), 403);
    return who;
  }

  private static final String ELIGIBLE = """
  from tickets t join users u on t.department=u.department
  where u.email=? and u.role='ENGINEER' and u.available
  and (u.skill=t.category or exists(select 1 from engineer_skills s where s.email=u.email and s.category=t.category))
  and (select count(*) from tickets live where live.engineer=u.email and live.resolved is null)<20
  """;

  List<Offer> list(Jwt jwt, int page) {
    var who = engineer(jwt);
    Desk.check(page >= 0 && page < 1000000, 400);
    return db.query(
      "select t.id,t.number,t.category,t.priority,t.version " +
        ELIGIBLE +
        " and t.engineer is null and t.status='OPEN' order by t.priority,t.created,t.id limit 21 offset ?",
      (r, n) ->
        new Offer(
          r.getObject(1, UUID.class),
          r.getString(2),
          r.getString(3),
          r.getInt(4),
          r.getInt(5)
        ),
      who.email(),
      page * 20
    );
  }

  @Transactional
  public void accept(Jwt jwt, UUID id, int version) {
    var who = engineer(jwt);
    bot.lock(1, who.department());
    Desk.check(
      !db
        .queryForList(
          "select t.id " + ELIGIBLE + " and t.id=? for update of u",
          UUID.class,
          who.email(),
          id
        )
        .isEmpty(),
      404
    );
    Desk.check(
      db.update(
        "update tickets set engineer=?,status='IN_PROGRESS',version=version+1,updated=now(),responded=coalesce(responded,now()) where id=? and version=? and status='OPEN' and engineer is null",
        who.email(),
        id,
        version
      ) == 1,
      409
    );
    analytics.invalidate();
    bot.history(id, who.email(), "Claimed and started work", false);
    db.update(
      "insert into audit(actor,action) values(?,?)",
      who.email(),
      "Claim " + id
    );
    db.update(
      "insert into notifications(recipient,body) select creator,number||' accepted' from tickets where id=?",
      id
    );
  }
}

@RestController
@RequestMapping("/api/v1/offers")
class Offers {

  private final ClaimService service;

  Offers(ClaimService service) {
    this.service = service;
  }

  @GetMapping
  List<ClaimService.Offer> list(
    @AuthenticationPrincipal Jwt jwt,
    @RequestParam(defaultValue = "0") int page
  ) {
    return service.list(jwt, page);
  }

  record Claim(Integer version) {}

  @PostMapping("/{id}")
  void claim(
    @AuthenticationPrincipal Jwt jwt,
    @PathVariable UUID id,
    @RequestBody Claim request
  ) {
    Desk.check(request.version() != null && request.version() >= 0, 400);
    service.accept(jwt, id, request.version());
  }
}
