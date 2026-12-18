package com.ndiii.device.security;

import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class JwtResourceServerConfigTest {

  @Test
  void mapsRoleClaimToSpringRoleAuthority() {
    Jwt jwt = Jwt.withTokenValue("token")
        .header("alg", "HS256")
        .subject("engineer@example.com")
        .claim("role", "ENGINEER")
        .issuedAt(Instant.now())
        .expiresAt(Instant.now().plusSeconds(300))
        .build();

    var authentication = new JwtResourceServerConfig()
        .jwtAuthenticationConverter()
        .convert(jwt);

    assertThat(authentication).isNotNull();
    assertThat(authentication.getAuthorities())
        .extracting("authority")
        .containsExactly("ROLE_ENGINEER");
  }
}
