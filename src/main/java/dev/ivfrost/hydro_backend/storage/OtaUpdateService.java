package dev.ivfrost.hydro_backend.storage;

import java.util.List;
import java.util.Optional;

/**
 * Public API of the storage module for the firmware release catalog and presigned downloads.
 */
public interface OtaUpdateService {

  /**
   * Persists a newly uploaded firmware release.
   *
   * @param sku     hardware SKU of the firmware
   * @param version the published firmware version
   * @param upload  the upload result produced by the storage service
   *
   * @return the persisted release
   */
  OtaUpdateRecord recordFirmwareUpload(String sku, String version, UploadResponse upload);

  Optional<OtaUpdateRecord> getById(long id);

  List<OtaReleaseResponse> listReleases(String sku);

  /**
   * Rejects unknown SKUs and duplicate SKU+version pairs.
   */
  void assertPublishable(String sku, String version);

  /**
   * Mints a fresh presigned GET URL for the stored object.
   */
  String generatePresignedUrl(String objectKey);
}
