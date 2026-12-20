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

  @org.springframework.beans.factory.annotation.Value("${rx.publish.batch:64}")
  int batch = 64;

  // Claim rows in a short atomic statement, publish + wait for broker confirms WITHOUT holding a DB connection,
  // then persist confirmed/failed outcomes in concise updates. Prevents HikariCP starvation under load.
  @Scheduled(fixedDelayString = "${rx.publish.interval:100}")
  public void publish() {
    var claimed = db.queryForList(
      """
      with batch as (
        select id from outbox_events
        where sent is null and sending_at is null and failed_at is null
          and attempts<5 and next_attempt<=now()
        order by id limit ?
        for update skip locked
      )
      update outbox_events o
      set next_attempt = now() + interval '15 seconds'
      from batch b
      where o.id = b.id
      returning o.id
      """,
      Long.class,
      Math.clamp(batch, 1, 128)
    );
    if (claimed.isEmpty()) return;

    var sentIds = new java.util.ArrayList<Long>(claimed.size());
    var correlations = new java.util.ArrayList<java.util.AbstractMap.SimpleImmutableEntry<Long, CorrelationData>>(claimed.size());
    var failedIds = new java.util.ArrayList<Long>();

    for (var id : claimed) {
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
        correlations.add(new java.util.AbstractMap.SimpleImmutableEntry<>(id, correlation));
      } catch (Exception ex) {
        failedIds.add(id);
      }
    }

    for (var entry : correlations) {
      var id = entry.getKey();
      var correlation = entry.getValue();
      try {
        var confirm = correlation.getFuture().get(3, TimeUnit.SECONDS);
        if (!confirm.isAck() || correlation.getReturned() != null) {
          failedIds.add(id);
        } else {
          sentIds.add(id);
        }
      } catch (Exception ex) {
        failedIds.add(id);
      }
    }

    if (!sentIds.isEmpty()) {
      db.batchUpdate(
        "update outbox_events set sent=now() where id=?",
        sentIds,
        sentIds.size(),
        (ps, id) -> ps.setLong(1, id)
      );
    }

    for (var id : failedIds) {
      failures.increment();
      org.slf4j.LoggerFactory.getLogger(Delivery.class).warn(
        "Notification publish failed for {}",
        id
      );
      db.update(
        """
        update outbox_events
        set attempts=attempts+1,
            next_attempt=now()+interval '30 seconds',
            failed_at=case when attempts+1>=5 then now() else failed_at end,
            failure_stage=case when attempts+1>=5 then 'PUBLISH' else failure_stage end
        where id=? and sent is null
        """,
        id
      );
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

  // Commit intent before SMTP. On an uncertain outcome a redelivery must never resend.
  @RabbitListener(queues = "rx.notices")
  public void deliver(String message) {
    Long id = Long.valueOf(message);
    var rows = db.queryForList("""
      with chosen as (
        select n.id,n.recipient,n.body,n.created,coalesce(p.alerts,true) as alert
        from notifications n left join preferences p on n.recipient=p.email where n.id=?
      )
      update outbox_events o set
        sending_at=case when c.alert then clock_timestamp() end,
        delivery_attempts=delivery_attempts+1,
        consumed=case when not c.alert then clock_timestamp() end
      from chosen c where o.id=c.id and o.consumed is null and o.sending_at is null and o.failed_at is null
      returning c.recipient,c.body,c.alert,
        greatest(0,extract(epoch from clock_timestamp()-c.created)*1000)::bigint as elapsed_ms
      """,id);
    if (rows.isEmpty()) return;
    var row=rows.getFirst();
    latency.record((Long) row.get("elapsed_ms"), TimeUnit.MILLISECONDS);
    if (!Boolean.TRUE.equals(row.get("alert"))) return;
    var mail = new SimpleMailMessage();
    mail.setTo((String) row.get("recipient"));
    mail.setFrom("support@rx.test");
    mail.setSubject("ResolveX notification #" + id);
    mail.setText((String) row.get("body"));
    try {
      sender.send(mail);
      db.update("update outbox_events set consumed=clock_timestamp(),sending_at=null where id=? and consumed is null",id);
    } catch (RuntimeException ex) {
      db.update("update outbox_events set failed_at=now(),failure_stage='UNCERTAIN' where id=? and consumed is null",id);
      failures.increment();
      org.slf4j.LoggerFactory.getLogger(Delivery.class).warn("Review required for notification {}",id);
    }
  }

  @Scheduled(fixedDelay = 30000)
  public void recoverInterrupted() {
    db.update("update outbox_events set failed_at=now(),failure_stage='UNCERTAIN' where sending_at<now()-interval '5 minutes' and consumed is null and failed_at is null");
  }
}
