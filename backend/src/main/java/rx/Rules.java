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

  // Normalize common service and symptom variants. Keep location and error identifiers.
  private static final Map<String,String> terms=Map.ofEntries(
    Map.entry("wireless","wifi"),Map.entry("mail","email"),Map.entry("eastern","east"),
    Map.entry("western","west"),Map.entry("late","delayed"),Map.entry("delay","delayed"),
    Map.entry("unreachable","offline"),Map.entry("unavailable","offline"),Map.entry("down","offline"),
    Map.entry("failure","failed"),Map.entry("fails","failed"),Map.entry("failing","failed"),
    Map.entry("disconnects","dropping"),Map.entry("disconnecting","dropping"),
    Map.entry("stuck","jam"),Map.entry("jammed","jam"),Map.entry("print","printer"),
    Map.entry("nahi","not"),Map.entry("nahin","not"),Map.entry("nhi","not"),
    Map.entry("slowly","slow"),Map.entry("sluggish","slow"),Map.entry("signin","login")
  );
  static Set<String> features(String title){
    var result=new HashSet<String>();
    for(String w:words(title.toLowerCase(Locale.ROOT).replace("wi-fi","wifi").replace("sign in","login").replace("not working","offline").replace("kaam nahi kar raha","offline"))){
      if (!Set.of("keeps","again","please","hai","mera","ka","ki","bhi","from","at","in","since","today").contains(w))
        result.add(terms.getOrDefault(w,w));
    }
    return result;
  }
  static double similarity(String a,String b){
    return similarity(features(a),features(b));
  }
  static double similarity(Set<String> x,Set<String> y){
    for(String w:Set.of("not","before","after","training","request","guide","east","west","north","south"))
      if(x.contains(w)!=y.contains(w))return 0;
    for(String code:x)if(Character.isDigit(code.charAt(0))&&!y.contains(code))return 0;
    for(String code:y)if(Character.isDigit(code.charAt(0))&&!x.contains(code))return 0;
    if(x.isEmpty()||y.isEmpty())return 0;
    return x.stream().filter(y::contains).count()/Math.sqrt(x.size()*y.size());
  }
}
