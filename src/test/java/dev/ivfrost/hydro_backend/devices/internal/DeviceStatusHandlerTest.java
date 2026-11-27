package dev.ivfrost.hydro_backend.devices.internal;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;

import dev.ivfrost.hydro_backend.devices.PinConfigEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import tools.jackson.databind.ObjectMapper;

@ExtendWith(MockitoExtension.class)
class DeviceStatusHandlerTest {

  @Mock private PresenceService presence;
  @Mock private ApplicationEventPublisher publisher;

  private DeviceStatusHandler handler;

  @BeforeEach
  void setUp() {
    handler = new DeviceStatusHandler(new ObjectMapper(), publisher, presence);
  }

  @Test
  void onlinePresenceMarksTheDeviceOnline() {
    handler.onStatusMessage("{\"deviceKey\":\"KEY\",\"presence\":\"online\"}");

    verify(presence).markOnline("KEY");
    verifyNoMoreInteractions(presence);
  }

  @Test
  void offlinePresenceMarksTheDeviceOffline() {
    handler.onStatusMessage("{\"deviceKey\":\"KEY\",\"presence\":\"offline\"}");

    verify(presence).markOffline("KEY");
    verifyNoMoreInteractions(presence);
  }

  @Test
  void snapshotStoresTheState() {
    String body = "{\"deviceKey\":\"KEY\",\"sku\":\"SKU\",\"stations\":[]}";

    handler.onStatusMessage(body);

    verify(presence).saveState("KEY", body);
    verifyNoMoreInteractions(presence);
  }

  @Test
  void messageWithoutDeviceKeyWritesNothing() {
    handler.onStatusMessage("{\"presence\":\"online\"}");

    verifyNoInteractions(presence);
    verifyNoInteractions(publisher);
  }

  @Test
  void pinConfigPublishesTheEvent() {
    handler.onStatusMessage(
        "{\"deviceKey\":\"KEY\",\"event\":\"pin_config\",\"pins\":[]}");

    verify(publisher).publishEvent(any(PinConfigEvent.class));
    verifyNoInteractions(presence);
  }
}
