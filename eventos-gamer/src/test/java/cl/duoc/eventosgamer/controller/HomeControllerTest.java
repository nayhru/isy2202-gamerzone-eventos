package cl.duoc.eventosgamer.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import cl.duoc.eventosgamer.backend.ApiDtos.Compartido;
import cl.duoc.eventosgamer.backend.ApiDtos.EventoResumen;
import cl.duoc.eventosgamer.backend.ApiDtos.Inicio;
import cl.duoc.eventosgamer.backend.BackendClient;
import cl.duoc.eventosgamer.config.SesionBackend;
import cl.duoc.eventosgamer.model.Categoria;
import cl.duoc.eventosgamer.model.Modalidad;

@SpringBootTest(properties = "server.ssl.enabled=false")
@AutoConfigureMockMvc
@DisplayName("HomeController: página de inicio")
class HomeControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private BackendClient backend;

    @BeforeEach
    void apiSimulada() {
        EventoResumen evento = new EventoResumen(1L, "Liga Andina", "Final regional", Categoria.ESPORTS, "Valorant",
                Modalidad.PRESENCIAL, LocalDate.of(2026, 12, 20), LocalTime.of(18, 0), "Santiago", "esports.svg", 10, true);
        when(backend.inicio()).thenReturn(new Inicio(List.of(evento), List.of(evento), List.of()));
    }

    @Test
    @DisplayName("Sin sesión muestra recientes y populares, pero no lo compartido por la comunidad")
    void sinSesionNoPideCompartidos() throws Exception {
        // Arrange
        var solicitud = get("/");

        // Act
        String html = mvc.perform(solicitud)
                .andExpect(status().isOk())
                .andExpect(view().name("home"))
                .andExpect(model().attribute("compartidos", List.of()))
                .andReturn().getResponse().getContentAsString();

        // Assert
        assertThat(html).contains("Liga Andina");
        verify(backend, never()).compartidos(anyString());
    }

    // Privacidad: lo que comparten otros usuarios solo se muestra con sesión y con el token propio;
    // el token nunca se imprime en la página.
    @Test
    @DisplayName("Privacidad: con sesión pide lo compartido con su token y no lo imprime en la página")
    void conSesionPideCompartidos() throws Exception {
        // Arrange
        var auth = new UsernamePasswordAuthenticationToken("gamer1@eventosgamer.cl", null,
                List.of(new SimpleGrantedAuthority("ROLE_USER")));
        auth.setDetails(new SesionBackend("jwt-secreto-123", "Camila"));
        when(backend.compartidos("jwt-secreto-123")).thenReturn(List.of(
                new Compartido(1L, "Liga Andina", "Diego", "¿Vamos?", Instant.parse("2026-12-01T12:00:00Z"))));

        // Act
        String html = mvc.perform(get("/home").with(authentication(auth)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();

        // Assert
        assertThat(html).contains("Compartidos por la comunidad", "¿Vamos?").doesNotContain("jwt-secreto-123");
        verify(backend).compartidos("jwt-secreto-123");
    }

    @Test
    @DisplayName("Una autenticación sin datos de la API no consulta lo compartido")
    void autenticacionSinSesionDeLaApi() throws Exception {
        // Arrange
        var auth = new UsernamePasswordAuthenticationToken("gamer1@eventosgamer.cl", null,
                List.of(new SimpleGrantedAuthority("ROLE_USER")));

        // Act
        mvc.perform(get("/home").with(authentication(auth)))
                .andExpect(status().isOk())
                .andExpect(model().attribute("compartidos", List.of()));

        // Assert
        verify(backend, never()).compartidos(anyString());
    }

    @Test
    @DisplayName("La ruta /recetas redirige al inicio")
    void recetasRedirigeAlInicio() throws Exception {
        // Arrange
        var solicitud = get("/recetas");

        // Act y Assert
        mvc.perform(solicitud).andExpect(redirectedUrl("/home"));
    }
}
