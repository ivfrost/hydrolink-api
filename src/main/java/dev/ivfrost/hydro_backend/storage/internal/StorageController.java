package dev.ivfrost.hydro_backend.storage.internal;

import dev.ivfrost.hydro_backend.common.ApiResponse;
import dev.ivfrost.hydro_backend.storage.DownloadedFile;
import dev.ivfrost.hydro_backend.storage.EmptyFileException;
import dev.ivfrost.hydro_backend.storage.FileUploadException;
import dev.ivfrost.hydro_backend.storage.FirmwareImage;
import dev.ivfrost.hydro_backend.storage.OtaReleaseResponse;
import dev.ivfrost.hydro_backend.storage.OtaUpdateRecord;
import dev.ivfrost.hydro_backend.storage.OtaUpdateService;
import dev.ivfrost.hydro_backend.users.AuthenticatedUser;
import dev.ivfrost.hydro_backend.storage.UploadResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.InputStreamResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@Slf4j
@Tag(name = "Storage Module", description = "Endpoints for file storage operations")
@AllArgsConstructor
@RestController
@Validated
@RequestMapping("/v1")
public class StorageController {

  private final StorageService storageService;
  private final OtaUpdateService otaUpdateService;
  private final FileAccessService fileAccessService;

  @PreAuthorize("hasRole('ADMIN')")
  @PostMapping(path = "/storage/firmware/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  public ResponseEntity<ApiResponse<OtaReleaseResponse>> uploadFirmwareFile(
      @Parameter(description = "Binary file stream sent from client app", schema = @Schema(type = "string", format = "binary"))
      @RequestPart("file") MultipartFile file,
      @Parameter(description = "Hardware SKU of the firmware being uploaded", example = "HELTEC-ESP32S3-LORA-V4-16M-8R")
      @RequestParam("sku") @NotBlank String sku,
      @Parameter(description = "Version of the firmware being uploaded", example = "0.2.0")
      @RequestParam("version") @NotBlank @Size(max = 32) String version) {

    otaUpdateService.assertPublishable(sku, version);

    byte[] image;
    try {
      image = file.getBytes();
    } catch (java.io.IOException e) {
      throw new FileUploadException("Failed to read incoming file stream", e);
    }
    FirmwareImage.Info info = FirmwareImage.read(image)
        .orElseThrow(dev.ivfrost.hydro_backend.storage.InvalidFirmwareException::invalidImage);
    if (!version.equals(info.version())) {
      throw dev.ivfrost.hydro_backend.storage.InvalidFirmwareException
          .versionMismatch(version, info.version());
    }

    UploadResponse upload = storageService.uploadFirmwareFile(file, sku, version);
    OtaUpdateRecord release = otaUpdateService.recordFirmwareUpload(sku, version, upload);

    return ResponseEntity.ok(
        ApiResponse.success(
            HttpStatus.OK,
            "Firmware file uploaded successfully for " + sku + " version " + version,
            new OtaReleaseResponse(
                release.id(), release.sku(), release.version(), release.objectKey(),
                release.sha256(), release.sizeBytes(), release.forceInstall(),
                release.createdAt())
        )
    );
  }

  @Operation(
      summary = "Upload a file for a specific user",
      description = "Uploads a file to storage in the user's isolated folder using multipart form data."
  )
  @PostMapping(path = "/storage/users/{userId}/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  public ResponseEntity<ApiResponse<UploadResponse>> uploadFileForUser(
      @Parameter(description = "Binary file stream sent from client app", schema = @Schema(type = "string", format = "binary"))
      @RequestPart("file") MultipartFile file,
      @Parameter(description = "ID of the user to associate the uploaded file with")
      @PathVariable UUID userId) {

    return handleUpload(
        file,
        String.format("users/%s", userId),
        "File uploaded successfully for user " + userId
    );
  }

  @Operation(
      summary = "Upload a file for a specific area (authenticated users only)",
      description = "Uploads a file directly to storage for a specific area using multipart form data."
  )
  @PreAuthorize("isAuthenticated()")
  @PostMapping(path = "/storage/areas/{areaId}/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  public ResponseEntity<ApiResponse<UploadResponse>> uploadFileForArea(
      @Parameter(description = "Binary file stream sent from client app", schema = @Schema(type = "string", format = "binary"))
      @RequestPart("file") MultipartFile file,
      @Parameter(description = "ID of the area to associate the uploaded file with", example = "101")
      @PathVariable @Positive Long areaId) {

    return handleUpload(
        file,
        String.format("areas/%d", areaId),
        "File uploaded successfully for area " + areaId
    );
  }

  @Operation(
      summary = "Upload a file for a specific station in an area",
      description = "Uploads a file directly to storage for a specific station within an area using multipart form data."
  )
  @PostMapping(path = "/storage/areas/{areaId}/stations/{stationId}/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  public ResponseEntity<ApiResponse<UploadResponse>> uploadFileForStation(
      @Parameter(description = "Binary file stream sent from client app", schema = @Schema(type = "string", format = "binary"))
      @RequestPart("file") MultipartFile file,
      @Parameter(description = "ID of the area to associate the uploaded file with", example = "101")
      @PathVariable @Positive Long areaId,
      @Parameter(description = "ID of the station to associate the uploaded file with. Station ids are zero-based.", example = "0")
      @PathVariable @PositiveOrZero Long stationId) {

    return handleUpload(
        file,
        String.format("areas/%d/stations/%d", areaId, stationId),
        String.format("File uploaded successfully for area %d and station %d", areaId, stationId)
    );
  }

  @PreAuthorize("isAuthenticated()")
  @Operation(
      summary = "Stream / Download a file",
      description = "Fetches a file from private storage using its key and streams it directly to the client."
  )
  @GetMapping("/storage/files")
  public ResponseEntity<Resource> getFile(
      @Parameter(description = "Storage key of the object to retrieve", example = "areas/3821/image.png")
      @RequestParam("key") @NotBlank String objectKey,
      @AuthenticationPrincipal AuthenticatedUser user) {

    fileAccessService.assertCanRead(user, objectKey);
    log.debug("Received request to retrieve file key: {}", objectKey);

    DownloadedFile file = storageService.downloadFile(objectKey);
    InputStreamResource resource = new InputStreamResource(file.inputStream());

    String displayFilename = objectKey.contains("_")
        ? objectKey.substring(objectKey.lastIndexOf('_') + 1)
        : "file";

    String contentDisposition = String.format("inline; filename=\"%s\"", displayFilename);

    return ResponseEntity.ok()
        .header(HttpHeaders.CONTENT_DISPOSITION, contentDisposition)
        .contentType(MediaType.parseMediaType(file.contentType()))
        .body(resource);
  }

  // ======= HELPER METHOD =======

  private ResponseEntity<ApiResponse<UploadResponse>> handleUpload(
      MultipartFile file,
      String folderPrefix,
      String successMessage) {

    log.debug("Received file upload request for path '{}': {}", folderPrefix, file != null ? file.getOriginalFilename() : "null");

    if (file == null || file.isEmpty()) {
      throw new EmptyFileException("Cannot upload an empty file");
    }

    UploadResponse uploadResponse = storageService.uploadFile(file, folderPrefix);

    return ResponseEntity.ok(
        ApiResponse.success(
            HttpStatus.OK,
            successMessage,
            uploadResponse
        )
    );
  }
}