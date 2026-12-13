package cl.duoc.eventosgamer.controller;

import static org.assertj.core.api.Assertions.assertThat;

import java.security.Principal;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.ui.ExtendedModelMap;

import cl.duoc.eventosgamer.backend.BackendException;

@DisplayName("GlobalModelAdvice: avatar en la barra y manejo global de errores")
class GlobalModelAdviceTest {

    private GlobalModelAdvice advice;
    private MockHttpSession sesion;
    private Principal usuario;

    @BeforeEach
    void preparar() {
        advice = new GlobalModelAdvice();
        sesion = new MockHttpSession();
        usuario = new UsernamePasswordAuthenticationToken("gamer1@eventosgamer.cl", null);
    }

    @Test
    @DisplayName("Sin sesión no hay avatar")
    void sinSesionNoHayAvatar() {
        // Arrange
        Principal anonimo = null;

        // Act
        String avatar = advice.avatarActual(anonimo, sesion);

        // Assert
        assertThat(avatar).isNull();
    }

    @Test
    @DisplayName("Con sesión y avatar elegido muestra su emoji")
    void avatarElegido() {
        // Arrange
        sesion.setAttribute(GlobalModelAdvice.AVATAR_SESION, "dragon");

        // Act
        String avatar = advice.avatarActual(usuario, sesion);

        // Assert
        assertThat(avatar).isEqualTo("🐉");
    }

    @Test
    @DisplayName("Sin avatar o con un avatar desconocido muestra el control por defecto")
    void avatarPorDefecto() {
        // Arrange
        MockHttpSession otraSesion = new MockHttpSession();
        otraSesion.setAttribute(GlobalModelAdvice.AVATAR_SESION, "<img src=x>");

        // Act
        String sinAvatar = advice.avatarActual(usuario, sesion);
        String desconocido = advice.avatarActual(usuario, otraSesion);

        // Assert
        assertThat(sinAvatar).isEqualTo("🎮");
        assertThat(desconocido).isEqualTo("🎮");
    }

    @Test
    @DisplayName("Un archivo demasiado grande responde 413 con la página de error genérica")
    void archivoMuyGrande() {
        // Arrange
        MockHttpServletResponse respuesta = new MockHttpServletResponse();
        ExtendedModelMap modelo = new ExtendedModelMap();

        // Act
        String vista = advice.archivoMuyGrande(respuesta, modelo);

        // Assert
        assertThat(vista).isEqualTo("error");
        assertThat(respuesta.getStatus()).isEqualTo(413);
        assertThat(modelo.get("status")).isEqualTo(413);
    }

    @Test
    @DisplayName("Un 401 de la API cierra la sesión local y pide iniciar sesión de nuevo")
    void tokenExpiradoCierraLaSesion() throws Exception {
        // Arrange
        MockHttpServletRequest solicitud = new MockHttpServletRequest();
        solicitud.setUserPrincipal(usuario);
        MockHttpServletResponse respuesta = new MockHttpServletResponse();

        // Act
        String vista = advice.errorBackend(new BackendException(401, "Expirado"), solicitud, respuesta, new ExtendedModelMap());

        // Assert
        assertThat(vista).isEqualTo("redirect:/login?expirada");
        assertThat(solicitud.getUserPrincipal()).isNull();
    }

    // Privacidad: los errores de la API se muestran con una página genérica (sin trazas ni mensajes internos).
    @ParameterizedTest(name = "API {0} -> HTTP {1}")
    @CsvSource({"403, 403", "404, 404", "500, 500", "503, 503", "200, 502", "302, 502", "600, 502"})
    @DisplayName("Privacidad: otros errores de la API usan la página genérica con un código HTTP válido")
    void otrosErroresUsanPaginaGenerica(int statusApi, int statusEsperado) throws Exception {
        // Arrange
        MockHttpServletResponse respuesta = new MockHttpServletResponse();
        ExtendedModelMap modelo = new ExtendedModelMap();

        // Act
        String vista = advice.errorBackend(new BackendException(statusApi, "detalle interno"),
                new MockHttpServletRequest(), respuesta, modelo);

        // Assert
        assertThat(vista).isEqualTo("error");
        assertThat(respuesta.getStatus()).isEqualTo(statusEsperado);
        assertThat(modelo.get("status")).isEqualTo(statusEsperado);
        assertThat(modelo.asMap()).doesNotContainValue("detalle interno");
    }
}
