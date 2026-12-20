package cl.duoc.eventosgamer.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.web.firewall.RequestRejectedException;
import org.springframework.security.web.firewall.StrictHttpFirewall;

@DisplayName("RechazoFirewall: rutas con espacios y rechazo sin cuerpo")
class RechazoFirewallTest {

    private static final List<String> METODOS = List.of("GET", "POST", "HEAD");

    private static MockHttpServletRequest solicitud(String metodo, String ruta) {
        MockHttpServletRequest request = new MockHttpServletRequest(metodo, ruta);
        request.setServletPath(ruta);
        return request;
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"/login%20/", "/admin%20", "/eventos%091", "/login /"})
    @DisplayName("Rechaza las rutas con espacios o tabulaciones, codificados o no")
    void rechazaRutasConEspacios(String ruta) {
        // Arrange
        StrictHttpFirewall firewall = RechazoFirewall.firewall(METODOS);
        MockHttpServletRequest request = solicitud("GET", ruta);

        // Act y Assert
        assertThatThrownBy(() -> firewall.getFirewalledRequest(request))
                .isInstanceOf(RequestRejectedException.class)
                .hasMessageContaining("espacios");
    }

    @Test
    @DisplayName("Deja pasar las rutas normales con los métodos admitidos")
    void aceptaRutasNormales() {
        // Arrange
        StrictHttpFirewall firewall = RechazoFirewall.firewall(METODOS);

        // Act y Assert
        assertThat(firewall.getFirewalledRequest(solicitud("GET", "/eventos/1")).getRequestURI())
                .isEqualTo("/eventos/1");
        assertThat(firewall.getFirewalledRequest(solicitud("POST", "/login")).getRequestURI())
                .isEqualTo("/login");
    }

    @Test
    @DisplayName("Sigue rechazando los métodos no admitidos (OPTIONS, TRACE)")
    void rechazaMetodosNoAdmitidos() {
        // Arrange
        StrictHttpFirewall firewall = RechazoFirewall.firewall(METODOS);

        // Act y Assert
        assertThatThrownBy(() -> firewall.getFirewalledRequest(solicitud("TRACE", "/")))
                .isInstanceOf(RequestRejectedException.class);
        assertThatThrownBy(() -> firewall.getFirewalledRequest(solicitud("OPTIONS", "/")))
                .isInstanceOf(RequestRejectedException.class);
    }

    @Test
    @DisplayName("Un método no admitido recibe 405 sin cuerpo ni cookie")
    void metodoNoAdmitidoResponde405SinCuerpo() throws Exception {
        // Arrange
        MockHttpServletResponse response = new MockHttpServletResponse();

        // Act
        RechazoFirewall.manejador(METODOS).handle(solicitud("TRACE", "/"), response,
                new RequestRejectedException("método"));

        // Assert
        assertThat(response.getStatus()).isEqualTo(405);
        assertThat(response.getContentAsString()).isEmpty();
        assertThat(response.getCookies()).isEmpty();
        assertThat(response.getHeader("Allow")).isNull();
        assertThat(response.getErrorMessage()).isNull();
    }

    @Test
    @DisplayName("Una ruta rechazada con un método admitido recibe 400 sin cuerpo")
    void rutaRechazadaResponde400() throws Exception {
        // Arrange
        MockHttpServletResponse response = new MockHttpServletResponse();

        // Act
        RechazoFirewall.manejador(METODOS).handle(solicitud("GET", "/login%20/"), response,
                new RequestRejectedException("espacios"));

        // Assert
        assertThat(response.getStatus()).isEqualTo(400);
        assertThat(response.getContentAsString()).isEmpty();
        assertThat(response.getErrorMessage()).isNull();
    }
}
