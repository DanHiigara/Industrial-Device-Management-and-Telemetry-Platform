package com.ndiii.auth.web;

import com.ndiii.auth.domain.UserAccount;
import com.ndiii.auth.domain.UserRole;
import com.ndiii.auth.repo.UserAccountRepository;
import com.ndiii.auth.security.JwtService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.Locale;

@RestController
@RequestMapping("/auth")
public class AuthController {

  private final UserAccountRepository repo;
  private final JwtService jwtService;
  private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

  public AuthController(UserAccountRepository repo, JwtService jwtService) {
    this.repo = repo;
    this.jwtService = jwtService;
  }

  public record RegisterReq(@NotBlank @Email String email, @NotBlank @Size(min = 12, max = 128) String password, UserRole role) {}
  public record LoginReq(@NotBlank @Email String email, @NotBlank String password) {}

  @PostMapping("/register")
  public ResponseEntity<?> register(@Valid @RequestBody RegisterReq req) {
    if (req.role() == UserRole.ADMIN) {
      return ResponseEntity.badRequest().body(Map.of("error", "role_not_self_assignable"));
    }
    String email = normalizeEmail(req.email());
    if (repo.existsByEmail(email)) return ResponseEntity.badRequest().body(Map.of("error", "email_exists"));

    UserAccount u = new UserAccount();
    u.setEmail(email);
    u.setPasswordHash(encoder.encode(req.password()));
    u.setRole(req.role() == null ? UserRole.ENGINEER : req.role());
    repo.save(u);

    String token = jwtService.issueAccessToken(u);
    return ResponseEntity.ok(Map.of("accessToken", token, "role", u.getRole().name()));
  }

  @PostMapping("/login")
  public ResponseEntity<?> login(@Valid @RequestBody LoginReq req) {
    var userOpt = repo.findByEmail(normalizeEmail(req.email()));
    if (userOpt.isEmpty()) return ResponseEntity.status(401).body(Map.of("error", "invalid_credentials"));
    var u = userOpt.get();
    if (!encoder.matches(req.password(), u.getPasswordHash())) return ResponseEntity.status(401).body(Map.of("error", "invalid_credentials"));

    String token = jwtService.issueAccessToken(u);
    return ResponseEntity.ok(Map.of("accessToken", token, "role", u.getRole().name()));
  }

  private static String normalizeEmail(String email) {
    return email.trim().toLowerCase(Locale.ROOT);
  }
}
