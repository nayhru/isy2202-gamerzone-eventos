package cl.duoc.eventosgamer.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;

import cl.duoc.eventosgamer.backend.ApiDtos.LoginResponse;
import cl.duoc.eventosgamer.backend.BackendClient;
import cl.duoc.eventosgamer.backend.BackendException;

@DisplayName("BackendAuthenticationProvider: inicio de sesión contra la API")
class BackendAuthenticationProviderTest {

    private BackendClient backend;
    private BackendAuthenticationProvider proveedor;

    @BeforeEach
    void preparar() {
        backend = mock(BackendClient.class);
        proveedor = new BackendAuthenticationProvider(backend);
    }

    private static Authentication intento(String email, String password) {
        return new UsernamePasswordAuthenticationToken(email, password);
    }

    @Test
    @DisplayName("Credenciales válidas: roles con prefijo ROLE_ y token guardado en los detalles de la sesión")
    void credencialesValidasCreanLaSesion() {
        // Arrange
        when(backend.login("admin@eventosgamer.cl", "Admin2026")).thenReturn(new LoginResponse("jwt-de-prueba", "Bearer",
                1800, "admin@eventosgamer.cl", "Admin GamerZone", List.of("USER", "ADMIN")));
        Instant antes = Instant.now();

        // Act
        Authentication resultado = proveedor.authenticate(intento("admin@eventosgamer.cl", "Admin2026"));

        // Assert
        Instant despues = Instant.now();
        assertThat(resultado.isAuthenticated()).isTrue();
        assertThat(resultado.getName()).isEqualTo("admin@eventosgamer.cl");
        assertThat(resultado.getAuthorities()).extracting(GrantedAuthority::getAuthority)
                .containsExactly("ROLE_USER", "ROLE_ADMIN");
        assertThat(resultado.getDetails()).isInstanceOfSatisfying(SesionBackend.class, s -> {
            assertThat(s.token()).isEqualTo("jwt-de-prueba");
            assertThat(s.nombre()).isEqualTo("Admin GamerZone");
            // EFT: la sesión recuerda cuándo vence el token (30 minutos desde el login) para renovarlo a tiempo.
            assertThat(s.expira()).isBetween(antes.plusSeconds(1800), despues.plusSeconds(1800));
        });
    }

    @Test
    @DisplayName("Los roles de la API se convierten en autoridades con prefijo ROLE_, incluido EMPRESA")
    void rolesConPrefijo() {
        // Arrange
        LoginResponse login = new LoginResponse("jwt", "Bearer", 900, "marca@novagear.cl", "NovaGear",
                List.of("EMPRESA"));

        // Act
        List<String> roles = BackendAuthenticationProvider.roles(login).stream()
                .map(GrantedAuthority::getAuthority).toList();

        // Assert
        assertThat(roles).containsExactly("ROLE_EMPRESA");
    }

    // Privacidad: después de autenticar, la contraseña no queda guardada en el objeto de sesión.
    @Test
    @DisplayName("Privacidad: la contraseña no se conserva después de autenticar")
    void passwordNoSeConservaEnLaSesion() {
        // Arrange
        when(backend.login("gamer1@eventosgamer.cl", "Gamer2026")).thenReturn(new LoginResponse("jwt", "Bearer",
                1800, "gamer1@eventosgamer.cl", "Camila Rojas", List.of("USER")));

        // Act
        Authentication resultado = proveedor.authenticate(intento("gamer1@eventosgamer.cl", "Gamer2026"));

        // Assert
        assertThat(resultado.getCredentials()).isNull();
    }

    // Ética / privacidad: 401 (contraseña incorrecta o correo inexistente) y 400 dan el mismo mensaje
    // genérico, para no revelar qué correos están registrados (enumeración de usuarios).
    @ParameterizedTest(name = "HTTP {0} -> BadCredentialsException")
    @ValueSource(ints = {400, 401})
    @DisplayName("Ética: errores de credenciales dan siempre el mismo mensaje genérico")
    void erroresDeCredencialesDanMensajeGenerico(int status) {
        // Arrange
        when(backend.login("quien@correo.cl", "x")).thenThrow(new BackendException(status, "detalle de la API"));

        // Act y Assert
        assertThatThrownBy(() -> proveedor.authenticate(intento("quien@correo.cl", "x")))
                .isInstanceOf(BadCredentialsException.class)
                .hasMessage("Credenciales inválidas");
    }

    @Test
    @DisplayName("HTTP 429 (demasiados intentos) bloquea con LockedException")
    void demasiadosIntentosBloquean() {
        // Arrange
        when(backend.login("bloqueado@eventosgamer.cl", "x"))
                .thenThrow(new BackendException(429, "Demasiados intentos fallidos"));

        // Act y Assert
        assertThatThrownBy(() -> proveedor.authenticate(intento("bloqueado@eventosgamer.cl", "x")))
                .isInstanceOf(LockedException.class)
                .hasMessage("Demasiados intentos fallidos");
    }

    @Test
    @DisplayName("Otros errores de la API se informan como falla del servicio de autenticación")
    void otrosErroresSonFallaDelServicio() {
        // Arrange
        when(backend.login("gamer1@eventosgamer.cl", "x"))
                .thenThrow(new BackendException(503, "El servicio no está disponible en este momento"));

        // Act y Assert
        assertThatThrownBy(() -> proveedor.authenticate(intento("gamer1@eventosgamer.cl", "x")))
                .isInstanceOf(AuthenticationServiceException.class)
                .hasMessage("El servicio no está disponible en este momento");
    }

    @Test
    @DisplayName("Solo atiende autenticaciones de usuario y contraseña")
    void soloSoportaUsuarioYPassword() {
        // Arrange
        Class<?> usuarioPassword = UsernamePasswordAuthenticationToken.class;
        Class<?> otroTipo = TestingAuthenticationToken.class;

        // Act
        boolean soportaUsuarioPassword = proveedor.supports(usuarioPassword);
        boolean soportaOtro = proveedor.supports(otroTipo);

        // Assert
        assertThat(soportaUsuarioPassword).isTrue();
        assertThat(soportaOtro).isFalse();
    }
}
