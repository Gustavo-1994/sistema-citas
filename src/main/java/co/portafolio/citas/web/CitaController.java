package co.portafolio.citas.web;

import co.portafolio.citas.security.UsuarioAutenticado;
import co.portafolio.citas.service.CitaService;
import co.portafolio.citas.service.ClienteService;
import co.portafolio.citas.service.ReporteService;
import co.portafolio.citas.web.dto.CitaDtos.CambioEstadoRequest;
import co.portafolio.citas.web.dto.CitaDtos.CitaResponse;
import co.portafolio.citas.web.dto.CitaDtos.ClienteResponse;
import co.portafolio.citas.web.dto.CitaDtos.ExigirConfirmacionRequest;
import co.portafolio.citas.web.dto.CitaDtos.ReporteResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
@Tag(name = "Agenda")
public class CitaController {

    private final CitaService citas;
    private final ClienteService clientes;
    private final ReporteService reportes;

    public CitaController(CitaService citas, ClienteService clientes, ReporteService reportes) {
        this.citas = citas;
        this.clientes = clientes;
        this.reportes = reportes;
    }

    @GetMapping("/citas")
    public List<CitaResponse> agenda(@AuthenticationPrincipal UsuarioAutenticado u,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            @RequestParam(required = false) Long empleadoId) {
        return citas.agenda(u, desde, hasta, empleadoId).stream().map(CitaResponse::de).toList();
    }

    @PatchMapping("/citas/{id}/estado")
    public CitaResponse cambiarEstado(@AuthenticationPrincipal UsuarioAutenticado u, @PathVariable Long id,
            @Valid @RequestBody CambioEstadoRequest r) {
        return CitaResponse.de(citas.cambiarEstado(u, id, r.estado()));
    }

    @GetMapping("/clientes")
    public List<ClienteResponse> clientes(@AuthenticationPrincipal UsuarioAutenticado u) {
        return clientes.listar(u.negocioId()).stream().map(ClienteResponse::de).toList();
    }

    @PatchMapping("/clientes/{id}/exigir-confirmacion")
    @PreAuthorize("hasRole('ADMIN')")
    public ClienteResponse exigirConfirmacion(@AuthenticationPrincipal UsuarioAutenticado u, @PathVariable Long id,
            @RequestBody ExigirConfirmacionRequest r) {
        return ClienteResponse.de(clientes.exigirConfirmacion(u.negocioId(), id, r.exige()));
    }

    @GetMapping("/reportes")
    @PreAuthorize("hasRole('ADMIN')")
    public ReporteResponse reporte(@AuthenticationPrincipal UsuarioAutenticado u,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        return reportes.generar(u.negocioId(), desde, hasta);
    }
}
