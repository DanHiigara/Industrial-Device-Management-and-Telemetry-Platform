package com.ndiii.auth;

import com.ndiii.auth.domain.UserAccount;
import com.ndiii.auth.domain.UserRole;
import com.ndiii.auth.repo.UserAccountRepository;
import com.ndiii.auth.security.JwtService;
import com.ndiii.auth.web.AuthController;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

  @Mock UserAccountRepository repository;
  @Mock JwtService jwtService;

  private AuthController controller;

  @BeforeEach
  void setUp() {
    controller = new AuthController(repository, jwtService);
  }

  @Test
  void registrationNormalizesEmailHashesPasswordAndDefaultsToEngineer() {
    when(jwtService.issueAccessToken(any())).thenReturn("signed-token");

    var response = controller.register(new AuthController.RegisterReq(
        "  DEV@Example.COM ", "a-strong-demo-password", null));

    assertThat(response.getStatusCode().value()).isEqualTo(200);
    assertThat(((Map<?, ?>) response.getBody()).get("role")).isEqualTo("ENGINEER");

    ArgumentCaptor<UserAccount> user = ArgumentCaptor.forClass(UserAccount.class);
    verify(repository).save(user.capture());
    assertThat(user.getValue().getEmail()).isEqualTo("dev@example.com");
    assertThat(user.getValue().getRole()).isEqualTo(UserRole.ENGINEER);
    assertThat(new BCryptPasswordEncoder().matches(
        "a-strong-demo-password", user.getValue().getPasswordHash())).isTrue();
  }

  @Test
  void publicRegistrationCannotSelfAssignAdmin() {
    var response = controller.register(new AuthController.RegisterReq(
        "admin@example.com", "a-strong-demo-password", UserRole.ADMIN));

    assertThat(response.getStatusCode().value()).isEqualTo(400);
    assertThat(((Map<?, ?>) response.getBody()).get("error")).isEqualTo("role_not_self_assignable");
    verifyNoInteractions(repository, jwtService);
  }

  @Test
  void duplicateEmailIsRejectedAfterNormalization() {
    when(repository.existsByEmail("dev@example.com")).thenReturn(true);

    var response = controller.register(new AuthController.RegisterReq(
        "DEV@example.com", "a-strong-demo-password", UserRole.VIEWER));

    assertThat(response.getStatusCode().value()).isEqualTo(400);
    assertThat(((Map<?, ?>) response.getBody()).get("error")).isEqualTo("email_exists");
    verify(repository, never()).save(any());
  }

  @Test
  void loginRejectsWrongPasswordWithoutIssuingToken() {
    UserAccount user = user("dev@example.com", "correct-password", UserRole.VIEWER);
    when(repository.findByEmail("dev@example.com")).thenReturn(Optional.of(user));

    var response = controller.login(new AuthController.LoginReq(
        "DEV@example.com", "wrong-password"));

    assertThat(response.getStatusCode().value()).isEqualTo(401);
    assertThat(((Map<?, ?>) response.getBody()).get("error")).isEqualTo("invalid_credentials");
    verifyNoInteractions(jwtService);
  }

  @Test
  void loginReturnsTokenForValidCredentials() {
    UserAccount user = user("dev@example.com", "correct-password", UserRole.VIEWER);
    when(repository.findByEmail("dev@example.com")).thenReturn(Optional.of(user));
    when(jwtService.issueAccessToken(user)).thenReturn("signed-token");

    var response = controller.login(new AuthController.LoginReq(
        "dev@example.com", "correct-password"));

    assertThat(response.getStatusCode().value()).isEqualTo(200);
    Map<?, ?> body = (Map<?, ?>) response.getBody();
    assertThat(body.get("accessToken")).isEqualTo("signed-token");
    assertThat(body.get("role")).isEqualTo("VIEWER");
  }

  private static UserAccount user(String email, String password, UserRole role) {
    UserAccount user = new UserAccount();
    user.setEmail(email);
    user.setPasswordHash(new BCryptPasswordEncoder().encode(password));
    user.setRole(role);
    return user;
  }
}
