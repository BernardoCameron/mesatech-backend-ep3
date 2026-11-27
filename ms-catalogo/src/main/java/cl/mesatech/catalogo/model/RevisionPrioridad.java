package cl.mesatech.catalogo.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

// Una fila por cada evento prioridad-cambiada procesado
@Entity
@Table(name = "revision_prioridad")
@Getter
@Setter
@NoArgsConstructor
public class RevisionPrioridad {

    @Id
    @GeneratedValue
    private UUID id;

    // Unico: un evento repetido no se guarda dos veces
    @Column(nullable = false, unique = true)
    private UUID eventId;

    @Column(nullable = false)
    private UUID prioridadId;

    @Column(nullable = false, length = 60)
    private String nombreAnterior;

    @Column(nullable = false, length = 60)
    private String nombreNuevo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ResultadoRevision resultado;

    @Column(nullable = false)
    private Instant fechaEvento;

    @Column(nullable = false)
    private Instant registradoEn;
}
