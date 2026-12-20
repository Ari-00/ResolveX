package rx;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Forwards React Router SPA paths to index.html for single-service deployments.
 * Excludes API, actuator, websocket, and static asset paths containing a dot.
 */
@Controller
class SpaController {

  @GetMapping({
    "/{path:^(?!api$|actuator$|error$|swagger-ui$|v3$)[^.]*$}",
    "/{path:^(?!api$|actuator$|error$|swagger-ui$|v3$)[^.]*$}/{sub:[^.]*}"
  })
  String spa() {
    return "forward:/index.html";
  }
}
