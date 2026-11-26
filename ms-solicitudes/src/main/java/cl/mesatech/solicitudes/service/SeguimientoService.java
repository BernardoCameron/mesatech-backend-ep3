package cl.mesatech.solicitudes.service;

import cl.mesatech.solicitudes.dto.SolicitudCreadaEvento;
import cl.mesatech.solicitudes.dto.SolicitudEstadoEvento;
import cl.mesatech.solicitudes.model.SeguimientoEstado;
import cl.mesatech.solicitudes.model.SituacionSolicitud;
import cl.mesatech.solicitudes.repository.SeguimientoEstadoRepository;
import cl.mesatech.solicitudes.model.AtencionSolicitud;
import cl.mesatech.solicitudes.model.SeguimientoSolicitud;
import cl.mesatech.solicitudes.repository.SeguimientoSolicitudRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
public class SeguimientoService {

    private final SeguimientoSolicitudRepository seguimientoRepository;
    private final SeguimientoEstadoRepository estadoRepository;

    public SeguimientoService(SeguimientoSolicitudRepository seguimientoRepository,
                              SeguimientoEstadoRepository estadoRepository) {
        this.seguimientoRepository = seguimientoRepository;
        this.estadoRepository = estadoRepository;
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

    // Regla: resuelta o cerrada sale de atencion, el resto sigue en seguimiento
    @Transactional
    public SituacionSolicitud registrarEstado(SolicitudEstadoEvento evento) {
        boolean sale = evento.estadoNuevo().equals("RESUELTA") || evento.estadoNuevo().equals("CERRADA");
        SituacionSolicitud situacion = sale
                ? SituacionSolicitud.SALE_DE_ATENCION : SituacionSolicitud.CONTINUA_EN_SEGUIMIENTO;

        if (!estadoRepository.existsByEventId(evento.eventId())) {
            SeguimientoEstado fila = new SeguimientoEstado();
            fila.setEventId(evento.eventId());
            fila.setSolicitudId(evento.solicitudId());
            fila.setEstadoAnterior(evento.estadoAnterior());
            fila.setEstadoNuevo(evento.estadoNuevo());
            fila.setSituacion(situacion);
            fila.setFechaEvento(evento.fechaEvento());
            fila.setRegistradoEn(Instant.now());
            estadoRepository.save(fila);
        }
        return situacion;
    }
}
