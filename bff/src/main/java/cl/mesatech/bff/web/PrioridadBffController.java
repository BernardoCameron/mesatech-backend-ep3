package cl.mesatech.bff.web;

import cl.mesatech.bff.client.CatalogoClient;
import cl.mesatech.bff.dto.RenombrarPrioridadRequest;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.UUID;

// Rutas de prioridades: solo el Administrador lista y renombra (el evento lo publica Catalogo)
@RestController
public class PrioridadBffController {

    private final CatalogoClient catalogoClient;

    public PrioridadBffController(CatalogoClient catalogoClient) {
        this.catalogoClient = catalogoClient;
    }

    @GetMapping("/v1/prioridades")
    @PreAuthorize("hasRole('Administrador')")
    public List<Map<String, Object>> listar() {
        return catalogoClient.listarPrioridades();
    }

    @PutMapping("/v1/prioridades/{id}")
    @PreAuthorize("hasRole('Administrador')")
    public Map<String, Object> renombrar(@PathVariable UUID id, @Valid @RequestBody RenombrarPrioridadRequest body) {
        return catalogoClient.renombrarPrioridad(id, body);
    }
}
