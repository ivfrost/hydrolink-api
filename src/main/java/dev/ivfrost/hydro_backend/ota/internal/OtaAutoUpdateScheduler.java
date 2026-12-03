package dev.ivfrost.hydro_backend.ota.internal;

import dev.ivfrost.hydro_backend.devices.DeviceOtaInfo;
import dev.ivfrost.hydro_backend.devices.OtaDeviceProvider;
import dev.ivfrost.hydro_backend.schedules.ScheduleEndProvider;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Component
@RequiredArgsConstructor
public class OtaAutoUpdateScheduler {

  private static final long SWEEP_MS = 5 * 60 * 1000L;
  private static final long GRACE_MINUTES = 10;
  private static final long RETRY_AFTER_MINUTES = 30;

  private final OtaPushDeviceRepository pushDevices;
  private final OtaDeviceProvider devices;
  private final ScheduleEndProvider scheduleEnds;
  private final OtaPushDispatcher dispatcher;
  private final Clock clock;

  @Scheduled(fixedDelay = SWEEP_MS, initialDelay = 60_000L)
  @Transactional
  public void sweep() {
    for (OtaPushDevice row : pushDevices.findByState(OtaPushDeviceState.PENDING)) {
      Optional<DeviceOtaInfo> found = devices.findByKey(row.getDeviceKey());
      if (found.isEmpty() || !found.get().autoUpdate()) {
        continue;
      }
      DeviceOtaInfo device = found.get();
      if (!devices.isOnline(device.key()) || devices.isRelayRunning(device.key())) {
        continue;
      }
      if (!eligible(device.key())) {
        continue;
      }
      dispatcher.dispatchInstall(row.getId(), OtaPushDispatcher.InstallCause.AUTO);
    }

    Instant cutoff = Instant.now(clock).minusSeconds(RETRY_AFTER_MINUTES * 60);
    List<OtaPushDevice> stale = pushDevices.findByStateAndLastDispatchedAtBefore(
        OtaPushDeviceState.INSTALL_REQUESTED, cutoff);
    for (OtaPushDevice row : stale) {
      if (devices.findByKey(row.getDeviceKey())
          .map(device -> devices.isOnline(device.key()))
          .orElse(false)) {
        dispatcher.dispatchInstall(row.getId(), OtaPushDispatcher.InstallCause.RETRY);
      }
    }
  }

  private boolean eligible(String deviceKey) {
    LocalTime now = LocalTime.now(clock);
    Optional<LocalTime> end = scheduleEnds.lastWindowEnd(deviceKey, LocalDate.now(clock));
    if (end.isEmpty()) {
      return true;
    }
    return now.isAfter(end.get().plusMinutes(GRACE_MINUTES));
  }
}
