package com.ndiii.telemetry;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.ndiii.common.api.TelemetryNormalizedEvent;
import com.ndiii.telemetry.kafka.TelemetryProducer;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.core.KafkaTemplate;

import java.time.Instant;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class TelemetryProducerTest {

  @Test
  void serializesInstantAndPublishesUsingDeviceAsPartitionKey() {
    @SuppressWarnings("unchecked")
    KafkaTemplate<String, String> kafka = mock(KafkaTemplate.class);
    ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules();
    objectMapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
    TelemetryProducer producer = new TelemetryProducer(kafka, objectMapper);
    TelemetryNormalizedEvent event = new TelemetryNormalizedEvent(
        "pump-001",
        Instant.parse("2026-01-05T14:32:10Z"),
        Map.of("temperature", 42.7),
        "OK"
    );

    producer.publish(event);

    verify(kafka).send(
        eq(TelemetryProducer.TOPIC),
        eq("pump-001"),
        org.mockito.ArgumentMatchers.argThat(json ->
            json.contains("2026-01-05T14:32:10Z") && json.contains("temperature"))
    );
  }
}
