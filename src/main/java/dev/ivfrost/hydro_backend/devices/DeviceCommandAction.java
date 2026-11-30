package dev.ivfrost.hydro_backend.devices;

import com.fasterxml.jackson.annotation.JsonValue;

public enum DeviceCommandAction {
  START("Start"),
  STOP("Stop"),
  REBOOT("Reboot"),
  GET_STATUS("GetStatus"),
  SET_SECRET("SetSecret"),
  OTA_UPDATE("OtaUpdate"),
  SET_SCHEDULE("SetSchedule");

  public final String label;

  private DeviceCommandAction(String label) {
    this.label = label;
  }

  @JsonValue
  public String getLabel() {
    return label;
  }
}
