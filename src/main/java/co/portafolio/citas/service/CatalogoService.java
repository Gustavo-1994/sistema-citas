package co.portafolio.citas.service;

import co.portafolio.citas.domain.Servicio;
import co.portafolio.citas.exception.NoEncontradoException;
import co.portafolio.citas.repository.ServicioRepository;
import co.portafolio.citas.web.dto.CatalogoDtos.ServicioRequest;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CatalogoService {

    private final ServicioRepository servicios;
    private final NegocioService negocios;

    public CatalogoService(ServicioRepository servicios, NegocioService negocios) {
        this.servicios = servicios;
        this.negocios = negocios;
    }

    @Transactional(readOnly = true)
    public List<Servicio> listar(Long negocioId) {
        return servicios.findByNegocioIdOrderByNombre(negocioId);
    }

    @Transactional(readOnly = true)
    public Servicio obtener(Long negocioId, Long id) {
        return servicios.findByIdAndNegocioId(id, negocioId)
                .orElseThrow(() -> new NoEncontradoException("Servicio no encontrado"));
    }

    @Transactional
    public Servicio crear(Long negocioId, ServicioRequest r) {
        Servicio s = new Servicio();
        s.setNegocio(negocios.obtener(negocioId));
        aplicar(s, r);
        return servicios.save(s);
    }

    @Transactional
    public Servicio actualizar(Long negocioId, Long id, ServicioRequest r) {
        Servicio s = obtener(negocioId, id);
        aplicar(s, r);
        return s;
    }

    @Transactional
    public void desactivar(Long negocioId, Long id) {
        obtener(negocioId, id).setActivo(false);
    }

    private void aplicar(Servicio s, ServicioRequest r) {
        s.setNombre(r.nombre().trim());
        s.setDuracionMinutos(r.duracionMinutos());
        s.setPrecio(r.precio());
        s.setActivo(r.activo() == null || r.activo());
    }
}
