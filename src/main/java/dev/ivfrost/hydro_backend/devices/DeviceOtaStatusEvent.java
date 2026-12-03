package dev.ivfrost.hydro_backend.devices;

import tools.jackson.databind.JsonNode;

public record DeviceOtaStatusEvent(
    String deviceKey,
    String firmware,
    JsonNode ota
) {}
