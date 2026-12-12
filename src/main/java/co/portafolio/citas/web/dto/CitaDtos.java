package co.portafolio.citas.web.dto;

import co.portafolio.citas.domain.Cita;
import co.portafolio.citas.domain.Cliente;
import co.portafolio.citas.domain.EstadoCita;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public final class CitaDtos {

    private CitaDtos() {
    }

    public record CitaResponse(
            Long id, LocalDateTime inicio, LocalDateTime fin, EstadoCita estado,
            Long servicioId, String servicioNombre, Long empleadoId, String empleadoNombre,
            Long clienteId, String clienteNombre, String clienteEmail, String clienteTelefono,
            boolean clienteMarcado, boolean clienteExigeConfirmacion, boolean cancelacionTardia, String notas) {

        public static CitaResponse de(Cita c) {
            Cliente cl = c.getCliente();
            return new CitaResponse(c.getId(), c.getInicio(), c.getFin(), c.getEstado(),
                    c.getServicio().getId(), c.getServicio().getNombre(),
                    c.getEmpleado().getId(), c.getEmpleado().getNombre(),
                    cl.getId(), cl.getNombre(), cl.getEmail(), cl.getTelefono(),
                    cl.isMarcado(), cl.isExigeConfirmacion(), c.isCancelacionTardia(), c.getNotas());
        }
    }

    public record CambioEstadoRequest(@NotNull EstadoCita estado) {
    }

    public record ClienteResponse(
            Long id, String nombre, String email, String telefono,
            int inasistencias, boolean marcado, boolean exigeConfirmacion) {

        public static ClienteResponse de(Cliente c) {
            return new ClienteResponse(c.getId(), c.getNombre(), c.getEmail(), c.getTelefono(),
                    c.getInasistencias(), c.isMarcado(), c.isExigeConfirmacion());
        }
    }

    public record ExigirConfirmacionRequest(boolean exige) {
    }

    public record ReservaRequest(
            @NotNull Long servicioId,
            @NotNull Long empleadoId,
            @NotNull LocalDateTime inicio,
            @NotBlank @Size(max = 100) String nombre,
            @NotBlank @Email @Size(max = 120) String email,
            @Size(max = 30) String telefono,
            @Size(max = 300) String notas) {
    }

    public record ReprogramarRequest(@NotNull Long empleadoId, @NotNull LocalDateTime inicio) {
    }

    public record CitaPublicaResponse(
            String token, String negocioNombre, String negocioSlug, String servicio, Long servicioId,
            String empleado, Long empleadoId, LocalDateTime inicio, LocalDateTime fin, EstadoCita estado,
            LocalDateTime cancelacionGratisHasta, boolean exigeConfirmacion) {

        public static CitaPublicaResponse de(Cita c) {
            return new CitaPublicaResponse(c.getToken(), c.getNegocio().getNombre(), c.getNegocio().getSlug(),
                    c.getServicio().getNombre(), c.getServicio().getId(),
                    c.getEmpleado().getNombre(), c.getEmpleado().getId(),
                    c.getInicio(), c.getFin(), c.getEstado(),
                    c.getInicio().minusHours(c.getNegocio().getHorasCancelacionGratis()),
                    c.getCliente().isExigeConfirmacion());
        }
    }

    public record FranjasEmpleado(Long empleadoId, String empleadoNombre, List<LocalDateTime> inicios) {
    }

    public record DisponibilidadResponse(LocalDate fecha, Long servicioId, int duracionMinutos,
            List<FranjasEmpleado> empleados) {
    }

    public record EmpleadoPublico(Long id, String nombre, List<Long> servicioIds) {
    }

    public record NegocioPublicoResponse(
            String nombre, String slug, String telefono, String direccion,
            int anticipacionMinimaHoras, int horasCancelacionGratis,
            List<CatalogoDtos.ServicioResponse> servicios, List<EmpleadoPublico> empleados) {
    }

    public record ConteoServicio(String servicio, long cantidad) {
    }

    public record ReporteResponse(
            LocalDate desde, LocalDate hasta, long totalCitas, Map<EstadoCita, Long> porEstado,
            long inasistencias, double tasaInasistencia, long cancelacionesTardias,
            List<ConteoServicio> serviciosMasPedidos, List<ClienteResponse> clientesMarcados) {
    }
}
