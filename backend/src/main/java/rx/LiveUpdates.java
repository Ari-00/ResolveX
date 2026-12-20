package rx;

import java.time.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.socket.*;
import org.springframework.web.socket.config.annotation.*;
import org.springframework.web.socket.handler.TextWebSocketHandler;

record RefreshViews(Set<String> recipients) {}

@Configuration
@EnableWebSocket
class LiveUpdates extends TextWebSocketHandler implements WebSocketConfigurer {

  private final JwtDecoder decoder;
  private final Access access;
  private final Clock clock;
  private final Map<WebSocketSession, Instant> expires =
    new ConcurrentHashMap<>();
  private final Map<WebSocketSession, Jwt> accounts = new ConcurrentHashMap<>();

  LiveUpdates(JwtDecoder decoder, Access access, Clock clock) {
    this.decoder = decoder;
    this.access = access;
    this.clock = clock;
  }

  public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
    registry.addHandler(this, "/api/v1/live");
  }

  @Override
  public void afterConnectionEstablished(WebSocketSession s) {
    s.setTextMessageSizeLimit(4096);
    expires.put(s, clock.instant().plusSeconds(6));
  }

  @Override
  protected void handleTextMessage(
    WebSocketSession s,
    TextMessage msg
  ) throws Exception {
    try {
      var jwt = decoder.decode(msg.getPayload());
      var u = access.current(jwt);
      expires.put(s, Objects.requireNonNull(jwt.getExpiresAt()));
      accounts.put(s, jwt);
      send(s, "ready");
    } catch (Exception ex) {
      close(s);
    }
  }

  @Override
  public void afterConnectionClosed(WebSocketSession s, CloseStatus status) {
    accounts.remove(s);
    expires.remove(s);
  }

  private void close(WebSocketSession s) {
    accounts.remove(s);
    expires.remove(s);
    try {
      s.close(CloseStatus.POLICY_VIOLATION);
    } catch (Exception ignored) {}
  }

  private boolean valid(WebSocketSession s) {
    var jwt = accounts.get(s);
    if (jwt == null) return false;
    try {
      access.current(jwt);
      return true;
    } catch (RuntimeException ex) {
      close(s);
      return false;
    }
  }

  private void send(WebSocketSession s, String msg) {
    if (!expires.getOrDefault(s, Instant.EPOCH).isAfter(clock.instant())) {
      close(s);
      return;
    }
    try {
      synchronized (s) {
        s.sendMessage(new TextMessage(msg));
      }
    } catch (Exception ex) {
      close(s);
    }
  }

  @Scheduled(fixedDelay = 5000)
  void expire() {
    expires.forEach((s, t) -> {
      if (!t.isAfter(clock.instant())) close(s);
      else if (accounts.containsKey(s)) valid(s);
    });
  }

  @TransactionalEventListener
  void refresh(RefreshViews event) {
    accounts.forEach((s, email) -> {
      if (event.recipients().contains(email.getSubject()) && valid(s)) send(
        s,
        "refresh"
      );
    });
  }
}
