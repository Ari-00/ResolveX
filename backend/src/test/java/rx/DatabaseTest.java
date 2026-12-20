package rx;

import static org.junit.jupiter.api.Assertions.*;

import java.time.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.*;

@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest(
  properties = {
    "rx.interval=86400000",
    "rx.extras=false",
    "spring.profiles.active=test",
    "spring.config.import=optional:classpath:noenv.properties",
  }
)
class DatabaseTest {

  @Container
  static PostgreSQLContainer<?> pg = new PostgreSQLContainer<>(
    "postgres:16-alpine"
  );

  @DynamicPropertySource
  static void config(DynamicPropertyRegistry r) {
    r.add("spring.datasource.url", pg::getJdbcUrl);
    r.add("spring.datasource.username", pg::getUsername);
    r.add("spring.datasource.password", pg::getPassword);
    r.add("JWT_SECRET", () -> UUID.randomUUID().toString() + UUID.randomUUID());
  }

  @Autowired
  JdbcTemplate db;

  @Autowired
  RoutingService routing;

  @Autowired
  ApplicationEventPublisher events;

  @Test
  void migrationsAndWeights() {
    assertEquals(Weights.DEFAULT, routing.current());
  }

  @Test
  void warningBoundariesAndReopen() {
    Instant start = Instant.parse("2026-01-01T00:00:00Z");
    UUID id = db.queryForObject(
      "insert into tickets(title,description,status,started,deadline) values('Monitor','Timer','PENDING_USER',?::timestamptz,?::timestamptz) returning id",
      UUID.class,
      start.toString(),
      start.plusSeconds(100).toString()
    );
    for (int elapsed : new int[] { 74, 75, 89, 90, 99, 100, 101 }) {
      var bot = new Automation(
        db,
        Clock.fixed(start.plusSeconds(elapsed), ZoneOffset.UTC),
        routing,
        events
      );
      bot.scan();
      bot.scan();
      assertEquals(
        elapsed < 75 ? 0 : elapsed < 90 ? 1 : elapsed < 100 ? 2 : 3,
        db.queryForObject(
          "select count(*) from sla_events where ticket=?",
          Integer.class,
          id
        )
      );
    }
    db.update(
      "update tickets set status='REOPENED',started=started+interval '1 day',deadline=deadline+interval '1 day' where id=?",
      id
    );
    new Automation(
      db,
      Clock.fixed(start.plusSeconds(86475), ZoneOffset.UTC),
      routing,
      events
    ).scan();
    assertEquals(
      4,
      db.queryForObject(
        "select count(*) from sla_events where ticket=?",
        Integer.class,
        id
      )
    );
  }

  @Test
  void notificationIsAtomic() {
    Long id = db.queryForObject(
      "insert into notifications(recipient,body) values('local@rx.test','example') returning id",
      Long.class
    );
    assertEquals(
      1,
      db.queryForObject(
        "select count(*) from outbox_events where id=?",
        Integer.class,
        id
      )
    );
  }
}
