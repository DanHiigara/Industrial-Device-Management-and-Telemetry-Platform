package com.ndiii.auth;

import com.ndiii.auth.domain.UserAccount;
import com.ndiii.auth.domain.UserRole;
import com.ndiii.auth.security.JwtService;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceUnitTest {

  @Test
  void issuesTokenWithRoleClaim() {
    // 32+ bytes secret required for HS256 key
    JwtService svc = new JwtService("test-secret-test-secret-test-secret-test-secret", "issuer", 5);

    UserAccount u = new UserAccount();
    u.setEmail("dev@example.com");
    u.setRole(UserRole.ENGINEER);
    u.setPasswordHash("x");

    String token = svc.issueAccessToken(u);
    var key = Keys.hmacShaKeyFor("test-secret-test-secret-test-secret-test-secret".getBytes(StandardCharsets.UTF_8));
    var claims = Jwts.parser()
        .verifyWith(key)
        .requireIssuer("issuer")
        .build()
        .parseSignedClaims(token)
        .getPayload();

    assertEquals("dev@example.com", claims.getSubject());
    assertEquals("ENGINEER", claims.get("role", String.class));
    assertNotNull(claims.getIssuedAt());
    assertNotNull(claims.getExpiration());
    assertTrue(claims.getExpiration().after(claims.getIssuedAt()));
  }
}
