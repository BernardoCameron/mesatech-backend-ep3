package cl.mesatech.catalogo.web;

import cl.mesatech.catalogo.dto.RenombrarPrioridadRequest;
import cl.mesatech.catalogo.model.ItemCatalogo;
import cl.mesatech.catalogo.model.TipoItem;
import cl.mesatech.catalogo.repository.ItemCatalogoRepository;
import cl.mesatech.catalogo.service.PrioridadService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.UUID;

// Endpoint interno: solo lo llama el BFF. La gestion (crear/editar/borrar)
// para el rol Administrador se agrega en la siguiente iteracion.
@RestController
@RequestMapping("/internal/catalogo")
public class CatalogoController {

    private final ItemCatalogoRepository repository;
    private final PrioridadService prioridadService;

    public CatalogoController(ItemCatalogoRepository repository, PrioridadService prioridadService) {
        this.repository = repository;
        this.prioridadService = prioridadService;
    }

    @GetMapping
    public Map<String, List<String>> listar() {
        List<String> categorias = repository.findByTipo(TipoItem.CATEGORIA).stream()
                .map(ItemCatalogo::getNombre).toList();
        List<String> prioridades = repository.findByTipo(TipoItem.PRIORIDAD).stream()
                .map(ItemCatalogo::getNombre).toList();
        return Map.of("categorias", categorias, "prioridades", prioridades);
    }

    // Prioridades con su id (para renombrar)
    @GetMapping("/prioridades")
    public List<Map<String, Object>> prioridades() {
        return repository.findByTipo(TipoItem.PRIORIDAD).stream()
                .map(p -> Map.<String, Object>of("id", p.getId(), "nombre", p.getNombre())).toList();
    }

    @PutMapping("/prioridades/{id}")
    public ResponseEntity<Map<String, Object>> renombrar(@PathVariable UUID id,
                                                         @Valid @RequestBody RenombrarPrioridadRequest request) {
        return prioridadService.renombrar(id, request.nombre())
                .map(p -> ResponseEntity.ok(Map.<String, Object>of("id", p.getId(), "nombre", p.getNombre())))
                .orElse(ResponseEntity.notFound().build());
    }
}
