package dev.ivfrost.hydro_backend.ota;

import java.time.Instant;
import lombok.Builder;

@Builder
public record OtaPushDeviceResponse(
    String deviceKey,
    Long deviceId,
    String state,
    String fromVersion,
    String targetVersion,
    String reason,
    int attempt,
    Instant lastDispatchedAt,
    Instant completedAt,
    Instant updatedAt
) {}
