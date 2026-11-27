package cl.mesatech.catalogo.publisher;

import cl.mesatech.catalogo.config.OperacionLog;
import cl.mesatech.catalogo.dto.PrioridadCambiadaEvento;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class PrioridadPublisher {

    private static final Logger logger = LoggerFactory.getLogger(PrioridadPublisher.class);

    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final String topico;
    private final OperacionLog operacionLog;

    public PrioridadPublisher(KafkaTemplate<String, Object> kafkaTemplate,
                              @Value("${app.kafka.topicos.prioridad-cambiada}") String topico,
                              OperacionLog operacionLog) {
        this.kafkaTemplate = kafkaTemplate;
        this.topico = topico;
        this.operacionLog = operacionLog;
    }

    // Se envia recien despues del commit en RDS; key = id de la prioridad
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void enviar(PrioridadCambiadaEvento evento) {
        String key = evento.prioridadId().toString();
        kafkaTemplate.send(topico, key, evento).whenComplete((resultado, error) -> {
            if (error != null) {
                operacionLog.registrar("ERROR", null, topico, null, null, key, evento.eventId(),
                        "ENVIO_FALLIDO", null, error.getMessage());
                logger.error("Envio fallido topico={} key={} eventId={} motivo={}",
                        topico, key, evento.eventId(), error.getMessage());
            } else {
                var meta = resultado.getRecordMetadata();
                operacionLog.registrar("INFO", null, meta.topic(), meta.partition(), meta.offset(), key,
                        evento.eventId(), "ENVIO_CONFIRMADO", null, null);
                logger.info("Envio confirmado topico={} particion={} offset={} key={} eventId={}",
                        meta.topic(), meta.partition(), meta.offset(), key, evento.eventId());
            }
        });
    }
}
