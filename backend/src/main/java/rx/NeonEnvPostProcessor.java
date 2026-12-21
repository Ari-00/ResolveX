package rx;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.env.EnvironmentPostProcessor;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;

/**
 * Wires Neon DATABASE_URL (pooled) and DATABASE_URL_UNPOOLED (direct, for Flyway migrations)
 * into Spring Boot JDBC properties when DB_URL is not explicitly supplied.
 * Follows Neon best practices: pooled endpoint for HikariCP runtime queries,
 * direct unpooled endpoint for Flyway schema migrations.
 * Leaves explicit DB_URL (Docker Compose, Testcontainers, local Postgres) untouched.
 */
public class NeonEnvPostProcessor implements EnvironmentPostProcessor {

  @Override
  public void postProcessEnvironment(
    ConfigurableEnvironment env,
    SpringApplication application
  ) {
    Map<String, Object> props = new LinkedHashMap<>();

    String explicitDbUrl = env.getProperty("DB_URL");
    String pooled = env.getProperty("DATABASE_URL");
    String direct = env.getProperty("DATABASE_URL_UNPOOLED");

    if ((explicitDbUrl == null || explicitDbUrl.isBlank()) && isPostgresUri(pooled)) {
      var parsed = parsePostgresUri(pooled, true);
      props.put("spring.datasource.url", parsed.jdbcUrl());
      props.put("spring.datasource.username", parsed.user());
      props.put("spring.datasource.password", parsed.password());
      // Needed by Guardrails / placeholder resolution when DB_USER/DB_PASSWORD aren't separately set
      if (env.getProperty("DB_USER") == null || env.getProperty("DB_USER").isBlank()) {
        props.put("DB_USER", parsed.user());
      }
      if (env.getProperty("DB_PASSWORD") == null || env.getProperty("DB_PASSWORD").isBlank()) {
        props.put("DB_PASSWORD", parsed.password());
      }
      if (explicitDbUrl == null || explicitDbUrl.isBlank()) {
        props.put("DB_URL", parsed.jdbcUrl());
      }
    }

    if (isPostgresUri(direct) && (env.getProperty("spring.flyway.url") == null || env.getProperty("spring.flyway.url").isBlank())) {
      var parsed = parsePostgresUri(direct, false);
      props.put("spring.flyway.url", parsed.jdbcUrl());
      props.put("spring.flyway.user", parsed.user());
      props.put("spring.flyway.password", parsed.password());
    }

    if (!props.isEmpty()) {
      env.getPropertySources().addFirst(new MapPropertySource("neonEnv", props));
    }
  }

  private record ParsedDb(String jdbcUrl, String user, String password) {}

  private static boolean isPostgresUri(String value) {
    return value != null && (value.startsWith("postgres://") || value.startsWith("postgresql://"));
  }

  static ParsedDb parsePostgresUri(String raw, boolean pooledHint) {
    URI uri = URI.create(raw.trim());
    String userInfo = uri.getRawUserInfo();
    String user = "";
    String password = "";
    if (userInfo != null && !userInfo.isEmpty()) {
      int colon = userInfo.indexOf(':');
      if (colon >= 0) {
        user = decode(userInfo.substring(0, colon));
        password = decode(userInfo.substring(colon + 1));
      } else {
        user = decode(userInfo);
      }
    }
    String host = uri.getHost();
    int port = uri.getPort();
    String path = uri.getRawPath();
    if (path == null || path.isEmpty()) path = "/";
    String query = uri.getRawQuery();

    StringBuilder jdbc = new StringBuilder("jdbc:postgresql://").append(host);
    if (port > 0) jdbc.append(':').append(port);
    jdbc.append(path);

    StringBuilder q = new StringBuilder();
    if (query != null && !query.isBlank()) {
      for (String part : query.split("&")) {
        if (part.isBlank() || part.startsWith("channel_binding=")) continue;
        if (q.length() > 0) q.append('&');
        q.append(part);
      }
    }
    if (q.indexOf("sslmode=") < 0) {
      if (q.length() > 0) q.append('&');
      q.append("sslmode=require");
    }
    // Neon PgBouncer transaction-mode pooler safety for PostgreSQL JDBC driver
    if (pooledHint && host != null && host.contains("-pooler") && q.indexOf("prepareThreshold=") < 0) {
      if (q.length() > 0) q.append('&');
      q.append("prepareThreshold=0");
    }
    if (q.length() > 0) jdbc.append('?').append(q);
    return new ParsedDb(jdbc.toString(), user, password);
  }

  private static String decode(String s) {
    return URLDecoder.decode(s, StandardCharsets.UTF_8);
  }
}
