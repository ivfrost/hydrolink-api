package dev.ivfrost.hydro_backend.devices;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface OtaDeviceProvider {

  List<DeviceOtaInfo> findBySku(String sku);

  List<DeviceOtaInfo> findByUserIdAndSku(UUID userId, String sku);

  Optional<DeviceOtaInfo> findByKey(String deviceKey);

  void assertOwnership(String deviceKey, String userSub);

  boolean isOnline(String deviceKey);

  boolean isRelayRunning(String deviceKey);

  void recordReportedFirmware(String deviceKey, String firmware);

  void setAutoUpdate(String deviceKey, boolean enabled);

  boolean ownsDeviceId(UUID userId, long deviceId);
}
