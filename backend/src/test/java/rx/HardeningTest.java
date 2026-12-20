package rx;

import static org.junit.jupiter.api.Assertions.*;

import com.nimbusds.jose.*;
import com.nimbusds.jose.crypto.*;
import com.nimbusds.jwt.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.security.oauth2.jwt.JwtException;

class HardeningTest {

  private MockEnvironment production() {
    var env = new MockEnvironment()
      .withProperty("DB_USER", "desk")
      .withProperty("DB_PASSWORD", UUID.randomUUID().toString())
      .withProperty("JWT_SECRET", "0123456789abcdef".repeat(4));
    env.setActiveProfiles("prod");
    return env;
  }

  @Test
  void productionAllowsRestrictedAccount() {
    assertDoesNotThrow(() -> new Guardrails(production()));
  }

  @Test
  void noDemoPassword() {
    assertThrows(IllegalArgumentException.class, () ->
      new Guardrails(production().withProperty("DEMO_PASSWORD", "demo"))
    );
  }

  @Test
  void noPrivilegedUser() {
    assertThrows(IllegalArgumentException.class, () ->
      new Guardrails(production().withProperty("DB_USER", "postgres"))
    );
  }

  @Test
  void noInsecureCookies() {
    assertThrows(IllegalArgumentException.class, () ->
      new Guardrails(production().withProperty("app.secure", "false"))
    );
  }

  @Test
  void invalidImage() {
    assertFalse(FilesPolicy.valid("png", new byte[] { 1, 2, 3 }, "x.png"));
  }

  @Test
  void invalidPdf() {
    assertFalse(FilesPolicy.valid("pdf", "%PDF-1.4".getBytes(), "x.pdf"));
  }

  @Test
  void expiredJwt() throws Exception {
    String key = production().getProperty("JWT_SECRET");
    var token = new SignedJWT(
      new JWSHeader(JWSAlgorithm.HS256),
      new JWTClaimsSet.Builder().expirationTime(new Date(0)).build()
    );
    token.sign(new MACSigner(key));
    assertThrows(JwtException.class, () ->
      new App().decoder(key).decode(token.serialize())
    );
  }
}
