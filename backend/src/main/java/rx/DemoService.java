package rx;

import static rx.Desk.check;

import com.nimbusds.jose.*;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import java.time.*;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Provides isolated temporary workspaces for the live recruiter demo.
 * Real application tables (users, tickets, audit, incidents, notifications) are NEVER read or modified.
 * Every query is strictly scoped to the verified demo JWT's workspace UUID.
 */
@Service
class DemoService {

  static final int MAX_DEMO_EXTRA_TICKETS = 30;
  static final int SESSION_MINUTES = 30;

  private final JdbcTemplate db;
  private final SourceLimit source;

  @Value("${JWT_SECRET}")
  String key;

  DemoService(JdbcTemplate db, SourceLimit source) {
    this.db = db;
    this.source = source;
  }

  record DemoSession(UUID workspaceId, String email, String role, String department) {
    boolean admin() {
      return "ADMIN".equals(role);
    }

    boolean employee() {
      return "EMPLOYEE".equals(role);
    }
  }

  DemoSession requireDemo(Jwt jwt) {
    check(jwt != null && Boolean.TRUE.equals(jwt.getClaim("demo")), 403);
    String wsStr = jwt.getClaimAsString("ws");
    String role = jwt.getClaimAsString("role");
    String email = jwt.getSubject();
    check(wsStr != null && role != null && email != null, 401);
    UUID wsId = UUID.fromString(wsStr);
    Integer alive = db.queryForObject(
      "select count(*) from demo_workspaces where id=? and expires_at>now()",
      Integer.class,
      wsId
    );
    check(alive != null && alive == 1, 401);
    String dept = db.queryForObject(
      "select department from demo_users where workspace_id=? and email=?",
      String.class,
      wsId,
      email
    );
    return new DemoSession(wsId, email, role, dept);
  }

  private String signDemoToken(UUID wsId, String email, String role) throws Exception {
    Instant now = Instant.now();
    var claims = new JWTClaimsSet.Builder()
      .subject(email)
      .claim("demo", true)
      .claim("ws", wsId.toString())
      .claim("role", role)
      .issueTime(Date.from(now))
      .expirationTime(Date.from(now.plusSeconds(SESSION_MINUTES * 60L)))
      .build();
    var signed = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256), claims);
    signed.sign(new MACSigner(key.getBytes()));
    return signed.serialize();
  }

  private String defaultEmailForRole(String role) {
    return switch (role) {
      case "ADMIN" -> "demo-admin@resolvex.demo";
      case "ENGINEER" -> "eng-maya@resolvex.demo";
      default -> "emp-aarav@resolvex.demo";
    };
  }

  private String normalizeRole(String role) {
    String r = Objects.toString(role, "EMPLOYEE").toUpperCase(Locale.ROOT).strip();
    check(Set.of("EMPLOYEE", "ENGINEER", "ADMIN").contains(r), 400);
    return r;
  }

  @Transactional
  public Map<String, Object> start(String requestedRole, String clientKey) throws Exception {
    check(source.allowed("demo:" + clientKey), 429);
    String role = normalizeRole(requestedRole);
    UUID wsId = UUID.randomUUID();
    db.update(
      "insert into demo_workspaces(id, expires_at) values(?, now() + interval '30 minutes')",
      wsId
    );
    seedWorkspace(wsId);
    String email = defaultEmailForRole(role);
    return Map.of(
      "token", signDemoToken(wsId, email, role),
      "workspaceId", wsId.toString(),
      "role", role,
      "email", email,
      "expiresInMinutes", SESSION_MINUTES
    );
  }

  @Transactional
  public Map<String, Object> switchRole(Jwt jwt, String requestedRole) throws Exception {
    DemoSession current = requireDemo(jwt);
    String nextRole = normalizeRole(requestedRole);
    String email = defaultEmailForRole(nextRole);
    db.update(
      "update demo_workspaces set last_activity=now() where id=?",
      current.workspaceId
    );
    return Map.of(
      "token", signDemoToken(current.workspaceId, email, nextRole),
      "workspaceId", current.workspaceId.toString(),
      "role", nextRole,
      "email", email,
      "expiresInMinutes", SESSION_MINUTES
    );
  }

  @Transactional
  public Map<String, Object> reset(Jwt jwt) throws Exception {
    DemoSession current = requireDemo(jwt);
    db.update("delete from demo_tickets where workspace_id=?", current.workspaceId);
    db.update("delete from demo_incidents where workspace_id=?", current.workspaceId);
    db.update("delete from demo_notifications where workspace_id=?", current.workspaceId);
    db.update("delete from demo_users where workspace_id=?", current.workspaceId);
    db.update(
      "update demo_workspaces set ticket_count=0, last_activity=now(), expires_at=now() + interval '30 minutes' where id=?",
      current.workspaceId
    );
    seedWorkspace(current.workspaceId);
    String email = defaultEmailForRole(current.role);
    return Map.of(
      "token", signDemoToken(current.workspaceId, email, current.role),
      "workspaceId", current.workspaceId.toString(),
      "role", current.role,
      "email", email,
      "reset", true
    );
  }

  private void seedWorkspace(UUID wsId) {
    // 1 admin, 5 engineers, 10 employees (16 synthetic identities)
    Object[][] users = {
      {"demo-admin@resolvex.demo", "Ananya Sharma (Demo Admin)", "ADMIN", "IT", null, true},
      {"eng-maya@resolvex.demo", "Maya Iyer", "ENGINEER", "IT", "Network", true},
      {"eng-rohan@resolvex.demo", "Rohan Verma", "ENGINEER", "IT", "Access", true},
      {"eng-kabir@resolvex.demo", "Kabir Nair", "ENGINEER", "IT", "Hardware", true},
      {"eng-priya@resolvex.demo", "Priya Menon", "ENGINEER", "IT", "Software", true},
      {"eng-dev@resolvex.demo", "Dev Kulkarni", "ENGINEER", "Operations", "Network", false},
      {"emp-aarav@resolvex.demo", "Aarav Mehta", "EMPLOYEE", "IT", null, true},
      {"emp-diya@resolvex.demo", "Diya Kapoor", "EMPLOYEE", "IT", null, true},
      {"emp-ishaan@resolvex.demo", "Ishaan Gupta", "EMPLOYEE", "IT", null, true},
      {"emp-sana@resolvex.demo", "Sana Khan", "EMPLOYEE", "IT", null, true},
      {"emp-vivaan@resolvex.demo", "Vivaan Rao", "EMPLOYEE", "IT", null, true},
      {"emp-meera@resolvex.demo", "Meera Joshi", "EMPLOYEE", "Operations", null, true},
      {"emp-arjun@resolvex.demo", "Arjun Das", "EMPLOYEE", "Operations", null, true},
      {"emp-nisha@resolvex.demo", "Nisha Patel", "EMPLOYEE", "Finance", null, true},
      {"emp-kiran@resolvex.demo", "Kiran Reddy", "EMPLOYEE", "Finance", null, true},
      {"emp-tanya@resolvex.demo", "Tanya Sen", "EMPLOYEE", "IT", null, true}
    };
    for (Object[] u : users) {
      db.update(
        "insert into demo_users(workspace_id,email,display_name,role,department,skill,available) values(?,?,?,?,?,?,?)",
        wsId, u[0], u[1], u[2], u[3], u[4], u[5]
      );
    }

    Integer inc1 = db.queryForObject(
      "insert into demo_incidents(workspace_id,title,category,severity,state) values(?,?,?,?,'SUSPECTED') returning id",
      Integer.class, wsId, "East wing Wi-Fi outage across floor 3", "Network", 1
    );
    Integer inc2 = db.queryForObject(
      "insert into demo_incidents(workspace_id,title,category,severity,state) values(?,?,?,?,'CONFIRMED') returning id",
      Integer.class, wsId, "SSO login timeout on corporate portal", "Access", 2
    );

    String[][] seeds = {
      {"East wing Wi-Fi not working since 9 AM", "Network", "IT", "1", "1", "ASSIGNED", "emp-aarav@resolvex.demo", "eng-maya@resolvex.demo", "inc1"},
      {"Wireless offline in east wing conference room", "Network", "IT", "1", "2", "IN_PROGRESS", "emp-diya@resolvex.demo", "eng-maya@resolvex.demo", "inc1"},
      {"Wi-Fi keeps dropping on floor 3 east", "Network", "IT", "2", "1", "ASSIGNED", "emp-ishaan@resolvex.demo", "eng-maya@resolvex.demo", "inc1"},
      {"East wing wifi kaam nahi kar raha", "Network", "IT", "1", "2", "OPEN", "emp-sana@resolvex.demo", null, "inc1"},
      {"Cannot connect to east wing wireless AP", "Network", "IT", "2", "2", "ASSIGNED", "emp-vivaan@resolvex.demo", "eng-maya@resolvex.demo", "inc1"},
      {"SSO login timed out on HR portal", "Access", "IT", "2", "1", "IN_PROGRESS", "emp-aarav@resolvex.demo", "eng-rohan@resolvex.demo", "inc2"},
      {"Corporate portal sign in error 504", "Access", "IT", "2", "1", "ASSIGNED", "emp-tanya@resolvex.demo", "eng-rohan@resolvex.demo", "inc2"},
      {"Unable to login to SSO dashboard", "Access", "IT", "2", "2", "PENDING_USER", "emp-diya@resolvex.demo", "eng-rohan@resolvex.demo", "inc2"},
      {"VPN certificate renewal request", "Access", "IT", "3", "3", "RESOLVED", "emp-ishaan@resolvex.demo", "eng-rohan@resolvex.demo", null},
      {"Floor 2 printer paper jam", "Hardware", "IT", "3", "2", "ASSIGNED", "emp-sana@resolvex.demo", "eng-kabir@resolvex.demo", null},
      {"Laptop battery draining rapidly", "Hardware", "IT", "2", "3", "IN_PROGRESS", "emp-vivaan@resolvex.demo", "eng-kabir@resolvex.demo", null},
      {"Docking station HDMI flickering", "Hardware", "IT", "3", "3", "RESOLVED", "emp-aarav@resolvex.demo", "eng-kabir@resolvex.demo", null},
      {"IDE license activation failed", "Software", "IT", "2", "2", "ASSIGNED", "emp-tanya@resolvex.demo", "eng-priya@resolvex.demo", null},
      {"Email client freezing on startup", "Software", "IT", "2", "2", "CLOSED", "emp-diya@resolvex.demo", "eng-priya@resolvex.demo", null},
      {"Git client SSH key permission denied", "Access", "IT", "3", "2", "CLOSED", "emp-aarav@resolvex.demo", "eng-rohan@resolvex.demo", null},
      {"Shared drive read access needed", "Access", "Finance", "3", "3", "OPEN", "emp-nisha@resolvex.demo", null, null},
      {"ERP export sluggish during month close", "Software", "Finance", "2", "2", "OPEN", "emp-kiran@resolvex.demo", null, null},
      {"Warehouse scanner LAN disconnect", "Network", "Operations", "2", "1", "OPEN", "emp-meera@resolvex.demo", null, null},
      {"Label printer spooler stuck", "Hardware", "Operations", "2", "2", "OPEN", "emp-arjun@resolvex.demo", null, null},
      {"Payroll PDF viewer crashes", "Software", "Finance", "3", "2", "OPEN", "emp-nisha@resolvex.demo", null, null}
    };

    for (int i = 0; i < seeds.length; i++) {
      String[] s = seeds[i];
      int impact = Integer.parseInt(s[3]);
      int urgency = Integer.parseInt(s[4]);
      int prio = Rules.priority(impact, urgency);
      String status = s[5];
      boolean resolved = status.equals("RESOLVED") || status.equals("CLOSED");
      Integer incRef = "inc1".equals(s[8]) ? inc1 : "inc2".equals(s[8]) ? inc2 : null;
      String number = String.format("DEMO-%04d", i + 1);
      int ageMinutes = 40 + i * 25;
      UUID tid = db.queryForObject(
        """
        insert into demo_tickets(
          workspace_id,number,title,description,category,department,
          impact,urgency,priority,status,creator,engineer,incident_ref,
          created,started,deadline,resolved,solution,feedback_rating
        )
        select ?,?,?,?,?,?,?,?,?,?,?,?,?,
               now()-?*interval '1 minute',
               now()-?*interval '1 minute',
               now()-?*interval '1 minute'+p.minutes*interval '1 minute',
               case when ? then now()-interval '10 minutes' end,
               case when ? then 'Resolved in sample workspace by verifying configuration and service health.' end,
               case when ? then 5 end
        from policies p where p.priority=?
        returning id
        """,
        UUID.class,
        wsId, number, s[0],
        "Synthetic recruiter demo request illustrating real PostgreSQL-backed lifecycle, routing, SLA, and incident correlation.",
        s[1], s[2], impact, urgency, prio, status, s[6], s[7], incRef,
        ageMinutes, ageMinutes, ageMinutes,
        resolved, resolved, status.equals("CLOSED"), prio
      );
      db.update(
        "insert into demo_history(workspace_id,ticket_id,actor,body,private) values(?,?,?, ?,false)",
        wsId, tid, s[6], "Created ticket"
      );
      if (s[7] != null) {
        db.update(
          "insert into demo_history(workspace_id,ticket_id,actor,body,private) values(?,?, 'Routing', ?, true)",
          wsId, tid, "Weighted assignment selected " + s[7] + " (skill=40%, capacity=30%, availability=20%, performance=10%)"
        );
      }
    }

    db.update(
      "insert into demo_notifications(workspace_id,recipient,body) values(?,?,?)",
      wsId, "demo-admin@resolvex.demo", "Suspected incident: East wing Wi-Fi outage (5 matching reports)"
    );
    db.update(
      "insert into demo_notifications(workspace_id,recipient,body) values(?,?,?)",
      wsId, "eng-maya@resolvex.demo", "DEMO-0001 assigned via weighted routing"
    );
    db.update(
      "insert into demo_notifications(workspace_id,recipient,body) values(?,?,?)",
      wsId, "emp-aarav@resolvex.demo", "Welcome to your isolated ResolveX demo workspace (expires in 30 min)"
    );
  }

  public Map<String, Object> me(DemoSession s) {
    return Map.of(
      "user", Map.of("email", s.email, "role", s.role, "department", s.department),
      "workspaceId", s.workspaceId.toString(),
      "demoMode", true,
      "categories", db.queryForList("select name from categories order by name", String.class),
      "departments", db.queryForList("select name from departments order by name", String.class),
      "engineers", s.admin()
        ? db.queryForList(
            "select email from demo_users where workspace_id=? and role='ENGINEER' and available order by email",
            String.class, s.workspaceId
          )
        : List.of()
    );
  }

  public List<Map<String, Object>> listTickets(DemoSession s, String status, int priority, String category, String q) {
    var args = new ArrayList<Object>();
    var sql = new StringBuilder("select * from demo_tickets where workspace_id=?");
    args.add(s.workspaceId);
    if (s.employee()) {
      sql.append(" and creator=?");
      args.add(s.email);
    } else if (!s.admin()) {
      sql.append(" and (engineer=? or engineer is null)");
      args.add(s.email);
    }
    if (status != null && !status.isBlank()) {
      sql.append(" and status=?");
      args.add(status);
    }
    if (priority >= 1 && priority <= 4) {
      sql.append(" and priority=?");
      args.add(priority);
    }
    if (category != null && !category.isBlank()) {
      sql.append(" and category=?");
      args.add(category);
    }
    if (q != null && !q.isBlank()) {
      sql.append(" and (title ilike ? or number ilike ?)");
      String pat = "%" + q.strip() + "%";
      args.add(pat);
      args.add(pat);
    }
    sql.append(" order by created desc limit 100");
    return db.queryForList(sql.toString(), args.toArray());
  }

  @Transactional
  public Map<String, Object> createTicket(DemoSession s, TicketService.Draft d) {
    check(s.employee(), 403);
    Integer count = db.queryForObject(
      "select ticket_count from demo_workspaces where id=? for update",
      Integer.class, s.workspaceId
    );
    check(count != null && count < MAX_DEMO_EXTRA_TICKETS, 429);

    int prio = Rules.priority(d.impact(), d.urgency());
    String number = String.format("DEMO-%04d", 21 + count);
    UUID id = db.queryForObject(
      """
      insert into demo_tickets(workspace_id,number,title,description,category,department,impact,urgency,priority,status,creator,deadline)
      select ?,?,?,?,?,?,?,?,?, 'OPEN', ?, now()+p.minutes*interval '1 minute'
      from policies p where p.priority=?
      returning id
      """,
      UUID.class,
      s.workspaceId, number, d.title(), d.description(), d.category(), s.department,
      d.impact(), d.urgency(), prio, s.email, prio
    );
    db.update(
      "update demo_workspaces set ticket_count=ticket_count+1, last_activity=now() where id=?",
      s.workspaceId
    );
    db.update(
      "insert into demo_history(workspace_id,ticket_id,actor,body,private) values(?,?,?,?,false)",
      s.workspaceId, id, s.email, "Created ticket"
    );

    // Real weighted assignment against workspace engineers
    var pool = db.query(
      """
      select u.email, (u.skill=?), count(t.id) filter(where t.resolved is null)::int, u.available,
             avg((t.resolved<=t.deadline)::int)::float8
      from demo_users u
      left join demo_tickets t on t.workspace_id=u.workspace_id and t.engineer=u.email
      where u.workspace_id=? and u.role='ENGINEER' and u.department=?
      group by u.email, u.skill, u.available
      """,
      (r, n) -> new Rules.Candidate(
        r.getString(1), r.getBoolean(2), r.getInt(3), r.getBoolean(4), r.getObject(5, Double.class)
      ),
      d.category(), s.workspaceId, s.department
    );
    Rules.choose(pool, Weights.DEFAULT).ifPresentOrElse(c -> {
      db.update(
        "update demo_tickets set engineer=?, status='ASSIGNED' where workspace_id=? and id=?",
        c.email(), s.workspaceId, id
      );
      db.update(
        "insert into demo_history(workspace_id,ticket_id,actor,body,private) values(?,?, 'Routing', ?, true)",
        s.workspaceId, id, "Weighted routing score=" + Weights.DEFAULT.score(c) + " → " + c.email()
      );
      db.update(
        "insert into demo_history(workspace_id,ticket_id,actor,body,private) values(?,?, 'Routing', ?, false)",
        s.workspaceId, id, "Assigned to " + c.email()
      );
      db.update(
        "insert into demo_notifications(workspace_id,recipient,body) values(?,?,?)",
        s.workspaceId, c.email(), number + " assigned"
      );
    }, () -> db.update(
      "insert into demo_history(workspace_id,ticket_id,actor,body,private) values(?,?, 'Routing', 'No available capacity in demo department', true)",
      s.workspaceId, id
    ));

    return Map.of("id", id, "number", number);
  }

  public Map<String, Object> ticketDetail(DemoSession s, UUID id) {
    var rows = db.queryForList(
      "select * from demo_tickets where workspace_id=? and id=?",
      s.workspaceId, id
    );
    check(!rows.isEmpty(), 404);
    var t = rows.getFirst();
    if (s.employee()) check(s.email.equals(t.get("creator")), 403);
    else if (!s.admin()) check(t.get("engineer") == null || s.email.equals(t.get("engineer")), 403);
    return Map.of(
      "ticket", t,
      "history", db.queryForList(
        "select * from demo_history where workspace_id=? and ticket_id=? and (not private or ?) order by id",
        s.workspaceId, id, !s.employee()
      ),
      "actions", Rules.next.get((String) t.get("status")).stream()
        .filter(a -> s.admin() || s.employee() == Set.of("REOPENED", "CLOSED").contains(a))
        .toList()
    );
  }

  @Transactional
  public void changeTicket(DemoSession s, UUID id, TicketService.Change c) {
    var detail = ticketDetail(s, id);
    @SuppressWarnings("unchecked")
    var t = (Map<String, Object>) detail.get("ticket");
    String a = c.action(), text = Objects.toString(c.text(), "").strip();
    check(
      db.update(
        "update demo_tickets set version=version+1, updated=now() where workspace_id=? and id=? and version=?",
        s.workspaceId, id, c.version()
      ) == 1,
      409
    );
    switch (a) {
      case "comment", "note" -> {
        boolean internal = a.equals("note");
        check(!internal || !s.employee(), 403);
        check(!text.isEmpty(), 400);
        db.update(
          "insert into demo_history(workspace_id,ticket_id,actor,body,private) values(?,?,?,?,?)",
          s.workspaceId, id, s.email, text, internal
        );
      }
      case "rate" -> {
        check(s.employee() && t.get("resolved") != null, 403);
        check(c.value() != null && c.value().matches("[1-5]"), 400);
        db.update(
          "update demo_tickets set feedback_rating=? where workspace_id=? and id=?",
          Integer.parseInt(c.value()), s.workspaceId, id
        );
      }
      default -> {
        check(Rules.next.get((String) t.get("status")).contains(a) && !a.equals("ASSIGNED"), 409);
        check(s.admin() || s.employee() == Set.of("REOPENED", "CLOSED").contains(a), 403);
        if (a.equals("RESOLVED")) {
          check(!text.isEmpty(), 400);
          db.update(
            "update demo_tickets set status='RESOLVED', resolved=now(), solution=? where workspace_id=? and id=?",
            text, s.workspaceId, id
          );
        } else if (a.equals("REOPENED")) {
          db.update(
            "update demo_tickets set status='REOPENED', resolved=null, solution=null, started=now(), deadline=now()+p.minutes*interval '1 minute' from policies p where p.priority=demo_tickets.priority and workspace_id=? and id=?",
            s.workspaceId, id
          );
        } else {
          db.update(
            "update demo_tickets set status=?, responded=case when ?='IN_PROGRESS' then coalesce(responded,now()) else responded end where workspace_id=? and id=?",
            a, a, s.workspaceId, id
          );
        }
        db.update(
          "insert into demo_history(workspace_id,ticket_id,actor,body,private) values(?,?,?,?,false)",
          s.workspaceId, id, s.email, a + (text.isEmpty() ? "" : " • " + text)
        );
        db.update(
          "insert into demo_notifications(workspace_id,recipient,body) values(?,?,?)",
          s.workspaceId, t.get("creator"), t.get("number") + " • " + a
        );
      }
    }
  }

  public Map<String, Object> metrics(DemoSession s) {
    check(s.admin() || !s.employee(), 403);
    var summary = db.queryForMap(
      """
      select count(*)::int as total,
             count(*) filter(where resolved is null)::int as open_count,
             count(*) filter(where resolved is not null)::int as resolved_count,
             count(*) filter(where resolved is null and deadline<now())::int as breached_count,
             coalesce(round(avg(feedback_rating)::numeric, 2), 0) as avg_rating
      from demo_tickets where workspace_id=?
      """,
      s.workspaceId
    );
    var byStatus = db.queryForList(
      "select status as key, count(*)::int as count from demo_tickets where workspace_id=? group by status order by status",
      s.workspaceId
    );
    var byCategory = db.queryForList(
      "select category as key, count(*)::int as count from demo_tickets where workspace_id=? group by category order by category",
      s.workspaceId
    );
    var workload = db.queryForList(
      "select coalesce(engineer,'unassigned') as key, count(*)::int as count from demo_tickets where workspace_id=? and resolved is null group by engineer order by count desc",
      s.workspaceId
    );
    return Map.of(
      "summary", summary,
      "byStatus", byStatus,
      "byCategory", byCategory,
      "workload", workload
    );
  }

  public List<Map<String, Object>> incidents(DemoSession s) {
    check(s.admin(), 403);
    return db.queryForList(
      """
      select i.*, count(distinct t.creator)::int as affected, count(t.id)::int as linked
      from demo_incidents i
      left join demo_tickets t on t.workspace_id=i.workspace_id and t.incident_ref=i.id
      where i.workspace_id=?
      group by i.id
      order by i.id desc
      """,
      s.workspaceId
    );
  }

  @Transactional
  public void reviewIncident(DemoSession s, int incidentId, String decision, String note) {
    check(s.admin(), 403);
    check(Set.of("CONFIRMED", "REJECTED", "RESOLVED").contains(decision), 400);
    String cleanNote = Objects.toString(note, "").strip();
    if (decision.equals("RESOLVED")) check(!cleanNote.isEmpty(), 400);
    int updated = db.update(
      "update demo_incidents set state=?, root_cause=case when ?='RESOLVED' then ? else root_cause end where workspace_id=? and id=?",
      decision, decision, cleanNote, s.workspaceId, incidentId
    );
    check(updated == 1, 404);
    if (decision.equals("RESOLVED")) {
      db.update(
        "update demo_tickets set status='RESOLVED', resolved=now(), solution=?, updated=now(), version=version+1 where workspace_id=? and incident_ref=? and resolved is null",
        cleanNote, s.workspaceId, incidentId
      );
    } else if (decision.equals("REJECTED")) {
      db.update(
        "update demo_tickets set incident_ref=null, version=version+1 where workspace_id=? and incident_ref=?",
        s.workspaceId, incidentId
      );
    }
  }

  public List<Map<String, Object>> notifications(DemoSession s) {
    return db.queryForList(
      "select * from demo_notifications where workspace_id=? and (recipient=? or ?) order by id desc limit 30",
      s.workspaceId, s.email, s.admin()
    );
  }

  @Scheduled(fixedDelay = 300000)
  public void cleanupExpired() {
    db.update("delete from demo_workspaces where expires_at < now()");
  }
}
