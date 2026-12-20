package rx;

import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
import org.springframework.web.bind.annotation.*;

@Service
class IncidentReview {

  record Summary(
    String snapshot,
    long affected,
    long linked,
    long unresolved,
    String state,
    String owner
  ) {}

  record Page(Summary summary, List<Map<String, Object>> rows) {}

  private final JdbcTemplate db;
  private final Access access;

  IncidentReview(JdbcTemplate db, Access access) {
    this.db = db;
    this.access = access;
  }

  Summary summary(int id) {
    return db.queryForObject(
      """
      select md5(i.state||':'||coalesce(string_agg(t.id::text||':'||t.version::text,',' order by t.id), '')||':'||
      (select coalesce(max(h.id),0)::text from incident_history h where h.incident=i.id)),
      count(distinct t.creator),count(t.id),count(t.id) filter(where t.resolved is null),i.state,i.owner_email
      from incidents i left join tickets t on t.incident=i.id where i.id=? group by i.id
      """,
      (r, n) ->
        new Summary(
          r.getString(1),
          r.getLong(2),
          r.getLong(3),
          r.getLong(4),
          r.getString(5),
          r.getString(6)
        ),
      id
    );
  }

  @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
  public Page read(Jwt jwt, int id, int page) {
    access.requireAdmin(jwt);
    Desk.check(page >= 0 && page < 1000000, 400);
    return new Page(
      summary(id),
      db.queryForList(
        "select id,number,title,status,priority,engineer,deadline from tickets where incident=? order by created,id limit 20 offset ?",
        id,
        page * 20
      )
    );
  }

  void guard(int id, String token) {
    db.queryForList(
      "select id from tickets where incident=? order by id for update",
      id
    );
    var before = summary(id);
    Desk.check(
      token != null &&
        token.equals(before.snapshot()) &&
        before.unresolved() > 0,
      409
    );
  }
}

@RestController
@RequestMapping("/api/v1/incidents")
class IncidentReviewController {

  private final IncidentReview review;

  IncidentReviewController(IncidentReview review) {
    this.review = review;
  }

  @GetMapping("/{id}/review")
  IncidentReview.Page review(
    @AuthenticationPrincipal Jwt jwt,
    @PathVariable int id,
    @RequestParam(defaultValue = "0") int page
  ) {
    return review.read(jwt, id, page);
  }
}
