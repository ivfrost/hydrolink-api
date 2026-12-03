package dev.ivfrost.hydro_backend.ota.internal;

import dev.ivfrost.hydro_backend.devices.DeviceOtaStatusEvent;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;

@Slf4j
@Component
@RequiredArgsConstructor
public class OtaStatusListener {

  private final OtaPushDeviceRepository pushDevices;

  @EventListener
  @Transactional
  public void onStatus(DeviceOtaStatusEvent event) {
    JsonNode ota = event.ota();
    OtaPushDevice row = pushDevices.findTopByDeviceKeyOrderByIdDesc(event.deviceKey())
        .orElse(null);
    if (row == null) {
      return;
    }

    String state = ota.path("state").asString();
    String to = ota.path("to").asString();
    if (!to.isBlank() && !to.equals(row.getTargetVersion())) {
      return;
    }
    if (row.getState().isTerminal() && !"failed".equals(state)) {
      return;
    }

    switch (state) {
      case "downloading" -> row.setState(OtaPushDeviceState.DOWNLOADING);
      case "verifying" -> row.setState(OtaPushDeviceState.VERIFYING);
      case "applied" -> {
        row.setState(OtaPushDeviceState.APPLIED);
        row.setCompletedAt(Instant.now());
      }
      case "failed" -> {
        row.setState(OtaPushDeviceState.FAILED);
        row.setReason(truncate(ota.path("reason").asString()));
        row.setCompletedAt(Instant.now());
      }
      default -> {
        return;
      }
    }

    pushDevices.save(row);
  }

  private static String truncate(String reason) {
    if (reason == null || reason.isBlank()) {
      return null;
    }
    return reason.length() > 512 ? reason.substring(0, 512) : reason;
  }
}
