package com.ndiii.device;

import com.ndiii.device.domain.Device;
import com.ndiii.device.repo.DeviceRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
class DeviceRepositoryIntegrationTest {

  @Autowired DeviceRepository repository;

  @Test
  void persistsDeviceAndIndexesApiKey() {
    Device device = new Device();
    device.setDeviceId("pump-001");
    device.setDeviceType("pump");
    device.setFirmwareVersion("1.2.0");
    device.setApiKey("unique-api-key");
    repository.saveAndFlush(device);

    assertThat(repository.findById("pump-001")).isPresent();
    assertThat(repository.existsByApiKey("unique-api-key")).isTrue();
  }
}
