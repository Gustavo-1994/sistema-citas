package co.portafolio.citas.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import co.portafolio.citas.config.AppProperties;
import co.portafolio.citas.domain.Cita;
import co.portafolio.citas.domain.TipoNotificacion;
import co.portafolio.citas.repository.CitaRepository;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class RecordatorioServiceTest {

    private static final ZoneId BOGOTA = ZoneId.of("America/Bogota");
    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 11, 22, 9, 0);

    @Mock CitaRepository citas;
    @Mock NotificacionService notificaciones;

    private RecordatorioService crear() {
        AppProperties props = new AppProperties("America/Bogota", "http://localhost", "x@x.co",
                new AppProperties.Jwt("x".repeat(32), 60), new AppProperties.Recordatorio(24));
        return new RecordatorioService(citas, notificaciones, Clock.fixed(AHORA.atZone(BOGOTA).toInstant(), BOGOTA), props);
    }

    @Test
    void buscaCitasEnLasProximas24HorasYLasMarca() {
        Cita ok = new Cita();
        Cita falla = new Cita();
        when(citas.findPendientesDeRecordatorio(any(), any(), any())).thenReturn(List.of(ok, falla));
        when(notificaciones.enviar(ok, TipoNotificacion.RECORDATORIO)).thenReturn(true);
        when(notificaciones.enviar(falla, TipoNotificacion.RECORDATORIO)).thenReturn(false);

        int enviados = crear().enviarPendientes();

        assertThat(enviados).isEqualTo(1);
        assertThat(ok.isRecordatorioEnviado()).isTrue();
        assertThat(falla.isRecordatorioEnviado()).isFalse();
        verify(citas).findPendientesDeRecordatorio(org.mockito.ArgumentMatchers.eq(AHORA),
                org.mockito.ArgumentMatchers.eq(AHORA.plusHours(24)), any());
    }
}
