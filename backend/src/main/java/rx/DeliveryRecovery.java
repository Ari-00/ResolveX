package rx;

import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/delivery-failures")
class DeliveryRecovery {

  private final Access access;
  private final JdbcTemplate db;

  DeliveryRecovery(Access access, JdbcTemplate db) {
    this.access = access;
    this.db = db;
  }

  record Failure(
    long id,
    String stage,
    int attempts,
    int replays,
    java.time.OffsetDateTime failed
  ) {}

  @GetMapping
  List<Failure> failures(
    @AuthenticationPrincipal Jwt jwt,
    @RequestParam(defaultValue = "0") int page
  ) {
    access.requireAdmin(jwt);
    Desk.check(page >= 0 && page < 1000000, 400);
    return db.query(
      "select id,failure_stage,attempts,replay_count,failed_at from outbox_events where failed_at is not null and consumed is null order by failed_at desc,id desc limit 21 offset ?",
      (rs, n) ->
        new Failure(
          rs.getLong(1),
          rs.getString(2),
          rs.getInt(3),
          rs.getInt(4),
          rs.getObject(5, java.time.OffsetDateTime.class)
        ),
      page * 20
    );
  }

  record Replay(String reason, Integer replays, Boolean confirmedMissing) {}

  @Transactional
  @PostMapping("/{id}")
  void retry(
    @AuthenticationPrincipal Jwt jwt,
    @PathVariable long id,
    @RequestBody Replay body
  ) {
    var u = access.requireAdmin(jwt);
    Desk.check(
      body.reason() != null &&
        !body.reason().isBlank() &&
        body.reason().length() <= 256 &&
        body.replays() != null,
      400
    );
    Desk.check(
      db.update(
        "update outbox_events set sent=null,sending_at=null,failed_at=null,failure_stage=null,attempts=0,next_attempt=now(),replay_count=replay_count+1 where id=? and replay_count=? and consumed is null and failed_at is not null and (sending_at is null or ?)",
        id,
        body.replays(), Boolean.TRUE.equals(body.confirmedMissing())
      ) == 1,
      409
    );
    db.update(
      "insert into audit(actor,action) values(?,?)",
      u.email(),
      "Replay notification " + id + " " + body.reason().strip()
    );
  }

  @Transactional
  @PostMapping("/{id}/acknowledge")
  void acknowledge(@AuthenticationPrincipal Jwt jwt,@PathVariable long id,@RequestBody Replay body) {
    var u=access.requireAdmin(jwt);
    Desk.check(body.reason()!=null && !body.reason().isBlank() && body.reason().length()<=256 && body.replays()!=null,400);
    Desk.check(db.update("update outbox_events set consumed=now(),sending_at=null,failed_at=null,failure_stage=null where id=? and replay_count=? and failure_stage='UNCERTAIN' and consumed is null",id,body.replays())==1,409);
    db.update("insert into audit(actor,action) values(?,?)",u.email(),"Confirmed delivery "+id+" "+body.reason().strip());
  }
}
