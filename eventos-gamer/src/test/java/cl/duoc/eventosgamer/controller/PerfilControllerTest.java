package cl.duoc.eventosgamer.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import cl.duoc.eventosgamer.backend.ApiDtos.PerfilDto;
import cl.duoc.eventosgamer.backend.BackendClient;
import cl.duoc.eventosgamer.backend.BackendException;
import cl.duoc.eventosgamer.config.SesionBackend;
import cl.duoc.eventosgamer.model.Perfil;

@SpringBootTest(properties = "server.ssl.enabled=false")
@AutoConfigureMockMvc
@DisplayName("PerfilController: ver y guardar el perfil gamer")
class PerfilControllerTest {

    private static final String TOKEN = "jwt-secreto-de-perfil";

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private BackendClient backend;

    private RequestPostProcessor usuario;

    @BeforeEach
    void preparar() {
        var auth = new UsernamePasswordAuthenticationToken("gamer1@eventosgamer.cl", null,
                List.of(new SimpleGrantedAuthority("ROLE_USER")));
        auth.setDetails(new SesionBackend(TOKEN, "Camila Rojas"));
        usuario = authentication(auth);
    }

    private MockHttpServletRequestBuilder guardar(String gamertag, String avatar, String... juegos) {
        return post("/perfil").with(csrf()).with(usuario)
                .param("nombreUsuario", gamertag).param("avatar", avatar).param("juegos", juegos)
                .param("notificarCorreo", "true");
    }

    @Test
    @DisplayName("Con perfil guardado lo muestra, recuerda el avatar en la sesión y no imprime el token")
    void verPerfilExistente() throws Exception {
        // Arrange
        when(backend.perfil(TOKEN)).thenReturn(Optional.of(
                new PerfilDto("NeoGamer", "robot", List.of("Valorant"), true, false, true)));
        MockHttpSession sesion = new MockHttpSession();

        // Act
        var resultado = mvc.perform(get("/perfil").session(sesion).with(usuario))
                .andExpect(status().isOk())
                .andExpect(view().name("perfil"))
                .andExpect(model().attribute("tienePerfil", true))
                .andExpect(request().sessionAttribute(GlobalModelAdvice.AVATAR_SESION, "robot"))
                .andReturn();
        String html = resultado.getResponse().getContentAsString();

        // Assert
        Perfil perfil = (Perfil) resultado.getModelAndView().getModel().get("perfil");
        assertThat(perfil.getNombreUsuario()).isEqualTo("NeoGamer");
        assertThat(perfil.isNotificarRecordatorios()).isTrue();
        assertThat(html).contains("Mi perfil gamer", "Camila Rojas · gamer1@eventosgamer.cl", "🤖")
                .doesNotContain(TOKEN);
    }

    @Test
    @DisplayName("Sin perfil invita a crearlo con un formulario vacío")
    void verSinPerfil() throws Exception {
        // Arrange
        when(backend.perfil(TOKEN)).thenReturn(Optional.empty());

        // Act
        String html = mvc.perform(get("/perfil").with(usuario))
                .andExpect(status().isOk())
                .andExpect(model().attribute("tienePerfil", false))
                .andReturn().getResponse().getContentAsString();

        // Assert
        assertThat(html).contains("Crea tu perfil gamer");
    }

    @Test
    @DisplayName("El perfil exige sesión")
    void perfilExigeSesion() throws Exception {
        // Arrange
        var solicitud = get("/perfil");

        // Act y Assert
        mvc.perform(solicitud).andExpect(redirectedUrl("/login"));
    }

    @Test
    @DisplayName("Guardar un perfil válido lo envía con el token y actualiza el avatar de la sesión")
    void guardarPerfilValido() throws Exception {
        // Arrange
        PerfilDto esperado = new PerfilDto("NeoGamer", "mago", List.of("Valorant", "Tekken 8"), true, false, false);
        when(backend.guardarPerfil(any(), anyString())).thenReturn(esperado);

        // Act
        mvc.perform(guardar("NeoGamer", "mago", "Valorant", "Tekken 8"))
                .andExpect(redirectedUrl("/perfil"))
                .andExpect(flash().attribute("mensaje", "Perfil guardado correctamente"))
                .andExpect(request().sessionAttribute(GlobalModelAdvice.AVATAR_SESION, "mago"));

        // Assert
        verify(backend).guardarPerfil(eq(esperado), eq(TOKEN));
    }

    @Test
    @DisplayName("Un avatar o juegos fuera de la lista blanca no llegan a la API")
    void avatarYJuegosFueraDeLista() throws Exception {
        // Arrange
        var solicitud = guardar("NeoGamer", "hacker", "Valorant", "Juego inventado");

        // Act
        String html = mvc.perform(solicitud)
                .andExpect(status().isOk())
                .andExpect(model().attribute("tienePerfil", false))
                .andReturn().getResponse().getContentAsString();

        // Assert
        assertThat(html).contains("Avatar no válido", "Hay juegos que no están en la lista");
        verify(backend, never()).guardarPerfil(any(), anyString());
    }

    @Test
    @DisplayName("Un gamertag inválido se informa sin llamar a la API")
    void gamertagInvalido() throws Exception {
        // Arrange
        var solicitud = post("/perfil").with(csrf()).with(usuario).param("nombreUsuario", "<b>x</b>").param("avatar", "");

        // Act
        String html = mvc.perform(solicitud).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();

        // Assert
        assertThat(html).contains("Usa entre 3 y 20 caracteres", "Elige un avatar").doesNotContain("<b>x</b>");
        verify(backend, never()).guardarPerfil(any(), anyString());
    }

    @Test
    @DisplayName("Un gamertag ocupado (409) se informa en su campo")
    void gamertagOcupado() throws Exception {
        // Arrange
        when(backend.guardarPerfil(any(), anyString())).thenThrow(new BackendException(409, "El dato ya existe"));

        // Act
        String html = mvc.perform(guardar("NeoGamer", "dragon", "Valorant"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();

        // Assert
        assertThat(html).contains("Ese nombre de usuario ya está en uso");
    }

    @Test
    @DisplayName("Otros errores de la API se muestran como error general")
    void otroErrorDeLaApi() throws Exception {
        // Arrange
        when(backend.guardarPerfil(any(), anyString())).thenThrow(new BackendException(400, "Perfil no válido"));

        // Act
        String html = mvc.perform(guardar("NeoGamer", "dragon", "Valorant"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();

        // Assert
        assertThat(html).contains("Perfil no válido");
    }

    @Test
    @DisplayName("Si el token expiró al guardar (401) se pide iniciar sesión de nuevo")
    void tokenExpiradoAlGuardar() throws Exception {
        // Arrange
        when(backend.guardarPerfil(any(), anyString())).thenThrow(new BackendException(401, "Expirado"));

        // Act y Assert
        mvc.perform(guardar("NeoGamer", "dragon", "Valorant")).andExpect(redirectedUrl("/login?expirada"));
    }

    @Test
    @DisplayName("Sin avatar se informa el campo obligatorio sin llamar a la API")
    void sinAvatar() throws Exception {
        // Arrange
        var solicitud = post("/perfil").with(csrf()).with(usuario).param("nombreUsuario", "NeoGamer");

        // Act
        String html = mvc.perform(solicitud).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();

        // Assert
        assertThat(html).contains("Elige un avatar").doesNotContain("Avatar no válido");
        verify(backend, never()).guardarPerfil(any(), anyString());
    }
}
