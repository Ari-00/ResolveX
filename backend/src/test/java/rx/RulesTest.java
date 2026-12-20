package rx;

import static org.junit.jupiter.api.Assertions.*;

import java.util.*;
import org.junit.jupiter.api.Test;
import rx.Rules.Candidate;

class RulesTest {

  Candidate a = new Candidate("a", true, 1, true, null);
  Candidate b = new Candidate("b", true, 1, true, null);

  @Test
  void skill() {
    assertEquals(
      a,
      Rules.choose(List.of(a, new Candidate("c", false, 0, true, 1d))).get()
    );
  }

  @Test
  void load() {
    assertEquals(
      a,
      Rules.choose(List.of(a, new Candidate("b", true, 10, true, null))).get()
    );
  }

  @Test
  void neutral() {
    assertEquals(93.5, a.score());
  }

  @Test
  void tie() {
    assertEquals(a, Rules.choose(List.of(b, a)).get());
  }

  @Test
  void unavailable() {
    assertTrue(
      Rules.choose(List.of(new Candidate("b", true, 0, false, 1d))).isEmpty()
    );
  }

  @Test
  void capacity() {
    assertTrue(
      Rules.choose(List.of(new Candidate("b", true, 20, true, 1d))).isEmpty()
    );
  }

  @Test
  void fallback() {
    assertTrue(Rules.choose(List.of()).isEmpty());
  }

  @Test
  void lifecycle() {
    assertFalse(Rules.next.get("OPEN").contains("RESOLVED"));
    assertTrue(Rules.next.get("CLOSED").isEmpty());
  }

  @Test
  void priorities() {
    assertEquals(1, Rules.priority(1, 1));
    assertEquals(4, Rules.priority(3, 3));
  }

  @Test
  void empty() {
    assertEquals(0, Rules.similarity("", "a"));
  }

  @Test
  void evaluate() {
    String base = "VPN gateway connection failed";
    int tp = 0,
      fp = 0,
      fn = 0,
      tn = 0;
    String[] samples = {
      "Connection failed VPN gateway",
      "my vpn gateway connection failed",
      "VPN connection failed",
      "VPN gateway connection failed again",
      "tunnel unreachable",
      "printer offline",
      "VPN gateway connection slow",
      "email password reset",
      "network cable broken",
      "gateway software update",
    };
    long start = System.nanoTime();
    for (int i = 0; i < samples.length; i++) {
      boolean detected = Rules.similarity(base, samples[i]) >= .8;
      if (i < 5) {
        if (detected) tp++;
        else fn++;
      } else if (detected) fp++;
      else tn++;
    }
    System.out.printf(
      "EVAL %d %d %d %d %d%n",
      tp,
      fp,
      fn,
      tn,
      System.nanoTime() - start
    );
    assertTrue(tp >= 3 && fp == 0);
  }

  @Test
  void simulate() {
    for (boolean weighted : new boolean[] { false, true }) {
      int[] load = { 0, 0, 0, 0 };
      int matches = 0;
      for (int i = 0; i < 60; i++) {
        List<Candidate> pool = new ArrayList<>();
        for (int k = 0; k < 4; k++) pool.add(
          new Candidate("" + k, (i % 3 != 0) == k < 2, load[k], true, null)
        );
        Candidate c = weighted
          ? Rules.choose(pool).orElseThrow()
          : pool.get(i % 4);
        load[Integer.parseInt(c.email())]++;
        if (c.match()) matches++;
      }
      System.out.println(
        "SIM " + weighted + " " + matches + " " + Arrays.toString(load)
      );
      assertEquals(60, Arrays.stream(load).sum());
    }
  }
}
