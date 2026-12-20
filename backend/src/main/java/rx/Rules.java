package rx;

import java.util.*;
import java.util.stream.*;

final class Rules {

  static final Map<String, List<String>> next = Map.of(
    "OPEN",
    List.of("ASSIGNED"),
    "ASSIGNED",
    List.of("IN_PROGRESS"),
    "IN_PROGRESS",
    List.of("PENDING_USER", "RESOLVED"),
    "PENDING_USER",
    List.of("IN_PROGRESS"),
    "RESOLVED",
    List.of("REOPENED", "CLOSED"),
    "REOPENED",
    List.of("IN_PROGRESS"),
    "CLOSED",
    List.of()
  );

  static int priority(int i, int u) {
    return new int[][] {
      { 1, 2, 2 },
      { 2, 3, 3 },
      { 2, 3, 4 },
    }[i - 1][u - 1];
  }

  record Candidate(
    String email,
    boolean match,
    int load,
    boolean available,
    Double performance
  ) {
    double score() {
      return Weights.DEFAULT.score(this);
    }
  }

  static Optional<Candidate> choose(List<Candidate> pool) {
    return choose(pool, Weights.DEFAULT);
  }

  static Optional<Candidate> choose(List<Candidate> pool, Weights weights) {
    return pool
      .stream()
      .filter(c -> c.available && c.load < 20)
      .sorted(
        Comparator.comparingDouble(weights::score)
          .reversed()
          .thenComparingInt(Candidate::load)
          .thenComparing(Candidate::email)
      )
      .findFirst();
  }

  static Set<String> words(String s) {
    return Arrays.stream(s.toLowerCase(Locale.ROOT).split("[^\\p{L}\\d]+"))
      .filter(
        x ->
          x.length() > 1 &&
          !Set.of("the", "my", "is", "on", "to", "and", "for", "can").contains(
            x
          )
      )
      .collect(Collectors.toSet());
  }

  static double similarity(String a, String b) {
    var x = words(a);
    var y = words(b);
    double denom = Math.sqrt(x.size() * y.size());
    x.retainAll(y);
    return denom == 0 ? 0 : x.size() / denom;
  }
}
