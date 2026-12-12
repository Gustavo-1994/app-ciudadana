package co.portafolio.ciudadana.service;

import co.portafolio.ciudadana.domain.Rol;
import co.portafolio.ciudadana.domain.Usuario;
import co.portafolio.ciudadana.exception.ConflictoException;
import co.portafolio.ciudadana.exception.NoEncontradoException;
import co.portafolio.ciudadana.repository.UsuarioRepository;
import co.portafolio.ciudadana.security.JwtService;
import co.portafolio.ciudadana.security.UsuarioAutenticado;
import co.portafolio.ciudadana.web.dto.AuthDtos.LoginRequest;
import co.portafolio.ciudadana.web.dto.AuthDtos.RegistroRequest;
import co.portafolio.ciudadana.web.dto.AuthDtos.TokenResponse;
import java.time.Clock;
import java.time.LocalDateTime;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UsuarioService {

    private final UsuarioRepository usuarios;
    private final PasswordEncoder encoder;
    private final JwtService jwt;
    private final Clock reloj;

    public UsuarioService(UsuarioRepository usuarios, PasswordEncoder encoder, JwtService jwt, Clock reloj) {
        this.usuarios = usuarios;
        this.encoder = encoder;
        this.jwt = jwt;
        this.reloj = reloj;
    }

    @Transactional
    public TokenResponse registrar(RegistroRequest r) {
        Usuario u = crear(r.nombre(), r.email(), r.password(), Rol.CIUDADANO);
        return token(u);
    }

    @Transactional(readOnly = true)
    public TokenResponse login(LoginRequest r) {
        Usuario u = usuarios.findByEmailIgnoreCase(r.email())
                .filter(x -> encoder.matches(r.password(), x.getPasswordHash()))
                .filter(Usuario::isActivo)
                .orElseThrow(() -> new BadCredentialsException("credenciales"));
        return token(u);
    }

    @Transactional(readOnly = true)
    public Usuario obtener(Long id) {
        return usuarios.findById(id).orElseThrow(() -> new NoEncontradoException("Usuario no encontrado"));
    }

    @Transactional
    public void asegurarModerador(String nombre, String email, String password) {
        if (email == null || email.isBlank() || password == null || password.isBlank()
                || usuarios.existsByEmailIgnoreCase(email)) {
            return;
        }
        crear(nombre == null || nombre.isBlank() ? "Moderación" : nombre, email, password, Rol.MODERADOR);
    }

    private Usuario crear(String nombre, String email, String password, Rol rol) {
        if (usuarios.existsByEmailIgnoreCase(email)) {
            throw new ConflictoException("EMAIL_EN_USO", "El correo ya está registrado");
        }
        Usuario u = new Usuario();
        u.setNombre(nombre.trim());
        u.setEmail(email.toLowerCase());
        u.setPasswordHash(encoder.encode(password));
        u.setRol(rol);
        u.setCreadoEn(LocalDateTime.now(reloj));
        return usuarios.save(u);
    }

    private TokenResponse token(Usuario u) {
        return new TokenResponse(jwt.generar(new UsuarioAutenticado(u.getId(), u.getEmail(), u.getRol())),
                u.getId(), u.getNombre(), u.getRol());
    }
}
