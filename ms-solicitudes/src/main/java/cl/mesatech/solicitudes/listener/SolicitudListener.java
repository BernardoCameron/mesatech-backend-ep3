package cl.mesatech.solicitudes.listener;

import cl.mesatech.solicitudes.config.OperacionLog;
import cl.mesatech.solicitudes.dto.SolicitudCreadaEvento;
import cl.mesatech.solicitudes.dto.SolicitudEstadoEvento;
import cl.mesatech.solicitudes.model.SituacionSolicitud;
import cl.mesatech.solicitudes.model.AtencionSolicitud;
import cl.mesatech.solicitudes.service.SeguimientoService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import jakarta.validation.Valid;
import org.springframework.stereotype.Component;

@Component
public class SolicitudListener {

    private static final Logger logger = LoggerFactory.getLogger(SolicitudListener.class);

    private final SeguimientoService seguimientoService;
    private final OperacionLog operacionLog;

    // Demora simulada solo en solicitud-estado (para la prueba de lag)
    private final long demoraEstadoMs;

    public SolicitudListener(SeguimientoService seguimientoService, OperacionLog operacionLog,
                             @Value("${app.kafka.demora-estado-ms:0}") long demoraEstadoMs) {
        this.seguimientoService = seguimientoService;
        this.operacionLog = operacionLog;
        this.demoraEstadoMs = demoraEstadoMs;
    }

    @KafkaListener(topics = "${app.kafka.topicos.solicitud-creada}", groupId = "${app.kafka.grupos.creada}",
            properties = "spring.json.value.default.type=cl.mesatech.solicitudes.dto.SolicitudCreadaEvento")
    public void recibirCreada(@Payload @Valid SolicitudCreadaEvento evento,
                              @Header(KafkaHeaders.RECEIVED_PARTITION) int particion,
                              @Header(KafkaHeaders.OFFSET) long offset,
                              @Header(KafkaHeaders.RECEIVED_KEY) String key) {
        AtencionSolicitud atencion = seguimientoService.registrarCreada(evento);
        // Exito: se loguea despues de guardar
        operacionLog.registrar("INFO", "seguimiento-creada", "solicitud-creada", particion, offset, key,
                evento.eventId(), atencion.name(), null, null);
        logger.info("Consumo OK grupo=seguimiento-creada topico=solicitud-creada particion={} offset={} key={} eventId={} resultado={}",
                particion, offset, key, evento.eventId(), atencion);
    }

    @KafkaListener(topics = "${app.kafka.topicos.solicitud-estado}", groupId = "${app.kafka.grupos.estado}",
            properties = "spring.json.value.default.type=cl.mesatech.solicitudes.dto.SolicitudEstadoEvento")
    public void recibirEstado(@Payload @Valid SolicitudEstadoEvento evento,
                              @Header(KafkaHeaders.RECEIVED_PARTITION) int particion,
                              @Header(KafkaHeaders.OFFSET) long offset,
                              @Header(KafkaHeaders.RECEIVED_KEY) String key) {
        esperarDemora();
        SituacionSolicitud situacion = seguimientoService.registrarEstado(evento);
        operacionLog.registrar("INFO", "seguimiento-estado", "solicitud-estado", particion, offset, key,
                evento.eventId(), situacion.name(), null, null);
        logger.info("Consumo OK grupo=seguimiento-estado topico=solicitud-estado particion={} offset={} key={} eventId={} resultado={}",
                particion, offset, key, evento.eventId(), situacion);
    }

    // Duerme el hilo si hay demora configurada
    private void esperarDemora() {
        if (demoraEstadoMs <= 0) {
            return;
        }
        try {
            Thread.sleep(demoraEstadoMs);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
