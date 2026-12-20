package rx;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

class AuthTest {

  @Test
  void absentRefreshCookieReturnsNoContent() throws Exception {
    var db = mock(JdbcTemplate.class);
    var mail = mock(JavaMailSender.class);
    var source = mock(SourceLimit.class);
    var auth = new Auth(db, new BCryptPasswordEncoder(), mail, source);
    var res = new MockHttpServletResponse();
    var req = new MockHttpServletRequest();

    var out = auth.auth("refresh", "1", Map.of(), "", res, req);

    assertEquals(HttpStatus.NO_CONTENT.value(), res.getStatus());
    assertTrue(out.isEmpty());
    verifyNoInteractions(db);
  }
}
