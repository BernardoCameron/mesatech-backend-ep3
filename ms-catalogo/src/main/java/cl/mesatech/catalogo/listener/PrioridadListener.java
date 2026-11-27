package cl.mesatech.catalogo.listener;

import cl.mesatech.catalogo.config.OperacionLog;
import cl.mesatech.catalogo.dto.PrioridadCambiadaEvento;
import cl.mesatech.catalogo.model.ResultadoRevision;
import cl.mesatech.catalogo.service.PrioridadService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

@Component
public class PrioridadListener {

    private static final Logger logger = LoggerFactory.getLogger(PrioridadListener.class);

    private final PrioridadService prioridadService;
    private final OperacionLog operacionLog;

    public PrioridadListener(PrioridadService prioridadService, OperacionLog operacionLog) {
        this.prioridadService = prioridadService;
        this.operacionLog = operacionLog;
    }

    @KafkaListener(topics = "${app.kafka.topicos.prioridad-cambiada}", groupId = "${app.kafka.grupos.prioridad}",
            properties = "spring.json.value.default.type=cl.mesatech.catalogo.dto.PrioridadCambiadaEvento")
    public void recibir(@Payload @Valid PrioridadCambiadaEvento evento,
                        @Header(KafkaHeaders.RECEIVED_PARTITION) int particion,
                        @Header(KafkaHeaders.OFFSET) long offset,
                        @Header(KafkaHeaders.RECEIVED_KEY) String key) {
        ResultadoRevision resultado = prioridadService.registrarRevision(evento);
        // Exito: se loguea despues de guardar
        operacionLog.registrar("INFO", "revision-prioridad", "prioridad-cambiada", particion, offset, key,
                evento.eventId(), resultado.name(), null, null);
        logger.info("Consumo OK grupo=revision-prioridad topico=prioridad-cambiada particion={} offset={} key={} eventId={} resultado={}",
                particion, offset, key, evento.eventId(), resultado);
    }
}
