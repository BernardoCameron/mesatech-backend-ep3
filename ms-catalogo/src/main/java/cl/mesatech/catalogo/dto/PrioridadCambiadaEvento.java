package cl.mesatech.catalogo.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

// Evento de cambio de nombre de una prioridad
public record PrioridadCambiadaEvento(
        @NotNull UUID eventId,
        @NotNull UUID prioridadId,
        @NotNull @PastOrPresent Instant fechaEvento,
        @NotBlank @Size(max = 60) String nombreAnterior,
        @NotBlank @Size(max = 60) String nombreNuevo) {
}
