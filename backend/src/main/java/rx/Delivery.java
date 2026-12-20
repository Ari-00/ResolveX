package rx;

import java.util.concurrent.TimeUnit;
import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.transaction.annotation.Transactional;

@Configuration
@ConditionalOnProperty(name = "rx.extras", havingValue = "true")
class Delivery {

  final io.micrometer.core.instrument.Timer latency;
  final JdbcTemplate db;
  final RabbitTemplate rabbit;
  final JavaMailSender sender;

  final io.micrometer.core.instrument.Counter failures;

  Delivery(
    JdbcTemplate db,
    RabbitTemplate rabbit,
    JavaMailSender sender,
    io.micrometer.core.instrument.MeterRegistry registry
  ) {
    latency = registry.timer("rx.delivery.delay");
    failures = registry.counter("rx.publish.failures");
    this.db = db;
    registry.gauge("rx.delivery.failed", db, jdbc ->
      jdbc.queryForObject(
        "select count(*) from outbox_events where failed_at is not null and consumed is null",
        Double.class
      )
    );
    this.rabbit = rabbit;
    this.sender = sender;
  }

  @Bean
  Queue deadLetters() {
    return new Queue("rx.failed", true);
  }

  @Bean
  Queue notices() {
    return QueueBuilder.durable("rx.notices")
      .deadLetterExchange("")
      .deadLetterRoutingKey("rx.failed")
      .build();
  }

  @Scheduled(fixedDelay = 2500)
  @Transactional
  public void publish() {
    for (var id : db.queryForList(
      "select id from outbox_events where sent is null and failed_at is null and attempts<5 and next_attempt<=now() order by id limit 25 for update skip locked",
      Long.class
    )) {
      try {
        var correlation = new CorrelationData(id.toString());
        rabbit.convertAndSend(
          "",
          "rx.notices",
          id.toString(),
          m -> {
            m.getMessageProperties().setCorrelationId(id.toString());
            return m;
          },
          correlation
        );
        if (
          !correlation.getFuture().get(3, TimeUnit.SECONDS).isAck() ||
          correlation.getReturned() != null
        ) throw new IllegalStateException();
        db.update("update outbox_events set sent=now() where id=?", id);
      } catch (Exception ex) {
        failures.increment();
        org.slf4j.LoggerFactory.getLogger(Delivery.class).warn(
          "Notification publish failed for {}",
          id
        );
        db.update(
          "update outbox_events set attempts=attempts+1,next_attempt=now()+interval '30 seconds' where id=?",
          id
        );
        db.update(
          "update outbox_events set failed_at=now(),failure_stage='PUBLISH' where id=? and attempts>=5",
          id
        );
        break;
      }
    }
  }

  @RabbitListener(queues = "rx.failed")
  @Transactional
  public void quarantine(String value) {
    if (!value.matches("[0-9]{1,18}")) {
      failures.increment();
      return;
    }
    db.update(
      "update outbox_events set failed_at=coalesce(failed_at,now()),failure_stage='DELIVERY' where id=? and consumed is null",
      Long.valueOf(value)
    );
    failures.increment();
  }

  @RabbitListener(queues = "rx.notices")
  @Transactional
  public void deliver(String message) {
    Long id = Long.valueOf(message);
    if (
      db.update(
        "update outbox_events set consumed=now() where id=? and consumed is null",
        id
      ) == 0
    ) return;
    var row = db.queryForMap(
      "select *,greatest(0,extract(epoch from clock_timestamp()-created)*1000)::bigint as elapsed_ms from notifications where id=?",
      id
    );
    latency.record((Long) row.get("elapsed_ms"), TimeUnit.MILLISECONDS);
    if (
      !db.queryForObject(
        "select coalesce((select alerts from preferences where email=?),true)",
        Boolean.class,
        row.get("recipient")
      )
    ) return;
    var mail = new SimpleMailMessage();
    mail.setTo((String) row.get("recipient"));
    mail.setFrom("support@rx.test");
    mail.setSubject("ResolveX notification #" + id);
    mail.setText((String) row.get("body"));
    sender.send(mail);
  }
}
