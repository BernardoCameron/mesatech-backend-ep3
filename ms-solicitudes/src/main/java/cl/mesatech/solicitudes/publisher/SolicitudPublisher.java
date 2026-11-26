package cl.mesatech.solicitudes.publisher;

import cl.mesatech.solicitudes.dto.SolicitudCreadaEvento;
import cl.mesatech.solicitudes.dto.SolicitudEstadoEvento;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class SolicitudPublisher {

    private static final Logger logger = LoggerFactory.getLogger(SolicitudPublisher.class);

    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final String topicoCreada;
    private final String topicoEstado;

    public SolicitudPublisher(KafkaTemplate<String, Object> kafkaTemplate,
                              @Value("${app.kafka.topicos.solicitud-creada}") String topicoCreada,
                              @Value("${app.kafka.topicos.solicitud-estado}") String topicoEstado) {
        this.kafkaTemplate = kafkaTemplate;
        this.topicoCreada = topicoCreada;
        this.topicoEstado = topicoEstado;
    }

    // Se envia recien despues del commit en RDS
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void enviarCreada(SolicitudCreadaEvento evento) {
        String key = evento.solicitudId().toString();
        kafkaTemplate.send(topicoCreada, key, evento).whenComplete((resultado, error) -> {
            if (error != null) {
                logger.error("Envio fallido topico={} key={} eventId={} motivo={}",
                        topicoCreada, key, evento.eventId(), error.getMessage());
            } else {
                var meta = resultado.getRecordMetadata();
                logger.info("Envio confirmado topico={} particion={} offset={} key={} eventId={}",
                        meta.topic(), meta.partition(), meta.offset(), key, evento.eventId());
            }
        });
    }

    // Cambio de estado: misma key que el evento de creacion
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void enviarEstado(SolicitudEstadoEvento evento) {
        String key = evento.solicitudId().toString();
        kafkaTemplate.send(topicoEstado, key, evento).whenComplete((resultado, error) -> {
            if (error != null) {
                logger.error("Envio fallido topico={} key={} eventId={} motivo={}",
                        topicoEstado, key, evento.eventId(), error.getMessage());
            } else {
                var meta = resultado.getRecordMetadata();
                logger.info("Envio confirmado topico={} particion={} offset={} key={} eventId={}",
                        meta.topic(), meta.partition(), meta.offset(), key, evento.eventId());
            }
        });
    }
}
