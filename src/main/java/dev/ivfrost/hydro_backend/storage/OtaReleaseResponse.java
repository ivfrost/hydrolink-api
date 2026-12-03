package dev.ivfrost.hydro_backend.storage;

import java.time.Instant;

public record OtaReleaseResponse(
    long id,
    String sku,
    String version,
    String objectKey,
    String sha256,
    long sizeBytes,
    boolean forceInstall,
    Instant createdAt
) {}
