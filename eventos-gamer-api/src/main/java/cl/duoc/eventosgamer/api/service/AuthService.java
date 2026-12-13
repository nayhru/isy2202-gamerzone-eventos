package cl.duoc.eventosgamer.api.service;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import cl.duoc.eventosgamer.api.dto.Dtos.LoginRequest;
import cl.duoc.eventosgamer.api.dto.Dtos.LoginResponse;
import cl.duoc.eventosgamer.api.dto.Dtos.RegistroRequest;
import cl.duoc.eventosgamer.api.dto.Dtos.UsuarioDto;
import cl.duoc.eventosgamer.api.model.Rol;
import cl.duoc.eventosgamer.api.model.Usuario;
import cl.duoc.eventosgamer.api.repository.UsuarioRepository;
import cl.duoc.eventosgamer.api.security.JwtService;
import cl.duoc.eventosgamer.api.security.LoginAttemptService;

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);
    // Hash de relleno: se compara aunque el usuario no exista para no revelar qué correos están registrados.
    private static final String HASH_RELLENO = "$2a$10$dBtBt2z4VeTEaMO6KPgJGeul7LLgib9tmAOBE7vRgbWq13MKm71Fe";

    private final UsuarioRepository usuarios;
    private final PasswordEncoder encoder;
    private final JwtService jwtService;
    private final LoginAttemptService intentos;

    public AuthService(UsuarioRepository usuarios, PasswordEncoder encoder, JwtService jwtService,
                       LoginAttemptService intentos) {
        this.usuarios = usuarios;
        this.encoder = encoder;
        this.jwtService = jwtService;
        this.intentos = intentos;
    }

    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest req) {
        String email = normalizar(req.email());
        if (intentos.bloqueado(email)) {
            log.warn("Login rechazado por bloqueo temporal: {}", email);
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "Demasiados intentos fallidos. Intenta más tarde");
        }
        Optional<Usuario> usuario = usuarios.findByEmail(email);
        // Una cuenta desactivada recibe la misma respuesta genérica que una contraseña incorrecta:
        // así no se revela qué cuentas existen ni cuáles fueron desactivadas.
        boolean ok = encoder.matches(req.password(), usuario.map(Usuario::getPasswordHash).orElse(HASH_RELLENO))
                && usuario.isPresent() && usuario.get().isActivo();
        if (!ok) {
            intentos.fallido(email);
            log.warn("Login fallido: {}", email);
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Credenciales inválidas");
        }
        intentos.exitoso(email);
        Usuario u = usuario.get();
        List<String> roles = roles(u);
        log.info("Login exitoso: {}", email);
        return new LoginResponse(jwtService.generar(u.getEmail(), u.getNombre(), roles), "Bearer",
                jwtService.expiracionEnSegundos(), u.getEmail(), u.getNombre(), roles);
    }

    @Transactional
    public UsuarioDto registrar(RegistroRequest req) {
        String email = normalizar(req.email());
        if (usuarios.existsByEmail(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya existe una cuenta con ese correo");
        }
        Usuario u = usuarios.save(new Usuario(email, req.nombre().trim(), encoder.encode(req.password()), Rol.USER));
        log.info("Usuario registrado: {}", email);
        return aDto(u);
    }

    @Transactional(readOnly = true)
    public List<UsuarioDto> listar() {
        return usuarios.findAllByOrderByEmailAsc().stream()
                .map(AuthService::aDto)
                .toList();
    }

    static UsuarioDto aDto(Usuario u) {
        return new UsuarioDto(u.getId(), u.getNombre(), u.getEmail(), u.getRol().name(), u.isActivo());
    }

    static List<String> roles(Usuario u) {
        return u.getRol() == Rol.ADMIN ? List.of("ADMIN", "USER") : List.of("USER");
    }

    static String normalizar(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }
}
