package co.portafolio.citas.service;

import co.portafolio.citas.domain.Empleado;
import co.portafolio.citas.domain.Negocio;
import co.portafolio.citas.domain.Rol;
import co.portafolio.citas.domain.Usuario;
import co.portafolio.citas.exception.ConflictoException;
import co.portafolio.citas.repository.EmpleadoRepository;
import co.portafolio.citas.repository.NegocioRepository;
import co.portafolio.citas.repository.UsuarioRepository;
import co.portafolio.citas.security.JwtService;
import co.portafolio.citas.security.UsuarioAutenticado;
import co.portafolio.citas.web.dto.AuthDtos.LoginRequest;
import co.portafolio.citas.web.dto.AuthDtos.RegistroNegocioRequest;
import co.portafolio.citas.web.dto.AuthDtos.TokenResponse;
import java.time.Clock;
import java.time.LocalDateTime;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final NegocioRepository negocios;
    private final UsuarioRepository usuarios;
    private final EmpleadoRepository empleados;
    private final PasswordEncoder encoder;
    private final JwtService jwt;
    private final Clock reloj;

    public AuthService(NegocioRepository negocios, UsuarioRepository usuarios, EmpleadoRepository empleados,
            PasswordEncoder encoder, JwtService jwt, Clock reloj) {
        this.negocios = negocios;
        this.usuarios = usuarios;
        this.empleados = empleados;
        this.encoder = encoder;
        this.jwt = jwt;
        this.reloj = reloj;
    }

    @Transactional
    public TokenResponse registrarNegocio(RegistroNegocioRequest r) {
        if (negocios.existsBySlug(r.slug())) {
            throw new ConflictoException("SLUG_EN_USO", "La dirección pública ya está en uso");
        }
        if (usuarios.existsByEmailIgnoreCase(r.email())) {
            throw new ConflictoException("EMAIL_EN_USO", "El correo ya está registrado");
        }
        Negocio n = new Negocio();
        n.setNombre(r.nombreNegocio().trim());
        n.setSlug(r.slug());
        n.setTelefono(r.telefono());
        n.setDireccion(r.direccion());
        n.setCreadoEn(LocalDateTime.now(reloj));
        negocios.save(n);

        Usuario u = new Usuario();
        u.setNegocio(n);
        u.setNombre(r.nombreAdmin().trim());
        u.setEmail(r.email().toLowerCase());
        u.setPasswordHash(encoder.encode(r.password()));
        u.setRol(Rol.ADMIN);
        usuarios.save(u);
        return token(u, null);
    }

    @Transactional(readOnly = true)
    public TokenResponse login(LoginRequest r) {
        Usuario u = usuarios.findByEmailIgnoreCase(r.email())
                .filter(x -> encoder.matches(r.password(), x.getPasswordHash()))
                .orElseThrow(() -> new BadCredentialsException("credenciales"));
        if (!u.isActivo()) {
            throw new BadCredentialsException("inactivo");
        }
        Long empleadoId = empleados.findByUsuarioId(u.getId()).map(Empleado::getId).orElse(null);
        return token(u, empleadoId);
    }

    private TokenResponse token(Usuario u, Long empleadoId) {
        Negocio n = u.getNegocio();
        String t = jwt.generar(new UsuarioAutenticado(u.getId(), n.getId(), empleadoId, u.getRol(), u.getEmail()));
        return new TokenResponse(t, u.getRol().name(), u.getNombre(), n.getId(), n.getSlug(), empleadoId);
    }
}
