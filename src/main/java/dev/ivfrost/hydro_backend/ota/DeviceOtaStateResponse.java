package dev.ivfrost.hydro_backend.ota;

public record DeviceOtaStateResponse(
    String deviceKey,
    String firmware,
    boolean autoUpdate,
    OtaPushDeviceResponse current
) {}
