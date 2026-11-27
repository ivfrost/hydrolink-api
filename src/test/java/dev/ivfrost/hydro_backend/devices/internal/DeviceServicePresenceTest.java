package dev.ivfrost.hydro_backend.devices.internal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import dev.ivfrost.hydro_backend.config.CommandGateway;
import dev.ivfrost.hydro_backend.config.DeviceProperties;
import dev.ivfrost.hydro_backend.devices.DeviceKeyEncryptionUtil;
import dev.ivfrost.hydro_backend.devices.DeviceMapper;
import dev.ivfrost.hydro_backend.storage.OtaUpdateService;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.cache.CacheManager;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.security.access.AccessDeniedException;
import tools.jackson.databind.ObjectMapper;

@ExtendWith(MockitoExtension.class)
class DeviceServicePresenceTest {

  @Mock private DeviceRepository deviceRepository;
  @Mock private DeviceCacheService deviceCacheService;
  @Mock private DeviceKeyEncryptionUtil encryptionUtil;
  @Mock private CacheManager cacheManager;
  @Mock private DeviceMapper deviceMapper;
  @Mock private ObjectMapper objectMapper;
  @Mock private OtaUpdateService otaUpdateService;
  @Mock private DeviceProperties deviceProperties;
  @Mock private CommandGateway commandGateway;
  @Mock private RedisTemplate<String, Object> redisTemplate;
  @Mock private DeviceControlPlaneService deviceControlPlaneService;
  @Mock private DeviceSkuRepository deviceSkuRepository;
  @Mock private ApplicationEventPublisher eventPublisher;
  @Mock private PresenceService presence;

  @InjectMocks private DeviceService service;

  @Test
  void cachedStateFailsForAnotherUsersDevice() {
    when(deviceRepository.existsByKeyAndUserSub("KEY", "OTHER")).thenReturn(false);

    assertThrows(AccessDeniedException.class, () -> service.getCachedState("KEY", "OTHER"));

    verifyNoInteractions(presence);
  }

  @Test
  void cachedStateReturnsSnapshotForOwner() {
    when(deviceRepository.existsByKeyAndUserSub("KEY", "SUB")).thenReturn(true);
    when(presence.state("KEY")).thenReturn(Optional.of("{}"));

    assertEquals(Optional.of("{}"), service.getCachedState("KEY", "SUB"));
  }

  @Test
  void presenceListsOnlineFlagsForUserDevices() {
    UUID userId = UUID.randomUUID();
    Device first = new Device();
    first.setKey("A");
    Device second = new Device();
    second.setKey("B");

    when(deviceRepository.findAllByUserId(eq(userId), any(Pageable.class)))
        .thenReturn(new PageImpl<>(List.of(first, second)));
    when(presence.isOnline("A")).thenReturn(true);
    when(presence.isOnline("B")).thenReturn(false);

    assertEquals(Map.of("A", true, "B", false), service.getPresence(userId));
  }
}
