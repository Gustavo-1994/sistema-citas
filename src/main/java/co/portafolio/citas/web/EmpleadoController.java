package co.portafolio.citas.web;

import co.portafolio.citas.security.UsuarioAutenticado;
import co.portafolio.citas.service.EmpleadoService;
import co.portafolio.citas.web.dto.CatalogoDtos.DiaLibreRequest;
import co.portafolio.citas.web.dto.CatalogoDtos.DiaLibreResponse;
import co.portafolio.citas.web.dto.CatalogoDtos.EmpleadoRequest;
import co.portafolio.citas.web.dto.CatalogoDtos.EmpleadoResponse;
import co.portafolio.citas.web.dto.CatalogoDtos.FranjaResponse;
import co.portafolio.citas.web.dto.CatalogoDtos.HorarioRequest;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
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
@RequestMapping("/api/empleados")
@Tag(name = "Empleados")
public class EmpleadoController {

    private final EmpleadoService empleados;

    public EmpleadoController(EmpleadoService empleados) {
        this.empleados = empleados;
    }

    @GetMapping
    public List<EmpleadoResponse> listar(@AuthenticationPrincipal UsuarioAutenticado u) {
        return empleados.listar(u.negocioId()).stream().map(EmpleadoResponse::de).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public EmpleadoResponse crear(@AuthenticationPrincipal UsuarioAutenticado u, @Valid @RequestBody EmpleadoRequest r) {
        return EmpleadoResponse.de(empleados.crear(u.negocioId(), r));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public EmpleadoResponse actualizar(@AuthenticationPrincipal UsuarioAutenticado u, @PathVariable Long id,
            @Valid @RequestBody EmpleadoRequest r) {
        return EmpleadoResponse.de(empleados.actualizar(u.negocioId(), id, r));
    }

    @GetMapping("/{id}/horario")
    public List<FranjaResponse> horario(@AuthenticationPrincipal UsuarioAutenticado u, @PathVariable Long id) {
        exigirPropio(u, id);
        return empleados.horario(u.negocioId(), id).stream().map(FranjaResponse::de).toList();
    }

    @PutMapping("/{id}/horario")
    @PreAuthorize("hasRole('ADMIN')")
    public List<FranjaResponse> reemplazarHorario(@AuthenticationPrincipal UsuarioAutenticado u, @PathVariable Long id,
            @Valid @RequestBody HorarioRequest r) {
        return empleados.reemplazarHorario(u.negocioId(), id, r.franjas()).stream().map(FranjaResponse::de).toList();
    }

    @GetMapping("/{id}/dias-libres")
    public List<DiaLibreResponse> diasLibres(@AuthenticationPrincipal UsuarioAutenticado u, @PathVariable Long id) {
        exigirPropio(u, id);
        return empleados.diasLibres(u.negocioId(), id).stream().map(DiaLibreResponse::de).toList();
    }

    @PostMapping("/{id}/dias-libres")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public DiaLibreResponse agregarDiaLibre(@AuthenticationPrincipal UsuarioAutenticado u, @PathVariable Long id,
            @Valid @RequestBody DiaLibreRequest r) {
        return DiaLibreResponse.de(empleados.agregarDiaLibre(u.negocioId(), id, r));
    }

    @DeleteMapping("/dias-libres/{diaLibreId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    public void eliminarDiaLibre(@AuthenticationPrincipal UsuarioAutenticado u, @PathVariable Long diaLibreId) {
        empleados.eliminarDiaLibre(u.negocioId(), diaLibreId);
    }

    private void exigirPropio(UsuarioAutenticado u, Long empleadoId) {
        if (!u.esAdmin() && !empleadoId.equals(u.empleadoId())) {
            throw new AccessDeniedException("Solo puede consultar su propia información");
        }
    }
}
