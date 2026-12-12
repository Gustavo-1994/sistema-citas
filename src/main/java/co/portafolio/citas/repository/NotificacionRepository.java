package co.portafolio.citas.repository;

import co.portafolio.citas.domain.Notificacion;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificacionRepository extends JpaRepository<Notificacion, Long> {

    List<Notificacion> findByCitaIdOrderByEnviadaEn(Long citaId);
}
