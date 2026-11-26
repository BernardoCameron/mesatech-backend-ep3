package cl.mesatech.solicitudes.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;

import java.time.Instant;
import java.util.UUID;

// Evento de cambio de estado de una solicitud
public record SolicitudEstadoEvento(
        @NotNull UUID eventId,
        @NotNull UUID solicitudId,
        @NotNull @PastOrPresent Instant fechaEvento,
        @NotNull @Pattern(regexp = "CREADA|ASIGNADA|EN_PROCESO|RESUELTA|CERRADA|CANCELADA") String estadoAnterior,
        @NotNull @Pattern(regexp = "CREADA|ASIGNADA|EN_PROCESO|RESUELTA|CERRADA|CANCELADA") String estadoNuevo) {
}
