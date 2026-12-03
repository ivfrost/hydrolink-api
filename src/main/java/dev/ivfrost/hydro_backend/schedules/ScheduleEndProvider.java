package dev.ivfrost.hydro_backend.schedules;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Optional;

public interface ScheduleEndProvider {

  /** Latest end time of any window for the device on the given day. */
  Optional<LocalTime> lastWindowEnd(String deviceKey, LocalDate date);
}
