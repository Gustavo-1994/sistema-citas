package co.portafolio.citas.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import co.portafolio.citas.domain.Cita;
import co.portafolio.citas.domain.Cliente;
import co.portafolio.citas.domain.Empleado;
import co.portafolio.citas.domain.EstadoCita;
import co.portafolio.citas.domain.Horario;
import co.portafolio.citas.domain.Negocio;
import co.portafolio.citas.domain.Rol;
import co.portafolio.citas.domain.Servicio;
import co.portafolio.citas.domain.TipoNotificacion;
import co.portafolio.citas.exception.ConflictoException;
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
import java.math.BigDecimal;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.access.AccessDeniedException;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class CitaServiceTest {

    private static final ZoneId BOGOTA = ZoneId.of("America/Bogota");
    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 11, 20, 10, 0);
    private static final LocalDateTime LUNES_9 = LocalDateTime.of(2026, 11, 23, 9, 0);

    @Mock NegocioService negocios;
    @Mock ServicioRepository servicios;
    @Mock EmpleadoRepository empleados;
    @Mock HorarioRepository horarios;
    @Mock DiaLibreRepository diasLibres;
    @Mock ClienteRepository clientes;
    @Mock CitaRepository citas;
    @Mock ApplicationEventPublisher eventos;

    private CitaService servicio;
    private Negocio negocio;
    private Servicio corte;
    private Empleado ana;

    @BeforeEach
    void preparar() {
        Clock reloj = Clock.fixed(AHORA.atZone(BOGOTA).toInstant(), BOGOTA);
        servicio = new CitaService(negocios, servicios, empleados, horarios, diasLibres, clientes, citas, eventos, reloj);

        negocio = new Negocio();
        negocio.setId(1L);
        negocio.setNombre("Barbería Centro");
        negocio.setSlug("barberia");
        negocio.setAnticipacionMinimaHoras(2);
        negocio.setHorasCancelacionGratis(4);
        negocio.setLimiteInasistencias(3);

        corte = new Servicio();
        corte.setId(10L);
        corte.setNegocio(negocio);
        corte.setNombre("Corte");
        corte.setDuracionMinutos(30);
        corte.setPrecio(new BigDecimal("25000"));

        ana = new Empleado();
        ana.setId(20L);
        ana.setNegocio(negocio);
        ana.setNombre("Ana");
        ana.setServicios(Set.of(corte));

        Horario lunes = new Horario();
        lunes.setEmpleado(ana);
        lunes.setDiaSemana(DayOfWeek.MONDAY);
        lunes.setHoraInicio(LocalTime.of(8, 0));
        lunes.setHoraFin(LocalTime.of(12, 0));

        when(negocios.porSlug("barberia")).thenReturn(negocio);
        when(servicios.findByIdAndNegocioId(10L, 1L)).thenReturn(Optional.of(corte));
        when(empleados.bloquear(20L)).thenReturn(Optional.of(ana));
        when(horarios.findByEmpleadoIdAndDiaSemana(20L, DayOfWeek.MONDAY)).thenReturn(List.of(lunes));
        when(diasLibres.existsByEmpleadoIdAndFecha(anyLong(), any())).thenReturn(false);
        when(citas.findOcupadas(anyLong(), any(), any(), any())).thenReturn(List.of());
        when(clientes.findByNegocioIdAndEmailIgnoreCase(eq(1L), any())).thenReturn(Optional.empty());
        when(clientes.save(any(Cliente.class))).thenAnswer(i -> i.getArgument(0));
        when(citas.save(any(Cita.class))).thenAnswer(i -> {
            Cita c = i.getArgument(0);
            c.setId(99L);
            return c;
        });
    }

    private ReservaRequest reserva(LocalDateTime inicio) {
        return new ReservaRequest(10L, 20L, inicio, "Luis", "Luis@Correo.co", "3001234567", null);
    }

    private Cita citaExistente(LocalDateTime inicio, EstadoCita estado) {
        Cliente cliente = new Cliente();
        cliente.setNegocio(negocio);
        cliente.setEmail("luis@correo.co");
        Cita c = new Cita();
        c.setId(50L);
        c.setNegocio(negocio);
        c.setEmpleado(ana);
        c.setServicio(corte);
        c.setCliente(cliente);
        c.setInicio(inicio);
        c.setFin(inicio.plusMinutes(30));
        c.setEstado(estado);
        c.setToken("tok");
        return c;
    }

    @Test
    void reservaValidaCalculaFinGeneraTokenYPublicaEvento() {
        Cita c = servicio.reservar("barberia", reserva(LUNES_9));

        assertThat(c.getFin()).isEqualTo(LUNES_9.plusMinutes(30));
        assertThat(c.getEstado()).isEqualTo(EstadoCita.RESERVADA);
        assertThat(c.getToken()).hasSize(36);
        assertThat(c.getCliente().getEmail()).isEqualTo("luis@correo.co");
        ArgumentCaptor<CitaEvento> evento = ArgumentCaptor.forClass(CitaEvento.class);
        verify(eventos).publishEvent(evento.capture());
        assertThat(evento.getValue()).isEqualTo(new CitaEvento(99L, TipoNotificacion.RESERVA));
    }

    @Test
    void citaQueTerminaJustoCuandoEmpiezaOtraEsValida() {
        when(citas.findOcupadas(anyLong(), any(), any(), any()))
                .thenReturn(List.of(citaExistente(LUNES_9.plusMinutes(30), EstadoCita.RESERVADA)));
        assertThat(servicio.reservar("barberia", reserva(LUNES_9)).getId()).isEqualTo(99L);
    }

    @Test
    void cruceConOtraCitaDelMismoEmpleadoSeRechaza() {
        when(citas.findOcupadas(anyLong(), any(), any(), any()))
                .thenReturn(List.of(citaExistente(LUNES_9.plusMinutes(15), EstadoCita.CONFIRMADA)));

        assertThatThrownBy(() -> servicio.reservar("barberia", reserva(LUNES_9)))
                .isInstanceOf(ConflictoException.class)
                .hasFieldOrPropertyWithValue("codigo", "CRUCE_DE_HORARIO");
        verify(citas, never()).save(any());
    }

    @Test
    void reservaALaHoraExactaDeCierreSeRechaza() {
        assertThatThrownBy(() -> servicio.reservar("barberia", reserva(LUNES_9.withHour(12))))
                .hasFieldOrPropertyWithValue("codigo", "FUERA_DE_HORARIO");
    }

    @Test
    void citaQueTerminaJustoAlCierreEsValida() {
        assertThat(servicio.reservar("barberia", reserva(LUNES_9.withHour(11).withMinute(30)))).isNotNull();
    }

    @Test
    void reservaSinAnticipacionSuficienteSeRechaza() {
        assertThatThrownBy(() -> servicio.reservar("barberia", reserva(AHORA.plusHours(1))))
                .hasFieldOrPropertyWithValue("codigo", "ANTICIPACION_INSUFICIENTE");
    }

    @Test
    void reservaEnDiaLibreSeRechaza() {
        when(diasLibres.existsByEmpleadoIdAndFecha(20L, LUNES_9.toLocalDate())).thenReturn(true);
        assertThatThrownBy(() -> servicio.reservar("barberia", reserva(LUNES_9)))
                .hasFieldOrPropertyWithValue("codigo", "DIA_LIBRE");
    }

    @Test
    void empleadoQueNoPrestaElServicioSeRechaza() {
        ana.setServicios(Set.of());
        assertThatThrownBy(() -> servicio.reservar("barberia", reserva(LUNES_9)))
                .hasFieldOrPropertyWithValue("codigo", "EMPLEADO_NO_PRESTA_SERVICIO");
    }

    @Test
    void cancelacionConTiempoEsGratis() {
        Cita c = citaExistente(LUNES_9, EstadoCita.RESERVADA);
        when(citas.findByToken("tok")).thenReturn(Optional.of(c));

        servicio.cancelarPorToken("tok");

        assertThat(c.getEstado()).isEqualTo(EstadoCita.CANCELADA);
        assertThat(c.isCancelacionTardia()).isFalse();
        verify(eventos).publishEvent(new CitaEvento(50L, TipoNotificacion.CANCELACION));
    }

    @Test
    void cancelacionExactamenteEnElLimiteEsGratis() {
        Cita c = citaExistente(AHORA.plusHours(4), EstadoCita.RESERVADA);
        when(citas.findByToken("tok")).thenReturn(Optional.of(c));
        servicio.cancelarPorToken("tok");
        assertThat(c.isCancelacionTardia()).isFalse();
    }

    @Test
    void cancelacionDentroDelPlazoQuedaTardia() {
        Cita c = citaExistente(AHORA.plusHours(3), EstadoCita.CONFIRMADA);
        when(citas.findByToken("tok")).thenReturn(Optional.of(c));
        servicio.cancelarPorToken("tok");
        assertThat(c.isCancelacionTardia()).isTrue();
    }

    @Test
    void noSeCancelaUnaCitaYaIniciada() {
        when(citas.findByToken("tok")).thenReturn(Optional.of(citaExistente(AHORA.minusMinutes(5), EstadoCita.RESERVADA)));
        assertThatThrownBy(() -> servicio.cancelarPorToken("tok")).hasFieldOrPropertyWithValue("codigo", "CITA_YA_INICIO");
    }

    @Test
    void noSeCancelaUnaCitaCancelada() {
        when(citas.findByToken("tok")).thenReturn(Optional.of(citaExistente(LUNES_9, EstadoCita.CANCELADA)));
        assertThatThrownBy(() -> servicio.cancelarPorToken("tok"))
                .hasFieldOrPropertyWithValue("codigo", "CITA_NO_MODIFICABLE");
    }

    @Test
    void confirmarEsIdempotente() {
        Cita c = citaExistente(LUNES_9, EstadoCita.RESERVADA);
        when(citas.findByToken("tok")).thenReturn(Optional.of(c));
        servicio.confirmarPorToken("tok");
        servicio.confirmarPorToken("tok");
        assertThat(c.getEstado()).isEqualTo(EstadoCita.CONFIRMADA);
    }

    @Test
    void reprogramarExcluyeLaPropiaCitaDelCruce() {
        Cita c = citaExistente(LUNES_9, EstadoCita.CONFIRMADA);
        c.setRecordatorioEnviado(true);
        when(citas.findByToken("tok")).thenReturn(Optional.of(c));
        when(citas.findOcupadas(anyLong(), any(), any(), any())).thenReturn(List.of(c));

        servicio.reprogramarPorToken("tok", new ReprogramarRequest(20L, LUNES_9.plusMinutes(15)));

        assertThat(c.getInicio()).isEqualTo(LUNES_9.plusMinutes(15));
        assertThat(c.getEstado()).isEqualTo(EstadoCita.RESERVADA);
        assertThat(c.isRecordatorioEnviado()).isFalse();
    }

    @Test
    void reprogramarFueraDelPlazoSeRechaza() {
        when(citas.findByToken("tok")).thenReturn(Optional.of(citaExistente(AHORA.plusHours(3), EstadoCita.RESERVADA)));
        assertThatThrownBy(() -> servicio.reprogramarPorToken("tok", new ReprogramarRequest(20L, LUNES_9)))
                .hasFieldOrPropertyWithValue("codigo", "REPROGRAMACION_TARDIA");
    }

    @Test
    void terceraInasistenciaMarcaAlCliente() {
        UsuarioAutenticado admin = new UsuarioAutenticado(1L, 1L, null, Rol.ADMIN, "a@a.co");
        Cita c = citaExistente(AHORA.minusHours(1), EstadoCita.RESERVADA);
        c.getCliente().setInasistencias(2);
        when(citas.findByIdAndNegocioId(50L, 1L)).thenReturn(Optional.of(c));

        servicio.cambiarEstado(admin, 50L, EstadoCita.NO_ASISTIO);

        assertThat(c.getCliente().getInasistencias()).isEqualTo(3);
        assertThat(c.getCliente().isMarcado()).isTrue();
    }

    @Test
    void segundaInasistenciaNoMarca() {
        UsuarioAutenticado admin = new UsuarioAutenticado(1L, 1L, null, Rol.ADMIN, "a@a.co");
        Cita c = citaExistente(AHORA.minusHours(1), EstadoCita.CONFIRMADA);
        c.getCliente().setInasistencias(1);
        when(citas.findByIdAndNegocioId(50L, 1L)).thenReturn(Optional.of(c));
        servicio.cambiarEstado(admin, 50L, EstadoCita.NO_ASISTIO);
        assertThat(c.getCliente().isMarcado()).isFalse();
    }

    @Test
    void noSeMarcaAtendidaAntesDeEmpezar() {
        UsuarioAutenticado admin = new UsuarioAutenticado(1L, 1L, null, Rol.ADMIN, "a@a.co");
        when(citas.findByIdAndNegocioId(50L, 1L)).thenReturn(Optional.of(citaExistente(LUNES_9, EstadoCita.RESERVADA)));
        assertThatThrownBy(() -> servicio.cambiarEstado(admin, 50L, EstadoCita.ATENDIDA))
                .hasFieldOrPropertyWithValue("codigo", "CITA_NO_HA_INICIADO");
    }

    @Test
    void transicionInvalidaSeRechaza() {
        UsuarioAutenticado admin = new UsuarioAutenticado(1L, 1L, null, Rol.ADMIN, "a@a.co");
        when(citas.findByIdAndNegocioId(50L, 1L)).thenReturn(Optional.of(citaExistente(LUNES_9, EstadoCita.CANCELADA)));
        assertThatThrownBy(() -> servicio.cambiarEstado(admin, 50L, EstadoCita.CONFIRMADA))
                .isInstanceOf(ReglaNegocioException.class)
                .hasFieldOrPropertyWithValue("codigo", "TRANSICION_INVALIDA");
    }

    @Test
    void empleadoNoGestionaCitasAjenas() {
        UsuarioAutenticado otro = new UsuarioAutenticado(2L, 1L, 77L, Rol.EMPLEADO, "e@a.co");
        when(citas.findByIdAndNegocioId(50L, 1L)).thenReturn(Optional.of(citaExistente(LUNES_9, EstadoCita.RESERVADA)));
        assertThatThrownBy(() -> servicio.cambiarEstado(otro, 50L, EstadoCita.CONFIRMADA))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void empleadoSoloVeSuAgenda() {
        UsuarioAutenticado emp = new UsuarioAutenticado(2L, 1L, 20L, Rol.EMPLEADO, "e@a.co");
        servicio.agenda(emp, LUNES_9.toLocalDate(), LUNES_9.toLocalDate(), 999L);
        verify(citas).findAgenda(eq(1L), eq(20L), any(), any());
    }
}
