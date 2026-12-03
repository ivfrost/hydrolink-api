package dev.ivfrost.hydro_backend.storage;

import dev.ivfrost.hydro_backend.config.ErrorCodes;
import org.springframework.http.HttpStatus;

public class InvalidFirmwareException extends RuntimeException {

  private final HttpStatus status;
  private final String code;

  private InvalidFirmwareException(HttpStatus status, String code, String message) {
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

  public static InvalidFirmwareException unknownSku(String sku) {
    return new InvalidFirmwareException(HttpStatus.BAD_REQUEST,
        ErrorCodes.OTA_UNKNOWN_SKU, "Unknown SKU: " + sku);
  }

  public static InvalidFirmwareException versionMismatch(String requested, String actual) {
    return new InvalidFirmwareException(HttpStatus.BAD_REQUEST,
        ErrorCodes.OTA_VERSION_MISMATCH,
        "The image reports version " + actual + ", but " + requested + " was requested.");
  }

  public static InvalidFirmwareException invalidImage() {
    return new InvalidFirmwareException(HttpStatus.BAD_REQUEST,
        ErrorCodes.OTA_IMAGE_INVALID,
        "The file is not an ESP-IDF application image.");
  }

  public static InvalidFirmwareException duplicate(String sku, String version) {
    return new InvalidFirmwareException(HttpStatus.CONFLICT,
        ErrorCodes.OTA_RELEASE_EXISTS,
        "Release " + sku + " " + version + " already exists.");
  }
}
