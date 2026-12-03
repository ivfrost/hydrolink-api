package dev.ivfrost.hydro_backend.devices.internal;

import dev.ivfrost.hydro_backend.devices.DeviceLinkException;
import dev.ivfrost.hydro_backend.devices.DeviceOtaInfo;
import dev.ivfrost.hydro_backend.devices.OtaDeviceProvider;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Slf4j
@Component
@RequiredArgsConstructor
public class OtaDeviceProviderImpl implements OtaDeviceProvider {

  private final DeviceRepository deviceRepository;
  private final DeviceService deviceService;
  private final PresenceService presenceService;
  private final ObjectMapper objectMapper;

  @Override
  public List<DeviceOtaInfo> findBySku(String sku) {
    return deviceRepository.findAllBySku(sku).stream().map(this::toInfo).toList();
  }

  @Override
  public List<DeviceOtaInfo> findByUserIdAndSku(UUID userId, String sku) {
    return deviceRepository.findByUserIdAndSku(userId, sku).stream()
        .map(this::toInfo)
        .toList();
  }

  @Override
  public Optional<DeviceOtaInfo> findByKey(String deviceKey) {
    return deviceRepository.findByKey(deviceKey).map(this::toInfo);
  }

  @Override
  public void assertOwnership(String deviceKey, String userSub) {
    if (!deviceRepository.existsByKeyAndUserSub(deviceKey, userSub)) {
      throw new DeviceLinkException("Device is not linked to this user");
    }
  }

  @Override
  public boolean isOnline(String deviceKey) {
    return presenceService.isOnline(deviceKey);
  }

  @Override
  public boolean isRelayRunning(String deviceKey) {
    Optional<String> state = presenceService.state(deviceKey);
    if (state.isEmpty()) {
      return false;
    }
    try {
      JsonNode root = objectMapper.readTree(state.get());
      for (JsonNode station : root.path("stations")) {
        if ("Running".equals(station.path("status").path("state").asString())) {
          return true;
        }
      }
    } catch (Exception e) {
      log.debug("Could not read cached state for {}: {}", deviceKey, e.getMessage());
    }
    return false;
  }

  @Override
  @Transactional
  public void recordReportedFirmware(String deviceKey, String firmware) {
    deviceService.recordReportedFirmware(deviceKey, firmware);
  }

  @Override
  @Transactional
  public void setAutoUpdate(String deviceKey, boolean enabled) {
    deviceService.setAutoUpdate(deviceKey, enabled);
  }

  @Override
  public boolean ownsDeviceId(UUID userId, long deviceId) {
    return deviceRepository.existsByIdAndUserId(deviceId, userId);
  }

  private DeviceOtaInfo toInfo(Device device) {
    return new DeviceOtaInfo(
        device.getId(),
        device.getKey(),
        device.getSku(),
        device.getFirmware(),
        device.getUserId(),
        device.isAutoUpdate());
  }
}
