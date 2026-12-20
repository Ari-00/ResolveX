package rx;

import java.time.Clock;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.*;
import org.springframework.boot.autoconfigure.*;
import org.springframework.context.annotation.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.web.SecurityFilterChain;

@SpringBootApplication
@EnableScheduling
@EnableMethodSecurity
public class App {

  public static void main(String[] args) {
    SpringApplication.run(App.class, args);
  }

  @Bean
  Clock clock() {
    return Clock.systemUTC();
  }

  @Bean
  BCryptPasswordEncoder passwords() {
    return new BCryptPasswordEncoder();
  }

  @Bean
  JwtDecoder decoder(@Value("${JWT_SECRET}") String key) {
    if (
      key.length() < 40 || key.chars().distinct().count() < 10
    ) throw new IllegalArgumentException("Generate a signing key");
    return NimbusJwtDecoder.withSecretKey(
      new SecretKeySpec(key.getBytes(), "HmacSHA256")
    ).build();
  }

  @Bean
  SecurityFilterChain chain(HttpSecurity h, JwtDecoder d) throws Exception {
    return h
      .csrf(c -> c.ignoringRequestMatchers("/api/**"))
      .sessionManagement(s ->
        s.sessionCreationPolicy(
          org.springframework.security.config.http.SessionCreationPolicy.STATELESS
        )
      )
      .authorizeHttpRequests(a ->
        a
          .requestMatchers(
            "/api/v1/auth/**",
            "/api/v1/demo/start",
            "/api/v1/live",
            "/actuator/health",
            "/error",
            "/swagger-ui/**",
            "/v3/api-docs/**"
          )
          .permitAll()
          .requestMatchers(
            req ->
              req.getLocalPort() == 18084 &&
              req.getRequestURI().equals("/actuator/prometheus")
          )
          .permitAll()
          .requestMatchers("/actuator/**")
          .denyAll()
          .requestMatchers("/api/**")
          .authenticated()
          .anyRequest()
          .permitAll()
      )
      .oauth2ResourceServer(o -> o.jwt(j -> j.decoder(d)))
      .build();
  }

  @Bean
  @Profile({"dev", "demo"})
  ApplicationRunner quickSeed(JdbcTemplate db, BCryptPasswordEncoder p) {
    return args -> {
      Object[][] accounts = {
        { "admin@gmail.com", "ADMIN", "IT", null },
        { "engineer@gmail.com", "ENGINEER", "IT", "Network" },
        { "employee@gmail.com", "EMPLOYEE", "IT", null },
      };
      for (Object[] a : accounts) {
        String email = (String) a[0];
        db.update(
          "insert into users(email,hash,role,department,skill) values(?,?,?,?,?) on conflict (email) do nothing",
          email,
          p.encode(email),
          a[1],
          a[2],
          a[3]
        );
      }
    };
  }

  @Bean
  @Profile("dev & !prod")
  ApplicationRunner seed(
    JdbcTemplate db,
    BCryptPasswordEncoder p,
    @Value("${DEMO_PASSWORD:}") String pass
  ) {
    return args -> {
      if (pass.isEmpty()) return;
      if (pass.length() < 12) throw new IllegalArgumentException();
      String hash = p.encode(pass);
      for (String name : "admin engineer tech employee employee2 employee3 employee4 employee5".split(
        " "
      ))
        db.update(
          "insert into users(email,hash,role,department,skill) values(?,?,?,'IT',?) on conflict do nothing",
          name + "@rx.test",
          hash,
          name.startsWith("employee")
            ? "EMPLOYEE"
            : name.equals("admin")
              ? "ADMIN"
              : "ENGINEER",
          name.equals("tech") ? "Hardware" : "Network"
        );
    };
  }
}
