package dev.ivfrost.hydro_backend.ota;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record OtaPushResponse(
    Long id,
    Long releaseId,
    String sku,
    String version,
    OtaPushTargetType targetType,
    UUID targetUserId,
    boolean force,
    UUID createdBy,
    Instant createdAt,
    int total,
    int pending,
    int downloading,
    int applied,
    int failed,
    int skipped,
    List<OtaPushDeviceResponse> devices
) {}
