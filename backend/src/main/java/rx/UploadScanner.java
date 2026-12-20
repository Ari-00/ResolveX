package rx;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

/** Optional local scan on a Windows host. Only the server chooses the scanner and the filename. */
@Service
class UploadScanner {

  private final Path defender;
  private final Semaphore slots = new Semaphore(2);

  UploadScanner(@Value("${rx.defender:}") String command) {
    defender = command.isBlank() ? null : Path.of(command);
    if (
      defender != null &&
      (!defender.isAbsolute() ||
        !defender.getFileName().toString().equalsIgnoreCase("MpCmdRun.exe") ||
        !Files.isRegularFile(defender))
    ) {
      throw new IllegalArgumentException(
        "RX_DEFENDER must identify the installed MpCmdRun.exe"
      );
    }
  }

  void inspect(byte[] content, String ext) {
    if (defender == null) return;
    if (!slots.tryAcquire()) throw unavailable();
    try {
      Path file = Files.createTempFile("rx-upload-", "." + ext);
      try {
        Files.write(file, content);
        Process scan = new ProcessBuilder(
          defender.toString(),
          "-Scan",
          "-ScanType",
          "3",
          "-File",
          file.toString()
        )
          .redirectOutput(ProcessBuilder.Redirect.DISCARD)
          .redirectError(ProcessBuilder.Redirect.DISCARD)
          .start();
        try {
          if (!scan.waitFor(25, TimeUnit.SECONDS)) throw unavailable();
          if (scan.exitValue() != 0 || !Files.isRegularFile(file)) {
            throw new ResponseStatusException(
              HttpStatus.UNPROCESSABLE_ENTITY,
              "Attachment did not pass the security scan"
            );
          }
        } finally {
          if (scan.isAlive()) scan
            .destroyForcibly()
            .waitFor(3, TimeUnit.SECONDS);
        }
      } finally {
        Files.deleteIfExists(file);
      }
    } catch (InterruptedException ex) {
      Thread.currentThread().interrupt();
      throw unavailable();
    } catch (IOException ex) {
      throw unavailable();
    } finally {
      slots.release();
    }
  }

  private ResponseStatusException unavailable() {
    return new ResponseStatusException(
      HttpStatus.SERVICE_UNAVAILABLE,
      "Attachment scanner unavailable"
    );
  }
}
