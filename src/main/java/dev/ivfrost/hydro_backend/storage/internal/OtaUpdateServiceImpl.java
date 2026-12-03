package dev.ivfrost.hydro_backend.storage.internal;

import dev.ivfrost.hydro_backend.storage.InvalidFirmwareException;
import dev.ivfrost.hydro_backend.storage.OtaReleaseResponse;
import dev.ivfrost.hydro_backend.storage.OtaUpdateRecord;
import dev.ivfrost.hydro_backend.storage.OtaUpdateService;
import dev.ivfrost.hydro_backend.storage.UploadResponse;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class OtaUpdateServiceImpl implements OtaUpdateService {

  private final OtaUpdateRepository otaUpdateRepository;
  private final StorageService storageService;

  @Override
  @Transactional
  public OtaUpdateRecord recordFirmwareUpload(String sku, String version, UploadResponse upload) {
    try {
      OtaUpdate saved = otaUpdateRepository.save(OtaUpdate.builder()
          .version(version)
          .sku(sku)
          .objectKey(upload.objectKey())
          .sha256(upload.sha256())
          .sizeBytes(upload.sizeBytes())
          .forceInstall(false)
          .build());
      return toRecord(saved);
    } catch (DataIntegrityViolationException e) {
      throw InvalidFirmwareException.duplicate(sku, version);
    }
  }

  @Override
  public Optional<OtaUpdateRecord> getById(long id) {
    return otaUpdateRepository.findById(id).map(this::toRecord);
  }

  @Override
  public List<OtaReleaseResponse> listReleases(String sku) {
    List<OtaUpdate> rows = (sku == null || sku.isBlank())
        ? otaUpdateRepository.findAllByOrderByCreatedAtDesc()
        : otaUpdateRepository.findBySkuOrderByCreatedAtDesc(sku);
    return rows.stream()
        .map(update -> new OtaReleaseResponse(
            update.getId(), update.getSku(), update.getVersion(), update.getObjectKey(),
            update.getSha256(), update.getSizeBytes(), update.isForceInstall(),
            update.getCreatedAt()))
        .toList();
  }

  @Override
  public void assertPublishable(String sku, String version) {
    if (!otaUpdateRepository.skuExists(sku)) {
      throw InvalidFirmwareException.unknownSku(sku);
    }
    if (otaUpdateRepository.existsBySkuAndVersion(sku, version)) {
      throw InvalidFirmwareException.duplicate(sku, version);
    }
  }

  @Override
  public String generatePresignedUrl(String objectKey) {
    return storageService.generatePresignedUrl(objectKey);
  }

  private OtaUpdateRecord toRecord(OtaUpdate update) {
    return new OtaUpdateRecord(
        update.getId(),
        update.getVersion(),
        update.getSku(),
        update.getObjectKey(),
        update.getSha256(),
        update.getSizeBytes(),
        update.isForceInstall(),
        update.getCreatedAt());
  }
}
