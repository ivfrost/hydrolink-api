package dev.ivfrost.hydro_backend.devices;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;

public record StationUpdateRequest(
    @Size(max = 64) @Schema(description = "Station name", example = "Tomatoes") String name,
    @Size(max = 255) @Schema(description = "Station description", example = "Drip line")
        String description,
    @Size(max = 2048) @Schema(description = "Station image URL") String imageUrl) {}
