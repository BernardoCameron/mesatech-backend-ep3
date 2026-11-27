package cl.mesatech.solicitudes.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

// Escribe una linea JSON por evento en operacion.jsonl
@Component
public class OperacionLog {

    private static final Logger logger = LoggerFactory.getLogger(OperacionLog.class);

    private final JsonMapper mapper = JsonMapper.builder().build();
    private final Path archivo;
    private final String servicio;

    public OperacionLog(@Value("${app.log.operacion}") String ruta,
                        @Value("${spring.application.name}") String servicio) {
        this.archivo = Path.of(ruta);
        this.servicio = servicio;
    }

    public synchronized void registrar(String nivel, String grupo, String topico, Integer particion,
                                       Long offset, String key, Object eventId, String resultado,
                                       String campo, String motivo) {
        Map<String, Object> linea = new LinkedHashMap<>();
        linea.put("fecha", Instant.now().toString());
        linea.put("nivel", nivel);
        linea.put("servicio", servicio);
        linea.put("grupo", grupo);
        linea.put("topico", topico);
        linea.put("particion", particion);
        linea.put("offset", offset);
        linea.put("key", key);
        linea.put("eventId", eventId == null ? null : eventId.toString());
        linea.put("resultado", resultado);
        if (campo != null) {
            linea.put("campo", campo);
            linea.put("motivo", motivo);
        }
        try {
            if (archivo.getParent() != null) {
                Files.createDirectories(archivo.getParent());
            }
            Files.writeString(archivo, mapper.writeValueAsString(linea) + "\n",
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            logger.warn("No se pudo escribir operacion.jsonl: {}", e.getMessage());
        }
    }
}
