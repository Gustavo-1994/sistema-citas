package co.portafolio.citas.service;

import co.portafolio.citas.domain.DiaLibre;
import co.portafolio.citas.domain.Empleado;
import co.portafolio.citas.domain.FranjaHoraria;
import co.portafolio.citas.domain.Horario;
import co.portafolio.citas.domain.Intervalo;
import co.portafolio.citas.domain.ReglasAgenda;
import co.portafolio.citas.domain.Rol;
import co.portafolio.citas.domain.Servicio;
import co.portafolio.citas.domain.Usuario;
import co.portafolio.citas.exception.ConflictoException;
import co.portafolio.citas.exception.NoEncontradoException;
import co.portafolio.citas.exception.ReglaNegocioException;
import co.portafolio.citas.repository.DiaLibreRepository;
import co.portafolio.citas.repository.EmpleadoRepository;
import co.portafolio.citas.repository.HorarioRepository;
import co.portafolio.citas.repository.UsuarioRepository;
import co.portafolio.citas.web.dto.CatalogoDtos.DiaLibreRequest;
import co.portafolio.citas.web.dto.CatalogoDtos.EmpleadoRequest;
import co.portafolio.citas.web.dto.CatalogoDtos.FranjaRequest;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EmpleadoService {

    private static final LocalDate FECHA_REFERENCIA = LocalDate.of(2000, 1, 3);

    private final EmpleadoRepository empleados;
    private final HorarioRepository horarios;
    private final DiaLibreRepository diasLibres;
    private final UsuarioRepository usuarios;
    private final CatalogoService catalogo;
    private final NegocioService negocios;
    private final PasswordEncoder encoder;
    private final Clock reloj;

    public EmpleadoService(EmpleadoRepository empleados, HorarioRepository horarios, DiaLibreRepository diasLibres,
            UsuarioRepository usuarios, CatalogoService catalogo, NegocioService negocios,
            PasswordEncoder encoder, Clock reloj) {
        this.empleados = empleados;
        this.horarios = horarios;
        this.diasLibres = diasLibres;
        this.usuarios = usuarios;
        this.catalogo = catalogo;
        this.negocios = negocios;
        this.encoder = encoder;
        this.reloj = reloj;
    }

    @Transactional(readOnly = true)
    public List<Empleado> listar(Long negocioId) {
        List<Empleado> lista = empleados.findByNegocioIdOrderByNombre(negocioId);
        lista.forEach(e -> {
            e.getServicios().size();
            if (e.getUsuario() != null) {
                e.getUsuario().getEmail();
            }
        });
        return lista;
    }

    @Transactional(readOnly = true)
    public Empleado obtener(Long negocioId, Long id) {
        Empleado e = empleados.findByIdAndNegocioId(id, negocioId)
                .orElseThrow(() -> new NoEncontradoException("Empleado no encontrado"));
        e.getServicios().size();
        if (e.getUsuario() != null) {
            e.getUsuario().getEmail();
        }
        return e;
    }

    @Transactional
    public Empleado crear(Long negocioId, EmpleadoRequest r) {
        Empleado e = new Empleado();
        e.setNegocio(negocios.obtener(negocioId));
        aplicar(negocioId, e, r);
        return empleados.save(e);
    }

    @Transactional
    public Empleado actualizar(Long negocioId, Long id, EmpleadoRequest r) {
        Empleado e = obtener(negocioId, id);
        aplicar(negocioId, e, r);
        return e;
    }

    private void aplicar(Long negocioId, Empleado e, EmpleadoRequest r) {
        e.setNombre(r.nombre().trim());
        e.setActivo(r.activo() == null || r.activo());
        Set<Servicio> servicios = new HashSet<>();
        if (r.servicioIds() != null) {
            r.servicioIds().forEach(id -> servicios.add(catalogo.obtener(negocioId, id)));
        }
        e.setServicios(servicios);

        if (e.getUsuario() != null) {
            e.getUsuario().setActivo(e.isActivo());
            if (r.password() != null && !r.password().isBlank()) {
                e.getUsuario().setPasswordHash(encoder.encode(r.password()));
            }
        } else if (r.email() != null && !r.email().isBlank()) {
            if (r.password() == null || r.password().length() < 8) {
                throw new ReglaNegocioException("PASSWORD_REQUERIDA", "La cuenta del empleado requiere una contraseña de 8 caracteres o más");
            }
            if (usuarios.existsByEmailIgnoreCase(r.email())) {
                throw new ConflictoException("EMAIL_EN_USO", "El correo ya está registrado");
            }
            Usuario u = new Usuario();
            u.setNegocio(e.getNegocio());
            u.setNombre(e.getNombre());
            u.setEmail(r.email().toLowerCase());
            u.setPasswordHash(encoder.encode(r.password()));
            u.setRol(Rol.EMPLEADO);
            u.setActivo(e.isActivo());
            e.setUsuario(usuarios.save(u));
        }
    }

    @Transactional(readOnly = true)
    public List<Horario> horario(Long negocioId, Long empleadoId) {
        obtener(negocioId, empleadoId);
        return horarios.findByEmpleadoIdOrderByDiaSemanaAscHoraInicioAsc(empleadoId);
    }

    @Transactional
    public List<Horario> reemplazarHorario(Long negocioId, Long empleadoId, List<FranjaRequest> franjas) {
        Empleado e = obtener(negocioId, empleadoId);
        validarFranjas(franjas);
        horarios.borrarDeEmpleado(empleadoId);
        horarios.flush();
        List<Horario> nuevos = franjas.stream().map(f -> {
            Horario h = new Horario();
            h.setEmpleado(e);
            h.setDiaSemana(f.dia());
            h.setHoraInicio(f.inicio());
            h.setHoraFin(f.fin());
            return h;
        }).toList();
        horarios.saveAll(nuevos);
        return horarios.findByEmpleadoIdOrderByDiaSemanaAscHoraInicioAsc(empleadoId);
    }

    static void validarFranjas(List<FranjaRequest> franjas) {
        for (FranjaRequest f : franjas) {
            if (!f.fin().isAfter(f.inicio())) {
                throw new ReglaNegocioException("FRANJA_INVALIDA", "Cada franja debe terminar después de iniciar");
            }
        }
        Map<DayOfWeek, List<FranjaRequest>> porDia = franjas.stream().collect(Collectors.groupingBy(FranjaRequest::dia));
        porDia.forEach((dia, lista) -> {
            for (int i = 0; i < lista.size(); i++) {
                for (int j = i + 1; j < lista.size(); j++) {
                    if (ReglasAgenda.seCruzan(intervalo(lista.get(i)), intervalo(lista.get(j)))) {
                        throw new ReglaNegocioException("FRANJAS_CRUZADAS", "Hay franjas que se cruzan el " + dia);
                    }
                }
            }
        });
    }

    private static Intervalo intervalo(FranjaRequest f) {
        FranjaHoraria franja = new FranjaHoraria(f.inicio(), f.fin());
        return new Intervalo(FECHA_REFERENCIA.atTime(franja.inicio()), FECHA_REFERENCIA.atTime(franja.fin()));
    }

    @Transactional(readOnly = true)
    public List<DiaLibre> diasLibres(Long negocioId, Long empleadoId) {
        obtener(negocioId, empleadoId);
        return diasLibres.findByEmpleadoIdAndFechaGreaterThanEqualOrderByFecha(empleadoId, LocalDate.now(reloj));
    }

    @Transactional
    public DiaLibre agregarDiaLibre(Long negocioId, Long empleadoId, DiaLibreRequest r) {
        Empleado e = obtener(negocioId, empleadoId);
        if (diasLibres.existsByEmpleadoIdAndFecha(empleadoId, r.fecha())) {
            throw new ConflictoException("DIA_LIBRE_DUPLICADO", "Ese día ya está registrado como libre");
        }
        DiaLibre d = new DiaLibre();
        d.setEmpleado(e);
        d.setFecha(r.fecha());
        d.setMotivo(r.motivo());
        return diasLibres.save(d);
    }

    @Transactional
    public void eliminarDiaLibre(Long negocioId, Long diaLibreId) {
        DiaLibre d = diasLibres.findByIdAndEmpleadoNegocioId(diaLibreId, negocioId)
                .orElseThrow(() -> new NoEncontradoException("Día libre no encontrado"));
        diasLibres.delete(d);
    }
}
