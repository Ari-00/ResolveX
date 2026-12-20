package rx;

import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.UUID;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.dao.*;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.server.ResponseStatusException;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
class RequestId extends OncePerRequestFilter {

  protected void doFilterInternal(
    HttpServletRequest req,
    HttpServletResponse res,
    FilterChain chain
  ) throws ServletException, IOException {
    if (
      req.getRequestURI().startsWith("/api/") &&
      java.util.Set.of("POST", "PUT", "PATCH").contains(req.getMethod()) &&
      (req.getContentType() == null ||
        !req
          .getContentType()
          .toLowerCase(java.util.Locale.ROOT)
          .startsWith("multipart/form-data"))
    ) {
      if (req.getContentLengthLong() > 65536) {
        res.sendError(413);
        return;
      }
      if (req.getContentLengthLong() < 0) {
        res.sendError(411);
        return;
      }
    }
    String id = UUID.randomUUID().toString();
    res.setHeader("X-Request-ID", id);
    res.setHeader(
      "Permissions-Policy",
      "camera=(), microphone=(), geolocation=()"
    );
    res.setHeader("Referrer-Policy", "no-referrer");
    try (var ignored = org.slf4j.MDC.putCloseable("requestId", id)) {
      chain.doFilter(req, res);
    }
  }
}

@RestControllerAdvice
class ApiErrors {

  @ExceptionHandler(OptimisticLockingFailureException.class)
  ProblemDetail stale() {
    return ProblemDetail.forStatusAndDetail(
      HttpStatus.CONFLICT,
      "Refresh the record and retry."
    );
  }

  @ExceptionHandler(
    org.springframework.web.multipart.MaxUploadSizeExceededException.class
  )
  ProblemDetail oversized() {
    return ProblemDetail.forStatus(HttpStatus.PAYLOAD_TOO_LARGE);
  }

  @ExceptionHandler(EmptyResultDataAccessException.class)
  ProblemDetail missing() {
    return ProblemDetail.forStatus(HttpStatus.NOT_FOUND);
  }

  @ExceptionHandler({
    NumberFormatException.class,
    DataIntegrityViolationException.class,
  })
  ProblemDetail invalid() {
    return ProblemDetail.forStatusAndDetail(
      HttpStatus.BAD_REQUEST,
      "Check the submitted values."
    );
  }

  @ExceptionHandler(ResponseStatusException.class)
  ProblemDetail failure(ResponseStatusException e) {
    return ProblemDetail.forStatus(e.getStatusCode());
  }
}
