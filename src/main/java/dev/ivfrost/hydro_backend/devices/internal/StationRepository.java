package dev.ivfrost.hydro_backend.devices.internal;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StationRepository extends JpaRepository<Station, Long> {

  List<Station> findByDevice_IdOrderByStationIdxAsc(Long deviceId);

  Optional<Station> findByDevice_IdAndStationIdx(Long deviceId, Integer stationIdx);
}
