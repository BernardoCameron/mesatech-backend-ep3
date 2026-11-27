package cl.mesatech.catalogo.repository;

import cl.mesatech.catalogo.model.RevisionPrioridad;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface RevisionPrioridadRepository extends JpaRepository<RevisionPrioridad, UUID> {

    boolean existsByEventId(UUID eventId);
}
