package cl.duoc.eventosgamer.api.service;

import java.time.Duration;
import java.time.Instant;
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
import cl.duoc.eventosgamer.api.dto.Dtos.RegistroEmpresaRequest;
import cl.duoc.eventosgamer.api.dto.Dtos.RegistroRequest;
import cl.duoc.eventosgamer.api.dto.Dtos.UsuarioDto;
import cl.duoc.eventosgamer.api.model.Rol;
import cl.duoc.eventosgamer.api.model.Usuario;
import cl.duoc.eventosgamer.api.repository.UsuarioRepository;
import cl.duoc.eventosgamer.api.security.JwtService;
import cl.duoc.eventosgamer.api.security.ListaRevocacion;
import io.jsonwebtoken.Claims;
import cl.duoc.eventosgamer.api.security.LoginAttemptService;

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);
    // Hash de relleno: se compara aunque el usuario no exista para no revelar qué correos están registrados.
    private static final String HASH_RELLENO = "$2a$10$dBtBt2z4VeTEaMO6KPgJGeul7LLgib9tmAOBE7vRgbWq13MKm71Fe";
    // Duración máxima de una sesión aunque el token se renueve: después hay que volver a ingresar la contraseña.
    static final Duration SESION_MAXIMA = Duration.ofHours(8);

    private final UsuarioRepository usuarios;
    private final PasswordEncoder encoder;
    private final JwtService jwtService;
    private final LoginAttemptService intentos;
    private final ListaRevocacion revocados;

    public AuthService(UsuarioRepository usuarios, PasswordEncoder encoder, JwtService jwtService,
                       LoginAttemptService intentos, ListaRevocacion revocados) {
        this.usuarios = usuarios;
        this.encoder = encoder;
        this.jwtService = jwtService;
        this.intentos = intentos;
        this.revocados = revocados;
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
        return crearCuenta(req.email(), req.nombre(), req.password(), Rol.USER);
    }

    // EFT: registro público de empresas. El rol se fija aquí; nunca se toma de lo que envía el cliente.
    @Transactional
    public UsuarioDto registrarEmpresa(RegistroEmpresaRequest req) {
        return crearCuenta(req.email(), req.nombre(), req.password(), Rol.EMPRESA);
    }

    private UsuarioDto crearCuenta(String correo, String nombre, String password, Rol rol) {
        String email = normalizar(correo);
        if (usuarios.existsByEmail(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya existe una cuenta con ese correo");
        }
        Usuario u = usuarios.save(new Usuario(email, nombre.trim(), encoder.encode(password), rol));
        log.info("Cuenta {} registrada: {}", rol, email);
        return aDto(u);
    }

    // Renovación del JWT: entrega un token nuevo y revoca el anterior, que ya no sirve aunque alguien lo haya copiado.
    // Los roles se vuelven a leer de la base de datos y la sesión no puede durar más que SESION_MAXIMA.
    @Transactional(readOnly = true)
    public LoginResponse renovar(Claims claims) {
        Usuario u = usuarios.findByEmail(claims.getSubject())
                .filter(Usuario::isActivo)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "La sesión ya no es válida"));
        Instant inicio = inicioSesion(claims);
        if (inicio.plus(SESION_MAXIMA).isBefore(Instant.now())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "La sesión superó su duración máxima");
        }
        revocar(claims);
        List<String> roles = roles(u);
        log.info("Token renovado: {}", u.getEmail());
        return new LoginResponse(jwtService.generar(u.getEmail(), u.getNombre(), roles, inicio), "Bearer",
                jwtService.expiracionEnSegundos(), u.getEmail(), u.getNombre(), roles);
    }

    // Cierre de sesión: el token queda revocado de inmediato en la API, no solo olvidado por el frontend.
    public void cerrarSesion(Claims claims) {
        revocar(claims);
        log.info("Sesión cerrada: {}", claims.getSubject());
    }

    private void revocar(Claims claims) {
        revocados.revocar(claims.getId(), claims.getExpiration().toInstant());
    }

    static Instant inicioSesion(Claims claims) {
        Object inicio = claims.get(JwtService.CLAIM_INICIO);
        return inicio instanceof Number n ? Instant.ofEpochSecond(n.longValue()) : claims.getIssuedAt().toInstant();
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
        return switch (u.getRol()) {
            case ADMIN -> List.of("ADMIN", "USER");
            case EMPRESA -> List.of("EMPRESA");
            case USER -> List.of("USER");
        };
    }

    static String normalizar(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }
}
