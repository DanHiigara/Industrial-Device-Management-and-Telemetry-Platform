package com.ndiii.auth;

import com.ndiii.auth.domain.UserAccount;
import com.ndiii.auth.domain.UserRole;
import com.ndiii.auth.repo.UserAccountRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
class UserAccountRepositoryIntegrationTest {

  @Autowired UserAccountRepository repository;

  @Test
  void persistsAndFindsUserByEmail() {
    UserAccount user = new UserAccount();
    user.setEmail("engineer@example.com");
    user.setPasswordHash("hash");
    user.setRole(UserRole.ENGINEER);
    repository.saveAndFlush(user);

    assertThat(repository.existsByEmail("engineer@example.com")).isTrue();
    assertThat(repository.findByEmail("engineer@example.com"))
        .get()
        .extracting(UserAccount::getRole)
        .isEqualTo(UserRole.ENGINEER);
  }
}
