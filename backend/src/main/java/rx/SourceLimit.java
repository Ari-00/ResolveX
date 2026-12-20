package rx;

import java.time.*;
import java.util.*;
import org.springframework.stereotype.Component;

@Component
class SourceLimit {

  private final Clock clock;
  private final Map<String, Deque<Long>> sources = new HashMap<>();

  SourceLimit(Clock clock) {
    this.clock = clock;
  }

  synchronized boolean allowed(String peer) {
    long cutoff = clock.millis() - 60000;
    sources.values().removeIf(q -> q.isEmpty() || q.peekLast() <= cutoff);
    if (!sources.containsKey(peer) && sources.size() >= 4096) return false;
    var q = sources.computeIfAbsent(peer, k -> new ArrayDeque<>());
    while (!q.isEmpty() && q.peekFirst() <= cutoff) q.removeFirst();
    if (q.size() >= 30) return false;
    q.addLast(clock.millis());
    return true;
  }

  synchronized void success(String peer) {
    var q = sources.get(peer);
    if (q != null) q.pollLast();
  }
}
