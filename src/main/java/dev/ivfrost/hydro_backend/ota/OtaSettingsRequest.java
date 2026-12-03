package dev.ivfrost.hydro_backend.ota;

import jakarta.validation.constraints.NotNull;

public record OtaSettingsRequest(@NotNull Boolean autoUpdate) {}
