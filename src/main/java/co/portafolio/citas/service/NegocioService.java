package co.portafolio.citas.service;

import co.portafolio.citas.domain.Negocio;
import co.portafolio.citas.exception.NoEncontradoException;
import co.portafolio.citas.repository.NegocioRepository;
import co.portafolio.citas.web.dto.CatalogoDtos.ConfigNegocioRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NegocioService {

    private final NegocioRepository negocios;

    public NegocioService(NegocioRepository negocios) {
        this.negocios = negocios;
    }

    @Transactional(readOnly = true)
    public Negocio obtener(Long id) {
        return negocios.findById(id).orElseThrow(() -> new NoEncontradoException("Negocio no encontrado"));
    }

    @Transactional(readOnly = true)
    public Negocio porSlug(String slug) {
        return negocios.findBySlug(slug).orElseThrow(() -> new NoEncontradoException("Negocio no encontrado"));
    }

    @Transactional
    public Negocio configurar(Long id, ConfigNegocioRequest r) {
        Negocio n = obtener(id);
        n.setNombre(r.nombre().trim());
        n.setTelefono(r.telefono());
        n.setDireccion(r.direccion());
        n.setAnticipacionMinimaHoras(r.anticipacionMinimaHoras());
        n.setHorasCancelacionGratis(r.horasCancelacionGratis());
        n.setIntervaloSlotsMin(r.intervaloSlotsMin());
        n.setLimiteInasistencias(r.limiteInasistencias());
        return n;
    }
}
