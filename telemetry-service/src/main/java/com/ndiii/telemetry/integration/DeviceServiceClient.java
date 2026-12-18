package com.ndiii.telemetry.integration;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.Map;

@Component
public class DeviceServiceClient {

  private final RestClient client;
  private final String internalToken;

  public DeviceServiceClient(
      @Value("${app.deviceServiceUrl}") String baseUrl,
      @Value("${app.internalToken}") String internalToken
  ) {
    this.client = RestClient.builder().baseUrl(baseUrl).build();
    this.internalToken = internalToken;
  }

  private record ApiKeyValidationReq(String deviceId, String apiKey) {}

  @CircuitBreaker(name = "deviceService")
  public boolean validateApiKey(String deviceId, String apiKey) {
    Map<?, ?> resp = client.post()
        .uri("/devices/internal/validate-api-key")
        .header("X-INTERNAL-TOKEN", internalToken)
        .body(new ApiKeyValidationReq(deviceId, apiKey))
        .retrieve()
        .body(Map.class);
    Object valid = resp == null ? null : resp.get("valid");
    return Boolean.TRUE.equals(valid);
  }
}
