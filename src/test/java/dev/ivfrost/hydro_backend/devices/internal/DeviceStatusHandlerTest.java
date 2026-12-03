package dev.ivfrost.hydro_backend.devices.internal;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;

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
  @Mock private SensorService sensorService;
  @Mock private DeviceService deviceService;
  @Mock private ApplicationEventPublisher publisher;

  private DeviceStatusHandler handler;

  @BeforeEach
  void setUp() {
    handler = new DeviceStatusHandler(
        new ObjectMapper(), publisher, presence, sensorService, deviceService);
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
  void unsupportedStatusVersionWritesNothing() {
    handler.onStatusMessage("{\"deviceKey\":\"KEY\",\"v\":2,\"stations\":[]}");

    verifyNoInteractions(presence);
  }

  @Test
  void messageWithoutDeviceKeyWritesNothing() {
    handler.onStatusMessage("{\"presence\":\"online\"}");

    verifyNoInteractions(presence);
    verifyNoInteractions(publisher);
  }

  @Test
  void sensorReadingGoesToTheSensorService() {
    handler.onStatusMessage(
        "{\"deviceKey\":\"KEY\",\"node\":4660,\"moisture_mv\":1500,"
            + "\"moisture_pct\":50,\"seq\":1,\"boot\":7,\"ts\":1764600000}");

    verify(sensorService).recordReading(eq("KEY"), any());
    verifyNoInteractions(presence);
  }

  @Test
  void nodeWithoutReadingIsNotTreatedAsASensor() {
    handler.onStatusMessage("{\"deviceKey\":\"KEY\",\"node\":4660}");

    verifyNoInteractions(sensorService);
    verifyNoInteractions(presence);
  }

  @Test
  void legacyPinConfigIsIgnored() {
    handler.onStatusMessage(
        "{\"deviceKey\":\"KEY\",\"event\":\"pin_config\",\"pins\":[]}");

    verifyNoInteractions(presence);
    verifyNoInteractions(publisher);
  }
}
