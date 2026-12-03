package dev.ivfrost.hydro_backend.devices.internal;

import dev.ivfrost.hydro_backend.devices.DeviceOtaStatusEvent;
import dev.ivfrost.hydro_backend.devices.SecretRotatedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Slf4j
@Component
@RequiredArgsConstructor
public class DeviceStatusHandler {

  private static final int SUPPORTED_STATUS_VERSION = 1;

  private final ObjectMapper objectMapper;
  private final ApplicationEventPublisher eventPublisher;
  private final PresenceService presence;
  private final SensorService sensorService;
  private final DeviceService deviceService;

  public void onStatusMessage(String body) {
    JsonNode root = objectMapper.readTree(body);
    String deviceKey = root.path("deviceKey").asString();
    if (deviceKey.isBlank()) {
      log.warn("Status message without deviceKey: {}", body);
      return;
    }

    if (root.has("node") && root.has("moisture_mv")) {
      sensorService.recordReading(deviceKey, root);
      return;
    }

    if (root.has("presence")) {
      String value = root.path("presence").asString();
      if ("offline".equals(value)) {
        presence.markOffline(deviceKey);
      } else {
        presence.markOnline(deviceKey);
      }
      return;
    }

    String event = root.path("event").asString();
    if ("secret_rotated".equals(event)) {
      eventPublisher.publishEvent(new SecretRotatedEvent(deviceKey, body));
      return;
    }

    if (root.has("stations")) {
      int version = root.path("v").asInt(SUPPORTED_STATUS_VERSION);
      if (version != SUPPORTED_STATUS_VERSION) {
        log.warn(
            "Device {} sent status v{}, API supports v{}",
            deviceKey, version, SUPPORTED_STATUS_VERSION);
        return;
      }
      String firmware = root.path("firmware").asString();
      if (!firmware.isBlank()) {
        deviceService.recordReportedFirmware(deviceKey, firmware);
      }
      if (root.has("ota")) {
        eventPublisher.publishEvent(
            new DeviceOtaStatusEvent(deviceKey, firmware, root.get("ota")));
      }
      presence.saveState(deviceKey, body);
      log.info("Device {} station status received", deviceKey);
      return;
    }

    log.warn(
        "Status message without presence, event, or stations for device {}: {}",
        deviceKey, body);
  }
}
