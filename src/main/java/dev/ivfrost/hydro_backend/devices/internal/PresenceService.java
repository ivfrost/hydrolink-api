package dev.ivfrost.hydro_backend.devices.internal;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class PresenceService {

  // Three heartbeats at the 30 s firmware interval.
  private static final Duration PRESENCE_TTL = Duration.ofSeconds(90);
  private static final Duration STATE_TTL = Duration.ofHours(24);
  private static final int MAX_STATE_BYTES = 32 * 1024;

  private final StringRedisTemplate redis;

  public void markOnline(String deviceKey) {
    redis.opsForValue().set("presence:" + deviceKey, "1", PRESENCE_TTL);
  }

  public void markOffline(String deviceKey) {
    redis.delete("presence:" + deviceKey);
  }

  public boolean isOnline(String deviceKey) {
    return Boolean.TRUE.equals(redis.hasKey("presence:" + deviceKey));
  }

  public void saveState(String deviceKey, String json) {
    if (json.getBytes(StandardCharsets.UTF_8).length > MAX_STATE_BYTES) {
      return;
    }
    redis.opsForValue().set("state:" + deviceKey, json, STATE_TTL);
  }

  public Optional<String> state(String deviceKey) {
    return Optional.ofNullable(redis.opsForValue().get("state:" + deviceKey));
  }

  public void clear(String deviceKey) {
    try {
      markOffline(deviceKey);
      redis.delete("state:" + deviceKey);
    } catch (RuntimeException e) {
      // A cache outage must not block unlink or delete. The keys expire on their own.
      log.warn("Could not clear presence for device {}: {}", deviceKey, e.getMessage());
    }
  }
}