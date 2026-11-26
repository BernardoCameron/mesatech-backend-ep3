package cl.mesatech.solicitudes.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

// Una fila por cada evento solicitud-estado procesado
@Entity
@Table(name = "seguimiento_estado")
@Getter
@Setter
@NoArgsConstructor
public class SeguimientoEstado {

    @Id
    @GeneratedValue
    private UUID id;

    @Column(nullable = false, unique = true)
    private UUID eventId;

    @Column(nullable = false)
    private UUID solicitudId;

    @Column(nullable = false, length = 20)
    private String estadoAnterior;

    @Column(nullable = false, length = 20)
    private String estadoNuevo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private SituacionSolicitud situacion;

    @Column(nullable = false)
    private Instant fechaEvento;

    @Column(nullable = false)
    private Instant registradoEn;
}
