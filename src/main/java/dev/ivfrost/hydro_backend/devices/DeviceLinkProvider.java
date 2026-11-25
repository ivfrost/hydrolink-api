package dev.ivfrost.hydro_backend.devices;

import java.util.UUID;

public interface DeviceLinkProvider {

  /**
   * Links a device to a user
   *
   * @param req    the device link request containing the device secret
   * @param userId the user ID to link the device to
   */
  DeviceResponse linkDevice(DeviceLinkRequest req, String userSub, String identityId, UUID userId);

  /**
   * Unlinks a device from a user.
   *
   * @param req    the device link request containing the device secret
   * @param userId the user ID to unlink from
   * @param userSub the caller's Cognito sub, used when the cached row id is stale
   */
  void unlinkDevice(DeviceUnlinkRequest req, String identityId, UUID userId, String userSub);
}
