package rx;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.*;
import org.apache.pdfbox.pdmodel.*;
import org.apache.pdfbox.pdmodel.font.*;
import org.springframework.http.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.*;

@Service
class Reports {

  final Analytics analytics;
  final Access access;
  final JdbcTemplate db;

  Reports(Analytics analytics, Access access, JdbcTemplate db) {
    this.analytics = analytics;
    this.access = access;
    this.db = db;
  }

  static String csv(Object v) {
    String value = Objects.toString(v, "").replaceAll("[\\p{Cntrl}]", " ");
    if (value.stripLeading().matches("^[=+@-].*")) value = "'" + value;
    return "\"" + value.replace("\"", "\"\"") + "\"";
  }

  byte[] export(
    Jwt jwt,
    LocalDate from,
    LocalDate to,
    String format
  ) throws IOException {
    var u = access.current(jwt);
    Desk.check(!from.isAfter(to), 400);
    if (format.equals("tickets")) {
      var rows = db.queryForList(
        "select number,title,category,priority,status,created,deadline,resolved from tickets where " +
          u.scope() +
          " and created>=?::date and created<?::date+1 order by created,id limit 10001",
        u.email(),
        from,
        to
      );
      Desk.check(rows.size() <= 10000, 413);
      StringBuilder out = new StringBuilder(
        "number,title,category,priority,status,created,deadline,resolved\r\n"
      );
      for (var row : rows)
        out
          .append(
            String.join(",", row.values().stream().map(Reports::csv).toList())
          )
          .append("\r\n");
      return out.toString().getBytes(StandardCharsets.UTF_8);
    }
    Map<?, ?> response = (Map<?, ?>) analytics.metrics(u, from, to, true);
    var summary = (Map<?, ?>) response.get("summary");
    if (format.equals("csv")) return (
      String.join(",", summary.keySet().stream().map(Reports::csv).toList()) +
      "\r\n" +
      String.join(",", summary.values().stream().map(Reports::csv).toList()) +
      "\r\n"
    ).getBytes(StandardCharsets.UTF_8);
    Desk.check(format.equals("pdf"), 400);
    try (var doc = new PDDocument(); var out = new ByteArrayOutputStream()) {
      var page = new PDPage();
      doc.addPage(page);
      try (var c = new PDPageContentStream(doc, page)) {
        var bold = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
        var normal = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
        c.beginText();
        c.setFont(bold, 22);
        c.newLineAtOffset(52, 714);
        c.showText("ResolveX   /   Operations");
        c.newLineAtOffset(0, -35);
        c.setFont(normal, 11);
        c.showText(u.role() + "     |     Created " + from + " through " + to);
        var labels = Map.of(
          "total",
          "Total tickets",
          "open",
          "Open tickets",
          "resolved",
          "Resolved tickets",
          "hours",
          "Average resolution (hours)",
          "response",
          "Average first response (minutes)",
          "compliance",
          "SLA compliance (%)",
          "satisfaction",
          "Satisfaction (out of 5)",
          "incidents",
          "Linked incidents",
          "reopen",
          "Reopen rate (%)"
        );
        for (String key : List.of(
          "total",
          "open",
          "resolved",
          "hours",
          "response",
          "compliance",
          "satisfaction",
          "incidents",
          "reopen"
        )) {
          c.newLineAtOffset(0, -42);
          c.setFont(normal, 12);
          c.showText(labels.get(key));
          c.newLineAtOffset(350, 0);
          c.setFont(bold, 13);
          c.showText(Objects.toString(summary.get(key), "N/A"));
          c.newLineAtOffset(-350, 0);
        }
        c.newLineAtOffset(0, -90);
        c.setFont(normal, 10);
        c.showText(
          "Restricted to the signed-in user's scope.  N/A indicates no qualifying observations."
        );
        c.endText();
      }
      doc.save(out);
      return out.toByteArray();
    }
  }
}

@RestController
@RequestMapping("/api/v1/reports")
class ReportApi {

  final Reports reports;

  ReportApi(Reports reports) {
    this.reports = reports;
  }

  @GetMapping("/{format}")
  ResponseEntity<byte[]> download(
    @AuthenticationPrincipal Jwt jwt,
    @PathVariable String format,
    @RequestParam LocalDate from,
    @RequestParam LocalDate to
  ) throws IOException {
    byte[] data = reports.export(jwt, from, to, format);
    boolean pdf = format.equals("pdf");
    return ResponseEntity.ok()
      .header(
        "Content-Disposition",
        "attachment; filename=" +
          (pdf
            ? "metrics.pdf"
            : format.equals("csv")
              ? "metrics.csv"
              : "tickets.csv")
      )
      .cacheControl(CacheControl.noStore())
      .contentType(
        MediaType.parseMediaType(
          pdf ? "application/pdf" : "text/csv;charset=UTF-8"
        )
      )
      .body(data);
  }
}
