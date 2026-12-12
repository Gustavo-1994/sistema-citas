package co.portafolio.citas.repository;

import co.portafolio.citas.domain.Cliente;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ClienteRepository extends JpaRepository<Cliente, Long> {

    Optional<Cliente> findByNegocioIdAndEmailIgnoreCase(Long negocioId, String email);

    Optional<Cliente> findByIdAndNegocioId(Long id, Long negocioId);

    List<Cliente> findByNegocioIdOrderByNombre(Long negocioId);
}
