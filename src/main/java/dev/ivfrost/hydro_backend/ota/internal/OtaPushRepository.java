package dev.ivfrost.hydro_backend.ota.internal;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OtaPushRepository extends JpaRepository<OtaPush, Long> {

  Page<OtaPush> findAllByOrderByCreatedAtDesc(Pageable pageable);
}
