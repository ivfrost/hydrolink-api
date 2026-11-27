package dev.ivfrost.hydro_backend.devices.internal;

import dev.ivfrost.hydro_backend.devices.PinConfigEvent;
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

  private final ObjectMapper objectMapper;
  private final ApplicationEventPublisher eventPublisher;
  private final PresenceService presence;

  public void onStatusMessage(String body) {
    JsonNode root = objectMapper.readTree(body);
    String deviceKey = root.path("deviceKey").asString();
    if (deviceKey.isBlank()) {
      log.warn("Status message without deviceKey: {}", body);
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
    } else if ("pin_config".equals(event)) {
      eventPublisher.publishEvent(new PinConfigEvent(deviceKey, body));
    } else if (root.has("stations")) {
      presence.saveState(deviceKey, body);
      log.info("Device {} station status received", deviceKey);
    } else {
      log.warn(
          "Status message without presence, event, or stations for device {}: {}", deviceKey, body);
    }
  }
}
