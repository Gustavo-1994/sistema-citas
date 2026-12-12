package co.portafolio.citas.service;

import co.portafolio.citas.domain.Cliente;
import co.portafolio.citas.domain.EstadoCita;
import co.portafolio.citas.exception.ReglaNegocioException;
import co.portafolio.citas.repository.CitaRepository;
import co.portafolio.citas.repository.ClienteRepository;
import co.portafolio.citas.web.dto.CitaDtos.ClienteResponse;
import co.portafolio.citas.web.dto.CitaDtos.ConteoServicio;
import co.portafolio.citas.web.dto.CitaDtos.ReporteResponse;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReporteService {

    private final CitaRepository citas;
    private final ClienteRepository clientes;

    public ReporteService(CitaRepository citas, ClienteRepository clientes) {
        this.citas = citas;
        this.clientes = clientes;
    }

    @Transactional(readOnly = true)
    public ReporteResponse generar(Long negocioId, LocalDate desde, LocalDate hasta) {
        if (hasta.isBefore(desde)) {
            throw new ReglaNegocioException("RANGO_INVALIDO", "La fecha final es anterior a la inicial");
        }
        LocalDateTime ini = desde.atStartOfDay();
        LocalDateTime fin = hasta.plusDays(1).atStartOfDay();

        Map<EstadoCita, Long> porEstado = new EnumMap<>(EstadoCita.class);
        for (EstadoCita e : EstadoCita.values()) {
            porEstado.put(e, 0L);
        }
        for (Object[] fila : citas.contarPorEstado(negocioId, ini, fin)) {
            porEstado.put((EstadoCita) fila[0], ((Number) fila[1]).longValue());
        }
        long total = porEstado.values().stream().mapToLong(Long::longValue).sum();
        long inasistencias = porEstado.get(EstadoCita.NO_ASISTIO);
        long cerradas = inasistencias + porEstado.get(EstadoCita.ATENDIDA);
        double tasa = cerradas == 0 ? 0.0 : Math.round(inasistencias * 1000.0 / cerradas) / 10.0;

        List<ConteoServicio> ranking = citas.contarPorServicio(negocioId, ini, fin).stream()
                .map(f -> new ConteoServicio((String) f[0], ((Number) f[1]).longValue()))
                .toList();
        List<ClienteResponse> marcados = clientes.findByNegocioIdOrderByNombre(negocioId).stream()
                .filter(Cliente::isMarcado)
                .map(ClienteResponse::de)
                .toList();

        return new ReporteResponse(desde, hasta, total, porEstado, inasistencias, tasa,
                citas.contarCancelacionesTardias(negocioId, ini, fin), ranking, marcados);
    }
}
