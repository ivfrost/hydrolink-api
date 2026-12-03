package dev.ivfrost.hydro_backend.ota;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

@Schema(name = "CreateOtaPushRequest", description = "Push a stored release to devices")
public record CreateOtaPushRequest(
    @NotNull
    @Schema(description = "Release id from GET /v1/ota/releases", example = "42")
    Long releaseId,

    @NotNull
    @Schema(description = "Target kind", example = "SKU")
    OtaPushTargetType targetType,

    @Schema(description = "Target user id; required for USER", example = "c694a278-faa6-4d90-ac43-edf6728409d6")
    UUID userId,

    @Schema(description = "Install immediately instead of waiting for the owner", example = "false")
    boolean force
) {}
