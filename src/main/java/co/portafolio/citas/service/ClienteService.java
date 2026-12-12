package co.portafolio.citas.service;

import co.portafolio.citas.domain.Cliente;
import co.portafolio.citas.exception.NoEncontradoException;
import co.portafolio.citas.repository.ClienteRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ClienteService {

    private final ClienteRepository clientes;

    public ClienteService(ClienteRepository clientes) {
        this.clientes = clientes;
    }

    @Transactional(readOnly = true)
    public List<Cliente> listar(Long negocioId) {
        return clientes.findByNegocioIdOrderByNombre(negocioId);
    }

    @Transactional
    public Cliente exigirConfirmacion(Long negocioId, Long clienteId, boolean exige) {
        Cliente c = clientes.findByIdAndNegocioId(clienteId, negocioId)
                .orElseThrow(() -> new NoEncontradoException("Cliente no encontrado"));
        c.setExigeConfirmacion(exige);
        return c;
    }
}
