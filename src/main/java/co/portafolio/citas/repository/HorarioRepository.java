package co.portafolio.citas.repository;

import co.portafolio.citas.domain.Horario;
import java.time.DayOfWeek;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface HorarioRepository extends JpaRepository<Horario, Long> {

    List<Horario> findByEmpleadoIdOrderByDiaSemanaAscHoraInicioAsc(Long empleadoId);

    List<Horario> findByEmpleadoIdAndDiaSemana(Long empleadoId, DayOfWeek diaSemana);

    @Modifying
    @Query("delete from Horario h where h.empleado.id = :empleadoId")
    void borrarDeEmpleado(@Param("empleadoId") Long empleadoId);
}
