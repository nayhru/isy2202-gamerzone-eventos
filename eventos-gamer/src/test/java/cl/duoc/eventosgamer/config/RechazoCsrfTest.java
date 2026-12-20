package cl.duoc.eventosgamer.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.csrf.InvalidCsrfTokenException;
import org.springframework.security.web.csrf.DefaultCsrfToken;
import org.springframework.security.web.csrf.MissingCsrfTokenException;

@DisplayName("RechazoCsrf: formularios con token CSRF inválido vuelven al login")
class RechazoCsrfTest {

    private final RechazoCsrf manejador = new RechazoCsrf();

    @Test
    @DisplayName("Un token CSRF ausente redirige al login con aviso, sin 403")
    void tokenAusenteRedirige() throws Exception {
        // Arrange
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/registro");
        MockHttpServletResponse response = new MockHttpServletResponse();

        // Act
        manejador.handle(request, response, new MissingCsrfTokenException(null));

        // Assert
        assertThat(response.getStatus()).isEqualTo(302);
        assertThat(response.getRedirectedUrl()).isEqualTo("/login?formulario");
    }

    @Test
    @DisplayName("Un token CSRF distinto al de la sesión también redirige")
    void tokenInvalidoRedirige() throws Exception {
        // Arrange
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/login");
        MockHttpServletResponse response = new MockHttpServletResponse();
        var esperado = new DefaultCsrfToken("X-CSRF-TOKEN", "_csrf", "token-de-la-sesion");

        // Act
        manejador.handle(request, response, new InvalidCsrfTokenException(esperado, "token-falso"));

        // Assert
        assertThat(response.getRedirectedUrl()).isEqualTo("/login?formulario");
    }

    @Test
    @DisplayName("Un acceso denegado por rol sigue respondiendo 403")
    void accesoDenegadoPorRolResponde403() throws Exception {
        // Arrange
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/admin/usuarios");
        MockHttpServletResponse response = new MockHttpServletResponse();

        // Act
        manejador.handle(request, response, new AccessDeniedException("Sin permiso"));

        // Assert
        assertThat(response.getStatus()).isEqualTo(403);
        assertThat(response.getRedirectedUrl()).isNull();
    }
}
