package rx;

import java.time.*;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class Automation {

  final JdbcTemplate db;
  final Clock clock;

  @Value("${rx.threshold:0.80}")
  double threshold;

  @Value("${rx.reporters:5}")
  int minimum;

  @Value("${rx.window:10}")
  int window;

  private final RoutingService routing;
  private final org.springframework.context.ApplicationEventPublisher events;

  Automation(
    JdbcTemplate db,
    Clock clock,
    RoutingService routing,
    org.springframework.context.ApplicationEventPublisher events
  ) {
    this.routing = routing;
    this.events = events;
    this.db = db;
    this.clock = clock;
  }

  void lock(int scope, String key) {
    db.queryForList("select pg_advisory_xact_lock(?,hashtext(?))", scope, key);
  }

  void push(Object id, boolean internal) {
    var targets = new HashSet<>(
      db.queryForList(
        "select email from users where role='ADMIN' union select engineer from tickets where id=? union select creator from tickets where id=? and not ?",
        String.class,
        id,
        id,
        internal
      )
    );
    targets.remove(null);
    events.publishEvent(new RefreshViews(targets));
  }

  void historyQuiet(Object id, String actor, String message, boolean internal) {
    db.update(
      "insert into history(ticket,actor,body,private) values(?,?,?,?)",
      id,
      actor,
      message,
      internal
    );
  }

  void history(Object id, String actor, String message, boolean internal) {
    historyQuiet(id, actor, message, internal);
    push(id, internal);
  }

  void admins(String body) {
    db.update(
      "insert into notifications(recipient,body) select email,? from users where role='ADMIN'",
      body
    );
  }

  void route(UUID id, String category, String dept) {
    var pool = db.query(
      """
      with open_load as (
        select engineer, count(*)::int as cnt
        from tickets
        where resolved is null and engineer is not null
        group by engineer
      ),
      perf as (
        select engineer, avg((resolved<=deadline)::int)::float8 as rate
        from tickets
        where resolved is not null and engineer is not null
        group by engineer
      )
      select u.email,
             (u.skill=? or exists(select 1 from engineer_skills es where es.email=u.email and es.category=?)),
             coalesce(ol.cnt, 0),
             u.available,
             p.rate
      from users u
      left join open_load ol on ol.engineer=u.email
      left join perf p on p.engineer=u.email
      where u.role='ENGINEER' and u.department=?
      """,
      (r, n) ->
        new Rules.Candidate(
          r.getString(1),
          r.getBoolean(2),
          r.getInt(3),
          r.getBoolean(4),
          r.getObject(5, Double.class)
        ),
      category,
      category,
      dept
    );
    var weights = routing.current();
    var details = new ArrayList<String>(pool.size());
    for (var c : pool)
      details.add(
        "Candidate " +
          c.email() +
          " | skill=" +
          (c.match() ? 1 : 0) +
          " capacity=" +
          Math.max(0, 1 - c.load() / 20d) +
          " available=" +
          c.available() +
          " performance=" +
          (c.performance() == null ? 0.5 : c.performance()) +
          " score=" +
          weights.score(c) +
          " eligible=" +
          (c.available() && c.load() < 20) +
          " | ties: lower load, then email"
      );
    if (!details.isEmpty()) historyQuiet(id, "Routing", String.join("\n", details), true);
    Rules.choose(pool, weights).ifPresentOrElse(
      c -> {
        db.update(
          "update tickets set engineer=?,status='ASSIGNED' where id=?",
          c.email(),
          id
        );
        historyQuiet(
          id,
          "Routing",
          "Score " + weights.score(c) + " " + weights + " • " + c,
          true
        );
        history(id, "Routing", "Assigned to " + c.email(), false);
        db.update(
          "insert into notifications(recipient,body) select engineer,number||' assigned' from tickets where id=?",
          id
        );
      },
      () -> history(id, "Routing", "No available capacity", true)
    );
  }

  void correlate(String title, String category) {
    var anchor=Rules.features(title);
    var group = db
      .queryForList(
        "select t.id,t.title,creator,incident,priority,i.state from tickets t left join incidents i on i.id=t.incident where t.category=? and resolved is null and t.created>=now()-? * interval '1 minute' order by t.created,t.id",
        category,
        window
      )
      .stream()
      .filter(
        t -> Rules.similarity(anchor, Rules.features((String) t.get("title"))) >= threshold
      )
      .toList();
    Integer parent = group
      .stream()
      .filter(
        t ->
          "SUSPECTED".equals(t.get("state")) ||
          "CONFIRMED".equals(t.get("state"))
      )
      .map(t -> (Integer) t.get("incident"))
      .findFirst()
      .orElse(null);
    if (parent == null) {
      if (
        group
          .stream()
          .filter(t -> t.get("incident") == null)
          .map(t -> t.get("creator"))
          .distinct()
          .count() < minimum
      ) return;
      parent = db.queryForObject(
        "insert into incidents(title,category,severity) values(?,?,?) returning id",
        Integer.class,
        title,
        category,
        group
          .stream()
          .mapToInt(t -> (int) t.get("priority"))
          .min()
          .orElse(1)
      );
      db.update(
        "insert into incident_history(incident,actor,decision,body) values(?,'Correlation','SUSPECTED',?)",
        parent,
        title
      );
      admins("Suspected incident #" + parent);
    }
    for (var row : group)
      if (
        db.update(
          "update tickets set incident=?,version=version+1 where id=? and incident is null",
          parent,
          row.get("id")
        ) > 0
      ) history(
        row.get("id"),
        "Correlation",
        "Linked to incident #" + parent,
        false
      );
  }

  @Transactional
  @Scheduled(fixedDelayString = "${rx.interval:30000}")
  public void scan() {
    for (int level : new int[] { 75, 90, 100 }) {
      var rows = db.queryForList(
        """
        insert into sla_events select id,started,? from tickets where resolved is null and started+(deadline-started)*? <= ? on conflict do nothing returning ticket
        """,
        level,
        level / 100d,
        OffsetDateTime.now(clock)
      );
      for (var row : rows) {
        Object id = row.get("ticket");
        String body =
          db.queryForObject(
            "select number from tickets where id=?",
            String.class,
            id
          ) +
          " SLA " +
          level +
          "%" +
          (level == 100 ? " breached" : "");
        history(id, "SLA", body, false);
        db.update(
          "insert into notifications(recipient,body) select engineer,? from tickets where id=? and engineer is not null",
          body,
          id
        );
        if (level >= 90) admins(body);
      }
    }
  }
}
