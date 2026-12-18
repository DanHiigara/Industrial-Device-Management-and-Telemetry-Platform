package com.ndiii.alert;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ndiii.alert.domain.AlertEvent;
import com.ndiii.alert.domain.AlertRule;
import com.ndiii.alert.domain.RuleType;
import com.ndiii.alert.repo.AlertEventRepository;
import com.ndiii.alert.repo.AlertRuleRepository;
import com.ndiii.alert.service.AlertEvaluator;
import com.ndiii.common.api.TelemetryNormalizedEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AlertEvaluatorTest {

  @Mock AlertRuleRepository rules;
  @Mock AlertEventRepository events;

  private AlertEvaluator evaluator;
  private ObjectMapper objectMapper;

  @BeforeEach
  void setUp() {
    objectMapper = new ObjectMapper().findAndRegisterModules();
    evaluator = new AlertEvaluator(rules, events, objectMapper);
  }

  @Test
  void thresholdBreachCreatesAlertEvent() throws Exception {
    when(rules.findByEnabledTrue()).thenReturn(List.of(
        thresholdRule(null, "temperature", 40.0)));

    evaluator.onTelemetry(json("pump-001", Map.of("temperature", 42.7)));

    ArgumentCaptor<AlertEvent> saved = ArgumentCaptor.forClass(AlertEvent.class);
    verify(events).save(saved.capture());
    assertThat(saved.getValue().getDeviceId()).isEqualTo("pump-001");
    assertThat(saved.getValue().getMessage())
        .contains("temperature=42.7")
        .contains("> 40.0");
  }

  @Test
  void thresholdAtBoundaryDoesNotTrigger() throws Exception {
    when(rules.findByEnabledTrue()).thenReturn(List.of(
        thresholdRule(null, "temperature", 42.7)));

    evaluator.onTelemetry(json("pump-001", Map.of("temperature", 42.7)));

    verifyNoInteractions(events);
  }

  @Test
  void deviceScopedRuleIgnoresOtherDevices() throws Exception {
    when(rules.findByEnabledTrue()).thenReturn(List.of(
        thresholdRule("pump-002", "temperature", 10.0)));

    evaluator.onTelemetry(json("pump-001", Map.of("temperature", 42.7)));

    verifyNoInteractions(events);
  }

  @Test
  void missingOrNonNumericMetricDoesNotTrigger() throws Exception {
    when(rules.findByEnabledTrue()).thenReturn(List.of(
        thresholdRule(null, "temperature", 10.0)));

    evaluator.onTelemetry(json("pump-001", Map.of("vibration", 0.012)));

    verifyNoInteractions(events);
  }

  private String json(String deviceId, Map<String, Object> metrics) throws Exception {
    return objectMapper.writeValueAsString(new TelemetryNormalizedEvent(
        deviceId, Instant.parse("2026-01-05T14:32:10Z"), metrics, "OK"));
  }

  private static AlertRule thresholdRule(String deviceId, String metric, double threshold) {
    AlertRule rule = new AlertRule();
    rule.setType(RuleType.THRESHOLD);
    rule.setDeviceId(deviceId);
    rule.setMetric(metric);
    rule.setThreshold(threshold);
    rule.setEnabled(true);
    return rule;
  }
}
