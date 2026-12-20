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

  static double baseline(String a, String b) {
    var x = words(a);
    var y = words(b);
    double denom = Math.sqrt(x.size() * y.size());
    x.retainAll(y);
    return denom == 0 ? 0 : x.size() / denom;
  }

  // Normalize common service, symptom, abbreviation, and Hinglish variants. Keep location and error identifiers.
  private static final Map<String, String> terms = Map.ofEntries(
    Map.entry("wireless", "wifi"), Map.entry("wlan", "wifi"),
    Map.entry("mail", "email"), Map.entry("outlook", "email"), Map.entry("smtp", "email"), Map.entry("inbox", "email"),
    Map.entry("eastern", "east"), Map.entry("western", "west"), Map.entry("northern", "north"), Map.entry("southern", "south"),
    Map.entry("late", "delayed"), Map.entry("delay", "delayed"), Map.entry("slowness", "slow"), Map.entry("latency", "slow"),
    Map.entry("slowly", "slow"), Map.entry("sluggish", "slow"), Map.entry("lag", "slow"), Map.entry("lagging", "slow"),
    Map.entry("unreachable", "offline"), Map.entry("unavailable", "offline"), Map.entry("down", "offline"),
    Map.entry("outage", "offline"), Map.entry("dead", "offline"), Map.entry("band", "offline"), Map.entry("chal", "working"),
    Map.entry("failure", "failed"), Map.entry("fails", "failed"), Map.entry("failing", "failed"), Map.entry("fail", "failed"),
    Map.entry("error", "failed"), Map.entry("crash", "failed"), Map.entry("crashes", "failed"), Map.entry("crashed", "failed"),
    Map.entry("disconnects", "dropping"), Map.entry("disconnecting", "dropping"), Map.entry("disconnected", "dropping"),
    Map.entry("disconnect", "dropping"), Map.entry("drops", "dropping"), Map.entry("dropped", "dropping"), Map.entry("drop", "dropping"),
    Map.entry("unstable", "dropping"), Map.entry("flapping", "dropping"),
    Map.entry("stuck", "jam"), Map.entry("jammed", "jam"), Map.entry("jams", "jam"),
    Map.entry("print", "printer"), Map.entry("printing", "printer"), Map.entry("prints", "printer"), Map.entry("spooler", "printer"),
    Map.entry("nahi", "not"), Map.entry("nahin", "not"), Map.entry("nhi", "not"), Map.entry("na", "not"),
    Map.entry("unable", "not"), Map.entry("cannot", "not"), Map.entry("cant", "not"), Map.entry("wont", "not"),
    Map.entry("signin", "login"), Map.entry("logon", "login"), Map.entry("auth", "login"), Map.entry("authentication", "login"),
    Map.entry("sso", "login"), Map.entry("password", "login"), Map.entry("pwd", "login"),
    Map.entry("access", "login"), Map.entry("denied", "failed"), Map.entry("locked", "failed"),
    Map.entry("timeout", "timedout"), Map.entry("hanging", "hang"), Map.entry("freeze", "hang"), Map.entry("frozen", "hang"),
    Map.entry("freezes", "hang"), Map.entry("unresponsive", "hang"),
    Map.entry("conn", "connection"), Map.entry("connect", "connection"), Map.entry("connecting", "connection"),
    Map.entry("connected", "connection"), Map.entry("network", "net"), Map.entry("lan", "net"), Map.entry("ethernet", "net"),
    Map.entry("certificate", "cert"), Map.entry("ssl", "cert"), Map.entry("tls", "cert"), Map.entry("expired", "expire"),
    Map.entry("server", "srv"), Map.entry("portal", "app"), Map.entry("dashboard", "app"), Map.entry("website", "app"),
    Map.entry("application", "app"), Map.entry("database", "db"), Map.entry("sql", "db")
  );

  private static final Set<String> stopWords = Set.of(
    "keeps", "again", "please", "hai", "mera", "mere", "meri", "ka", "ki", "ke", "bhi",
    "from", "at", "in", "since", "today", "still", "very", "too", "having", "issue", "issues",
    "problem", "problems", "help", "urgent", "getting", "after", "with", "this", "that", "there"
  );

  private static final Set<String> guardWords = Set.of(
    "not", "before", "after", "training", "request", "guide", "east", "west", "north", "south"
  );

  private static String stem(String w) {
    if (guardWords.contains(w)) return w;
    if (w.length() > 5 && w.endsWith("ing")) return w.substring(0, w.length() - 3);
    if (w.length() > 4 && w.endsWith("ed")) return w.substring(0, w.length() - 2);
    if (w.length() > 4 && w.endsWith("es")) return w.substring(0, w.length() - 2);
    if (w.length() > 3 && w.endsWith("s") && !w.endsWith("ss")) return w.substring(0, w.length() - 1);
    return w;
  }

  static Set<String> features(String title) {
    String normalized = title.toLowerCase(Locale.ROOT)
      .replace("wi-fi", "wifi")
      .replace("sign in", "login")
      .replace("log in", "login")
      .replace("timed out", "timedout")
      .replace("time out", "timedout")
      .replace("kaam nahi kar raha", "offline")
      .replace("kaam nahi kar rahi", "offline")
      .replace("nahi chal raha", "offline")
      .replace("nahi chal rahi", "offline")
      .replace("band ho gaya", "offline")
      .replace("not working", "offline")
      .replace("can't", "not")
      .replace("won't", "not")
      .replace("paper jam", "jam");
    var result = new HashSet<String>();
    for (String raw : words(normalized)) {
      if (stopWords.contains(raw)) continue;
      String mapped = terms.getOrDefault(raw, raw);
      if (mapped.equals(raw) && !Character.isDigit(raw.charAt(0))) {
        String stemmed = stem(raw);
        mapped = terms.getOrDefault(stemmed, stemmed);
      }
      result.add(mapped);
    }
    return result;
  }

  static double similarity(String a, String b) {
    return similarity(features(a), features(b));
  }

  static double similarity(Set<String> x, Set<String> y) {
    for (String w : guardWords)
      if (x.contains(w) != y.contains(w)) return 0;
    for (String code : x) if (Character.isDigit(code.charAt(0)) && !y.contains(code)) return 0;
    for (String code : y) if (Character.isDigit(code.charAt(0)) && !x.contains(code)) return 0;
    if (x.isEmpty() || y.isEmpty()) return 0;
    long overlap = x.stream().filter(y::contains).count();
    return overlap / Math.sqrt(x.size() * y.size());
  }
}
