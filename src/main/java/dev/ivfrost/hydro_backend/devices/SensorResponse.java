package dev.ivfrost.hydro_backend.devices;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import lombok.Builder;

@Builder
public record SensorResponse(
    @NotNull Long id,
    @NotNull Integer nodeId,
    String name,
    Integer moistureMv,
    Integer moisturePct,
    Integer batteryMv,
    Integer rssi,
    Double snr,
    Integer flags,
    Instant lastReadingAt) {}
