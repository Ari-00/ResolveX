package rx;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Entity
@Table(name = "routing_config")
class RoutingConfig {

  @Id
  Integer id;

  @Version
  long version;

  int skill, capacity, availability, performance;

  Weights weights() {
    return new Weights(skill, capacity, availability, performance, version);
  }
}

interface RoutingRepository extends JpaRepository<RoutingConfig, Integer> {}

record Weights(
  @Min(0) @Max(100) int skill,
  @Min(0) @Max(100) int capacity,
  @Min(0) @Max(100) int availability,
  @Min(0) @Max(100) int performance,
  long version
) {
  static final Weights DEFAULT = new Weights(40, 30, 20, 10, 0);

  double score(Rules.Candidate c) {
    return (
      (c.match() ? skill : 0) +
      capacity * (1 - c.load() / 20d) +
      (c.available() ? availability : 0) +
      performance * (c.performance() == null ? .5 : c.performance())
    );
  }
}

@Service
class RoutingService {

  private final RoutingRepository repository;
  private final Access access;
  private final JdbcTemplate db;

  RoutingService(RoutingRepository repository, Access access, JdbcTemplate db) {
    this.repository = repository;
    this.access = access;
    this.db = db;
  }

  Weights current() {
    return repository.findById(1).orElseThrow().weights();
  }

  @Transactional
  @PreAuthorize("isAuthenticated()")
  public Weights update(Jwt jwt, Weights w) {
    var actor = access.requireAdmin(jwt);
    Desk.check(
      w.skill() + w.capacity() + w.performance() + w.availability() == 100,
      400
    );
    var row = repository.findById(1).orElseThrow();
    Desk.check(w.version() == row.version, 409);
    row.skill = w.skill();
    row.capacity = w.capacity();
    row.performance = w.performance();
    row.availability = w.availability();
    db.update(
      "insert into audit(actor,action) values(?,?)",
      actor.email(),
      "Routing updated " + w
    );
    return repository.saveAndFlush(row).weights();
  }
}
