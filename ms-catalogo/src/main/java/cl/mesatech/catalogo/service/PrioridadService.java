package cl.mesatech.catalogo.service;

import cl.mesatech.catalogo.dto.PrioridadCambiadaEvento;
import cl.mesatech.catalogo.model.ItemCatalogo;
import cl.mesatech.catalogo.model.ResultadoRevision;
import cl.mesatech.catalogo.model.RevisionPrioridad;
import cl.mesatech.catalogo.model.TipoItem;
import cl.mesatech.catalogo.repository.ItemCatalogoRepository;
import cl.mesatech.catalogo.repository.RevisionPrioridadRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Service
public class PrioridadService {

    private final ItemCatalogoRepository itemRepository;
    private final RevisionPrioridadRepository revisionRepository;
    private final ApplicationEventPublisher eventos;

    public PrioridadService(ItemCatalogoRepository itemRepository,
                            RevisionPrioridadRepository revisionRepository,
                            ApplicationEventPublisher eventos) {
        this.itemRepository = itemRepository;
        this.revisionRepository = revisionRepository;
        this.eventos = eventos;
    }

    // Cambia el nombre y avisa por Kafka (se envia despues del commit)
    @Transactional
    public Optional<ItemCatalogo> renombrar(UUID id, String nombreNuevo) {
        Optional<ItemCatalogo> encontrada = itemRepository.findById(id)
                .filter(item -> item.getTipo() == TipoItem.PRIORIDAD);
        if (encontrada.isEmpty()) {
            return Optional.empty();
        }
        ItemCatalogo item = encontrada.get();
        String nombreAnterior = item.getNombre();
        item.setNombre(nombreNuevo.trim());
        itemRepository.save(item);
        eventos.publishEvent(new PrioridadCambiadaEvento(
                UUID.randomUUID(), id, Instant.now(), nombreAnterior, item.getNombre()));
        return Optional.of(item);
    }

    // Regla: si solo cambian mayusculas o espacios es correccion de formato
    @Transactional
    public ResultadoRevision registrarRevision(PrioridadCambiadaEvento evento) {
        String anterior = evento.nombreAnterior().replaceAll("\\s+", "").toLowerCase();
        String nuevo = evento.nombreNuevo().replaceAll("\\s+", "").toLowerCase();
        ResultadoRevision resultado = anterior.equals(nuevo)
                ? ResultadoRevision.CORRECCION_FORMATO : ResultadoRevision.REQUIERE_REVISION;

        // Si el evento llega repetido no se vuelve a guardar
        if (!revisionRepository.existsByEventId(evento.eventId())) {
            RevisionPrioridad fila = new RevisionPrioridad();
            fila.setEventId(evento.eventId());
            fila.setPrioridadId(evento.prioridadId());
            fila.setNombreAnterior(evento.nombreAnterior());
            fila.setNombreNuevo(evento.nombreNuevo());
            fila.setResultado(resultado);
            fila.setFechaEvento(evento.fechaEvento());
            fila.setRegistradoEn(Instant.now());
            revisionRepository.save(fila);
        }
        return resultado;
    }
}
