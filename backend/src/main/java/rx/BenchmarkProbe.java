package rx;

import java.util.*;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@RestController
@Profile("benchmark & dev & !prod")
@ConditionalOnProperty(name = "rx.extras", havingValue = "true")
@RequestMapping("/api/v1/probe")
class BenchmarkProbe {

  private final Access access;
  private final Delivery delivery;
  private final JdbcTemplate db;

  BenchmarkProbe(Access access, Delivery delivery, JdbcTemplate db) {
    this.access = access;
    this.delivery = delivery;
    this.db = db;
  }

  @Transactional
  @PostMapping("/notify")
  Long notify(@AuthenticationPrincipal Jwt jwt, @RequestParam boolean inline) {
    var user = access.requireAdmin(jwt);
    Desk.check(user.email().equals("admin@rx.test"), 403);
    var id = db.queryForObject(
      "insert into notifications(recipient,body) values('probe@rx.test','Synthetic delivery timing') returning id",
      Long.class
    );
    if (inline) {
      delivery.deliver(id.toString());
      db.update("update outbox_events set sent=now() where id=?", id);
    }
    return id;
  }

  @GetMapping("/completed/{id}")
  boolean completed(@AuthenticationPrincipal Jwt jwt, @PathVariable long id) {
    access.requireAdmin(jwt);
    return Boolean.TRUE.equals(
      db.queryForObject(
        "select consumed is not null from outbox_events o join notifications n using(id) where o.id=? and n.recipient='probe@rx.test'",
        Boolean.class,
        id
      )
    );
  }
}
