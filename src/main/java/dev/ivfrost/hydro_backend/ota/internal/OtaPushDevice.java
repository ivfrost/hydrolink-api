package dev.ivfrost.hydro_backend.ota.internal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "ota_push_devices", uniqueConstraints =
    @UniqueConstraint(name = "uc_ota_push_devices_push_device",
        columnNames = {"push_id", "device_id"}))
public class OtaPushDevice {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "push_id", nullable = false)
  private Long pushId;

  @Column(name = "device_id", nullable = false)
  private Long deviceId;

  @Column(name = "device_key", nullable = false)
  private String deviceKey;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private OtaPushDeviceState state;

  @Column(name = "from_version")
  private String fromVersion;

  @Column(name = "target_version", nullable = false)
  private String targetVersion;

  private String reason;

  @Column(nullable = false)
  private int attempt;

  @Column(name = "last_dispatched_at")
  private Instant lastDispatchedAt;

  @Column(name = "completed_at")
  private Instant completedAt;

  @CreationTimestamp
  @Column(name = "created_at", nullable = false)
  private Instant createdAt;

  @UpdateTimestamp
  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;
}
