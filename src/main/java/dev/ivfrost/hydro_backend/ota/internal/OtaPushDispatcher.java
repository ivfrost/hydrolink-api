package dev.ivfrost.hydro_backend.ota.internal;

import dev.ivfrost.hydro_backend.config.CommandGateway;
import dev.ivfrost.hydro_backend.devices.DeviceOtaInfo;
import dev.ivfrost.hydro_backend.devices.OtaDeviceProvider;
import dev.ivfrost.hydro_backend.ota.OtaException;
import dev.ivfrost.hydro_backend.storage.OtaUpdateRecord;
import dev.ivfrost.hydro_backend.storage.OtaUpdateService;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import tools.jackson.databind.ObjectMapper;

@Slf4j
@Component
@RequiredArgsConstructor
public class OtaPushDispatcher {

  public enum InstallCause {
    OWNER,
    FORCE,
    AUTO,
    RETRY
  }

  private final OtaPushRepository pushes;
  private final OtaPushDeviceRepository pushDevices;
  private final OtaUpdateService otaUpdateService;
  private final OtaDeviceProvider devices;
  private final CommandGateway commandGateway;
  private final ObjectMapper objectMapper;

  @Transactional(propagation = Propagation.REQUIRES_NEW)
  @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
  public void onPushCreated(OtaPushCreatedEvent event) {
    OtaPush push = pushes.findById(event.pushId()).orElse(null);
    if (push == null) {
      return;
    }
    OtaUpdateRecord release = otaUpdateService.getById(push.getOtaUpdateId()).orElse(null);
    if (release == null) {
      log.warn("Push {} has no release row", push.getId());
      return;
    }
    List<OtaPushDevice> rows = pushDevices.findByPushIdOrderByIdAsc(push.getId());

    if (push.isForceInstall()) {
      rows.forEach(row -> dispatchInstall(row.getId(), InstallCause.FORCE));
      return;
    }
    rows.stream()
        .filter(row -> row.getState() == OtaPushDeviceState.PENDING)
        .forEach(row -> announceAvailable(row, release));
  }

  @Transactional
  public void dispatchInstall(long rowId, InstallCause cause) {
    OtaPushDevice row = pushDevices.findById(rowId).orElse(null);
    if (row == null || row.getState().isTerminal()) {
      return;
    }
    OtaPush push = pushes.findById(row.getPushId()).orElse(null);
    if (push == null) {
      return;
    }
    OtaUpdateRecord release = otaUpdateService.getById(push.getOtaUpdateId()).orElse(null);
    if (release == null) {
      markFailed(row, "release missing");
      return;
    }
    Optional<DeviceOtaInfo> found = devices.findByKey(row.getDeviceKey());
    if (found.isEmpty()) {
      markFailed(row, "device missing");
      return;
    }
    DeviceOtaInfo device = found.get();
    if (!release.sku().equals(device.sku())) {
      if (cause == InstallCause.OWNER) {
        throw OtaException.skuMismatch(device.key());
      }
      markFailed(row, "sku mismatch");
      return;
    }
    if (release.version().equals(device.firmware())) {
      markApplied(row);
      return;
    }
    if (!devices.isOnline(device.key())) {
      if (cause == InstallCause.OWNER) {
        throw OtaException.deviceOffline(device.key());
      }
      if (cause == InstallCause.FORCE) {
        markFailed(row, "device offline");
      }
      // AUTO and RETRY leave the row for the next sweep.
      return;
    }

    String url = otaUpdateService.generatePresignedUrl(release.objectKey());
    commandGateway.publishAnnounce(device.key(), announceInstall(release, url), false);

    row.setState(OtaPushDeviceState.INSTALL_REQUESTED);
    row.setAttempt(row.getAttempt() + 1);
    row.setLastDispatchedAt(Instant.now());
    pushDevices.save(row);
  }

  private void announceAvailable(OtaPushDevice row, OtaUpdateRecord release) {
    commandGateway.publishAnnounce(row.getDeviceKey(), announceAvailableJson(release), true);
  }

  private String announceAvailableJson(OtaUpdateRecord release) {
    Map<String, Object> body = baseAnnounce(release);
    body.put("state", "available");
    return write(body);
  }

  private String announceInstall(OtaUpdateRecord release, String url) {
    Map<String, Object> body = baseAnnounce(release);
    body.put("state", "install");
    body.put("binUrl", url);
    return write(body);
  }

  private Map<String, Object> baseAnnounce(OtaUpdateRecord release) {
    Map<String, Object> body = new LinkedHashMap<>();
    body.put("action", "OTAUpdate");
    body.put("sku", release.sku());
    body.put("version", release.version());
    body.put("sha256", release.sha256());
    body.put("sizeBytes", release.sizeBytes());
    return body;
  }

  private String write(Map<String, Object> body) {
    try {
      return objectMapper.writeValueAsString(body);
    } catch (Exception e) {
      throw new IllegalStateException("Could not build OTA announce", e);
    }
  }

  private void markApplied(OtaPushDevice row) {
    row.setState(OtaPushDeviceState.APPLIED);
    row.setCompletedAt(Instant.now());
    pushDevices.save(row);
  }

  private void markFailed(OtaPushDevice row, String reason) {
    row.setState(OtaPushDeviceState.FAILED);
    row.setReason(reason);
    row.setCompletedAt(Instant.now());
    pushDevices.save(row);
  }
}
