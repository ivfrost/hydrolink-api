package dev.ivfrost.hydro_backend.ota.internal;

import dev.ivfrost.hydro_backend.devices.DeviceOtaInfo;
import dev.ivfrost.hydro_backend.devices.OtaDeviceProvider;
import dev.ivfrost.hydro_backend.ota.CreateOtaPushRequest;
import dev.ivfrost.hydro_backend.ota.DeviceOtaStateResponse;
import dev.ivfrost.hydro_backend.ota.OtaException;
import dev.ivfrost.hydro_backend.ota.OtaPushDeviceResponse;
import dev.ivfrost.hydro_backend.ota.OtaPushResponse;
import dev.ivfrost.hydro_backend.ota.OtaPushTargetType;
import dev.ivfrost.hydro_backend.ota.OtaSettingsRequest;
import dev.ivfrost.hydro_backend.storage.OtaUpdateRecord;
import dev.ivfrost.hydro_backend.storage.OtaUpdateService;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class OtaPushService {

  private final OtaPushRepository pushes;
  private final OtaPushDeviceRepository pushDevices;
  private final OtaUpdateService otaUpdateService;
  private final OtaDeviceProvider devices;
  private final OtaPushDispatcher dispatcher;
  private final ApplicationEventPublisher events;

  @Transactional
  public Long createPush(CreateOtaPushRequest req, UUID adminId) {
    OtaUpdateRecord release =
        otaUpdateService.getById(req.releaseId())
            .orElseThrow(() -> OtaException.releaseNotFound(req.releaseId()));

    List<DeviceOtaInfo> targets;
    if (req.targetType() == OtaPushTargetType.USER) {
      if (req.userId() == null) {
        throw new OtaException(HttpStatus.BAD_REQUEST,
            dev.ivfrost.hydro_backend.config.ErrorCodes.OTA_PUSH_TARGET_EMPTY,
            "userId is required for a USER target.");
      }
      targets = devices.findByUserIdAndSku(req.userId(), release.sku());
    } else {
      targets = devices.findBySku(release.sku());
    }
    if (targets.isEmpty()) {
      throw OtaException.targetEmpty();
    }

    OtaPush push = pushes.save(OtaPush.builder()
        .otaUpdateId(release.id())
        .targetType(req.targetType())
        .targetUserId(req.userId())
        .forceInstall(req.force())
        .createdBy(adminId)
        .build());

    Instant now = Instant.now();
    for (DeviceOtaInfo device : targets) {
      if (!release.sku().equals(device.sku())) {
        throw OtaException.skuMismatch(device.key());
      }
      pushDevices.findByDeviceKeyAndState(device.key(), OtaPushDeviceState.PENDING)
          .forEach(old -> {
            old.setState(OtaPushDeviceState.SUPERSEDED);
            old.setCompletedAt(now);
            pushDevices.save(old);
          });
      boolean current = release.version().equals(device.firmware());
      pushDevices.save(OtaPushDevice.builder()
          .pushId(push.getId())
          .deviceId(device.id())
          .deviceKey(device.key())
          .state(current ? OtaPushDeviceState.SKIPPED : OtaPushDeviceState.PENDING)
          .fromVersion(device.firmware())
          .targetVersion(release.version())
          .completedAt(current ? now : null)
          .build());
    }

    events.publishEvent(new OtaPushCreatedEvent(push.getId()));
    return push.getId();
  }

  @Transactional(readOnly = true)
  public OtaPushResponse getPush(Long pushId) {
    OtaPush push = pushes.findById(pushId)
        .orElseThrow(() -> OtaException.pushNotFound(pushId));
    OtaUpdateRecord release = otaUpdateService.getById(push.getOtaUpdateId())
        .orElseThrow(() -> OtaException.releaseNotFound(push.getOtaUpdateId()));
    List<OtaPushDeviceResponse> rows = pushDevices.findByPushIdOrderByIdAsc(pushId).stream()
        .map(OtaPushService::toDeviceResponse)
        .toList();
    return toResponse(push, release, rows, true);
  }

  @Transactional(readOnly = true)
  public Page<OtaPushResponse> listPushes(Pageable pageable) {
    return pushes.findAllByOrderByCreatedAtDesc(pageable).map(push -> {
      OtaUpdateRecord release = otaUpdateService.getById(push.getOtaUpdateId()).orElse(null);
      List<OtaPushDeviceResponse> rows =
          pushDevices.findByPushIdOrderByIdAsc(push.getId()).stream()
              .map(OtaPushService::toDeviceResponse)
              .toList();
      return toResponse(push, release, rows, false);
    });
  }

  @Transactional
  public void installForOwner(String deviceKey, String userSub) {
    devices.assertOwnership(deviceKey, userSub);
    OtaPushDevice row = pushDevices.findTopByDeviceKeyOrderByIdDesc(deviceKey)
        .orElseThrow(() -> OtaException.notAvailable(deviceKey));
    if (row.getState() != OtaPushDeviceState.PENDING
        && row.getState() != OtaPushDeviceState.FAILED) {
      throw OtaException.notAvailable(deviceKey);
    }
    dispatcher.dispatchInstall(row.getId(), OtaPushDispatcher.InstallCause.OWNER);
  }

  @Transactional
  public DeviceOtaStateResponse updateAutoUpdate(
      String deviceKey, String userSub, OtaSettingsRequest request) {
    devices.assertOwnership(deviceKey, userSub);
    devices.setAutoUpdate(deviceKey, request.autoUpdate());
    return getDeviceState(deviceKey, userSub);
  }

  @Transactional(readOnly = true)
  public DeviceOtaStateResponse getDeviceState(String deviceKey, String userSub) {
    devices.assertOwnership(deviceKey, userSub);
    DeviceOtaInfo device = devices.findByKey(deviceKey)
        .orElseThrow(() -> OtaException.notAvailable(deviceKey));
    OtaPushDeviceResponse current = pushDevices.findTopByDeviceKeyOrderByIdDesc(deviceKey)
        .map(OtaPushService::toDeviceResponse)
        .orElse(null);
    return new DeviceOtaStateResponse(
        device.key(), device.firmware(), device.autoUpdate(), current);
  }

  private OtaPushResponse toResponse(
      OtaPush push,
      OtaUpdateRecord release,
      List<OtaPushDeviceResponse> rows,
      boolean includeDevices) {
    int total = rows == null ? 0 : rows.size();
    int pending = 0;
    int downloading = 0;
    int applied = 0;
    int failed = 0;
    int skipped = 0;
    if (rows != null) {
      for (OtaPushDeviceResponse row : rows) {
        switch (row.state()) {
          case "PENDING", "INSTALL_REQUESTED" -> pending++;
          case "DOWNLOADING", "VERIFYING" -> downloading++;
          case "APPLIED" -> applied++;
          case "FAILED" -> failed++;
          case "SKIPPED", "SUPERSEDED" -> skipped++;
          default -> {
          }
        }
      }
    }
    return new OtaPushResponse(
        push.getId(),
        push.getOtaUpdateId(),
        release == null ? null : release.sku(),
        release == null ? null : release.version(),
        push.getTargetType(),
        push.getTargetUserId(),
        push.isForceInstall(),
        push.getCreatedBy(),
        push.getCreatedAt(),
        total, pending, downloading, applied, failed, skipped,
        includeDevices ? rows : null);
  }

  static OtaPushDeviceResponse toDeviceResponse(OtaPushDevice row) {
    return OtaPushDeviceResponse.builder()
        .deviceKey(row.getDeviceKey())
        .deviceId(row.getDeviceId())
        .state(row.getState().name())
        .fromVersion(row.getFromVersion())
        .targetVersion(row.getTargetVersion())
        .reason(row.getReason())
        .attempt(row.getAttempt())
        .lastDispatchedAt(row.getLastDispatchedAt())
        .completedAt(row.getCompletedAt())
        .updatedAt(row.getUpdatedAt())
        .build();
  }
}
