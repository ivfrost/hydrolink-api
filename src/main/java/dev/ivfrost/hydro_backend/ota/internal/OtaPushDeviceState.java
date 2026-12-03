package dev.ivfrost.hydro_backend.ota.internal;

public enum OtaPushDeviceState {
  PENDING,
  INSTALL_REQUESTED,
  DOWNLOADING,
  VERIFYING,
  APPLIED,
  FAILED,
  SKIPPED,
  SUPERSEDED;

  public boolean isTerminal() {
    return this == APPLIED || this == SKIPPED || this == SUPERSEDED;
  }
}
