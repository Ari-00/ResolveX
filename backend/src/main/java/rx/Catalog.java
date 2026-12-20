package rx;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.micrometer.core.instrument.MeterRegistry;
import java.time.*;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.*;

@Service
class Catalog {

  final StringRedisTemplate cache;
  final JdbcTemplate db;
  final MeterRegistry metrics;
  final ObjectMapper json;

  @Value("${rx.extras:false}")
  boolean enabled;

  @Value("${rx.ttl:120}")
  long ttl;

  Catalog(
    StringRedisTemplate cache,
    JdbcTemplate db,
    MeterRegistry metrics,
    ObjectMapper json
  ) {
    this.cache = cache;
    this.db = db;
    this.metrics = metrics;
    this.json = json;
  }

  String key(String name) {
    return "rx:authenticated:catalog:" + name;
  }

  List<String> names(String name) {
    if (
      !Set.of("categories", "departments").contains(name)
    ) throw new IllegalArgumentException();
    if (enabled) try {
      String data = cache.opsForValue().get(key(name));
      if (data != null) {
        var values = json.readValue(data, String[].class);
        metrics.counter("rx.catalog.hit").increment();
        return List.of(values);
      }
    } catch (Exception ex) {
      metrics.counter("rx.catalog.errors").increment();
    }
    var result = db.queryForList(
      "select name from " + name + " order by name",
      String.class
    );
    if (enabled) try {
      metrics.counter("rx.catalog.miss").increment();
      cache
        .opsForValue()
        .set(
          key(name),
          json.writeValueAsString(result),
          Duration.ofSeconds(ttl)
        );
    } catch (Exception ex) {
      metrics.counter("rx.catalog.errors").increment();
    }
    return result;
  }

  void invalidate(String name) {
    if (enabled) TransactionSynchronizationManager.registerSynchronization(
      new TransactionSynchronization() {
        public void afterCommit() {
          try {
            cache.delete(key(name));
          } catch (Exception ex) {
            metrics.counter("rx.catalog.errors").increment();
          }
        }
      }
    );
  }
}
