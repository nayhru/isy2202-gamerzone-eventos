package cl.duoc.eventosgamer.api.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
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
import cl.duoc.eventosgamer.api.security.LoginAttemptService;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;

@ExtendWith(MockitoExtension.class)
@DisplayName("AuthService: login, registro, renovación, cierre de sesión y listado de cuentas")
class AuthServiceTest {

    @Mock
    private UsuarioRepository usuarios;

    @Mock
    private PasswordEncoder encoder;

    @Mock
    private JwtService jwtService;

    @Mock
    private LoginAttemptService intentos;

    @Mock
    private ListaRevocacion revocados;

    @InjectMocks
    private AuthService servicio;

    private ListAppender<ILoggingEvent> logs;
    private Logger logger;

    @BeforeEach
    void capturarLogs() {
        logger = (Logger) LoggerFactory.getLogger(AuthService.class);
        logs = new ListAppender<>();
        logs.start();
        logger.addAppender(logs);
    }

    @AfterEach
    void soltarLogs() {
        logger.detachAppender(logs);
    }

    private static Usuario usuario(String email, Rol rol, boolean activo) {
        Usuario u = new Usuario(email, "Camila Rojas", "$2a$10$hashreal", rol);
        u.setActivo(activo);
        ReflectionTestUtils.setField(u, "id", 1L);
        return u;
    }

    private static HttpStatus estado(Throwable e) {
        return HttpStatus.valueOf(((ResponseStatusException) e).getStatusCode().value());
    }

    @Test
    @DisplayName("Un login correcto entrega un JWT Bearer, reinicia los intentos y no deja el token ni la clave en el log")
    void loginCorrecto() {
        // Arrange
        Usuario u = usuario("camila@correo.cl", Rol.USER, true);
        when(intentos.bloqueado("camila@correo.cl")).thenReturn(false);
        when(usuarios.findByEmail("camila@correo.cl")).thenReturn(Optional.of(u));
        when(encoder.matches("Gamer2026", "$2a$10$hashreal")).thenReturn(true);
        when(jwtService.generar("camila@correo.cl", "Camila Rojas", List.of("USER"))).thenReturn("token.jwt.secreto");
        when(jwtService.expiracionEnSegundos()).thenReturn(1800L);

        // Act
        LoginResponse resp = servicio.login(new LoginRequest("camila@correo.cl", "Gamer2026"));

        // Assert
        assertThat(resp.token()).isEqualTo("token.jwt.secreto");
        assertThat(resp.tipo()).isEqualTo("Bearer");
        assertThat(resp.roles()).containsExactly("USER");
        verify(intentos).exitoso("camila@correo.cl");
        assertThat(logs.list).isNotEmpty().allSatisfy(ev -> assertThat(ev.getFormattedMessage())
                .doesNotContain("Gamer2026", "token.jwt.secreto", "$2a$10$hashreal"));
    }

    @Test
    @DisplayName("Un ADMIN recibe ADMIN y USER; una EMPRESA solo EMPRESA (no puede actuar como usuario común)")
    void rolesDeAdmin() {
        // Arrange
        Usuario admin = usuario("admin@correo.cl", Rol.ADMIN, true);
        Usuario comun = usuario("user@correo.cl", Rol.USER, true);
        Usuario empresa = usuario("marcas@hyperx.cl", Rol.EMPRESA, true);

        // Act
        List<String> rolesAdmin = AuthService.roles(admin);
        List<String> rolesUser = AuthService.roles(comun);
        List<String> rolesEmpresa = AuthService.roles(empresa);

        // Assert
        assertThat(rolesAdmin).containsExactly("ADMIN", "USER");
        assertThat(rolesUser).containsExactly("USER");
        assertThat(rolesEmpresa).containsExactly("EMPRESA");
    }

    // Renovación y cierre de sesión: el token anterior queda revocado y la sesión tiene una duración máxima.
    @Nested
    @DisplayName("Renovación del token y cierre de sesión")
    class Sesion {

        private final Date expira = Date.from(Instant.ofEpochSecond(Instant.now().getEpochSecond() + 1200));

        private Claims claims(String email, Object inicio) {
            var b = Jwts.claims().subject(email).id("jti-anterior").expiration(expira)
                    .issuedAt(Date.from(Instant.now().minus(Duration.ofMinutes(10))));
            if (inicio != null) {
                b.add(JwtService.CLAIM_INICIO, inicio);
            }
            return b.build();
        }

        @Test
        @DisplayName("Renovar revoca el token anterior y emite uno nuevo con los roles actuales y el mismo inicio de sesión")
        void renovarRevocaYEmite() {
            // Arrange
            Instant inicio = Instant.now().minus(Duration.ofHours(2));
            Usuario u = usuario("marcas@hyperx.cl", Rol.EMPRESA, true);
            when(usuarios.findByEmail("marcas@hyperx.cl")).thenReturn(Optional.of(u));
            when(jwtService.generar("marcas@hyperx.cl", "Camila Rojas", List.of("EMPRESA"),
                    Instant.ofEpochSecond(inicio.getEpochSecond()))).thenReturn("token.nuevo");
            when(jwtService.expiracionEnSegundos()).thenReturn(1800L);

            // Act
            LoginResponse resp = servicio.renovar(claims("marcas@hyperx.cl", inicio.getEpochSecond()));

            // Assert
            assertThat(resp.token()).isEqualTo("token.nuevo");
            assertThat(resp.roles()).containsExactly("EMPRESA");
            assertThat(resp.expiraEnSegundos()).isEqualTo(1800L);
            verify(revocados).revocar("jti-anterior", expira.toInstant());
            assertThat(logs.list).allSatisfy(ev -> assertThat(ev.getFormattedMessage()).doesNotContain("token.nuevo"));
        }

        @Test
        @DisplayName("Renovar responde 401 si la cuenta ya no existe o fue desactivada, sin revocar ni emitir")
        void renovarCuentaNoValida() {
            // Arrange
            when(usuarios.findByEmail("borrada@correo.cl")).thenReturn(Optional.empty());
            when(usuarios.findByEmail("inactiva@correo.cl"))
                    .thenReturn(Optional.of(usuario("inactiva@correo.cl", Rol.USER, false)));
            long inicio = Instant.now().getEpochSecond();

            // Act - Assert
            for (String correo : List.of("borrada@correo.cl", "inactiva@correo.cl")) {
                assertThatThrownBy(() -> servicio.renovar(claims(correo, inicio)))
                        .isInstanceOf(ResponseStatusException.class)
                        .satisfies(e -> assertThat(estado(e)).isEqualTo(HttpStatus.UNAUTHORIZED));
            }
            verify(revocados, never()).revocar(any(), any());
            verify(jwtService, never()).generar(any(), any(), any(), any());
        }

        @Test
        @DisplayName("Renovar responde 401 si la sesión superó las 8 horas desde el login original")
        void renovarSesionVencida() {
            // Arrange
            when(usuarios.findByEmail("gamer@correo.cl")).thenReturn(Optional.of(usuario("gamer@correo.cl", Rol.USER, true)));
            long inicio = Instant.now().minus(AuthService.SESION_MAXIMA).minus(Duration.ofMinutes(1)).getEpochSecond();

            // Act - Assert
            assertThatThrownBy(() -> servicio.renovar(claims("gamer@correo.cl", inicio)))
                    .isInstanceOf(ResponseStatusException.class)
                    .satisfies(e -> assertThat(estado(e)).isEqualTo(HttpStatus.UNAUTHORIZED))
                    .hasMessageContaining("duración máxima");
            verify(revocados, never()).revocar(any(), any());
        }

        @Test
        @DisplayName("Cerrar sesión revoca de inmediato el token actual")
        void cerrarSesionRevoca() {
            // Arrange
            Claims c = claims("gamer@correo.cl", Instant.now().getEpochSecond());

            // Act
            servicio.cerrarSesion(c);

            // Assert
            verify(revocados).revocar("jti-anterior", expira.toInstant());
            assertThat(logs.list).anySatisfy(ev -> assertThat(ev.getFormattedMessage())
                    .isEqualTo("Sesión cerrada: gamer@correo.cl"));
        }

        @Test
        @DisplayName("Sin el claim de inicio, o con un valor que no es número, el inicio de sesión es la emisión del token")
        void inicioSesionRespaldo() {
            // Arrange
            Claims sinInicio = claims("a@correo.cl", null);
            Claims inicioTexto = claims("a@correo.cl", "ayer");
            Claims conInicio = claims("a@correo.cl", 1_700_000_000L);

            // Act
            Instant respaldo = AuthService.inicioSesion(sinInicio);
            Instant respaldoTexto = AuthService.inicioSesion(inicioTexto);
            Instant leido = AuthService.inicioSesion(conInicio);

            // Assert
            assertThat(respaldo).isEqualTo(sinInicio.getIssuedAt().toInstant());
            assertThat(respaldoTexto).isEqualTo(inicioTexto.getIssuedAt().toInstant());
            assertThat(leido).isEqualTo(Instant.ofEpochSecond(1_700_000_000L));
        }
    }

    // Privacidad / ética: el login responde exactamente lo mismo si el correo no existe, si la clave es
    // incorrecta o si la cuenta fue desactivada. Así nadie puede averiguar quién está registrado (enumeración).
    @Nested
    @DisplayName("Privacidad: el mismo error genérico en todos los fallos de login")
    class SinEnumeracion {

        private ResponseStatusException fallo(Optional<Usuario> usuario, boolean claveCorrecta) {
            when(intentos.bloqueado(anyString())).thenReturn(false);
            when(usuarios.findByEmail(anyString())).thenReturn(usuario);
            when(encoder.matches(anyString(), anyString())).thenReturn(claveCorrecta);
            try {
                servicio.login(new LoginRequest("persona@correo.cl", "Clave2026"));
            } catch (ResponseStatusException e) {
                return e;
            }
            throw new AssertionError("Se esperaba un error de login");
        }

        @Test
        @DisplayName("Correo inexistente: 401 'Credenciales inválidas' y se compara contra un hash de relleno")
        void correoInexistente() {
            // Arrange - Act
            ResponseStatusException e = fallo(Optional.empty(), false);

            // Assert
            assertThat(estado(e)).isEqualTo(HttpStatus.UNAUTHORIZED);
            assertThat(e.getReason()).isEqualTo("Credenciales inválidas");
            verify(encoder).matches(eq("Clave2026"), anyString());
            verify(intentos).fallido("persona@correo.cl");
        }

        @Test
        @DisplayName("Contraseña incorrecta: mismo estado y mismo mensaje")
        void claveIncorrecta() {
            // Arrange - Act
            ResponseStatusException e = fallo(Optional.of(usuario("persona@correo.cl", Rol.USER, true)), false);

            // Assert
            assertThat(estado(e)).isEqualTo(HttpStatus.UNAUTHORIZED);
            assertThat(e.getReason()).isEqualTo("Credenciales inválidas");
        }

        @Test
        @DisplayName("Cuenta desactivada con la clave correcta: mismo estado y mismo mensaje")
        void cuentaDesactivada() {
            // Arrange - Act
            ResponseStatusException e = fallo(Optional.of(usuario("persona@correo.cl", Rol.USER, false)), true);

            // Assert
            assertThat(estado(e)).isEqualTo(HttpStatus.UNAUTHORIZED);
            assertThat(e.getReason()).isEqualTo("Credenciales inválidas");
            verify(jwtService, never()).generar(any(), any(), any());
        }

        @Test
        @DisplayName("Los registros del login fallido no contienen la contraseña")
        void logSinContrasena() {
            // Arrange - Act
            fallo(Optional.empty(), false);

            // Assert
            assertThat(logs.list).isNotEmpty()
                    .allSatisfy(ev -> assertThat(ev.getFormattedMessage()).doesNotContain("Clave2026"));
        }
    }

    // Trato igualitario: el bloqueo por fuerza bruta se aplica a cualquier cuenta, también a las de administrador.
    @Nested
    @DisplayName("Trato igualitario: el bloqueo temporal aplica a admins y usuarios")
    class BloqueoIgualitario {

        @ParameterizedTest(name = "Cuenta bloqueada {0} recibe 429")
        @ValueSource(strings = {"admin@eventosgamer.cl", "gamer1@eventosgamer.cl"})
        void cuentaBloqueadaRecibe429(String email) {
            // Arrange
            when(intentos.bloqueado(email)).thenReturn(true);

            // Act - Assert
            assertThatThrownBy(() -> servicio.login(new LoginRequest(email, "Admin2026")))
                    .isInstanceOf(ResponseStatusException.class)
                    .satisfies(e -> assertThat(estado(e)).isEqualTo(HttpStatus.TOO_MANY_REQUESTS));
            verify(usuarios, never()).findByEmail(any());
        }

        @Test
        @DisplayName("El correo se normaliza: mayúsculas o espacios no permiten esquivar el bloqueo")
        void normalizacionNoEsquivaBloqueo() {
            // Arrange
            when(intentos.bloqueado("admin@eventosgamer.cl")).thenReturn(true);

            // Act - Assert
            assertThatThrownBy(() -> servicio.login(new LoginRequest("  ADMIN@EventosGamer.CL ", "x")))
                    .isInstanceOf(ResponseStatusException.class);
            assertThat(AuthService.normalizar(null)).isEmpty();
            assertThat(AuthService.normalizar(" Ana@Correo.CL ")).isEqualTo("ana@correo.cl");
        }
    }

    @Nested
    @DisplayName("Registro y listado")
    class Registro {

        @Test
        @DisplayName("El registro de empresas normaliza el correo, guarda el hash y fija el rol EMPRESA en el servidor")
        void registroEmpresa() {
            // Arrange
            RegistroEmpresaRequest req = new RegistroEmpresaRequest(" Logitech Chile S.A. ", " Marcas@Logitech.CL ", "Empresa2026");
            when(usuarios.existsByEmail("marcas@logitech.cl")).thenReturn(false);
            when(encoder.encode("Empresa2026")).thenReturn("$2a$10$hashempresa");
            when(usuarios.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));

            // Act
            UsuarioDto dto = servicio.registrarEmpresa(req);

            // Assert
            assertThat(dto.email()).isEqualTo("marcas@logitech.cl");
            assertThat(dto.nombre()).isEqualTo("Logitech Chile S.A.");
            assertThat(dto.rol()).isEqualTo("EMPRESA");
            assertThat(dto.activo()).isTrue();
            assertThat(logs.list).anySatisfy(ev -> assertThat(ev.getFormattedMessage())
                    .isEqualTo("Cuenta EMPRESA registrada: marcas@logitech.cl"));
        }

        @Test
        @DisplayName("Una empresa con un correo ya registrado responde 409 y no se guarda")
        void registroEmpresaDuplicado() {
            // Arrange
            when(usuarios.existsByEmail("gamer1@eventosgamer.cl")).thenReturn(true);

            // Act - Assert
            assertThatThrownBy(() -> servicio.registrarEmpresa(
                    new RegistroEmpresaRequest("Empresa", "gamer1@eventosgamer.cl", "Empresa2026")))
                    .isInstanceOf(ResponseStatusException.class)
                    .satisfies(e -> assertThat(estado(e)).isEqualTo(HttpStatus.CONFLICT));
            verify(usuarios, never()).save(any());
        }

        @Test
        @DisplayName("El registro normaliza el correo, guarda el hash y siempre asigna rol USER")
        void registroCreaUsuario() {
            // Arrange
            RegistroRequest req = new RegistroRequest(" María José O'Ryan ", " MJ.ORyan@Correo.CL ", "Clave2026");
            when(usuarios.existsByEmail("mj.oryan@correo.cl")).thenReturn(false);
            when(encoder.encode("Clave2026")).thenReturn("$2a$10$hash");
            when(usuarios.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));

            // Act
            UsuarioDto dto = servicio.registrar(req);

            // Assert
            assertThat(dto.email()).isEqualTo("mj.oryan@correo.cl");
            assertThat(dto.nombre()).isEqualTo("María José O'Ryan");
            assertThat(dto.rol()).isEqualTo("USER");
            assertThat(dto.activo()).isTrue();
        }

        @Test
        @DisplayName("Un correo ya registrado con otras mayúsculas responde 409")
        void registroDuplicado() {
            // Arrange
            when(usuarios.existsByEmail("gamer1@eventosgamer.cl")).thenReturn(true);

            // Act - Assert
            assertThatThrownBy(() -> servicio.registrar(new RegistroRequest("Gamer", "GAMER1@EventosGamer.cl", "Clave2026")))
                    .isInstanceOf(ResponseStatusException.class)
                    .satisfies(e -> assertThat(estado(e)).isEqualTo(HttpStatus.CONFLICT));
        }

        @Test
        @DisplayName("listar entrega las cuentas como DTO sin datos sensibles")
        void listar() {
            // Arrange
            when(usuarios.findAllByOrderByEmailAsc()).thenReturn(List.of(usuario("a@correo.cl", Rol.ADMIN, true)));

            // Act
            List<UsuarioDto> lista = servicio.listar();

            // Assert
            assertThat(lista).singleElement().satisfies(d -> {
                assertThat(d.rol()).isEqualTo("ADMIN");
                assertThat(d.toString()).doesNotContain("$2a$10$hashreal");
            });
        }
    }
}
