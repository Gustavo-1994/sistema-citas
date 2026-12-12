package co.portafolio.citas.service;

import co.portafolio.citas.config.AppProperties;
import co.portafolio.citas.domain.Cita;
import co.portafolio.citas.domain.EstadoCita;
import co.portafolio.citas.domain.TipoNotificacion;
import co.portafolio.citas.repository.CitaRepository;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RecordatorioService {

    private static final Logger log = LoggerFactory.getLogger(RecordatorioService.class);

    private final CitaRepository citas;
    private final NotificacionService notificaciones;
    private final Clock reloj;
    private final int horasAntes;

    public RecordatorioService(CitaRepository citas, NotificacionService notificaciones, Clock reloj,
            AppProperties props) {
        this.citas = citas;
        this.notificaciones = notificaciones;
        this.reloj = reloj;
        this.horasAntes = props.recordatorio().horasAntes();
    }

    @Scheduled(cron = "${app.recordatorio.cron}", zone = "${app.zona-horaria}")
    public void programado() {
        int enviados = enviarPendientes();
        if (enviados > 0) {
            log.info("Recordatorios enviados: {}", enviados);
        }
    }

    @Transactional
    public int enviarPendientes() {
        LocalDateTime ahora = LocalDateTime.now(reloj);
        List<Cita> pendientes = citas.findPendientesDeRecordatorio(
                ahora, ahora.plusHours(horasAntes), EnumSet.of(EstadoCita.RESERVADA, EstadoCita.CONFIRMADA));
        int enviados = 0;
        for (Cita c : pendientes) {
            if (notificaciones.enviar(c, TipoNotificacion.RECORDATORIO)) {
                c.setRecordatorioEnviado(true);
                c.setActualizadaEn(ahora);
                enviados++;
            }
        }
        return enviados;
    }
}
