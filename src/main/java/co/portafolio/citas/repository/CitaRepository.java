package co.portafolio.citas.repository;

import co.portafolio.citas.domain.Cita;
import co.portafolio.citas.domain.EstadoCita;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CitaRepository extends JpaRepository<Cita, Long> {

    @EntityGraph(attributePaths = {"negocio", "empleado", "servicio", "cliente"})
    Optional<Cita> findByToken(String token);

    @EntityGraph(attributePaths = {"negocio", "empleado", "servicio", "cliente"})
    Optional<Cita> findByIdAndNegocioId(Long id, Long negocioId);

    @Query("select c from Cita c where c.empleado.id = :empleadoId and c.estado in :estados "
            + "and c.inicio < :hasta and c.fin > :desde")
    List<Cita> findOcupadas(
            @Param("empleadoId") Long empleadoId,
            @Param("desde") LocalDateTime desde,
            @Param("hasta") LocalDateTime hasta,
            @Param("estados") Collection<EstadoCita> estados);

    @EntityGraph(attributePaths = {"empleado", "servicio", "cliente"})
    @Query("select c from Cita c where c.negocio.id = :negocioId "
            + "and (:empleadoId is null or c.empleado.id = :empleadoId) "
            + "and c.inicio >= :desde and c.inicio < :hasta order by c.inicio")
    List<Cita> findAgenda(
            @Param("negocioId") Long negocioId,
            @Param("empleadoId") Long empleadoId,
            @Param("desde") LocalDateTime desde,
            @Param("hasta") LocalDateTime hasta);

    @EntityGraph(attributePaths = {"negocio", "empleado", "servicio", "cliente"})
    @Query("select c from Cita c where c.estado in :estados and c.recordatorioEnviado = false "
            + "and c.inicio > :desde and c.inicio <= :hasta")
    List<Cita> findPendientesDeRecordatorio(
            @Param("desde") LocalDateTime desde,
            @Param("hasta") LocalDateTime hasta,
            @Param("estados") Collection<EstadoCita> estados);

    @Query("select c.servicio.nombre, count(c) from Cita c where c.negocio.id = :negocioId "
            + "and c.inicio >= :desde and c.inicio < :hasta and c.estado <> co.portafolio.citas.domain.EstadoCita.CANCELADA "
            + "group by c.servicio.nombre order by count(c) desc")
    List<Object[]> contarPorServicio(
            @Param("negocioId") Long negocioId,
            @Param("desde") LocalDateTime desde,
            @Param("hasta") LocalDateTime hasta);

    @Query("select c.estado, count(c) from Cita c where c.negocio.id = :negocioId "
            + "and c.inicio >= :desde and c.inicio < :hasta group by c.estado")
    List<Object[]> contarPorEstado(
            @Param("negocioId") Long negocioId,
            @Param("desde") LocalDateTime desde,
            @Param("hasta") LocalDateTime hasta);

    @Query("select count(c) from Cita c where c.negocio.id = :negocioId and c.cancelacionTardia = true "
            + "and c.inicio >= :desde and c.inicio < :hasta")
    long contarCancelacionesTardias(
            @Param("negocioId") Long negocioId,
            @Param("desde") LocalDateTime desde,
            @Param("hasta") LocalDateTime hasta);
}
