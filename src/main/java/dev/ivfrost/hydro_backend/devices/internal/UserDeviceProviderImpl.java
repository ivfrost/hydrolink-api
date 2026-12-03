package dev.ivfrost.hydro_backend.devices.internal;

import dev.ivfrost.hydro_backend.devices.DeviceResponse;
import dev.ivfrost.hydro_backend.devices.DeviceUpdateRequest;
import dev.ivfrost.hydro_backend.devices.UserDeviceProvider;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;

@Component
class UserDeviceProviderImpl implements UserDeviceProvider {

  private final DeviceService deviceService;
  private final DeviceRepository deviceRepository;

  UserDeviceProviderImpl(DeviceService deviceService, DeviceRepository deviceRepository) {
    this.deviceService = deviceService;
    this.deviceRepository = deviceRepository;
  }

  @Override
  public List<DeviceResponse> getUserDevices(UUID userId) {
    return deviceService.getDevicesByUserId(userId, Pageable.unpaged()).stream().toList();
  }

  @Override
  public DeviceResponse updateUserDevice(String deviceKey, DeviceUpdateRequest req, UUID reqUserId) {
    return deviceService.updateDeviceDetails(deviceKey, req, reqUserId);
  }

  @Override
  public void persistDeviceOrder(UUID reqUserId, List<Long> deviceIds) {
    deviceService.persistDeviceOrder(reqUserId, deviceIds);
  }

  @Override
  public Map<String, Boolean> getPresence(UUID userId) {
    return deviceService.getPresence(userId);
  }

  @Override
  public Optional<String> getCachedState(String deviceKey, String userSub) {
    return deviceService.getCachedState(deviceKey, userSub);
  }

  @Override
  public boolean ownsDeviceId(UUID userId, long deviceId) {
    return deviceRepository.existsByIdAndUserId(deviceId, userId);
  }
}
