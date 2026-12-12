package co.portafolio.citas.service;

import co.portafolio.citas.domain.Cita;
import co.portafolio.citas.domain.Empleado;
import co.portafolio.citas.domain.EstadoCita;
import co.portafolio.citas.domain.FranjaHoraria;
import co.portafolio.citas.domain.Horario;
import co.portafolio.citas.domain.Intervalo;
import co.portafolio.citas.domain.Negocio;
import co.portafolio.citas.domain.ReglasAgenda;
import co.portafolio.citas.domain.Servicio;
import co.portafolio.citas.exception.NoEncontradoException;
import co.portafolio.citas.exception.ReglaNegocioException;
import co.portafolio.citas.repository.CitaRepository;
import co.portafolio.citas.repository.DiaLibreRepository;
import co.portafolio.citas.repository.EmpleadoRepository;
import co.portafolio.citas.repository.HorarioRepository;
import co.portafolio.citas.repository.ServicioRepository;
import co.portafolio.citas.web.dto.CitaDtos.DisponibilidadResponse;
import co.portafolio.citas.web.dto.CitaDtos.FranjasEmpleado;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DisponibilidadService {

    static final int DIAS_MAXIMOS = 60;

    private final NegocioService negocios;
    private final ServicioRepository servicios;
    private final EmpleadoRepository empleados;
    private final HorarioRepository horarios;
    private final DiaLibreRepository diasLibres;
    private final CitaRepository citas;
    private final Clock reloj;

    public DisponibilidadService(NegocioService negocios, ServicioRepository servicios, EmpleadoRepository empleados,
            HorarioRepository horarios, DiaLibreRepository diasLibres, CitaRepository citas, Clock reloj) {
        this.negocios = negocios;
        this.servicios = servicios;
        this.empleados = empleados;
        this.horarios = horarios;
        this.diasLibres = diasLibres;
        this.citas = citas;
        this.reloj = reloj;
    }

    @Transactional(readOnly = true)
    public DisponibilidadResponse calcular(String slug, Long servicioId, Long empleadoId, LocalDate fecha) {
        Negocio n = negocios.porSlug(slug);
        LocalDate hoy = LocalDate.now(reloj);
        if (fecha.isBefore(hoy) || fecha.isAfter(hoy.plusDays(DIAS_MAXIMOS))) {
            throw new ReglaNegocioException("FECHA_FUERA_DE_RANGO",
                    "Solo se puede consultar desde hoy hasta " + DIAS_MAXIMOS + " días adelante");
        }
        Servicio s = servicios.findByIdAndNegocioId(servicioId, n.getId())
                .filter(Servicio::isActivo)
                .orElseThrow(() -> new NoEncontradoException("Servicio no encontrado"));

        List<Empleado> candidatos = empleados.findActivosQuePrestan(n.getId(), s.getId());
        if (empleadoId != null) {
            candidatos = candidatos.stream().filter(e -> e.getId().equals(empleadoId)).toList();
        }

        LocalDateTime ahora = LocalDateTime.now(reloj);
        List<FranjasEmpleado> resultado = candidatos.stream()
                .map(e -> new FranjasEmpleado(e.getId(), e.getNombre(), libres(n, s, e, fecha, ahora)))
                .toList();
        return new DisponibilidadResponse(fecha, s.getId(), s.getDuracionMinutos(), resultado);
    }

    private List<LocalDateTime> libres(Negocio n, Servicio s, Empleado e, LocalDate fecha, LocalDateTime ahora) {
        if (diasLibres.existsByEmpleadoIdAndFecha(e.getId(), fecha)) {
            return List.of();
        }
        List<FranjaHoraria> franjas = horarios.findByEmpleadoIdAndDiaSemana(e.getId(), fecha.getDayOfWeek())
                .stream().map(Horario::comoFranja).toList();
        List<Intervalo> ocupados = citas.findOcupadas(
                        e.getId(), fecha.atStartOfDay(), fecha.plusDays(1).atStartOfDay(), EstadoCita.OCUPAN_AGENDA)
                .stream().map(Cita::intervalo).toList();
        return ReglasAgenda.franjasDisponibles(fecha, s.getDuracionMinutos(), n.getIntervaloSlotsMin(),
                franjas, ocupados, ahora, n.getAnticipacionMinimaHoras());
    }
}
