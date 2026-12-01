package dev.ivfrost.hydro_backend.devices.internal;

import dev.ivfrost.hydro_backend.devices.DeviceMapper;
import dev.ivfrost.hydro_backend.devices.SensorResponse;
import dev.ivfrost.hydro_backend.devices.SensorUpdateRequest;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;

@Slf4j
@Service
@RequiredArgsConstructor
public class SensorService {

  private static final int MAX_NODES = 16;

  private final DeviceService deviceService;
  private final DeviceMapper deviceMapper;
  private final SensorRepository sensorRepository;

  @Transactional(readOnly = true)
  public List<SensorResponse> getSensors(String deviceKey, String userSub) {
    deviceService.assertOwnership(deviceKey, userSub);
    Long deviceId = deviceService.getDeviceByKey(deviceKey).getId();
    return sensorRepository.findByDevice_IdOrderByNodeIdAsc(deviceId).stream()
        .map(deviceMapper::sensorToSensorResponse)
        .toList();
  }

  @Transactional
  public SensorResponse updateSensor(
      String deviceKey, Integer nodeId, String userSub, SensorUpdateRequest req) {
    deviceService.assertOwnership(deviceKey, userSub);
    Device device = deviceService.getDeviceByKey(deviceKey);
    Sensor sensor =
        sensorRepository
            .findByDevice_IdAndNodeId(device.getId(), nodeId)
            .orElseGet(() -> Sensor.builder().device(device).nodeId(nodeId).build());
    sensor.setName(req.name());
    return deviceMapper.sensorToSensorResponse(sensorRepository.save(sensor));
  }

  @Transactional
  public void recordReading(String deviceKey, JsonNode root) {
    int version = root.path("v").asInt(0);
    int nodeId = root.path("node").asInt(-1);
    if (version != 1 || nodeId < 0 || nodeId > 0xFFFF) {
      log.warn("Dropping invalid sensor reading for {}", deviceKey);
      return;
    }
    Device device = deviceService.getDeviceByKey(deviceKey);

    Optional<Sensor> existing = sensorRepository.findByDevice_IdAndNodeId(device.getId(), nodeId);
    if (existing.isEmpty()
        && sensorRepository.findByDevice_IdOrderByNodeIdAsc(device.getId()).size() >= MAX_NODES) {
      log.warn("Sensor cap reached for {}", deviceKey);
      return;
    }

    Sensor sensor =
        existing.orElseGet(() -> Sensor.builder().device(device).nodeId(nodeId).build());

    int boot = root.path("boot").asInt(0);
    long seq = root.path("seq").asLong(0);
    // HTTP readings carry no boot id and their seq restarts on power loss; a
    // same-boot comparison would reject every reading after a reset.
    if (boot != 0
        && sensor.getLastBoot() != null
        && sensor.getLastBoot() == boot
        && sensor.getLastSeq() != null
        && seq <= sensor.getLastSeq()) {
      return;
    }

    sensor.setLastBoot(boot);
    sensor.setLastSeq(seq);
    sensor.setLastMoistureMv(nullableInt(root, "moisture_mv"));
    sensor.setLastMoisturePct(nullableInt(root, "moisture_pct"));
    sensor.setLastBatteryMv(nullableInt(root, "battery_mv"));
    sensor.setLastRssi(nullableInt(root, "rssi"));
    sensor.setLastSnr(root.hasNonNull("snr") ? root.get("snr").asDouble() : null);
    sensor.setLastFlags(nullableInt(root, "flags"));
    sensor.setLastReadingAt(instantOf(root.path("ts").asLong(0)));
    sensorRepository.save(sensor);
  }

  private static Integer nullableInt(JsonNode root, String field) {
    if (!root.hasNonNull(field)) {
      return null;
    }
    int value = root.get(field).asInt();
    return value == 0xFF ? null : value;
  }

  private static Instant instantOf(long epochSeconds) {
    return epochSeconds > 1700000000L ? Instant.ofEpochSecond(epochSeconds) : Instant.now();
  }
}
