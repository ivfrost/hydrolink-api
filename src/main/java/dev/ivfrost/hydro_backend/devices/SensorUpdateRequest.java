package dev.ivfrost.hydro_backend.devices;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;

public record SensorUpdateRequest(
    @Size(max = 64) @Schema(description = "Sensor name", example = "Tomato bed") String name) {}
