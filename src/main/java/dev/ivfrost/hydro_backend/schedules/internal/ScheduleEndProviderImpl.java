package dev.ivfrost.hydro_backend.schedules.internal;

import dev.ivfrost.hydro_backend.devices.LinkedReferencePoint;
import dev.ivfrost.hydro_backend.schedules.ScheduleEndProvider;
import dev.ivfrost.hydro_backend.schedules.TimeWindowStartType;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ScheduleEndProviderImpl implements ScheduleEndProvider {

  private final ScheduleRepository scheduleRepository;

  @Override
  public Optional<LocalTime> lastWindowEnd(String deviceKey, LocalDate date) {
    return scheduleRepository.findByDeviceKeyAndDate(deviceKey, date)
        .map(schedule -> {
          Map<Integer, LocalTime> startByPin = new HashMap<>();
          Map<Integer, LocalTime> endByPin = new HashMap<>();
          for (TimeWindow window : schedule.getWindows()) {
            LocalTime start = resolveStart(window, startByPin, endByPin);
            if (start == null) {
              continue;
            }
            LocalTime end = start.plusMinutes(window.getDurationMinutes());
            startByPin.put(window.getPin(), start);
            endByPin.put(window.getPin(), end);
          }
          return endByPin.values().stream().max(LocalTime::compareTo).orElse(null);
        });
  }

  private LocalTime resolveStart(
      TimeWindow window, Map<Integer, LocalTime> startByPin, Map<Integer, LocalTime> endByPin) {
    if (window.getStartType() == TimeWindowStartType.FIXED) {
      return window.getFixedTime();
    }
    Integer pin = window.getLinkedPin();
    if (pin == null) {
      return null;
    }
    LocalTime base = window.getLinkedReferencePoint() == LinkedReferencePoint.END
        ? endByPin.get(pin)
        : startByPin.get(pin);
    if (base == null) {
      return null;
    }
    int offset = window.getOffsetMinutes() == null ? 0 : window.getOffsetMinutes();
    return base.plusMinutes(offset);
  }
}
