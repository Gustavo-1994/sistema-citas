package co.portafolio.citas.repository;

import co.portafolio.citas.domain.DiaLibre;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DiaLibreRepository extends JpaRepository<DiaLibre, Long> {

    boolean existsByEmpleadoIdAndFecha(Long empleadoId, LocalDate fecha);

    List<DiaLibre> findByEmpleadoIdAndFechaGreaterThanEqualOrderByFecha(Long empleadoId, LocalDate desde);

    Optional<DiaLibre> findByIdAndEmpleadoNegocioId(Long id, Long negocioId);
}
