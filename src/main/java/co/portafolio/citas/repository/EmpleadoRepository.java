package co.portafolio.citas.repository;

import co.portafolio.citas.domain.Empleado;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EmpleadoRepository extends JpaRepository<Empleado, Long> {

    List<Empleado> findByNegocioIdOrderByNombre(Long negocioId);

    Optional<Empleado> findByIdAndNegocioId(Long id, Long negocioId);

    Optional<Empleado> findByUsuarioId(Long usuarioId);

    @Query("select distinct e from Empleado e join e.servicios s "
            + "where e.negocio.id = :negocioId and e.activo = true and s.id = :servicioId order by e.nombre")
    List<Empleado> findActivosQuePrestan(@Param("negocioId") Long negocioId, @Param("servicioId") Long servicioId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from Empleado e where e.id = :id")
    Optional<Empleado> bloquear(@Param("id") Long id);
}
