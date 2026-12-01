package dev.ivfrost.hydro_backend.devices.internal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

@Data
@Builder
@AllArgsConstructor
@Entity
@Table(
    name = "sensors",
    uniqueConstraints =
        @UniqueConstraint(
            name = "uc_sensors_device_node",
            columnNames = {"device_id", "node_id"}))
public class Sensor {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne
  @JoinColumn(name = "device_id", nullable = false)
  @ToString.Exclude
  @EqualsAndHashCode.Exclude
  private Device device;

  @Column(name = "node_id", nullable = false)
  private Integer nodeId;

  @Size(max = 64)
  private String name;

  @Column(name = "last_moisture_mv")
  private Integer lastMoistureMv;

  @Column(name = "last_moisture_pct")
  private Integer lastMoisturePct;

  @Column(name = "last_battery_mv")
  private Integer lastBatteryMv;

  @Column(name = "last_rssi")
  private Integer lastRssi;

  @Column(name = "last_snr")
  private Double lastSnr;

  @Column(name = "last_flags")
  private Integer lastFlags;

  @Column(name = "last_boot")
  private Integer lastBoot;

  @Column(name = "last_seq")
  private Long lastSeq;

  @Column(name = "last_reading_at")
  private Instant lastReadingAt;

  @CreationTimestamp
  @Column(name = "created_at", nullable = false)
  private Instant createdAt;

  @UpdateTimestamp
  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;

  protected Sensor() {}
}
