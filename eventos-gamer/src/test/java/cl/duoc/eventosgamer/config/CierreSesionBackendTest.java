package cl.duoc.eventosgamer.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;

import cl.duoc.eventosgamer.backend.BackendClient;
import cl.duoc.eventosgamer.backend.BackendException;

@ExtendWith(OutputCaptureExtension.class)
@DisplayName("CierreSesionBackend: revocación del JWT en la API al cerrar sesión")
class CierreSesionBackendTest {

    private static final String TOKEN = "jwt-por-revocar";

    private BackendClient backend;
    private CierreSesionBackend cierre;
    private MockHttpServletRequest request;
    private MockHttpServletResponse response;

    @BeforeEach
    void preparar() {
        backend = mock(BackendClient.class);
        cierre = new CierreSesionBackend(backend);
        request = new MockHttpServletRequest();
        response = new MockHttpServletResponse();
    }

    private static Authentication autenticacion(Object detalles) {
        var auth = new UsernamePasswordAuthenticationToken("gamer1@eventosgamer.cl", null, List.of());
        auth.setDetails(detalles);
        return auth;
    }

    // Seguridad: un token copiado antes del cierre de sesión deja de servir porque la API lo revoca.
    @Test
    @DisplayName("Seguridad: al cerrar sesión se revoca en la API el token de la sesión")
    void revocaElTokenDeLaSesion() {
        // Arrange
        Authentication auth = autenticacion(new SesionBackend(TOKEN, "Camila Rojas"));

        // Act
        cierre.logout(request, response, auth);

        // Assert
        verify(backend).logout(TOKEN);
    }

    @Test
    @DisplayName("Sin autenticación (sesión ya expirada) no se llama a la API")
    void sinAutenticacionNoLlamaALaApi() {
        // Arrange
        Authentication auth = null;

        // Act
        cierre.logout(request, response, auth);

        // Assert
        verify(backend, never()).logout(anyString());
    }

    @Test
    @DisplayName("Una autenticación sin datos de la API no intenta revocar nada")
    void autenticacionSinSesionDeLaApi() {
        // Arrange
        Authentication auth = autenticacion("detalles de otro tipo");

        // Act
        cierre.logout(request, response, auth);

        // Assert
        verify(backend, never()).logout(anyString());
    }

    // Si la API no responde, el cierre de sesión local no debe fallar: el token vence solo en pocos minutos.
    @Test
    @DisplayName("Si la API falla, el cierre de sesión continúa y queda un aviso en el log sin el token")
    void fallaDeLaApiNoImpideCerrarSesion(CapturedOutput salida) {
        // Arrange
        Authentication auth = autenticacion(new SesionBackend(TOKEN, "Camila Rojas"));
        doThrow(new BackendException(503, "El servicio no está disponible en este momento")).when(backend).logout(TOKEN);

        // Act y Assert
        assertThatCode(() -> cierre.logout(request, response, auth)).doesNotThrowAnyException();
        assertThat(salida.getAll()).contains("No se pudo revocar el token al cerrar sesión: 503")
                .doesNotContain(TOKEN);
    }
}
