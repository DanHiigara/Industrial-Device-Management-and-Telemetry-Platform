package com.ndiii.alert;

import com.ndiii.alert.domain.AlertRule;
import com.ndiii.alert.domain.RuleType;
import com.ndiii.alert.repo.AlertRuleRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
class AlertRuleRepositoryIntegrationTest {

  @Autowired AlertRuleRepository repository;

  @Test
  void enabledRuleQueryExcludesDisabledRules() {
    repository.save(rule(true, 40.0));
    repository.save(rule(false, 60.0));
    repository.flush();

    assertThat(repository.findByEnabledTrue())
        .singleElement()
        .extracting(AlertRule::getThreshold)
        .isEqualTo(40.0);
  }

  private static AlertRule rule(boolean enabled, double threshold) {
    AlertRule rule = new AlertRule();
    rule.setType(RuleType.THRESHOLD);
    rule.setMetric("temperature");
    rule.setThreshold(threshold);
    rule.setEnabled(enabled);
    return rule;
  }
}
