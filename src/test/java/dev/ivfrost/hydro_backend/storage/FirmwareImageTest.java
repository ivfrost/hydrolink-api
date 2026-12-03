package dev.ivfrost.hydro_backend.storage;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class FirmwareImageTest {

  private static byte[] image(String version, String project, long magic) {
    byte[] bytes = new byte[0x100];
    bytes[0x20] = (byte) (magic & 0xFF);
    bytes[0x21] = (byte) (magic >> 8 & 0xFF);
    bytes[0x22] = (byte) (magic >> 16 & 0xFF);
    bytes[0x23] = (byte) (magic >> 24 & 0xFF);
    byte[] v = version.getBytes(StandardCharsets.UTF_8);
    byte[] p = project.getBytes(StandardCharsets.UTF_8);
    System.arraycopy(v, 0, bytes, 0x30, v.length);
    System.arraycopy(p, 0, bytes, 0x50, p.length);
    return bytes;
  }

  @Test
  void readsVersionAndProjectName() {
    FirmwareImage.Info info = FirmwareImage.read(image("0.1.0-dev.4", "hydrolink-core", 0xABCD5432L))
        .orElseThrow();

    assertThat(info.version()).isEqualTo("0.1.0-dev.4");
    assertThat(info.projectName()).isEqualTo("hydrolink-core");
  }

  @Test
  void rejectsAnImageWithoutTheDescriptionMagic() {
    assertThat(FirmwareImage.read(image("0.1.0", "hydrolink-core", 0L))).isEmpty();
  }

  @Test
  void rejectsATruncatedImage() {
    assertThat(FirmwareImage.read(new byte[0x40])).isEmpty();
    assertThat(FirmwareImage.read(null)).isEmpty();
  }
}
