package dev.ivfrost.hydro_backend.devices;

import java.util.UUID;

public record DeviceOtaInfo(
    long id,
    String key,
    String sku,
    String firmware,
    UUID userId,
    boolean autoUpdate
) {}
