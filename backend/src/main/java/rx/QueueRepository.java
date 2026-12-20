package rx;

import java.time.OffsetDateTime;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
class QueueRepository {

  private final JdbcTemplate db;

  QueueRepository(JdbcTemplate db) {
    this.db = db;
  }

  record Row(
    UUID id,
    String number,
    String title,
    String category,
    int priority,
    String status,
    String engineer,
    OffsetDateTime deadline,
    int version
  ) {}

  List<Row> list(
    Desk.User u,
    String q,
    String status,
    int priority,
    int page,
    boolean due,
    String category,
    String order
  ) {
    Desk.check(
      page >= 0 &&
        page < 1000000 &&
        priority >= 0 &&
        priority <= 4 &&
        q.length() <= 200,
      400
    );
    var sort = switch (order) {
      case "oldest" -> "created";
      case "priority" -> "priority,deadline";
      case "title" -> "lower(title)";
      case "deadline" -> "deadline";
      default -> "created desc";
    };
    String sql =
      "select id,number,title,category,priority,status,engineer,deadline,version from tickets where " +
      u.scope() +
      " and (title||number) ilike ? and (?='' or status=?) and (?=0 or priority=?) and (?='' or category=?) " +
      (due ? "and resolved is null order by deadline" : "order by " + sort) +
      ",id limit 21 offset ?";
    return db.query(
      sql,
      (r, n) ->
        new Row(
          r.getObject(1, UUID.class),
          r.getString(2),
          r.getString(3),
          r.getString(4),
          r.getInt(5),
          r.getString(6),
          r.getString(7),
          r.getObject(8, OffsetDateTime.class),
          r.getInt(9)
        ),
      u.email(),
      "%" + q + "%",
      status,
      status,
      priority,
      priority,
      category,
      category,
      page * 20
    );
  }
}
