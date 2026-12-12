package co.portafolio.citas.security;

import co.portafolio.citas.domain.Rol;

public record UsuarioAutenticado(Long usuarioId, Long negocioId, Long empleadoId, Rol rol, String email) {

    public boolean esAdmin() {
        return rol == Rol.ADMIN;
    }
}
