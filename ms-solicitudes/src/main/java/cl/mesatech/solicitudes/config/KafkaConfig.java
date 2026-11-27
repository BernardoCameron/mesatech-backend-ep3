package cl.mesatech.solicitudes.config;

import jakarta.validation.Validator;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.serialization.StringSerializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.annotation.KafkaListenerConfigurer;
import org.springframework.kafka.config.KafkaListenerEndpointRegistrar;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.listener.RetryListener;
import org.springframework.messaging.handler.annotation.support.MethodArgumentNotValidException;
import org.springframework.util.backoff.FixedBackOff;
import org.springframework.validation.FieldError;
import org.springframework.validation.beanvalidation.SpringValidatorAdapter;

import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Configuration
public class KafkaConfig implements KafkaListenerConfigurer {

    private static final Logger logger = LoggerFactory.getLogger(KafkaConfig.class);

    private final Validator validator;
    private final OperacionLog operacionLog;

    @Value("${spring.kafka.bootstrap-servers}")
    private String bootstrap;

    @Value("${app.kafka.topicos.solicitud-creada}")
    private String topicoCreada;

    @Value("${app.kafka.grupos.creada}")
    private String grupoCreada;

    @Value("${app.kafka.grupos.estado}")
    private String grupoEstado;

    @Value("${app.kafka.topicos.rechazados}")
    private String topicoRechazados;

    public KafkaConfig(Validator validator, OperacionLog operacionLog) {
        this.validator = validator;
        this.operacionLog = operacionLog;
    }

    // Conecta Bean Validation con el @Valid del listener
    @Override
    public void configureKafkaListeners(KafkaListenerEndpointRegistrar registrar) {
        registrar.setValidator(new SpringValidatorAdapter(validator));
    }

    // Reintento acotado: 3 reintentos cada 1 s, despues se rechaza
    @Bean
    public DefaultErrorHandler errorHandler() {
        KafkaTemplate<String, String> plantilla = new KafkaTemplate<>(new DefaultKafkaProducerFactory<>(Map.of(
                ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrap,
                ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class,
                ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class)));

        DefaultErrorHandler handler = new DefaultErrorHandler(
                (registro, error) -> rechazar(plantilla, registro, error), new FixedBackOff(1000L, 3));
        handler.setRetryListeners(new RetryListener() {
            @Override
            public void failedDelivery(ConsumerRecord<?, ?> registro, Exception error, int intento) {
                // Un dato invalido no es un reintento
                if (error.getCause() instanceof MethodArgumentNotValidException) {
                    return;
                }
                operacionLog.registrar("WARN", grupoDe(registro.topic()), registro.topic(), registro.partition(),
                        registro.offset(), claveDe(registro), eventIdDe(registro), "REINTENTO_" + intento,
                        null, error.getMessage());
            }
        });
        // Los datos invalidos no se reintentan
        handler.addNotRetryableExceptions(MethodArgumentNotValidException.class);
        return handler;
    }

    // Loguea campo y motivo y manda el evento al topico de rechazados
    private void rechazar(KafkaTemplate<String, String> plantilla, ConsumerRecord<?, ?> registro, Exception error) {
        Throwable causa = error.getCause() != null ? error.getCause() : error;
        String campo = "-";
        String motivo = causa.getMessage();
        if (causa instanceof MethodArgumentNotValidException invalido
                && !invalido.getBindingResult().getFieldErrors().isEmpty()) {
            FieldError fe = invalido.getBindingResult().getFieldErrors().get(0);
            campo = fe.getField();
            motivo = fe.getDefaultMessage();
        }
        String valor = registro.value() == null ? "" : registro.value().toString();
        operacionLog.registrar("ERROR", grupoDe(registro.topic()), registro.topic(), registro.partition(),
                registro.offset(), claveDe(registro), eventIdDe(registro), "RECHAZADO", campo, motivo);
        logger.error("Rechazo grupo={} topico={} particion={} offset={} key={} campo={} motivo={} destino={}",
                grupoDe(registro.topic()), registro.topic(), registro.partition(), registro.offset(), registro.key(),
                campo, motivo, topicoRechazados);
        String mensaje = "{\"topico\":\"" + registro.topic() + "\",\"particion\":" + registro.partition()
                + ",\"offset\":" + registro.offset() + ",\"campo\":\"" + campo + "\",\"motivo\":\""
                + String.valueOf(motivo).replace("\"", "'").replace("\n", " ") + "\"}";
        plantilla.send(topicoRechazados, registro.key() == null ? null : registro.key().toString(), mensaje);
    }

    private String grupoDe(String topico) {
        return topico.equals(topicoCreada) ? grupoCreada : grupoEstado;
    }

    private String claveDe(ConsumerRecord<?, ?> registro) {
        return registro.key() == null ? null : registro.key().toString();
    }

    // El evento invalido igual trae su eventId si el JSON se pudo leer
    private String eventIdDe(ConsumerRecord<?, ?> registro) {
        Matcher m = Pattern.compile("eventId=([0-9a-fA-F-]{36})").matcher(String.valueOf(registro.value()));
        return m.find() ? m.group(1) : null;
    }
}
