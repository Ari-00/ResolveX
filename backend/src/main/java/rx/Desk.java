package rx;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.*;
import java.util.*;
import org.springframework.http.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1")
@PreAuthorize("isAuthenticated()")
class Desk {

  final JdbcTemplate db;
  final Catalog catalog;
  final Analytics analytics;
  final TicketService tickets;
  final QueueRepository queue;
  final AttachmentService attachments;
  final AdminService admin;
  final Access access;
  final RoutingService routing;

  Desk(
    JdbcTemplate db,
    Catalog catalog,
    Analytics analytics,
    Access access,
    RoutingService routing,
    AttachmentService attachments,
    AdminService admin,
    TicketService tickets,
    QueueRepository queue
  ) {
    this.tickets = tickets;
    this.queue = queue;
    this.attachments = attachments;
    this.admin = admin;
    this.access = access;
    this.routing = routing;
    this.catalog = catalog;
    this.analytics = analytics;
    this.db = db;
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
    return admin.incidentHistory(id);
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
    return analytics.metrics(user(j), from, to, fresh);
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
      attachments.listForTicket(id),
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

  @PostMapping("/tickets")
  Object create(
    @AuthenticationPrincipal Jwt j,
    @Valid @RequestBody TicketService.Draft d,
    @RequestHeader("Idempotency-Key") UUID key
  ) {
    return tickets.create(user(j), d, key);
  }

  @PostMapping("/tickets/{id}")
  void change(
    @AuthenticationPrincipal Jwt j,
    @PathVariable UUID id,
    @RequestBody @Valid TicketService.Change c
  ) {
    tickets.change(user(j), id, c);
  }

  @PostMapping("/tickets/{id}/files")
  void upload(
    @AuthenticationPrincipal Jwt j,
    @PathVariable UUID id,
    @RequestParam MultipartFile file
  ) throws Exception {
    attachments.upload(user(j), id, file);
  }

  @GetMapping("/tickets/{id}/files/{file}")
  ResponseEntity<byte[]> download(
    @AuthenticationPrincipal Jwt j,
    @PathVariable UUID id,
    @PathVariable UUID file
  ) {
    return attachments.download(user(j), id, file);
  }

  @GetMapping("/resources/{kind}")
  Object resources(
    @AuthenticationPrincipal Jwt j,
    @PathVariable String kind,
    @RequestParam(defaultValue = "0") int page
  ) {
    return admin.resources(user(j), kind, page);
  }

  @GetMapping("/incidents/{id}")
  Object linked(@AuthenticationPrincipal Jwt j, @PathVariable int id) {
    return admin.incidentTickets(user(j), id);
  }

  @PostMapping("/resources/{kind}")
  void manage(
    @AuthenticationPrincipal Jwt j,
    @PathVariable String kind,
    @RequestBody Map<String, String> data
  ) {
    admin.manage(user(j), kind, data);
  }
}
