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
    name = "stations",
    uniqueConstraints =
        @UniqueConstraint(
            name = "uc_stations_device_idx",
            columnNames = {"device_id", "station_idx"}))
public class Station {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne
  @JoinColumn(name = "device_id", nullable = false)
  @ToString.Exclude
  @EqualsAndHashCode.Exclude
  private Device device;

  @Column(name = "station_idx", nullable = false)
  private Integer stationIdx;

  @Size(max = 64)
  @Column(name = "name")
  private String name;

  @Size(max = 255)
  @Column(name = "description")
  private String description;

  @Size(max = 2048)
  @Column(name = "image_url")
  private String imageUrl;

  @CreationTimestamp
  @Column(name = "created_at", nullable = false)
  private Instant createdAt;

  @UpdateTimestamp
  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;

  protected Station() {}
}
