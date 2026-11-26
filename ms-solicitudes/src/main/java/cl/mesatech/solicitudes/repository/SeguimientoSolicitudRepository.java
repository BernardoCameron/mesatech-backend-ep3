package cl.mesatech.solicitudes.repository;

import cl.mesatech.solicitudes.model.SeguimientoSolicitud;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface SeguimientoSolicitudRepository extends JpaRepository<SeguimientoSolicitud, UUID> {

    boolean existsByEventId(UUID eventId);
}
