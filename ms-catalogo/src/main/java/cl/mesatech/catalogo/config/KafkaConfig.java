package cl.mesatech.catalogo.config;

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
import org.springframework.messaging.handler.annotation.support.MethodArgumentNotValidException;
import org.springframework.util.backoff.FixedBackOff;
import org.springframework.validation.FieldError;
import org.springframework.validation.beanvalidation.SpringValidatorAdapter;

import java.util.Map;

@Configuration
public class KafkaConfig implements KafkaListenerConfigurer {

    private static final Logger logger = LoggerFactory.getLogger(KafkaConfig.class);

    private final Validator validator;

    @Value("${spring.kafka.bootstrap-servers}")
    private String bootstrap;

    @Value("${app.kafka.topicos.rechazados}")
    private String topicoRechazados;

    public KafkaConfig(Validator validator) {
        this.validator = validator;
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
        logger.error("Rechazo grupo={} topico={} particion={} offset={} key={} campo={} motivo={} destino={}",
                "revision-prioridad", registro.topic(), registro.partition(), registro.offset(), registro.key(),
                campo, motivo, topicoRechazados);
        String mensaje = "{\"topico\":\"" + registro.topic() + "\",\"particion\":" + registro.partition()
                + ",\"offset\":" + registro.offset() + ",\"campo\":\"" + campo + "\",\"motivo\":\""
                + String.valueOf(motivo).replace("\"", "'").replace("\n", " ") + "\"}";
        plantilla.send(topicoRechazados, registro.key() == null ? null : registro.key().toString(), mensaje);
    }
}
