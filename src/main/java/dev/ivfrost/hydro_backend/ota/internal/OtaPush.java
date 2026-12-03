package dev.ivfrost.hydro_backend.ota.internal;

import dev.ivfrost.hydro_backend.ota.OtaPushTargetType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "ota_pushes")
public class OtaPush {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "ota_update_id", nullable = false)
  private Long otaUpdateId;

  @Enumerated(EnumType.STRING)
  @Column(name = "target_type", nullable = false)
  private OtaPushTargetType targetType;

  @Column(name = "target_user_id")
  private UUID targetUserId;

  @Column(name = "force_install", nullable = false)
  private boolean forceInstall;

  @Column(name = "created_by")
  private UUID createdBy;

  @CreationTimestamp
  @Column(name = "created_at", nullable = false)
  private Instant createdAt;
}
