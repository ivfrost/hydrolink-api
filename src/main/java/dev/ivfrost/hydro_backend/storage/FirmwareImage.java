package dev.ivfrost.hydro_backend.storage;

import java.nio.charset.StandardCharsets;
import java.util.Optional;

/**
 * Reads the ESP-IDF application description from a firmware image.
 *
 * <p>An OTA app image starts with the 24-byte esp_image_header and the 8-byte
 * segment header, so the description begins at offset 0x20. The fields used
 * here are the magic word, the version (32 bytes at 0x30), and the project
 * name (32 bytes at 0x50).
 */
public final class FirmwareImage {

  private static final int DESC_OFFSET = 0x20;
  private static final int VERSION_OFFSET = DESC_OFFSET + 0x10;
  private static final int PROJECT_OFFSET = DESC_OFFSET + 0x30;
  private static final int FIELD_LEN = 32;
  private static final long MAGIC = 0xABCD5432L;

  public record Info(String version, String projectName) {}

  private FirmwareImage() {
  }

  public static Optional<Info> read(byte[] bytes) {
    if (bytes == null || bytes.length < PROJECT_OFFSET + FIELD_LEN) {
      return Optional.empty();
    }
    long magic = (bytes[DESC_OFFSET] & 0xFFL)
        | (bytes[DESC_OFFSET + 1] & 0xFFL) << 8
        | (bytes[DESC_OFFSET + 2] & 0xFFL) << 16
        | (bytes[DESC_OFFSET + 3] & 0xFFL) << 24;
    if (magic != MAGIC) {
      return Optional.empty();
    }
    return Optional.of(new Info(
        cString(bytes, VERSION_OFFSET),
        cString(bytes, PROJECT_OFFSET)));
  }

  private static String cString(byte[] bytes, int offset) {
    int end = offset;
    while (end < offset + FIELD_LEN && bytes[end] != 0) {
      end++;
    }
    return new String(bytes, offset, end - offset, StandardCharsets.UTF_8);
  }
}
