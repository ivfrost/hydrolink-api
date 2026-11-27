package dev.ivfrost.hydro_backend.devices.internal;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

@ExtendWith(MockitoExtension.class)
class PresenceServiceTest {

  @Mock private StringRedisTemplate redis;
  @Mock private ValueOperations<String, String> values;

  private PresenceService service() {
    return new PresenceService(redis);
  }

  @Test
  void markOnlineStoresWithPresenceTtl() {
    when(redis.opsForValue()).thenReturn(values);

    service().markOnline("HYDRO-1");

    verify(values).set("presence:HYDRO-1", "1", Duration.ofSeconds(90));
  }

  @Test
  void markOfflineDeletesPresenceKey() {
    service().markOffline("HYDRO-1");

    verify(redis).delete("presence:HYDRO-1");
  }

  @Test
  void isOnlineReadsKeyExistence() {
    when(redis.hasKey("presence:HYDRO-1")).thenReturn(true);

    assertTrue(service().isOnline("HYDRO-1"));
  }

  @Test
  void saveStateStoresSnapshotWithTtl() {
    when(redis.opsForValue()).thenReturn(values);

    service().saveState("HYDRO-1", "{\"stations\":[]}");

    verify(values).set("state:HYDRO-1", "{\"stations\":[]}", Duration.ofHours(24));
  }

  @Test
  void saveStateSkipsOversizedPayload() {
    service().saveState("HYDRO-1", "x".repeat(32 * 1024 + 1));

    verifyNoInteractions(redis);
  }

  @Test
  void stateReadsSnapshot() {
    when(redis.opsForValue()).thenReturn(values);
    when(values.get("state:HYDRO-1")).thenReturn("{}");

    assertEquals(Optional.of("{}"), service().state("HYDRO-1"));
  }

  @Test
  void clearDoesNotThrowWhenRedisIsDown() {
    when(redis.delete("presence:HYDRO-1")).thenThrow(new RuntimeException("down"));

    assertDoesNotThrow(() -> service().clear("HYDRO-1"));
  }

  @Test
  void clearRemovesBothKeys() {
    service().clear("HYDRO-1");

    verify(redis).delete("presence:HYDRO-1");
    verify(redis).delete("state:HYDRO-1");
  }

  @Test
  void isOnlineIsFalseWhenKeyIsAbsent() {
    when(redis.hasKey("presence:HYDRO-1")).thenReturn(false);

    assertFalse(service().isOnline("HYDRO-1"));
  }
}
