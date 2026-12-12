package co.portafolio.citas.web;

import co.portafolio.citas.security.UsuarioAutenticado;
import co.portafolio.citas.service.NegocioService;
import co.portafolio.citas.web.dto.CatalogoDtos.ConfigNegocioRequest;
import co.portafolio.citas.web.dto.CatalogoDtos.NegocioResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/negocio")
@Tag(name = "Negocio")
public class NegocioController {

    private final NegocioService negocios;

    public NegocioController(NegocioService negocios) {
        this.negocios = negocios;
    }

    @GetMapping
    public NegocioResponse actual(@AuthenticationPrincipal UsuarioAutenticado u) {
        return NegocioResponse.de(negocios.obtener(u.negocioId()));
    }

    @PutMapping
    @PreAuthorize("hasRole('ADMIN')")
    public NegocioResponse configurar(@AuthenticationPrincipal UsuarioAutenticado u,
            @Valid @RequestBody ConfigNegocioRequest r) {
        return NegocioResponse.de(negocios.configurar(u.negocioId(), r));
    }
}
