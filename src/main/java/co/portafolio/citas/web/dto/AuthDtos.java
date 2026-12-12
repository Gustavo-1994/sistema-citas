package co.portafolio.citas.web.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class AuthDtos {

    private AuthDtos() {
    }

    public record RegistroNegocioRequest(
            @NotBlank @Size(max = 100) String nombreNegocio,
            @NotBlank @Pattern(regexp = "^[a-z0-9]+(-[a-z0-9]+)*$", message = "solo minúsculas, números y guiones")
            @Size(min = 3, max = 60) String slug,
            @Size(max = 30) String telefono,
            @Size(max = 150) String direccion,
            @NotBlank @Size(max = 100) String nombreAdmin,
            @NotBlank @Email @Size(max = 120) String email,
            @NotBlank @Size(min = 8, max = 72) String password) {
    }

    public record LoginRequest(@NotBlank @Email String email, @NotBlank String password) {
    }

    public record TokenResponse(
            String token, String rol, String nombre, Long negocioId, String negocioSlug, Long empleadoId) {
    }
}
