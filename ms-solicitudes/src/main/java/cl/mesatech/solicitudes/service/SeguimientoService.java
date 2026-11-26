package cl.mesatech.solicitudes.service;

import cl.mesatech.solicitudes.dto.SolicitudCreadaEvento;
import cl.mesatech.solicitudes.model.AtencionSolicitud;
import cl.mesatech.solicitudes.model.SeguimientoSolicitud;
import cl.mesatech.solicitudes.repository.SeguimientoSolicitudRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
public class SeguimientoService {

    private final SeguimientoSolicitudRepository seguimientoRepository;

    public SeguimientoService(SeguimientoSolicitudRepository seguimientoRepository) {
        this.seguimientoRepository = seguimientoRepository;
    }

    // Regla: prioridad alta es atencion preferente, el resto normal
    @Transactional
    public AtencionSolicitud registrarCreada(SolicitudCreadaEvento evento) {
        AtencionSolicitud atencion = evento.prioridad().trim().equalsIgnoreCase("Alta")
                ? AtencionSolicitud.PREFERENTE : AtencionSolicitud.NORMAL;

        // Si el evento llega repetido no se vuelve a guardar
        if (!seguimientoRepository.existsByEventId(evento.eventId())) {
            SeguimientoSolicitud seguimiento = new SeguimientoSolicitud();
            seguimiento.setEventId(evento.eventId());
            seguimiento.setSolicitudId(evento.solicitudId());
            seguimiento.setPrioridad(evento.prioridad().trim());
            seguimiento.setAtencion(atencion);
            seguimiento.setFechaEvento(evento.fechaEvento());
            seguimiento.setRegistradoEn(Instant.now());
            seguimientoRepository.save(seguimiento);
        }
        return atencion;
    }
}
