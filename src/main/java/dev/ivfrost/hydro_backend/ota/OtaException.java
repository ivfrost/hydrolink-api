package dev.ivfrost.hydro_backend.ota;

import dev.ivfrost.hydro_backend.config.ErrorCodes;
import org.springframework.http.HttpStatus;

public class OtaException extends RuntimeException {

  private final HttpStatus status;
  private final String code;

  public OtaException(HttpStatus status, String code, String message) {
    super(message);
    this.status = status;
    this.code = code;
  }

  public HttpStatus status() {
    return status;
  }

  public String code() {
    return code;
  }

  public static OtaException releaseNotFound(Long id) {
    return new OtaException(HttpStatus.NOT_FOUND, ErrorCodes.OTA_RELEASE_NOT_FOUND,
        "Release " + id + " does not exist.");
  }

  public static OtaException pushNotFound(Long id) {
    return new OtaException(HttpStatus.NOT_FOUND, ErrorCodes.OTA_PUSH_NOT_FOUND,
        "Push " + id + " does not exist.");
  }

  public static OtaException targetEmpty() {
    return new OtaException(HttpStatus.BAD_REQUEST, ErrorCodes.OTA_PUSH_TARGET_EMPTY,
        "The target has no devices with this release SKU.");
  }

  public static OtaException skuMismatch(String deviceKey) {
    return new OtaException(HttpStatus.CONFLICT, ErrorCodes.OTA_SKU_MISMATCH,
        "Device " + deviceKey + " does not match the release SKU.");
  }

  public static OtaException notAvailable(String deviceKey) {
    return new OtaException(HttpStatus.CONFLICT, ErrorCodes.OTA_NOT_AVAILABLE,
        "Device " + deviceKey + " has no pending update.");
  }

  public static OtaException deviceOffline(String deviceKey) {
    return new OtaException(HttpStatus.CONFLICT, ErrorCodes.DEVICE_OFFLINE,
        "Device " + deviceKey + " is offline.");
  }
}
