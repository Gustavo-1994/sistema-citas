package co.portafolio.citas.service;

import co.portafolio.citas.domain.Cita;
import co.portafolio.citas.domain.Cliente;
import co.portafolio.citas.domain.Empleado;
import co.portafolio.citas.domain.EstadoCita;
import co.portafolio.citas.domain.FranjaHoraria;
import co.portafolio.citas.domain.Horario;
import co.portafolio.citas.domain.Intervalo;
import co.portafolio.citas.domain.Negocio;
import co.portafolio.citas.domain.ReglasAgenda;
import co.portafolio.citas.domain.Servicio;
import co.portafolio.citas.domain.TipoNotificacion;
import co.portafolio.citas.exception.ConflictoException;
import co.portafolio.citas.exception.NoEncontradoException;
import co.portafolio.citas.exception.ReglaNegocioException;
import co.portafolio.citas.repository.CitaRepository;
import co.portafolio.citas.repository.ClienteRepository;
import co.portafolio.citas.repository.DiaLibreRepository;
import co.portafolio.citas.repository.EmpleadoRepository;
import co.portafolio.citas.repository.HorarioRepository;
import co.portafolio.citas.repository.ServicioRepository;
import co.portafolio.citas.security.UsuarioAutenticado;
import co.portafolio.citas.web.dto.CitaDtos.ReprogramarRequest;
import co.portafolio.citas.web.dto.CitaDtos.ReservaRequest;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CitaService {

    private final NegocioService negocios;
    private final ServicioRepository servicios;
    private final EmpleadoRepository empleados;
    private final HorarioRepository horarios;
    private final DiaLibreRepository diasLibres;
    private final ClienteRepository clientes;
    private final CitaRepository citas;
    private final ApplicationEventPublisher eventos;
    private final Clock reloj;

    public CitaService(NegocioService negocios, ServicioRepository servicios, EmpleadoRepository empleados,
            HorarioRepository horarios, DiaLibreRepository diasLibres, ClienteRepository clientes,
            CitaRepository citas, ApplicationEventPublisher eventos, Clock reloj) {
        this.negocios = negocios;
        this.servicios = servicios;
        this.empleados = empleados;
        this.horarios = horarios;
        this.diasLibres = diasLibres;
        this.clientes = clientes;
        this.citas = citas;
        this.eventos = eventos;
        this.reloj = reloj;
    }

    @Transactional
    public Cita reservar(String slug, ReservaRequest r) {
        Negocio n = negocios.porSlug(slug);
        Servicio s = servicioActivo(n, r.servicioId());
        Empleado e = empleadoBloqueado(n, r.empleadoId());
        if (!e.prestaServicio(s.getId())) {
            throw new ReglaNegocioException("EMPLEADO_NO_PRESTA_SERVICIO", e.getNombre() + " no presta este servicio");
        }
        Intervalo iv = new Intervalo(r.inicio(), r.inicio().plusMinutes(s.getDuracionMinutos()));
        validarFranja(n, e, iv, null);

        LocalDateTime ahora = ahora();
        Cita c = new Cita();
        c.setNegocio(n);
        c.setServicio(s);
        c.setEmpleado(e);
        c.setCliente(clienteDe(n, r));
        c.setInicio(iv.inicio());
        c.setFin(iv.fin());
        c.setEstado(EstadoCita.RESERVADA);
        c.setToken(UUID.randomUUID().toString());
        c.setNotas(r.notas());
        c.setCreadaEn(ahora);
        c.setActualizadaEn(ahora);
        citas.save(c);
        eventos.publishEvent(new CitaEvento(c.getId(), TipoNotificacion.RESERVA));
        return c;
    }

    @Transactional(readOnly = true)
    public Cita porToken(String token) {
        return citas.findByToken(token).orElseThrow(() -> new NoEncontradoException("Cita no encontrada"));
    }

    @Transactional
    public Cita confirmarPorToken(String token) {
        Cita c = porToken(token);
        if (c.getEstado() == EstadoCita.CONFIRMADA) {
            return c;
        }
        exigirModificable(c);
        c.setEstado(EstadoCita.CONFIRMADA);
        c.setActualizadaEn(ahora());
        return c;
    }

    @Transactional
    public Cita cancelarPorToken(String token) {
        Cita c = porToken(token);
        exigirModificable(c);
        c.setCancelacionTardia(ReglasAgenda.cancelacionEsTardia(
                ahora(), c.getInicio(), c.getNegocio().getHorasCancelacionGratis()));
        c.setEstado(EstadoCita.CANCELADA);
        c.setActualizadaEn(ahora());
        eventos.publishEvent(new CitaEvento(c.getId(), TipoNotificacion.CANCELACION));
        return c;
    }

    @Transactional
    public Cita reprogramarPorToken(String token, ReprogramarRequest r) {
        Cita c = porToken(token);
        exigirModificable(c);
        Negocio n = c.getNegocio();
        if (ReglasAgenda.cancelacionEsTardia(ahora(), c.getInicio(), n.getHorasCancelacionGratis())) {
            throw new ReglaNegocioException("REPROGRAMACION_TARDIA", "Solo se puede reprogramar hasta "
                    + n.getHorasCancelacionGratis() + " horas antes de la cita");
        }
        Empleado e = empleadoBloqueado(n, r.empleadoId());
        if (!e.prestaServicio(c.getServicio().getId())) {
            throw new ReglaNegocioException("EMPLEADO_NO_PRESTA_SERVICIO", e.getNombre() + " no presta este servicio");
        }
        Intervalo iv = new Intervalo(r.inicio(), r.inicio().plusMinutes(c.getServicio().getDuracionMinutos()));
        validarFranja(n, e, iv, c.getId());

        c.setEmpleado(e);
        c.setInicio(iv.inicio());
        c.setFin(iv.fin());
        c.setEstado(EstadoCita.RESERVADA);
        c.setRecordatorioEnviado(false);
        c.setActualizadaEn(ahora());
        eventos.publishEvent(new CitaEvento(c.getId(), TipoNotificacion.RESERVA));
        return c;
    }

    @Transactional(readOnly = true)
    public List<Cita> agenda(UsuarioAutenticado u, LocalDate desde, LocalDate hasta, Long empleadoId) {
        if (hasta.isBefore(desde) || desde.plusDays(62).isBefore(hasta)) {
            throw new ReglaNegocioException("RANGO_INVALIDO", "El rango debe ser válido y de máximo 62 días");
        }
        Long filtro = u.esAdmin() ? empleadoId : u.empleadoId();
        if (!u.esAdmin() && filtro == null) {
            return List.of();
        }
        return citas.findAgenda(u.negocioId(), filtro, desde.atStartOfDay(), hasta.plusDays(1).atStartOfDay());
    }

    @Transactional
    public Cita cambiarEstado(UsuarioAutenticado u, Long citaId, EstadoCita destino) {
        Cita c = citas.findByIdAndNegocioId(citaId, u.negocioId())
                .orElseThrow(() -> new NoEncontradoException("Cita no encontrada"));
        if (!u.esAdmin() && !c.getEmpleado().getId().equals(u.empleadoId())) {
            throw new AccessDeniedException("La cita pertenece a otro empleado");
        }
        if (!c.getEstado().puedePasarA(destino)) {
            throw new ReglaNegocioException("TRANSICION_INVALIDA",
                    "No se puede pasar de " + c.getEstado() + " a " + destino);
        }
        LocalDateTime ahora = ahora();
        if ((destino == EstadoCita.ATENDIDA || destino == EstadoCita.NO_ASISTIO) && ahora.isBefore(c.getInicio())) {
            throw new ReglaNegocioException("CITA_NO_HA_INICIADO", "La cita aún no ha comenzado");
        }
        c.setEstado(destino);
        c.setActualizadaEn(ahora);
        if (destino == EstadoCita.NO_ASISTIO) {
            c.getCliente().registrarInasistencia(c.getNegocio().getLimiteInasistencias());
        }
        if (destino == EstadoCita.CANCELADA) {
            eventos.publishEvent(new CitaEvento(c.getId(), TipoNotificacion.CANCELACION));
        }
        return c;
    }

    void validarFranja(Negocio n, Empleado e, Intervalo iv, Long excluirCitaId) {
        if (!ReglasAgenda.cumpleAnticipacion(ahora(), iv.inicio(), n.getAnticipacionMinimaHoras())) {
            throw new ReglaNegocioException("ANTICIPACION_INSUFICIENTE",
                    "Las citas se reservan con al menos " + n.getAnticipacionMinimaHoras() + " horas de anticipación");
        }
        if (diasLibres.existsByEmpleadoIdAndFecha(e.getId(), iv.inicio().toLocalDate())) {
            throw new ReglaNegocioException("DIA_LIBRE", e.getNombre() + " no atiende ese día");
        }
        List<FranjaHoraria> franjas = horarios.findByEmpleadoIdAndDiaSemana(e.getId(), iv.inicio().getDayOfWeek())
                .stream().map(Horario::comoFranja).toList();
        if (!ReglasAgenda.dentroDeHorario(iv, franjas)) {
            throw new ReglaNegocioException("FUERA_DE_HORARIO", "La cita queda fuera del horario de " + e.getNombre());
        }
        List<Intervalo> ocupados = citas.findOcupadas(e.getId(), iv.inicio(), iv.fin(), EstadoCita.OCUPAN_AGENDA)
                .stream()
                .filter(c -> !c.getId().equals(excluirCitaId))
                .map(Cita::intervalo)
                .toList();
        if (ReglasAgenda.cruzaConAlguno(iv, ocupados)) {
            throw new ConflictoException("CRUCE_DE_HORARIO", "Ese horario ya está ocupado");
        }
    }

    private void exigirModificable(Cita c) {
        if (c.getEstado().esFinal()) {
            throw new ReglaNegocioException("CITA_NO_MODIFICABLE", "La cita ya está " + c.getEstado());
        }
        if (!ahora().isBefore(c.getInicio())) {
            throw new ReglaNegocioException("CITA_YA_INICIO", "La cita ya comenzó");
        }
    }

    private Servicio servicioActivo(Negocio n, Long servicioId) {
        return servicios.findByIdAndNegocioId(servicioId, n.getId())
                .filter(Servicio::isActivo)
                .orElseThrow(() -> new NoEncontradoException("Servicio no encontrado"));
    }

    private Empleado empleadoBloqueado(Negocio n, Long empleadoId) {
        return empleados.bloquear(empleadoId)
                .filter(e -> e.getNegocio().getId().equals(n.getId()) && e.isActivo())
                .orElseThrow(() -> new NoEncontradoException("Empleado no encontrado"));
    }

    private Cliente clienteDe(Negocio n, ReservaRequest r) {
        Cliente c = clientes.findByNegocioIdAndEmailIgnoreCase(n.getId(), r.email()).orElseGet(() -> {
            Cliente nuevo = new Cliente();
            nuevo.setNegocio(n);
            nuevo.setEmail(r.email().toLowerCase());
            return nuevo;
        });
        c.setNombre(r.nombre().trim());
        if (r.telefono() != null && !r.telefono().isBlank()) {
            c.setTelefono(r.telefono());
        }
        return clientes.save(c);
    }

    private LocalDateTime ahora() {
        return LocalDateTime.now(reloj);
    }
}
