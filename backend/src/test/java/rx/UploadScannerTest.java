package rx;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class UploadScannerTest {

  @Test
  void rejectsRelativeCommands() {
    assertThrows(IllegalArgumentException.class, () ->
      new UploadScanner("MpCmdRun.exe")
    );
  }

  @Test
  void refusesMissingScanner() {
    assertThrows(IllegalArgumentException.class, () ->
      new UploadScanner(
        java.nio.file.Path.of("missing-scanner", "MpCmdRun.exe")
          .toAbsolutePath()
          .toString()
      )
    );
  }

  @Test
  void explicitOffDoesNotStartProcess() {
    assertDoesNotThrow(() ->
      new UploadScanner("").inspect(new byte[] { 1 }, "png")
    );
  }
}
