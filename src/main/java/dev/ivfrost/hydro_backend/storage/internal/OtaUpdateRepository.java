package dev.ivfrost.hydro_backend.storage.internal;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface OtaUpdateRepository extends JpaRepository<OtaUpdate, Long> {

  boolean existsBySkuAndVersion(String sku, String version);

  List<OtaUpdate> findBySkuOrderByCreatedAtDesc(String sku);

  List<OtaUpdate> findAllByOrderByCreatedAtDesc();

  @Query(value = "SELECT EXISTS(SELECT 1 FROM device_skus WHERE code = :sku)",
      nativeQuery = true)
  boolean skuExists(String sku);
}
