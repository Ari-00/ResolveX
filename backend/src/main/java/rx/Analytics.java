package rx;

import java.time.*;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.*;

@Service
class Analytics {

  private final JdbcTemplate db;
  private final Catalog catalog;

  Analytics(JdbcTemplate db, Catalog catalog) {
    this.db = db;
    this.catalog = catalog;
  }

  private String generation() {
    return "rx:analytics:revision";
  }

  void invalidate() {
    if (!catalog.enabled) return;
    TransactionSynchronizationManager.registerSynchronization(
      new TransactionSynchronization() {
        public void afterCommit() {
          try {
            catalog.cache
              .opsForValue()
              .set(generation(), UUID.randomUUID().toString());
          } catch (Exception e) {
            catalog.metrics.counter("rx.dashboard.error").increment();
          }
        }
      }
    );
  }

  Object metrics(Desk.User u, LocalDate from, LocalDate to, boolean fresh) {
    Desk.check(!from.isAfter(to), 400);
    if (!catalog.enabled || !u.admin() || fresh) return query(u, from, to);
    String key;
    try {
      String revision = catalog.cache.opsForValue().get(generation());
      key =
        "rx:analytics:admin:" +
        u.email() +
        ":" +
        from +
        ":" +
        to +
        ":" +
        revision;
      String existing = catalog.cache.opsForValue().get(key);
      if (existing != null) {
        var result = catalog.json.readTree(existing);
        catalog.metrics.counter("rx.dashboard.hit").increment();
        return result;
      }
    } catch (Exception e) {
      catalog.metrics.counter("rx.dashboard.error").increment();
      return query(u, from, to);
    }
    Object data = query(u, from, to);
    catalog.metrics.counter("rx.dashboard.miss").increment();
    try {
      catalog.cache
        .opsForValue()
        .set(
          key,
          catalog.json.writeValueAsString(data),
          Duration.ofSeconds(Math.min(30, catalog.ttl))
        );
    } catch (Exception e) {
      catalog.metrics.counter("rx.dashboard.error").increment();
    }
    return data;
  }

  private Object query(Desk.User u, LocalDate from, LocalDate to) {
    String where =
      " from tickets t left join feedback f on f.ticket=t.id where " +
      u.scope() +
      " and created>=?::date and created<?::date+1 ";
    Object[] args = { u.email(), from, to };
    return Map.of(
      "summary",
      db.queryForMap(
        """
        select count(*) total,count(*) filter(where resolved is null) open,count(resolved) resolved,
        round(avg(extract(epoch from resolved-created)/3600),2) hours,
        round(avg(extract(epoch from responded-created)/60),1) response,
        round(100*avg((resolved<=deadline)::int),1) compliance,round(avg(rating),1) satisfaction,
        count(distinct incident) incidents,
        round(100*avg(exists_flag::int),1) reopen
        """.replace(
          "exists_flag",
          "(exists(select 1 from history h where h.ticket=t.id and body='REOPENED' and actor='Workflow'))"
        ) + where,
        args
      ),
      "volume",
      db.queryForList(
        "select created::date AS day,count(*) total,round(avg(extract(epoch from resolved-created)/3600),2) hours" +
          where +
          "group by 1 order by 1",
        args
      ),
      "priority",
      db.queryForList(
        "select priority,count(*) total" + where + "group by 1 order by 1",
        args
      ),
      "categories",
      db.queryForList(
        "select category,count(*) total" + where + "group by 1 order by 2 desc",
        args
      ),
      "workload",
      db.queryForList(
        "select engineer,count(*) total" +
          where +
          "and resolved is null group by 1 order by 2 desc",
        args
      )
    );
  }
}
