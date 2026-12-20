package rx;
import static rx.Desk.check;
import jakarta.validation.constraints.*;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.stereotype.Service;

@Service
class TicketService {
  private final JdbcTemplate db;
  private final Automation bot;
  private final Analytics analytics;
  private final Access access;
  TicketService(JdbcTemplate db, Automation bot, Analytics analytics, Access access){
    this.db=db;
    this.bot=bot;
    this.analytics=analytics;
    this.access=access;
  }
  private void audit(Desk.User u,String action){
    db.update("insert into audit(actor,action) values(?,?)", u.email(), action);
  }
  record Draft(
    @NotBlank @Size(max = 150) String title,
    @NotBlank @Size(max = 8000) String description,
    @NotBlank String category,
    @Min(1) @Max(3) int impact,
    @Min(1) @Max(3) int urgency
  ) {}

  @Transactional
  public Object create(Desk.User u, Draft d, UUID key) {
    check(u.employee(), 403);
    analytics.invalidate();
    bot.lock(1, u.department());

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
      u.department(),
      d.impact,
      d.urgency,
      p,
      u.email(),
      key,
      p
    );
    if (ids.isEmpty()) {
      var same = db.queryForList(
        "select id from tickets where creator=? and request=? and title=? and description=? and category=? and impact=? and urgency=?",
        UUID.class,
        u.email(),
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
    bot.history(id, u.email(), "Created ticket", false);
    bot.route(id, d.category, u.department());
    bot.lock(2, d.category);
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
  public void change(Desk.User u, UUID id, Change c) {
    analytics.invalidate();
    String a = c.action,
      s = Objects.toString(c.text, "").strip();
    var t = access.ticket(u, id);
    if (a.equals("assign") || a.equals("REOPENED")) {
      bot.lock(1, (String) t.get("department"));
      t = access.ticket(u, id);
    }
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
        bot.history(id, u.email(), s, internal);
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
        check(c.value != null && c.value.matches("[1-4]"), 400);
        db.update(
          "update tickets set priority=p.priority,deadline=started+p.minutes*interval '1 min' from policies p where p.priority=? and tickets.id=?",
          Integer.parseInt(c.value),
          id
        );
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
        bot.historyQuiet(id, "Workflow", a, false);
      }
    }
    bot.history(
      id,
      u.email(),
      a + " " + Objects.toString(c.value, "") + " " + s,
      false
    );
    db.update(
      "insert into notifications(recipient,body) values(?,?)",
      t.get("creator"),
      t.get("number") + " • " + a
    );
  }

}
