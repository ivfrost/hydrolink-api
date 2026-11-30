package dev.ivfrost.hydro_backend.devices.internal;

import dev.ivfrost.hydro_backend.devices.DeviceMapper;
import dev.ivfrost.hydro_backend.devices.StationResponse;
import dev.ivfrost.hydro_backend.devices.StationUpdateRequest;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class StationService {

  private final DeviceService deviceService;
  private final DeviceMapper deviceMapper;
  private final StationRepository stationRepository;

  @Transactional(readOnly = true)
  public List<StationResponse> getStations(String deviceKey, String userSub) {
    deviceService.assertOwnership(deviceKey, userSub);
    Long deviceId = deviceService.getDeviceByKey(deviceKey).getId();
    return stationRepository.findByDevice_IdOrderByStationIdxAsc(deviceId).stream()
        .map(deviceMapper::stationToStationResponse)
        .toList();
  }

  @Transactional
  public StationResponse updateStation(
      String deviceKey,
      Integer stationIdx,
      String userSub,
      StationUpdateRequest request) {
    deviceService.assertOwnership(deviceKey, userSub);
    Device device = deviceService.getDeviceByKey(deviceKey);
    Station station = stationRepository
        .findByDevice_IdAndStationIdx(device.getId(), stationIdx)
        .orElseGet(() -> Station.builder()
            .device(device)
            .stationIdx(stationIdx)
            .build());
    station.setName(request.name());
    station.setDescription(request.description());
    station.setImageUrl(request.imageUrl());
    return deviceMapper.stationToStationResponse(stationRepository.save(station));
  }
}