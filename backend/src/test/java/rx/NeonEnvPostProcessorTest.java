package rx;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

class NeonEnvPostProcessorTest {

  @Test
  void parsesPooledAndDirectNeonUrls() {
    var env = new MockEnvironment()
      .withProperty(
        "DATABASE_URL",
        "postgresql://app_user:p%40ss@ep-test-pooler.ap-southeast-1.aws.neon.tech/neondb?sslmode=require&channel_binding=require"
      )
      .withProperty(
        "DATABASE_URL_UNPOOLED",
        "postgresql://app_user:p%40ss@ep-test.ap-southeast-1.aws.neon.tech/neondb?sslmode=require"
      );

    new NeonEnvPostProcessor().postProcessEnvironment(env, null);

    assertEquals(
      "jdbc:postgresql://ep-test-pooler.ap-southeast-1.aws.neon.tech/neondb?sslmode=require&prepareThreshold=0",
      env.getProperty("spring.datasource.url")
    );
    assertEquals("app_user", env.getProperty("spring.datasource.username"));
    assertEquals("p@ss", env.getProperty("spring.datasource.password"));
    assertEquals(
      "jdbc:postgresql://ep-test.ap-southeast-1.aws.neon.tech/neondb?sslmode=require",
      env.getProperty("spring.flyway.url")
    );
    assertEquals("app_user", env.getProperty("spring.flyway.user"));
    assertEquals("p@ss", env.getProperty("spring.flyway.password"));
  }

  @Test
  void leavesExplicitDbUrlUntouched() {
    var env = new MockEnvironment()
      .withProperty("DB_URL", "jdbc:postgresql://localhost:5432/localdb")
      .withProperty("DATABASE_URL", "postgresql://user:pass@ep-test-pooler.aws.neon.tech/neondb");

    new NeonEnvPostProcessor().postProcessEnvironment(env, null);

    assertNull(env.getProperty("spring.datasource.url"));
    assertEquals("jdbc:postgresql://localhost:5432/localdb", env.getProperty("DB_URL"));
  }
}
