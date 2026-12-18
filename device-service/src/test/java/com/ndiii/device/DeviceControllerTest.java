package com.ndiii.device;

import com.ndiii.device.domain.Device;
import com.ndiii.device.domain.DeviceStatus;
import com.ndiii.device.repo.DeviceRepository;
import com.ndiii.device.web.DeviceController;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DeviceControllerTest {

  private static final String INTERNAL_TOKEN = "internal-test-token";

  @Mock DeviceRepository repository;
  private DeviceController controller;

  @BeforeEach
  void setUp() {
    controller = new DeviceController(repository, INTERNAL_TOKEN);
  }

  @Test
  void createsDeviceWithGeneratedApiKeyAndInitialHealth() {
    var response = controller.create(new DeviceController.CreateDeviceReq(
        "pump-001", "pump", "1.2.0"));

    assertThat(response.getStatusCode().value()).isEqualTo(200);
    ArgumentCaptor<Device> saved = ArgumentCaptor.forClass(Device.class);
    verify(repository).save(saved.capture());
    assertThat(saved.getValue().getApiKey()).hasSize(32).matches("[A-Za-z0-9]+");
    assertThat(saved.getValue().getHealth()).isEqualTo(DeviceStatus.OK);
    assertThat(saved.getValue().getLastSeen()).isNotNull();
    assertThat(((Map<?, ?>) response.getBody()).get("apiKey")).isNotNull();
  }

  @Test
  void duplicateDeviceIsRejected() {
    when(repository.existsById("pump-001")).thenReturn(true);

    var response = controller.create(new DeviceController.CreateDeviceReq(
        "pump-001", "pump", "1.2.0"));

    assertThat(response.getStatusCode().value()).isEqualTo(400);
    assertThat(((Map<?, ?>) response.getBody()).get("error")).isEqualTo("device_exists");
    verify(repository, never()).save(any());
  }

  @Test
  void internalValidationRequiresServiceToken() {
    var response = controller.validateApiKey(
        "wrong-token", new DeviceController.ApiKeyValidationReq("pump-001", "device-key"));

    assertThat(response.getStatusCode().value()).isEqualTo(403);
    assertThat(((Map<?, ?>) response.getBody()).get("error")).isEqualTo("invalid_internal_token");
    verifyNoInteractions(repository);
  }

  @Test
  void validatesMatchingDeviceApiKey() {
    when(repository.findById("pump-001")).thenReturn(Optional.of(device("pump-001", "device-key")));

    var valid = controller.validateApiKey(
        INTERNAL_TOKEN, new DeviceController.ApiKeyValidationReq("pump-001", "device-key"));
    var invalid = controller.validateApiKey(
        INTERNAL_TOKEN, new DeviceController.ApiKeyValidationReq("pump-001", "wrong-key"));

    assertThat(((Map<?, ?>) valid.getBody()).get("valid")).isEqualTo(true);
    assertThat(((Map<?, ?>) invalid.getBody()).get("valid")).isEqualTo(false);
  }

  @Test
  void unknownDeviceProducesNegativeValidation() {
    when(repository.findById("missing")).thenReturn(Optional.empty());

    var response = controller.validateApiKey(
        INTERNAL_TOKEN, new DeviceController.ApiKeyValidationReq("missing", "device-key"));

    assertThat(response.getStatusCode().value()).isEqualTo(200);
    assertThat(((Map<?, ?>) response.getBody()).get("valid")).isEqualTo(false);
  }

  private static Device device(String id, String apiKey) {
    Device device = new Device();
    device.setDeviceId(id);
    device.setDeviceType("pump");
    device.setFirmwareVersion("1.2.0");
    device.setApiKey(apiKey);
    return device;
  }
}
