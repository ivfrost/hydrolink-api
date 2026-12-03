package dev.ivfrost.hydro_backend.devices;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public interface UserDeviceProvider {

  List<DeviceResponse> getUserDevices(UUID userId);

  DeviceResponse updateUserDevice(String deviceKey, DeviceUpdateRequest req, UUID reqUserId);

  void persistDeviceOrder(UUID reqUserId, List<Long> deviceIds);

  Map<String, Boolean> getPresence(UUID userId);

  Optional<String> getCachedState(String deviceKey, String userSub);

  boolean ownsDeviceId(UUID userId, long deviceId);
}
