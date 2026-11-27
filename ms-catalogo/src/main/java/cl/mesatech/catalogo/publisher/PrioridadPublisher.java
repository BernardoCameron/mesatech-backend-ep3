package cl.mesatech.catalogo.publisher;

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

    public PrioridadPublisher(KafkaTemplate<String, Object> kafkaTemplate,
                              @Value("${app.kafka.topicos.prioridad-cambiada}") String topico) {
        this.kafkaTemplate = kafkaTemplate;
        this.topico = topico;
    }

    // Se envia recien despues del commit en RDS; key = id de la prioridad
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void enviar(PrioridadCambiadaEvento evento) {
        String key = evento.prioridadId().toString();
        kafkaTemplate.send(topico, key, evento).whenComplete((resultado, error) -> {
            if (error != null) {
                logger.error("Envio fallido topico={} key={} eventId={} motivo={}",
                        topico, key, evento.eventId(), error.getMessage());
            } else {
                var meta = resultado.getRecordMetadata();
                logger.info("Envio confirmado topico={} particion={} offset={} key={} eventId={}",
                        meta.topic(), meta.partition(), meta.offset(), key, evento.eventId());
            }
        });
    }
}
