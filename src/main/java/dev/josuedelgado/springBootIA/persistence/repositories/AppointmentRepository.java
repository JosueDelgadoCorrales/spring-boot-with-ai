package dev.josuedelgado.springBootIA.persistence.repositories;

import dev.josuedelgado.springBootIA.persistence.model.AppointmentEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.UUID;

public interface AppointmentRepository extends JpaRepository<AppointmentEntity, UUID> {
    boolean existsByDateTime(LocalDateTime datetime);
}
