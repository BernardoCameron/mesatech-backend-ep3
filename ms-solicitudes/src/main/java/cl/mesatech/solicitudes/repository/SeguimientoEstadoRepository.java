package cl.mesatech.solicitudes.repository;

import cl.mesatech.solicitudes.model.SeguimientoEstado;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface SeguimientoEstadoRepository extends JpaRepository<SeguimientoEstado, UUID> {

    boolean existsByEventId(UUID eventId);
}
