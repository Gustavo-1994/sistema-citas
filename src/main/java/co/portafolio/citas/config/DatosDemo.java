package co.portafolio.citas.config;

import co.portafolio.citas.repository.NegocioRepository;
import co.portafolio.citas.service.AuthService;
import co.portafolio.citas.service.CatalogoService;
import co.portafolio.citas.service.EmpleadoService;
import co.portafolio.citas.web.dto.AuthDtos.RegistroNegocioRequest;
import co.portafolio.citas.web.dto.CatalogoDtos.EmpleadoRequest;
import co.portafolio.citas.web.dto.CatalogoDtos.FranjaRequest;
import co.portafolio.citas.web.dto.CatalogoDtos.ServicioRequest;
import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@ConditionalOnProperty(name = "app.demo", havingValue = "true")
public class DatosDemo implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DatosDemo.class);
    static final String SLUG = "barberia-demo";

    private final NegocioRepository negocios;
    private final AuthService auth;
    private final CatalogoService catalogo;
    private final EmpleadoService empleados;

    public DatosDemo(NegocioRepository negocios, AuthService auth, CatalogoService catalogo,
            EmpleadoService empleados) {
        this.negocios = negocios;
        this.auth = auth;
        this.catalogo = catalogo;
        this.empleados = empleados;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (negocios.existsBySlug(SLUG)) {
            return;
        }
        Long negocioId = auth.registrarNegocio(new RegistroNegocioRequest(
                "Barbería Demo", SLUG, "3001234567", "Calle 18 #25-30, Pasto",
                "Administración Demo", "demo@citas.co", "Demo12345")).negocioId();

        Long corte = catalogo.crear(negocioId, new ServicioRequest("Corte clásico", 30, new BigDecimal("25000"), true)).getId();
        Long barba = catalogo.crear(negocioId, new ServicioRequest("Arreglo de barba", 20, new BigDecimal("15000"), true)).getId();
        Long combo = catalogo.crear(negocioId, new ServicioRequest("Corte + barba", 50, new BigDecimal("35000"), true)).getId();

        Long carlos = empleados.crear(negocioId, new EmpleadoRequest(
                "Carlos", Set.of(corte, barba, combo), true, "carlos@citas.co", "Demo12345")).getId();
        Long laura = empleados.crear(negocioId, new EmpleadoRequest(
                "Laura", Set.of(corte, combo), true, null, null)).getId();

        empleados.reemplazarHorario(negocioId, carlos, semana(LocalTime.of(8, 0), LocalTime.of(12, 0),
                LocalTime.of(14, 0), LocalTime.of(18, 0)));
        empleados.reemplazarHorario(negocioId, laura, semana(LocalTime.of(10, 0), LocalTime.of(13, 0),
                LocalTime.of(14, 0), LocalTime.of(19, 0)));
        log.info("Datos de demostración creados: /reservar.html?negocio={} (admin demo@citas.co / Demo12345)", SLUG);
    }

    private static List<FranjaRequest> semana(LocalTime m1, LocalTime m2, LocalTime t1, LocalTime t2) {
        List<FranjaRequest> franjas = new ArrayList<>();
        for (DayOfWeek d : List.of(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY,
                DayOfWeek.THURSDAY, DayOfWeek.FRIDAY)) {
            franjas.add(new FranjaRequest(d, m1, m2));
            franjas.add(new FranjaRequest(d, t1, t2));
        }
        franjas.add(new FranjaRequest(DayOfWeek.SATURDAY, LocalTime.of(8, 0), LocalTime.of(13, 0)));
        return franjas;
    }
}
