package dev.ivfrost.hydro_backend.ota.internal;

import dev.ivfrost.hydro_backend.common.ApiResponse;
import dev.ivfrost.hydro_backend.ota.CreateOtaPushRequest;
import dev.ivfrost.hydro_backend.ota.DeviceOtaStateResponse;
import dev.ivfrost.hydro_backend.ota.OtaPushResponse;
import dev.ivfrost.hydro_backend.ota.OtaSettingsRequest;
import dev.ivfrost.hydro_backend.devices.DeviceSkuProvider;
import dev.ivfrost.hydro_backend.devices.SkuInfo;
import dev.ivfrost.hydro_backend.storage.OtaReleaseResponse;
import dev.ivfrost.hydro_backend.storage.OtaUpdateService;
import dev.ivfrost.hydro_backend.users.AuthenticatedUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "OTA", description = "Firmware releases and push operations")
@RestController
@RequiredArgsConstructor
@RequestMapping("/v1")
public class OtaController {

  private final OtaPushService pushService;
  private final OtaUpdateService otaUpdateService;
  private final DeviceSkuProvider deviceSkuProvider;

  @PreAuthorize("hasRole('ADMIN')")
  @Operation(summary = "List the hardware SKUs")
  @GetMapping("/ota/skus")
  public ResponseEntity<ApiResponse<List<SkuInfo>>> listSkus() {
    return ResponseEntity.ok(ApiResponse.success(
        HttpStatus.OK, "SKUs retrieved", deviceSkuProvider.listSkus()));
  }

  @PreAuthorize("hasRole('ADMIN')")
  @Operation(summary = "List firmware releases")
  @GetMapping("/ota/releases")
  public ResponseEntity<ApiResponse<List<OtaReleaseResponse>>> listReleases(
      @RequestParam(required = false) String sku) {
    return ResponseEntity.ok(ApiResponse.success(
        HttpStatus.OK, "Releases retrieved", otaUpdateService.listReleases(sku)));
  }

  @PreAuthorize("hasRole('ADMIN')")
  @Operation(summary = "Push a release to a SKU or a user")
  @PostMapping("/ota/pushes")
  public ResponseEntity<ApiResponse<OtaPushResponse>> createPush(
      @AuthenticationPrincipal AuthenticatedUser user,
      @Valid @RequestBody CreateOtaPushRequest request) {
    Long id = pushService.createPush(request, user.id());
    return ResponseEntity.status(HttpStatus.ACCEPTED).body(
        ApiResponse.success(HttpStatus.ACCEPTED, "Push created", pushService.getPush(id)));
  }

  @PreAuthorize("hasRole('ADMIN')")
  @Operation(summary = "List pushes")
  @GetMapping("/ota/pushes")
  public ResponseEntity<ApiResponse<Page<OtaPushResponse>>> listPushes(Pageable pageable) {
    return ResponseEntity.ok(ApiResponse.success(
        HttpStatus.OK, "Pushes retrieved", pushService.listPushes(pageable)));
  }

  @PreAuthorize("hasRole('ADMIN')")
  @Operation(summary = "Get one push with per-device state")
  @GetMapping("/ota/pushes/{pushId}")
  public ResponseEntity<ApiResponse<OtaPushResponse>> getPush(@PathVariable Long pushId) {
    return ResponseEntity.ok(ApiResponse.success(
        HttpStatus.OK, "Push retrieved", pushService.getPush(pushId)));
  }

  @Operation(summary = "Get the OTA state of a device")
  @GetMapping("/me/devices/{deviceKey}/ota")
  public ResponseEntity<ApiResponse<DeviceOtaStateResponse>> getDeviceOta(
      @PathVariable String deviceKey,
      @AuthenticationPrincipal AuthenticatedUser user) {
    return ResponseEntity.ok(ApiResponse.success(
        HttpStatus.OK, "OTA state retrieved",
        pushService.getDeviceState(deviceKey, user.sub())));
  }

  @Operation(summary = "Install the pending update on this device")
  @PostMapping("/me/devices/{deviceKey}/ota/install")
  public ResponseEntity<ApiResponse<DeviceOtaStateResponse>> install(
      @PathVariable String deviceKey,
      @AuthenticationPrincipal AuthenticatedUser user) {
    pushService.installForOwner(deviceKey, user.sub());
    return ResponseEntity.status(HttpStatus.ACCEPTED).body(
        ApiResponse.success(HttpStatus.ACCEPTED, "Install requested",
            pushService.getDeviceState(deviceKey, user.sub())));
  }

  @Operation(summary = "Change the auto-update preference")
  @PatchMapping("/me/devices/{deviceKey}/ota/settings")
  public ResponseEntity<ApiResponse<DeviceOtaStateResponse>> settings(
      @PathVariable String deviceKey,
      @AuthenticationPrincipal AuthenticatedUser user,
      @Valid @RequestBody OtaSettingsRequest request) {
    return ResponseEntity.ok(ApiResponse.success(
        HttpStatus.OK, "Settings saved",
        pushService.updateAutoUpdate(deviceKey, user.sub(), request)));
  }
}
