package rx;

import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
class Access {

  private final JdbcTemplate db;

  Access(JdbcTemplate db) {
    this.db = db;
  }

  Desk.User current(Jwt j) {
    Desk.check(!Boolean.TRUE.equals(j.getClaim("demo")) && j.getClaim("epoch") != null, 403);
    return db
      .query(
        "select email,role,department from users where email=? and epoch=? and exists(select 1 from tokens where id=? and email=users.email and kind='refresh' and expires>now())",
        (r, n) -> new Desk.User(r.getString(1), r.getString(2), r.getString(3)),
        j.getSubject(),
        ((Number) j.getClaim("epoch")).intValue(),
        j.getId()
      )
      .stream()
      .findFirst()
      .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
  }

  Desk.User requireAdmin(Jwt jwt) {
    var u = current(jwt);
    Desk.check(u.admin(), 403);
    return u;
  }

  Map<String, Object> ticket(Desk.User u, UUID id) {
    var rows = db.queryForList(
      "select * from tickets where id=? and " + u.scope(),
      id,
      u.email()
    );
    Desk.check(!rows.isEmpty(), 404);
    return rows.getFirst();
  }
}
