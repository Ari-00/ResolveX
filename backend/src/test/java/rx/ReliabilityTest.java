package rx;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.javamail.JavaMailSender;

class ReliabilityTest {

  @Test
  void duplicateMessageDoesNotEmail() {
    var db = mock(JdbcTemplate.class);
    var mail = mock(JavaMailSender.class);
    new Delivery(
      db,
      mock(RabbitTemplate.class),
      mail,
      new SimpleMeterRegistry()
    ).deliver("9");
    verifyNoInteractions(mail);
  }

  @Test
  void customWeights() {
    var a = new Rules.Candidate("a", true, 19, true, null);
    var b = new Rules.Candidate("b", false, 0, true, null);
    assertEquals(
      b,
      Rules.choose(List.of(a, b), new Weights(0, 100, 0, 0, 1)).get()
    );
  }

  @Test
  void productionKeyGuard() {
    assertThrows(IllegalArgumentException.class, () ->
      new App().decoder("default".repeat(8))
    );
  }

  @Test
  void noAdminAccess() {
    var u = new Desk.User("employee", "EMPLOYEE", "IT");
    assertFalse(u.admin());
    assertEquals("creator=?", u.scope());
  }

  @Test
  void offlineRedisFallsBack() {
    var db = mock(JdbcTemplate.class);
    var registry = new SimpleMeterRegistry();
    var catalog = new Catalog(
      mock(org.springframework.data.redis.core.StringRedisTemplate.class),
      db,
      registry,
      new com.fasterxml.jackson.databind.ObjectMapper()
    );
    catalog.enabled = true;
    when(
      db.queryForList("select name from categories order by name", String.class)
    ).thenReturn(List.of("IT"));
    assertEquals(List.of("IT"), catalog.names("categories"));
    assertTrue(registry.counter("rx.catalog.errors").count() > 0);
  }
}
