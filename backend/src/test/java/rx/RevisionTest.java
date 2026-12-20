package rx;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Clock;
import org.junit.jupiter.api.Test;

class RevisionTest {

  @Test
  void csvFormula() {
    assertEquals("\"'=HYPERLINK()\"", Reports.csv("=HYPERLINK()"));
    assertEquals("\"' @x\"", Reports.csv("\t@x"));
    assertEquals("\"a\"\"b\"", Reports.csv("a\"b"));
  }

  @Test
  void sourceThrottling() {
    var guard = new SourceLimit(Clock.systemUTC());
    for (int i = 0; i < 30; i++) assertTrue(guard.allowed("host"));
    assertFalse(guard.allowed("host"));
    assertTrue(guard.allowed("other"));
    guard.success("host");
    assertTrue(guard.allowed("host"));
  }
}
