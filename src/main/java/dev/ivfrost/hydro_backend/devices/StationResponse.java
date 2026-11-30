package dev.ivfrost.hydro_backend.devices;

import jakarta.validation.constraints.NotNull;
import lombok.Builder;

@Builder
public record StationResponse(
    @NotNull Long id,
    @NotNull Integer stationIdx,
    String name,
    String description,
    String imageUrl) {}
