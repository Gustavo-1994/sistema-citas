package co.portafolio.citas.security;

import co.portafolio.citas.config.AppProperties;
import co.portafolio.citas.domain.Rol;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.util.Date;
import java.util.Optional;
import javax.crypto.SecretKey;
import org.springframework.stereotype.Service;

@Service
public class JwtService {

    private final SecretKey clave;
    private final long expiracionMinutos;
    private final Clock reloj;

    public JwtService(AppProperties props, Clock reloj) {
        byte[] bytes = props.jwt().secreto().getBytes(StandardCharsets.UTF_8);
        if (bytes.length < 32) {
            throw new IllegalStateException("app.jwt.secreto debe tener al menos 32 caracteres");
        }
        this.clave = Keys.hmacShaKeyFor(bytes);
        this.expiracionMinutos = props.jwt().expiracionMinutos();
        this.reloj = reloj;
    }

    public String generar(UsuarioAutenticado u) {
        Instant ahora = reloj.instant();
        var builder = Jwts.builder()
                .subject(String.valueOf(u.usuarioId()))
                .claim("negocio", u.negocioId())
                .claim("rol", u.rol().name())
                .claim("email", u.email())
                .issuedAt(Date.from(ahora))
                .expiration(Date.from(ahora.plusSeconds(expiracionMinutos * 60)));
        if (u.empleadoId() != null) {
            builder.claim("empleado", u.empleadoId());
        }
        return builder.signWith(clave).compact();
    }

    public Optional<UsuarioAutenticado> validar(String token) {
        try {
            // La expiración se evalúa con el mismo reloj con el que se emitió el token,
            // para que emisión y validación compartan la misma referencia de tiempo.
            Claims c = Jwts.parser()
                    .verifyWith(clave)
                    .clock(() -> Date.from(reloj.instant()))
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
            Number empleado = c.get("empleado", Number.class);
            return Optional.of(new UsuarioAutenticado(
                    Long.valueOf(c.getSubject()),
                    c.get("negocio", Number.class).longValue(),
                    empleado == null ? null : empleado.longValue(),
                    Rol.valueOf(c.get("rol", String.class)),
                    c.get("email", String.class)));
        } catch (JwtException | IllegalArgumentException | NullPointerException e) {
            return Optional.empty();
        }
    }
}