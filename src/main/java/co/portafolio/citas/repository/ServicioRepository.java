package co.portafolio.citas.repository;

import co.portafolio.citas.domain.Servicio;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ServicioRepository extends JpaRepository<Servicio, Long> {

    List<Servicio> findByNegocioIdOrderByNombre(Long negocioId);

    List<Servicio> findByNegocioIdAndActivoTrueOrderByNombre(Long negocioId);

    Optional<Servicio> findByIdAndNegocioId(Long id, Long negocioId);
}
