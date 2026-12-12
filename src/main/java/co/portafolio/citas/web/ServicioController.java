package co.portafolio.citas.web;

import co.portafolio.citas.security.UsuarioAutenticado;
import co.portafolio.citas.service.CatalogoService;
import co.portafolio.citas.web.dto.CatalogoDtos.ServicioRequest;
import co.portafolio.citas.web.dto.CatalogoDtos.ServicioResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/servicios")
@Tag(name = "Servicios")
public class ServicioController {

    private final CatalogoService catalogo;

    public ServicioController(CatalogoService catalogo) {
        this.catalogo = catalogo;
    }

    @GetMapping
    public List<ServicioResponse> listar(@AuthenticationPrincipal UsuarioAutenticado u) {
        return catalogo.listar(u.negocioId()).stream().map(ServicioResponse::de).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public ServicioResponse crear(@AuthenticationPrincipal UsuarioAutenticado u, @Valid @RequestBody ServicioRequest r) {
        return ServicioResponse.de(catalogo.crear(u.negocioId(), r));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ServicioResponse actualizar(@AuthenticationPrincipal UsuarioAutenticado u, @PathVariable Long id,
            @Valid @RequestBody ServicioRequest r) {
        return ServicioResponse.de(catalogo.actualizar(u.negocioId(), id, r));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    public void desactivar(@AuthenticationPrincipal UsuarioAutenticado u, @PathVariable Long id) {
        catalogo.desactivar(u.negocioId(), id);
    }
}
