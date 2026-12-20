package rx;

import static rx.Desk.check;

import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
class AdminService {

  private final JdbcTemplate db;
  private final Automation bot;
  private final Catalog catalog;
  private final Analytics analytics;
  private final IncidentReview review;

  AdminService(
    JdbcTemplate db,
    Automation bot,
    Catalog catalog,
    Analytics analytics,
    IncidentReview review
  ) {
    this.db = db;
    this.bot = bot;
    this.catalog = catalog;
    this.analytics = analytics;
    this.review = review;
  }

  private void audit(Desk.User u, String action) {
    db.update("insert into audit(actor,action) values(?,?)", u.email(), action);
  }

  List<Map<String, Object>> resources(Desk.User u, String kind, int page) {
    check(page >= 0 && page < 1000000, 400);
    if (kind.equals("notifications")) {
      return db.queryForList(
        "select * from notifications where recipient=? order by id desc limit 21 offset ?",
        u.email(),
        page * 20
      );
    }
    if (kind.equals("articles")) {
      return db.queryForList(
        "select * from articles where published or author=? or ? order by id desc",
        u.email(),
        u.admin()
      );
    }
    check(u.admin(), 403);
    if (kind.equals("audit")) {
      return db.queryForList(
        "select * from audit order by id desc limit 21 offset ?",
        page * 20
      );
    }
    return db.queryForList(
      switch (kind) {
        case "team" -> "select email,role,department,skill,available,(select string_agg(category,', ' order by category) from engineer_skills es where es.email=users.email) as additional from users order by email";
        case "policies" -> "select * from policies order by priority";
        case "incidents" -> "select i.*,count(distinct creator) affected,count(t.id) linked from incidents i left join tickets t on t.incident=i.id group by i.id order by i.id desc";
        default -> throw new ResponseStatusException(HttpStatus.NOT_FOUND);
      }
    );
  }

  List<Map<String, Object>> incidentTickets(Desk.User u, int id) {
    check(u.admin(), 403);
    return db.queryForList("select * from tickets where incident=?", id);
  }

  List<Map<String, Object>> incidentHistory(int id) {
    return db.queryForList(
      "select * from incident_history where incident=? order by id",
      id
    );
  }

  @Transactional
  void manage(Desk.User u, String kind, Map<String, String> data) {
    String name = data.getOrDefault("name", "").strip(),
      value = data.getOrDefault("value", "").strip();
    check(
      !name.isEmpty() && name.length() <= 150 && value.length() <= 8000,
      400
    );
    if (kind.equals("articles")) {
      check(!u.employee() && !value.isEmpty(), 403);
      db.update(
        "insert into articles(title,body,author) values(?,?,?)",
        name,
        value,
        u.email()
      );
      return;
    }
    check(u.admin(), 403);
    catalog.invalidate(kind);
    audit(u, kind + " " + name + " " + value);
    switch (kind) {
      case "publish" -> db.update(
        "update articles set published=true where id=?",
        Integer.valueOf(name)
      );
      case "departments" -> db.update("insert into departments values(?)", name);
      case "categories" -> db.update("insert into categories values(?)", name);
      case "policies" -> db.update(
        "update policies set minutes=? where priority=?",
        Integer.valueOf(value),
        Integer.valueOf(name)
      );
      case "team" -> manageTeam(u, name, value, data);
      case "incidents" -> manageIncident(u, name, value, data);
      default -> check(false, 404);
    }
  }

  private void manageTeam(
    Desk.User u,
    String name,
    String value,
    Map<String, String> data
  ) {
    check(
      data.get("department") != null &&
        data.get("skill") != null &&
        Set.of("yes", "no").contains(data.getOrDefault("available", "")),
      400
    );
    bot.lock(1, data.get("department"));
    check(
      !db.queryForObject(
        "select exists(select from tickets where engineer=? and resolved is null and (department<>? or ?<>'ENGINEER'))",
        Boolean.class,
        name,
        data.get("department"),
        value
      ),
      409
    );
    check(
      !name.equals(u.email()) && name.matches("[a-z0-9._+-]+@[a-z0-9.-]+"),
      400
    );
    db.update(
      """
      insert into users(email,hash,role,department,skill,available) values(?,'!',?,?,?,?)
      on conflict(email) do update set role=excluded.role,department=excluded.department,skill=excluded.skill,available=excluded.available,epoch=users.epoch+1
      """,
      name,
      value,
      data.get("department"),
      data.get("skill"),
      "yes".equals(data.get("available"))
    );
    db.update("delete from engineer_skills where email=?", name);
    if (value.equals("ENGINEER")) {
      for (String skill : new HashSet<>(
        Arrays.asList(data.getOrDefault("skills", "").split(","))
      )) {
        if (!skill.isBlank() && !skill.strip().equals(data.get("skill"))) {
          db.update(
            "insert into engineer_skills values(?,?)",
            name,
            skill.strip()
          );
        }
      }
    }
    db.update("delete from tokens where email=?", name);
  }

  private void manageIncident(
    Desk.User u,
    String name,
    String value,
    Map<String, String> data
  ) {
    analytics.invalidate();
    int id = Integer.parseInt(name);
    bot.lock(
      2,
      db.queryForObject(
        "select category from incidents where id=?",
        String.class,
        id
      )
    );
    if (value.equals("RESOLVED")) review.guard(id, data.get("snapshot"));
    if (value.equals("REJECTED")) {
      db.queryForList(
        "select id from tickets where incident=? order by id for update",
        id
      );
    }
    db.update(
      "insert into incident_history(incident,actor,decision,body) values(?,?,?,?)",
      id,
      u.email(),
      value,
      data.getOrDefault("note", "")
    );
    String note = data.getOrDefault("note", "").strip();
    String state = db.queryForObject(
      "select state from incidents where id=? for update",
      String.class,
      id
    );
    check(
      state.equals("SUSPECTED")
        ? Set.of("CONFIRMED", "REJECTED").contains(value)
        : state.equals("CONFIRMED") &&
            Set.of("UPDATE", "RESOLVED").contains(value),
      409
    );
    boolean resolve = value.equals("RESOLVED");
    if (resolve || value.equals("UPDATE")) {
      check(!note.isEmpty() && note.length() < 8000, 400);
    }
    db.update(
      "update incidents set state=?,owner_email=?,root_cause=? where id=?",
      value.equals("UPDATE") ? state : value,
      u.email(),
      resolve ? note : null,
      id
    );
    for (var row : db.queryForList(
      "select id,creator from tickets where incident=? and resolved is null for update",
      id
    )) {
      Object tid = row.get("id");
      bot.history(
        tid,
        u.email(),
        "Incident #" + id + " " + value + " " + note,
        false
      );
      db.update(
        "insert into notifications(recipient,body) values(?,?)",
        row.get("creator"),
        "Incident #" + id + " " + value
      );
      if (resolve) {
        db.update(
          "update tickets set status='RESOLVED',resolved=now(),solution=?,updated=now(),version=version+1 where id=?",
          note,
          tid
        );
      }
    }
    if (value.equals("REJECTED")) {
      db.update(
        "update tickets set incident=null,version=version+1 where incident=?",
        id
      );
    }
  }
}
