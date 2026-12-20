package rx;

import static rx.Desk.check;

import java.util.*;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
class AttachmentService {

  private final JdbcTemplate db;
  private final Access access;
  private final UploadScanner scanner;
  private final Automation bot;

  AttachmentService(JdbcTemplate db, Access access, UploadScanner scanner, Automation bot) {
    this.db = db;
    this.access = access;
    this.scanner = scanner;
    this.bot = bot;
  }

  List<Map<String, Object>> listForTicket(UUID ticketId) {
    return db.queryForList("select id,ext from attachments where ticket=?", ticketId);
  }

  @Transactional
  void upload(Desk.User u, UUID ticketId, MultipartFile file) throws Exception {
    access.ticket(u, ticketId);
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
      ticketId,
      ext,
      bytes
    );
    bot.history(ticketId, u.email(), "Added " + ext + " attachment", false);
  }

  ResponseEntity<byte[]> download(Desk.User u, UUID ticketId, UUID fileId) {
    access.ticket(u, ticketId);
    var f = db.queryForMap(
      "select id,ext,data from attachments where id=? and ticket=?",
      fileId,
      ticketId
    );
    return ResponseEntity.ok()
      .header(
        "Content-Disposition",
        "attachment; filename=" + fileId + "." + f.get("ext")
      )
      .contentType(MediaType.APPLICATION_OCTET_STREAM)
      .body((byte[]) f.get("data"));
  }
}
