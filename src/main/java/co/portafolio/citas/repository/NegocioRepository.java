package co.portafolio.citas.repository;

import co.portafolio.citas.domain.Negocio;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NegocioRepository extends JpaRepository<Negocio, Long> {

    Optional<Negocio> findBySlug(String slug);

    boolean existsBySlug(String slug);
}
