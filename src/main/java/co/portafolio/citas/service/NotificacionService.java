package co.portafolio.citas.service;

import co.portafolio.citas.config.AppProperties;
import co.portafolio.citas.domain.Cita;
import co.portafolio.citas.domain.Notificacion;
import co.portafolio.citas.domain.TipoNotificacion;
import co.portafolio.citas.repository.CitaRepository;
import co.portafolio.citas.repository.NotificacionRepository;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Service
public class NotificacionService {

    private static final DateTimeFormatter FORMATO =
            DateTimeFormatter.ofPattern("EEEE d 'de' MMMM 'a las' h:mm a", Locale.forLanguageTag("es-CO"));

    private final EnviadorCorreo correo;
    private final NotificacionRepository notificaciones;
    private final CitaRepository citas;
    private final AppProperties props;
    private final Clock reloj;

    public NotificacionService(EnviadorCorreo correo, NotificacionRepository notificaciones, CitaRepository citas,
            AppProperties props, Clock reloj) {
        this.correo = correo;
        this.notificaciones = notificaciones;
        this.citas = citas;
        this.props = props;
        this.reloj = reloj;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void alConfirmarseTransaccion(CitaEvento evento) {
        citas.findById(evento.citaId()).ifPresent(c -> enviar(c, evento.tipo()));
    }

    @Transactional
    public boolean enviar(Cita c, TipoNotificacion tipo) {
        String asunto = asunto(c, tipo);
        String cuerpo = cuerpo(c, tipo);
        boolean ok = correo.enviar(c.getCliente().getEmail(), asunto, cuerpo);

        Notificacion n = new Notificacion();
        n.setCita(c);
        n.setTipo(tipo);
        n.setDestinatario(c.getCliente().getEmail());
        n.setEnviadaEn(LocalDateTime.now(reloj));
        n.setExitosa(ok);
        n.setDetalle(asunto);
        notificaciones.save(n);
        return ok;
    }

    String asunto(Cita c, TipoNotificacion tipo) {
        String negocio = c.getNegocio().getNombre();
        return switch (tipo) {
            case RESERVA -> "Cita reservada en " + negocio;
            case RECORDATORIO -> "Recordatorio: tu cita en " + negocio + " es mañana";
            case CANCELACION -> "Cita cancelada en " + negocio;
        };
    }

    String cuerpo(Cita c, TipoNotificacion tipo) {
        String enlace = props.urlPublica() + "/gestionar.html?token=" + c.getToken();
        String detalle = c.getServicio().getNombre() + " con " + c.getEmpleado().getNombre()
                + ", el " + FORMATO.format(c.getInicio()) + ".";
        String saludo = "Hola " + c.getCliente().getNombre() + ",\n\n";
        String politica = "Puedes cancelar sin costo hasta " + c.getNegocio().getHorasCancelacionGratis()
                + " horas antes.";
        return switch (tipo) {
            case RESERVA -> saludo + "Tu cita quedó reservada: " + detalle + "\n\n"
                    + "Para confirmarla, cambiarla o cancelarla entra a:\n" + enlace + "\n\n" + politica;
            case RECORDATORIO -> saludo + "Te recordamos tu cita: " + detalle + "\n\n"
                    + (c.getCliente().isExigeConfirmacion()
                            ? "El negocio solicita que confirmes tu asistencia en el siguiente enlace:\n"
                            : "Confirma o cancela tu asistencia aquí:\n")
                    + enlace + "\n\n" + politica;
            case CANCELACION -> saludo + "Tu cita fue cancelada: " + detalle + "\n\n"
                    + "Si quieres reservar de nuevo entra a:\n"
                    + props.urlPublica() + "/reservar.html?negocio=" + c.getNegocio().getSlug();
        };
    }
}
