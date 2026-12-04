package cl.mesatech.bff.client;

import cl.mesatech.bff.dto.NuevaCategoriaRequest;
import cl.mesatech.bff.dto.RenombrarPrioridadRequest;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;
import java.util.UUID;

// Unico componente del BFF que conoce la URL de ms-catalogo.
@Component
public class CatalogoClient {

    private final RestClient restClient;

    public CatalogoClient(@Qualifier("catalogoRestClient") RestClient restClient) {
        this.restClient = restClient;
    }

    public Map<String, Object> crearCategoria(NuevaCategoriaRequest body) {
        return restClient.post()
                .uri("/internal/categorias")
                .body(body)
                .retrieve()
                .body(Map.class);
    }

    public Map<String, Object> republicarCategoria(UUID id) {
        return restClient.post()
                .uri("/internal/categorias/{id}/republicar", id)
                .retrieve()
                .body(Map.class);
    }

    // Prioridades con su id
    public List<Map<String, Object>> listarPrioridades() {
        return restClient.get()
                .uri("/internal/catalogo/prioridades")
                .retrieve()
                .body(List.class);
    }

    public Map<String, Object> renombrarPrioridad(UUID id, RenombrarPrioridadRequest body) {
        return restClient.put()
                .uri("/internal/catalogo/prioridades/{id}", id)
                .body(body)
                .retrieve()
                .body(Map.class);
    }

    public List<Map<String, Object>> listarCategorias() {
        return restClient.get()
                .uri("/internal/categorias")
                .retrieve()
                .body(List.class);
    }
}
