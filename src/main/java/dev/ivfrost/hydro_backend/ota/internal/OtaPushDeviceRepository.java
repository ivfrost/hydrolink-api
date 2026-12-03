package dev.ivfrost.hydro_backend.ota.internal;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OtaPushDeviceRepository extends JpaRepository<OtaPushDevice, Long> {

  List<OtaPushDevice> findByPushIdOrderByIdAsc(Long pushId);

  Optional<OtaPushDevice> findTopByDeviceKeyOrderByIdDesc(String deviceKey);

  List<OtaPushDevice> findByDeviceKeyAndState(String deviceKey, OtaPushDeviceState state);

  List<OtaPushDevice> findByState(OtaPushDeviceState state);

  List<OtaPushDevice> findByStateAndLastDispatchedAtBefore(
      OtaPushDeviceState state, Instant cutoff);
}
