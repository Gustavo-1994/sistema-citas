package co.portafolio.citas.web;

import co.portafolio.citas.domain.Empleado;
import co.portafolio.citas.domain.Negocio;
import co.portafolio.citas.domain.Servicio;
import co.portafolio.citas.repository.EmpleadoRepository;
import co.portafolio.citas.repository.ServicioRepository;
import co.portafolio.citas.service.CitaService;
import co.portafolio.citas.service.DisponibilidadService;
import co.portafolio.citas.service.NegocioService;
import co.portafolio.citas.web.dto.CatalogoDtos.ServicioResponse;
import co.portafolio.citas.web.dto.CitaDtos.CitaPublicaResponse;
import co.portafolio.citas.web.dto.CitaDtos.DisponibilidadResponse;
import co.portafolio.citas.web.dto.CitaDtos.EmpleadoPublico;
import co.portafolio.citas.web.dto.CitaDtos.NegocioPublicoResponse;
import co.portafolio.citas.web.dto.CitaDtos.ReprogramarRequest;
import co.portafolio.citas.web.dto.CitaDtos.ReservaRequest;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/public")
@Tag(name = "Reserva pública")
public class PublicoController {

    private final NegocioService negocios;
    private final ServicioRepository servicios;
    private final EmpleadoRepository empleados;
    private final DisponibilidadService disponibilidad;
    private final CitaService citas;

    public PublicoController(NegocioService negocios, ServicioRepository servicios, EmpleadoRepository empleados,
            DisponibilidadService disponibilidad, CitaService citas) {
        this.negocios = negocios;
        this.servicios = servicios;
        this.empleados = empleados;
        this.disponibilidad = disponibilidad;
        this.citas = citas;
    }

    @GetMapping("/negocios/{slug}")
    @Transactional(readOnly = true)
    public NegocioPublicoResponse negocio(@PathVariable String slug) {
        Negocio n = negocios.porSlug(slug);
        List<ServicioResponse> activos = servicios.findByNegocioIdAndActivoTrueOrderByNombre(n.getId()).stream()
                .map(ServicioResponse::de).toList();
        List<EmpleadoPublico> equipo = empleados.findByNegocioIdOrderByNombre(n.getId()).stream()
                .filter(Empleado::isActivo)
                .map(e -> new EmpleadoPublico(e.getId(), e.getNombre(),
                        e.getServicios().stream().filter(Servicio::isActivo).map(Servicio::getId).sorted().toList()))
                .toList();
        return new NegocioPublicoResponse(n.getNombre(), n.getSlug(), n.getTelefono(), n.getDireccion(),
                n.getAnticipacionMinimaHoras(), n.getHorasCancelacionGratis(), activos, equipo);
    }

    @GetMapping("/negocios/{slug}/disponibilidad")
    public DisponibilidadResponse disponibilidad(@PathVariable String slug, @RequestParam Long servicioId,
            @RequestParam(required = false) Long empleadoId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha) {
        return disponibilidad.calcular(slug, servicioId, empleadoId, fecha);
    }

    @PostMapping("/negocios/{slug}/citas")
    @ResponseStatus(HttpStatus.CREATED)
    public CitaPublicaResponse reservar(@PathVariable String slug, @Valid @RequestBody ReservaRequest r) {
        return CitaPublicaResponse.de(citas.reservar(slug, r));
    }

    @GetMapping("/citas/{token}")
    public CitaPublicaResponse consultar(@PathVariable String token) {
        return CitaPublicaResponse.de(citas.porToken(token));
    }

    @PostMapping("/citas/{token}/confirmar")
    public CitaPublicaResponse confirmar(@PathVariable String token) {
        return CitaPublicaResponse.de(citas.confirmarPorToken(token));
    }

    @PostMapping("/citas/{token}/cancelar")
    public CitaPublicaResponse cancelar(@PathVariable String token) {
        return CitaPublicaResponse.de(citas.cancelarPorToken(token));
    }

    @PutMapping("/citas/{token}/reprogramar")
    public CitaPublicaResponse reprogramar(@PathVariable String token, @Valid @RequestBody ReprogramarRequest r) {
        return CitaPublicaResponse.de(citas.reprogramarPorToken(token, r));
    }
}
