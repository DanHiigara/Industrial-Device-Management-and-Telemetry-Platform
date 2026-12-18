package com.ndiii.telemetry;

import com.ndiii.common.api.TelemetryNormalizedEvent;
import com.ndiii.common.api.TelemetryPayload;
import com.ndiii.telemetry.integration.DeviceServiceClient;
import com.ndiii.telemetry.integration.InfluxWriter;
import com.ndiii.telemetry.kafka.TelemetryProducer;
import com.ndiii.telemetry.web.TelemetryController;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.RejectedExecutionException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TelemetryControllerTest {

  @Mock DeviceServiceClient deviceClient;
  @Mock InfluxWriter influxWriter;
  @Mock TelemetryProducer producer;
  @Mock ExecutorService executor;

  private TelemetryController controller;
  private TelemetryPayload payload;

  @BeforeEach
  void setUp() {
    controller = new TelemetryController(deviceClient, influxWriter, producer, executor);
    payload = new TelemetryPayload(
        "pump-001", Instant.parse("2026-01-05T14:32:10Z"), 42.7, 0.012, "OK");
  }

  @Test
  void missingApiKeyIsRejectedBeforeDeviceLookup() {
    var response = controller.ingest(" ", payload);

    assertThat(response.getStatusCode().value()).isEqualTo(401);
    assertThat(((Map<?, ?>) response.getBody()).get("error")).isEqualTo("missing_api_key");
    verifyNoInteractions(deviceClient, influxWriter, producer, executor);
  }

  @Test
  void invalidApiKeyIsRejectedBeforeQueueing() {
    when(deviceClient.validateApiKey("pump-001", "bad-key")).thenReturn(false);

    var response = controller.ingest("bad-key", payload);

    assertThat(response.getStatusCode().value()).isEqualTo(403);
    assertThat(((Map<?, ?>) response.getBody()).get("error")).isEqualTo("invalid_api_key");
    verifyNoInteractions(influxWriter, producer, executor);
  }

  @Test
  void validTelemetryIsQueuedWrittenAndPublishedAsNormalizedEvent() {
    when(deviceClient.validateApiKey("pump-001", "device-key")).thenReturn(true);
    when(executor.submit(any(Runnable.class))).thenAnswer(invocation -> {
      invocation.<Runnable>getArgument(0).run();
      return CompletableFuture.completedFuture(null);
    });

    var response = controller.ingest("device-key", payload);

    assertThat(response.getStatusCode().value()).isEqualTo(202);
    assertThat(((Map<?, ?>) response.getBody()).get("status")).isEqualTo("ACCEPTED");
    verify(influxWriter).writeTelemetry(payload);

    ArgumentCaptor<TelemetryNormalizedEvent> event = ArgumentCaptor.forClass(TelemetryNormalizedEvent.class);
    verify(producer).publish(event.capture());
    assertThat(event.getValue().deviceId()).isEqualTo("pump-001");
    assertThat(event.getValue().timestamp()).isEqualTo(payload.timestamp());
    assertThat(event.getValue().metrics())
        .containsEntry("temperature", 42.7)
        .containsEntry("vibration", 0.012);
  }

  @Test
  void queueSaturationReturnsBackpressureWithoutWriting() {
    when(deviceClient.validateApiKey("pump-001", "device-key")).thenReturn(true);
    when(executor.submit(any(Runnable.class))).thenThrow(new RejectedExecutionException("full"));

    var response = controller.ingest("device-key", payload);

    assertThat(response.getStatusCode().value()).isEqualTo(429);
    assertThat(((Map<?, ?>) response.getBody()).get("error")).isEqualTo("backpressure");
    verifyNoInteractions(influxWriter, producer);
  }
}
