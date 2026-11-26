package cl.mesatech.solicitudes.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

// Evento del topico solicitud-creada (key = solicitudId)
public record SolicitudCreadaEvento(
        @NotNull UUID eventId,
        @NotNull UUID solicitudId,
        @NotNull @PastOrPresent Instant fechaEvento,
        @NotBlank @Size(max = 20) String prioridad,
        @NotBlank @Size(max = 60) String categoria
) {
}
