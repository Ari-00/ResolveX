package rx;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.sql.Timestamp;
import java.time.*;
import java.util.*;
import org.springframework.http.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1")
@PreAuthorize("isAuthenticated()")
class Desk {

  final JdbcTemplate db;
  final Automation bot;
  final Catalog catalog;
  final Analytics analytics;

  final QueueRepository queue;
  final IncidentReview review;
  final UploadScanner scanner;
  final Access access;
  final RoutingService routing;

  Desk(
    JdbcTemplate db,
    Automation bot,
    Catalog catalog,
    Analytics analytics,
    Access access,
    RoutingService routing,
    UploadScanner scanner,
    IncidentReview review,
    QueueRepository queue
  ) {
    this.queue = queue;
    this.review = review;
    this.scanner = scanner;
    this.access = access;
    this.routing = routing;
    this.catalog = catalog;
    this.analytics = analytics;
    this.db = db;
    this.bot = bot;
  }

  static void check(boolean condition, int code) {
    if (!condition) throw new ResponseStatusException(HttpStatus.valueOf(code));
  }

  record User(String email, String role, String department) {
    boolean admin() {
      return role.equals("ADMIN");
    }

    boolean employee() {
      return role.equals("EMPLOYEE");
    }

    String scope() {
      return admin()
        ? "?::text is not null"
        : employee()
          ? "creator=?"
          : "engineer=?";
    }
  }

  User user(Jwt j) {
    return access.current(j);
  }

  void audit(User u, String action) {
    db.update("insert into audit(actor,action) values(?,?)", u.email, action);
  }

  Map<String, Object> ticket(User u, UUID id) {
    return access.ticket(u, id);
  }

  @PutMapping("/routing")
  Weights setWeights(
    @AuthenticationPrincipal Jwt j,
    @RequestBody @Valid Weights w
  ) {
    return routing.update(j, w);
  }

  record Profile(
    @NotNull @Size(max = 70) String displayName,
    boolean dark,
    boolean alerts
  ) {}

  @PutMapping("/profile")
  void profile(@AuthenticationPrincipal Jwt j, @RequestBody @Valid Profile p) {
    db.update(
      "insert into preferences(email,display_name,dark,alerts) values(?,?,?,?) on conflict(email) do update set display_name=excluded.display_name,dark=excluded.dark,alerts=excluded.alerts",
      user(j).email,
      p.displayName.strip(),
      p.dark,
      p.alerts
    );
  }

  @GetMapping("/incidents/{id}/history")
  Object timeline(@AuthenticationPrincipal Jwt j, @PathVariable int id) {
    access.requireAdmin(j);
    return db.queryForList(
      "select * from incident_history where incident=? order by id",
      id
    );
  }

  @GetMapping("/me")
  Object me(@AuthenticationPrincipal Jwt j) {
    User u = user(j);
    return Map.of(
      "user",
      u,
      "profile",
      db.queryForMap(
        "select coalesce(display_name,'') as name,coalesce(dark,false) as dark,coalesce(alerts,true) as alerts from (select ?::text as email) u left join preferences using(email)",
        u.email
      ),
      "routing",
      u.admin() ? routing.current() : Map.of(),
      "categories",
      catalog.names("categories"),
      "departments",
      catalog.names("departments"),
      "engineers",
      u.admin()
        ? db.queryForList(
            "select email from users where role='ENGINEER' and available",
            String.class
          )
        : List.of()
    );
  }

  @GetMapping("/tickets")
  Object list(
    @AuthenticationPrincipal Jwt j,
    @RequestParam(defaultValue = "") String q,
    @RequestParam(defaultValue = "") String status,
    @RequestParam(defaultValue = "0") int priority,
    @RequestParam(defaultValue = "0") int page,
    @RequestParam(defaultValue = "false") boolean due,
    @RequestParam(defaultValue = "") String category,
    @RequestParam(defaultValue = "newest") String sort
  ) {
    return queue.list(user(j), q, status, priority, page, due, category, sort);
  }

  @GetMapping("/metrics")
  Object metrics(
    @AuthenticationPrincipal Jwt j,
    @RequestParam(defaultValue = "2000-01-01") LocalDate from,
    @RequestParam(defaultValue = "2100-01-01") LocalDate to,
    @RequestParam(defaultValue = "false") boolean fresh
  ) {
    User u = user(j);
    return analytics.metrics(u, from, to, fresh);
  }

  @GetMapping("/tickets/{id}")
  Object detail(@AuthenticationPrincipal Jwt j, @PathVariable UUID id) {
    User u = user(j);
    var t = ticket(u, id);
    return Map.of(
      "ticket",
      t,
      "history",
      db.queryForList(
        "select * from history where ticket=? and (not private or ?) order by id",
        id,
        !u.employee()
      ),
      "files",
      db.queryForList("select id,ext from attachments where ticket=?", id),
      "actions",
      Rules.next
        .get((String) t.get("status"))
        .stream()
        .filter(
          a ->
            u.admin() ||
            u.employee() == Set.of("REOPENED", "CLOSED").contains(a)
        )
        .toList()
    );
  }

  record Draft(
    @NotBlank @Size(max = 150) String title,
    @NotBlank @Size(max = 8000) String description,
    @NotBlank String category,
    @Min(1) @Max(3) int impact,
    @Min(1) @Max(3) int urgency
  ) {}

  @Transactional
  @PostMapping("/tickets")
  Object create(
    @AuthenticationPrincipal Jwt j,
    @Valid @RequestBody Draft d,
    @RequestHeader("Idempotency-Key") UUID key
  ) {
    User u = user(j);
    check(u.employee(), 403);
    analytics.invalidate();
    bot.lock(1, u.department);
    bot.lock(2, d.category);
    int p = Rules.priority(d.impact, d.urgency);
    var ids = db.queryForList(
      """
      insert into tickets(title,description,category,department,impact,urgency,priority,creator,request,deadline)
      select ?,?,?,?,?,?,?,?, ?,now()+minutes*interval '1 minute' from policies where priority=? on conflict do nothing returning id
      """,
      UUID.class,
      d.title,
      d.description,
      d.category,
      u.department,
      d.impact,
      d.urgency,
      p,
      u.email,
      key,
      p
    );
    if (ids.isEmpty()) {
      var same = db.queryForList(
        "select id from tickets where creator=? and request=? and title=? and description=? and category=? and impact=? and urgency=?",
        UUID.class,
        u.email,
        key,
        d.title,
        d.description,
        d.category,
        d.impact,
        d.urgency
      );
      check(!same.isEmpty(), 409);
      return Map.of("id", same.getFirst());
    }
    UUID id = ids.getFirst();
    bot.history(id, u.email, "Created ticket", false);
    bot.route(id, d.category, u.department);
    bot.correlate(d.title, d.category);
    return Map.of("id", id);
  }

  record Change(
    @NotBlank String action,
    @Size(max = 8000) String text,
    String value,
    int version
  ) {}

  @Transactional
  @PostMapping("/tickets/{id}")
  void change(
    @AuthenticationPrincipal Jwt j,
    @PathVariable UUID id,
    @RequestBody @Valid Change c
  ) {
    User u = user(j);
    analytics.invalidate();
    String a = c.action,
      s = Objects.toString(c.text, "").strip();
    if (a.equals("assign") || a.equals("REOPENED")) bot.lock(
      1,
      (String) ticket(u, id).get("department")
    );
    var t = ticket(u, id);
    String state = (String) t.get("status");
    check(
      db.update(
        "update tickets set version=version+1,updated=now() where id=? and version=?",
        id,
        c.version
      ) == 1,
      409
    );
    switch (a) {
      case "comment", "note", "request" -> {
        boolean internal = !a.equals("comment");
        check(!internal || !u.employee(), 403);
        check(!s.isEmpty(), 400);
        bot.history(id, u.email, s, internal);
        if (a.equals("request")) bot.admins(
          t.get("number") + " reassignment requested"
        );
        if (!internal && !u.employee()) db.update(
          "update tickets set responded=coalesce(responded,now()) where id=?",
          id
        );
        return;
      }
      case "rate" -> {
        check(u.employee() && t.get("resolved") != null, 403);
        db.update(
          "insert into feedback values(?,?) on conflict(ticket) do update set rating=excluded.rating",
          id,
          Integer.parseInt(c.value)
        );
        return;
      }
      case "assign" -> {
        check(u.admin() && t.get("resolved") == null, 403);
        check(
          db.update(
            """
            update tickets set engineer=?,status='ASSIGNED' where id=? and exists(select 1 from users where email=? and available and role='ENGINEER' and department=tickets.department and (select count(*) from tickets where engineer=email and resolved is null)<20)
            """,
            c.value,
            id,
            c.value
          ) == 1,
          409
        );
        audit(u, id + " assigned " + c.value);
        db.update(
          "insert into notifications(recipient,body) values(?,?)",
          c.value,
          t.get("number") + " assigned"
        );
        break;
      }
      case "priority" -> {
        check(u.admin(), 403);
        check(!s.isEmpty() && t.get("resolved") == null, 400);
        db.update(
          "update tickets set priority=p.priority,deadline=started+p.minutes*interval '1 min' from policies p where p.priority=? and tickets.id=?",
          Integer.parseInt(c.value),
          id
        );
        check(c.value.matches("[1-4]"), 400);
        audit(u, id + " priority " + c.value + " " + s);
        break;
      }
      default -> {
        check(Rules.next.get(state).contains(a) && !a.equals("ASSIGNED"), 409);
        check(
          u.admin() || u.employee() == Set.of("REOPENED", "CLOSED").contains(a),
          403
        );
        if (a.equals("RESOLVED")) {
          check(!s.isEmpty(), 400);
          db.update(
            "update tickets set resolved=now(),solution=? where id=?",
            s,
            id
          );
        }
        if (a.equals("REOPENED")) check(
          db.update(
            "update tickets set resolved=null,solution=null,started=now(),deadline=now()+minutes*interval '1 min' from policies where policies.priority=tickets.priority and id=? and resolved>=now()-interval '7 days'",
            id
          ) == 1,
          409
        );
        db.update(
          "update tickets set status=?,responded=case when ?='IN_PROGRESS' then coalesce(responded,now()) else responded end where id=?",
          a,
          a,
          id
        );
        if (
          a.equals("REOPENED") &&
          !db.queryForObject(
            """
            select exists(select from users where email=? and available and role='ENGINEER' and department=?
            and (select count(*) from tickets where engineer=email and resolved is null)<=20)
            """,
            Boolean.class,
            t.get("engineer"),
            t.get("department")
          )
        ) {
          db.update(
            "update tickets set engineer=null,status='OPEN' where id=?",
            id
          );
          bot.route(
            id,
            (String) t.get("category"),
            (String) t.get("department")
          );
        }
        bot.history(id, "Workflow", a, false);
      }
    }
    bot.history(
      id,
      u.email,
      a + " " + Objects.toString(c.value, "") + " " + s,
      false
    );
    db.update(
      "insert into notifications(recipient,body) values(?,?)",
      t.get("creator"),
      t.get("number") + " • " + a
    );
  }

  @Transactional
  @PostMapping("/tickets/{id}/files")
  void upload(
    @AuthenticationPrincipal Jwt j,
    @PathVariable UUID id,
    @RequestParam MultipartFile file
  ) throws Exception {
    var u = user(j);
    ticket(u, id);
    byte[] bytes = file.getBytes();
    String sig = HexFormat.of().formatHex(bytes, 0, Math.min(bytes.length, 8));
    String ext = sig.startsWith("255044462d")
      ? "pdf"
      : sig.equals("89504e470d0a1a0a")
        ? "png"
        : sig.startsWith("ffd8ff")
          ? "jpg"
          : "";
    check(FilesPolicy.valid(ext, bytes, file.getOriginalFilename()), 400);
    scanner.inspect(bytes, ext);
    db.update(
      "insert into attachments(ticket,ext,data) values(?,?,?)",
      id,
      ext,
      bytes
    );
    bot.history(id, u.email, "Added " + ext + " attachment", false);
  }

  @GetMapping("/tickets/{id}/files/{file}")
  ResponseEntity<byte[]> download(
    @AuthenticationPrincipal Jwt j,
    @PathVariable UUID id,
    @PathVariable UUID file
  ) {
    ticket(user(j), id);
    var f = db.queryForMap(
      "select * from attachments where id=? and ticket=?",
      file,
      id
    );
    return ResponseEntity.ok()
      .header(
        "Content-Disposition",
        "attachment; filename=" + file + "." + f.get("ext")
      )
      .contentType(MediaType.APPLICATION_OCTET_STREAM)
      .body((byte[]) f.get("data"));
  }

  @GetMapping("/resources/{kind}")
  Object resources(
    @AuthenticationPrincipal Jwt j,
    @PathVariable String kind,
    @RequestParam(defaultValue = "0") int page
  ) {
    check(page >= 0 && page < 1000000, 400);
    var u = user(j);
    if (kind.equals("notifications")) return db.queryForList(
      "select * from notifications where recipient=? order by id desc limit 21 offset ?",
      u.email,
      page * 20
    );
    if (kind.equals("articles")) return db.queryForList(
      "select * from articles where published or author=? or ? order by id desc",
      u.email,
      u.admin()
    );
    check(u.admin(), 403);
    if (kind.equals("audit")) return db.queryForList(
      "select * from audit order by id desc limit 21 offset ?",
      page * 20
    );
    return db.queryForList(
      switch (kind) {
        case "team" -> "select email,role,department,skill,available,(select string_agg(category,', ' order by category) from engineer_skills es where es.email=users.email) as additional from users order by email";
        case "policies" -> "select * from policies order by priority";
        case "incidents" -> "select i.*,count(distinct creator) affected,count(t.id) linked from incidents i left join tickets t on t.incident=i.id group by i.id order by i.id desc";
        default -> throw new ResponseStatusException(HttpStatus.NOT_FOUND);
      }
    );
  }

  @GetMapping("/incidents/{id}")
  Object linked(@AuthenticationPrincipal Jwt j, @PathVariable int id) {
    check(user(j).admin(), 403);
    return db.queryForList("select * from tickets where incident=?", id);
  }

  @Transactional
  @PostMapping("/resources/{kind}")
  void manage(
    @AuthenticationPrincipal Jwt j,
    @PathVariable String kind,
    @RequestBody Map<String, String> data
  ) {
    var u = user(j);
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
        u.email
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
      case "departments" -> db.update(
        "insert into departments values(?)",
        name
      );
      case "categories" -> db.update("insert into categories values(?)", name);
      case "policies" -> db.update(
        "update policies set minutes=? where priority=?",
        Integer.valueOf(value),
        Integer.valueOf(name)
      );
      case "team" -> {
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
          !name.equals(u.email) && name.matches("[a-z0-9._+-]+@[a-z0-9.-]+"),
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
          ))
            if (
              !skill.isBlank() && !skill.strip().equals(data.get("skill"))
            ) db.update(
              "insert into engineer_skills values(?,?)",
              name,
              skill.strip()
            );
        }
        db.update("delete from tokens where email=?", name);
      }
      case "incidents" -> {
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
        if (value.equals("REJECTED")) db.queryForList(
          "select id from tickets where incident=? order by id for update",
          id
        );
        db.update(
          "insert into incident_history(incident,actor,decision,body) values(?,?,?,?)",
          id,
          u.email,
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
        if (resolve || value.equals("UPDATE")) check(
          !note.isEmpty() && note.length() < 8000,
          400
        );
        db.update(
          "update incidents set state=?,owner_email=?,root_cause=? where id=?",
          value.equals("UPDATE") ? state : value,
          u.email,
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
            u.email,
            "Incident #" + id + " " + value + " " + note,
            false
          );
          db.update(
            "insert into notifications(recipient,body) values(?,?)",
            row.get("creator"),
            "Incident #" + id + " " + value
          );
          if (resolve) db.update(
            "update tickets set status='RESOLVED',resolved=now(),solution=?,updated=now(),version=version+1 where id=?",
            note,
            tid
          );
        }
        if (value.equals("REJECTED")) db.update(
          "update tickets set incident=null,version=version+1 where incident=?",
          id
        );
      }
      default -> check(false, 404);
    }
  }
}
