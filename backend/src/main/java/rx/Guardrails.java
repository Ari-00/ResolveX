package rx;

import java.io.*;
import java.util.*;
import javax.imageio.ImageIO;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

@Component
@Profile("prod")
class Guardrails {

  Guardrails(Environment e) {
    if (
      Arrays.asList(e.getActiveProfiles()).contains("dev") ||
      e.containsProperty("DEMO_PASSWORD") ||
      !e.getProperty("app.secure", Boolean.class, true) ||
      e.getRequiredProperty("DB_USER").isBlank() ||
      e.getRequiredProperty("DB_USER").equalsIgnoreCase("postgres") ||
      e.getRequiredProperty("DB_PASSWORD").length() < 16 ||
      !strong(e.getRequiredProperty("JWT_SECRET")) ||
      e
        .getRequiredProperty("JWT_SECRET")
        .equals(e.getRequiredProperty("DB_PASSWORD"))
    ) throw new IllegalArgumentException(
      "Production requires independent credentials, restricted DB user, secure cookies and no development settings"
    );
  }

  static boolean strong(String s) {
    return (
      s.matches("[A-Fa-f0-9]{64,128}") &&
      s.toLowerCase(Locale.ROOT).chars().distinct().count() >= 12
    );
  }
}

class FilesPolicy {

  static boolean valid(String extension, byte[] content, String filename) {
    if (filename == null || extension.isEmpty()) return false;
    String name = filename.toLowerCase(Locale.ROOT);
    if (
      !name.endsWith("." + extension) &&
      !(extension.equals("jpg") && name.endsWith(".jpeg"))
    ) return false;
    if (extension.equals("pdf")) {
      String tail = new String(
        content,
        Math.max(0, content.length - 1024),
        Math.min(content.length, 1024),
        java.nio.charset.StandardCharsets.ISO_8859_1
      );
      return (
        tail.stripTrailing().endsWith("%%EOF") && tail.contains("startxref")
      );
    }
    try (
      var input = new javax.imageio.stream.MemoryCacheImageInputStream(
        new ByteArrayInputStream(content)
      )
    ) {
      var readers = ImageIO.getImageReaders(input);
      if (!readers.hasNext()) return false;
      var reader = readers.next();
      try {
        reader.setInput(input);
        long pixels = (long) reader.getWidth(0) * reader.getHeight(0);
        if (pixels <= 0 || pixels > 12000000) return false;
        var params = reader.getDefaultReadParam();
        params.setSourceSubsampling(4, 4, 0, 0);
        return reader.read(0, params) != null;
      } finally {
        reader.dispose();
      }
    } catch (IOException | RuntimeException ex) {
      return false;
    }
  }
}
