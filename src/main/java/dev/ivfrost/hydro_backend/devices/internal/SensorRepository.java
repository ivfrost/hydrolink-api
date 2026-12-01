package dev.ivfrost.hydro_backend.devices.internal;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SensorRepository extends JpaRepository<Sensor, Long> {

  List<Sensor> findByDevice_IdOrderByNodeIdAsc(Long deviceId);

  Optional<Sensor> findByDevice_IdAndNodeId(Long deviceId, Integer nodeId);
}
