package dev.ivfrost.hydro_backend.devices.internal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

@Testcontainers(disabledWithoutDocker = true)
class PresenceServiceRedisTest {

  @Container
  static final GenericContainer<?> REDIS =
      new GenericContainer<>(DockerImageName.parse("redis:7-alpine"))
          .withExposedPorts(6379);

  private LettuceConnectionFactory factory;
  private StringRedisTemplate template;
  private PresenceService service;

  @BeforeEach
  void setUp() {
    factory = new LettuceConnectionFactory(REDIS.getHost(), REDIS.getMappedPort(6379));
    factory.afterPropertiesSet();
    template = new StringRedisTemplate(factory);
    service = new PresenceService(template);
  }

  @AfterEach
  void tearDown() {
    if (factory != null) {
      factory.destroy();
    }
  }

  @Test
  void presenceHasATtlAndIsRemovedOnOffline() {
    service.markOnline("KEY");

    assertTrue(service.isOnline("KEY"));
    Long ttl = template.getExpire("presence:KEY");
    assertNotNull(ttl);
    assertTrue(ttl > 0 && ttl <= 90);

    service.markOffline("KEY");

    assertFalse(service.isOnline("KEY"));
  }

  @Test
  void stateRoundTripsAndClearRemovesBothKeys() {
    service.saveState("KEY", "{\"stations\":[]}");
    assertEquals(Optional.of("{\"stations\":[]}"), service.state("KEY"));

    service.clear("KEY");

    assertTrue(service.state("KEY").isEmpty());
    assertFalse(service.isOnline("KEY"));
  }
}
