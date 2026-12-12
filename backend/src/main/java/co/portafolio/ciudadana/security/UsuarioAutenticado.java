package co.portafolio.ciudadana.security;

import co.portafolio.ciudadana.domain.Rol;

public record UsuarioAutenticado(Long id, String email, Rol rol) {

    public boolean esModerador() {
        return rol == Rol.MODERADOR;
    }
}
