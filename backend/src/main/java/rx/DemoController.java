package rx;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/demo")
class DemoController {

  private final DemoService demo;

  DemoController(DemoService demo) {
    this.demo = demo;
  }

  @PostMapping("/start")
  Map<String, Object> start(
    @RequestBody(required = false) Map<String, String> body,
    HttpServletRequest req
  ) throws Exception {
    String role = body == null ? "EMPLOYEE" : body.getOrDefault("role", "EMPLOYEE");
    return demo.start(role, req.getRemoteAddr());
  }

  @PostMapping("/switch")
  Map<String, Object> switchRole(
    @AuthenticationPrincipal Jwt jwt,
    @RequestBody Map<String, String> body
  ) throws Exception {
    return demo.switchRole(jwt, body.getOrDefault("role", "EMPLOYEE"));
  }

  @PostMapping("/reset")
  Map<String, Object> reset(@AuthenticationPrincipal Jwt jwt) throws Exception {
    return demo.reset(jwt);
  }

  @GetMapping("/me")
  Map<String, Object> me(@AuthenticationPrincipal Jwt jwt) {
    return demo.me(demo.requireDemo(jwt));
  }

  @GetMapping("/tickets")
  List<Map<String, Object>> list(
    @AuthenticationPrincipal Jwt jwt,
    @RequestParam(defaultValue = "") String status,
    @RequestParam(defaultValue = "0") int priority,
    @RequestParam(defaultValue = "") String category,
    @RequestParam(defaultValue = "") String q
  ) {
    return demo.listTickets(demo.requireDemo(jwt), status, priority, category, q);
  }

  @PostMapping("/tickets")
  Map<String, Object> create(
    @AuthenticationPrincipal Jwt jwt,
    @Valid @RequestBody TicketService.Draft draft
  ) {
    return demo.createTicket(demo.requireDemo(jwt), draft);
  }

  @GetMapping("/tickets/{id}")
  Map<String, Object> detail(
    @AuthenticationPrincipal Jwt jwt,
    @PathVariable UUID id
  ) {
    return demo.ticketDetail(demo.requireDemo(jwt), id);
  }

  @PostMapping("/tickets/{id}")
  void change(
    @AuthenticationPrincipal Jwt jwt,
    @PathVariable UUID id,
    @Valid @RequestBody TicketService.Change change
  ) {
    demo.changeTicket(demo.requireDemo(jwt), id, change);
  }

  @GetMapping("/metrics")
  Map<String, Object> metrics(@AuthenticationPrincipal Jwt jwt) {
    return demo.metrics(demo.requireDemo(jwt));
  }

  @GetMapping("/incidents")
  List<Map<String, Object>> incidents(@AuthenticationPrincipal Jwt jwt) {
    return demo.incidents(demo.requireDemo(jwt));
  }

  @PostMapping("/incidents/{id}")
  void reviewIncident(
    @AuthenticationPrincipal Jwt jwt,
    @PathVariable int id,
    @RequestBody Map<String, String> body
  ) {
    demo.reviewIncident(
      demo.requireDemo(jwt),
      id,
      body.getOrDefault("decision", ""),
      body.getOrDefault("note", "")
    );
  }

  @GetMapping("/notifications")
  List<Map<String, Object>> notifications(@AuthenticationPrincipal Jwt jwt) {
    return demo.notifications(demo.requireDemo(jwt));
  }
}
