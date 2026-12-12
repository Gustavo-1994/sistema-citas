package co.portafolio.citas.web.dto;

import co.portafolio.citas.domain.DiaLibre;
import co.portafolio.citas.domain.Empleado;
import co.portafolio.citas.domain.Horario;
import co.portafolio.citas.domain.Negocio;
import co.portafolio.citas.domain.Servicio;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public final class CatalogoDtos {

    private CatalogoDtos() {
    }

    public record NegocioResponse(
            Long id, String nombre, String slug, String telefono, String direccion,
            int anticipacionMinimaHoras, int horasCancelacionGratis, int intervaloSlotsMin, int limiteInasistencias) {

        public static NegocioResponse de(Negocio n) {
            return new NegocioResponse(n.getId(), n.getNombre(), n.getSlug(), n.getTelefono(), n.getDireccion(),
                    n.getAnticipacionMinimaHoras(), n.getHorasCancelacionGratis(), n.getIntervaloSlotsMin(),
                    n.getLimiteInasistencias());
        }
    }

    public record ConfigNegocioRequest(
            @NotBlank @Size(max = 100) String nombre,
            @Size(max = 30) String telefono,
            @Size(max = 150) String direccion,
            @Min(0) @Max(168) int anticipacionMinimaHoras,
            @Min(0) @Max(168) int horasCancelacionGratis,
            @Min(5) @Max(120) int intervaloSlotsMin,
            @Min(1) @Max(20) int limiteInasistencias) {
    }

    public record ServicioRequest(
            @NotBlank @Size(max = 100) String nombre,
            @Min(5) @Max(480) int duracionMinutos,
            @NotNull @DecimalMin("0.00") BigDecimal precio,
            Boolean activo) {
    }

    public record ServicioResponse(Long id, String nombre, int duracionMinutos, BigDecimal precio, boolean activo) {

        public static ServicioResponse de(Servicio s) {
            return new ServicioResponse(s.getId(), s.getNombre(), s.getDuracionMinutos(), s.getPrecio(), s.isActivo());
        }
    }

    public record EmpleadoRequest(
            @NotBlank @Size(max = 100) String nombre,
            Set<Long> servicioIds,
            Boolean activo,
            @Email @Size(max = 120) String email,
            @Size(min = 8, max = 72) String password) {
    }

    public record EmpleadoResponse(Long id, String nombre, boolean activo, Set<Long> servicioIds, String email) {

        public static EmpleadoResponse de(Empleado e) {
            return new EmpleadoResponse(e.getId(), e.getNombre(), e.isActivo(),
                    e.getServicios().stream().map(Servicio::getId).collect(Collectors.toSet()),
                    e.getUsuario() == null ? null : e.getUsuario().getEmail());
        }
    }

    public record FranjaRequest(@NotNull DayOfWeek dia, @NotNull LocalTime inicio, @NotNull LocalTime fin) {
    }

    public record HorarioRequest(@NotNull @Valid List<FranjaRequest> franjas) {
    }

    public record FranjaResponse(Long id, DayOfWeek dia, LocalTime inicio, LocalTime fin) {

        public static FranjaResponse de(Horario h) {
            return new FranjaResponse(h.getId(), h.getDiaSemana(), h.getHoraInicio(), h.getHoraFin());
        }
    }

    public record DiaLibreRequest(@NotNull LocalDate fecha, @Size(max = 120) String motivo) {
    }

    public record DiaLibreResponse(Long id, LocalDate fecha, String motivo) {

        public static DiaLibreResponse de(DiaLibre d) {
            return new DiaLibreResponse(d.getId(), d.getFecha(), d.getMotivo());
        }
    }
}
