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
import cl.duoc.eventosgamer.backend.ApiDtos.Publicidad;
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

    // ---------- EFT: publicidad administrada por las empresas ----------

    @Test
    @DisplayName("La publicidad de la sección INICIO se lee de la API y se muestra con su oferta y enlace seguro")
    void publicidadDeInicio() throws Exception {
        // Arrange
        when(backend.publicidad("INICIO")).thenReturn(List.of(
                new Publicidad("NovaGear", "Periféricos para competir", "20% dcto.", 2, "https://novagear.cl"),
                new Publicidad("PixelFuel", "La bebida oficial de las LAN parties", null, 3, null)));

        // Act
        String html = mvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(model().attributeExists("publicidad"))
                .andReturn().getResponse().getContentAsString();

        // Assert
        assertThat(html).contains("Marcas asociadas", "NovaGear", "20% dcto.", "pub-2", "PixelFuel", "pub-3",
                "href=\"https://novagear.cl\"", "rel=\"noopener noreferrer nofollow\"",
                "href=\"/registro/empresa\"");
        assertThat(contar(html, "Visitar sitio")).isEqualTo(1);
        assertThat(contar(html, "pub-cta")).isEqualTo(1);
        verify(backend).publicidad("INICIO");
    }

    // Seguridad: el estilo del aviso sale de una lista fija y el texto de la empresa se muestra escapado.
    @Test
    @DisplayName("Seguridad: un estilo fuera de rango usa el estilo 1 y el texto con HTML se escapa")
    void publicidadConDatosManipulados() throws Exception {
        // Arrange
        when(backend.publicidad("INICIO")).thenReturn(List.of(
                new Publicidad("<b>Marca</b>", "<script>alert('xss')</script>", null, 99, null),
                new Publicidad("Otra", "Mensaje de otra marca", null, 0, null)));

        // Act
        String html = mvc.perform(get("/")).andReturn().getResponse().getContentAsString();

        // Assert
        assertThat(html).contains("&lt;b&gt;Marca&lt;/b&gt;", "&lt;script&gt;alert(&#39;xss&#39;)&lt;/script&gt;")
                .doesNotContain("<script>alert").doesNotContain("pub-99").doesNotContain("pub-0");
        assertThat(contar(html, "publicidad pub-1")).isEqualTo(2);
    }

    @Test
    @DisplayName("Sin avisos activos no se muestra la sección de marcas")
    void sinPublicidadNoHaySeccion() throws Exception {
        // Arrange
        when(backend.publicidad("INICIO")).thenReturn(List.of());

        // Act
        String html = mvc.perform(get("/")).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();

        // Assert
        assertThat(html).doesNotContain("Marcas asociadas").doesNotContain("class=\"publicidad");
    }

    @Test
    @DisplayName("Con sesión se muestran los avisos, pero no la invitación a registrar una empresa")
    void conSesionNoSeInvitaARegistrarEmpresa() throws Exception {
        // Arrange
        var auth = new UsernamePasswordAuthenticationToken("gamer1@eventosgamer.cl", null,
                List.of(new SimpleGrantedAuthority("ROLE_USER")));
        auth.setDetails(new SesionBackend("jwt", "Camila"));
        when(backend.publicidad("INICIO")).thenReturn(List.of(
                new Publicidad("NovaGear", "Periféricos para competir", null, 1, null)));

        // Act
        String html = mvc.perform(get("/").with(authentication(auth))).andReturn().getResponse().getContentAsString();

        // Assert
        assertThat(html).contains("Marcas asociadas", "NovaGear").doesNotContain("href=\"/registro/empresa\"")
                .doesNotContain("Mis marcas");
    }

    private static int contar(String texto, String patron) {
        return texto.split(java.util.regex.Pattern.quote(patron), -1).length - 1;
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
