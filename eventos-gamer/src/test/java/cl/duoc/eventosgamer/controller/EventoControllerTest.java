package cl.duoc.eventosgamer.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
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
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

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

import cl.duoc.eventosgamer.backend.ApiDtos.Comentario;
import cl.duoc.eventosgamer.backend.ApiDtos.Comunidad;
import cl.duoc.eventosgamer.backend.ApiDtos.EventoDetalle;
import cl.duoc.eventosgamer.backend.ApiDtos.Filtros;
import cl.duoc.eventosgamer.backend.ApiDtos.Publicidad;
import cl.duoc.eventosgamer.backend.BackendClient;
import cl.duoc.eventosgamer.config.SesionBackend;
import cl.duoc.eventosgamer.model.Categoria;
import cl.duoc.eventosgamer.model.Destino;
import cl.duoc.eventosgamer.model.Modalidad;
import cl.duoc.eventosgamer.model.Servicio;

@SpringBootTest(properties = "server.ssl.enabled=false")
@AutoConfigureMockMvc
@DisplayName("EventoController: búsqueda y detalle de eventos")
class EventoControllerTest {

    private static final String TOKEN = "jwt-secreto-de-sesion";

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private BackendClient backend;

    @BeforeEach
    void apiSimulada() {
        when(backend.filtros()).thenReturn(new Filtros(List.of(Categoria.values()), List.of("Valorant", "Tekken 8"),
                List.of("Santiago", "Ñuñoa"), List.of(Modalidad.values())));
        when(backend.buscar(any(), any(), any(), any(), any(), any())).thenReturn(List.of());
    }

    private static UsernamePasswordAuthenticationToken sesion() {
        var auth = new UsernamePasswordAuthenticationToken("gamer1@eventosgamer.cl", null,
                List.of(new SimpleGrantedAuthority("ROLE_USER")));
        auth.setDetails(new SesionBackend(TOKEN, "Camila"));
        return auth;
    }

    private static EventoDetalle evento(List<Comentario> comentarios) {
        Comunidad comunidad = new Comunidad("Camila Rojas", false, List.of(), List.of(), 4.0, 1, null, comentarios, 0);
        return new EventoDetalle(1L, "Liga Andina", "Resumen", "Descripción", Categoria.ESPORTS, "Valorant",
                Modalidad.PRESENCIAL, LocalDate.of(2026, 12, 14), LocalTime.of(15, 0), "Santiago", "Movistar Arena",
                null, "esports.svg", true, List.of(), List.of(), List.of(), Set.of(Servicio.COMIDA), List.of(), comunidad);
    }

    private static int contar(String texto, String patron) {
        Matcher m = Pattern.compile(Pattern.quote(patron)).matcher(texto);
        int n = 0;
        while (m.find()) {
            n++;
        }
        return n;
    }

    @Test
    @DisplayName("La búsqueda reenvía filtros válidos y recorta el nombre a 60 caracteres")
    void busquedaConFiltrosValidos() throws Exception {
        // Arrange
        String nombreLargo = "  " + "T".repeat(80) + "  ";
        var solicitud = get("/eventos").param("nombre", nombreLargo).param("categoria", "ESPORTS")
                .param("juego", "Valorant").param("ciudad", "Ñuñoa").param("modalidad", "PRESENCIAL")
                .param("desde", "2026-12-01");

        // Act
        mvc.perform(solicitud)
                .andExpect(status().isOk())
                .andExpect(view().name("eventos"))
                .andExpect(model().attribute("juegoSel", "Valorant"))
                .andExpect(model().attribute("ciudadSel", "Ñuñoa"));

        // Assert
        verify(backend).buscar("T".repeat(60), Categoria.ESPORTS, "Valorant", "Ñuñoa", Modalidad.PRESENCIAL,
                LocalDate.of(2026, 12, 1));
    }

    @Test
    @DisplayName("Juegos y ciudades fuera de la lista de la API se descartan")
    void filtrosFueraDeLaListaSeDescartan() throws Exception {
        // Arrange
        var solicitud = get("/eventos").param("nombre", "Liga").param("juego", "%n%s").param("ciudad", "Gotham");

        // Act
        mvc.perform(solicitud).andExpect(status().isOk());

        // Assert
        verify(backend).buscar("Liga", null, null, null, null, null);
    }

    @Test
    @DisplayName("El detalle exige sesión")
    void detalleExigeSesion() throws Exception {
        // Arrange
        var solicitud = get("/eventos/1");

        // Act y Assert
        mvc.perform(solicitud).andExpect(redirectedUrl("/login"));
    }

    @Test
    @DisplayName("El detalle usa el token de la sesión y ofrece solo redes sociales de la lista")
    void detalleConSesion() throws Exception {
        // Arrange
        when(backend.detalle(eq(1L), anyString())).thenReturn(evento(List.of()));

        // Act
        mvc.perform(get("/eventos/1").with(authentication(sesion())))
                .andExpect(status().isOk())
                .andExpect(view().name("evento-detalle"))
                .andExpect(model().attribute("redesSociales", List.of(Destino.X, Destino.FACEBOOK, Destino.WHATSAPP)))
                .andExpect(model().attribute("todosServicios", Servicio.values()));

        // Assert
        verify(backend).detalle(1L, TOKEN);
    }

    // Ética / seguridad: un comentario con código malicioso se muestra como texto para todos los lectores.
    @Test
    @DisplayName("Ética: un comentario con <script> se muestra escapado (sin XSS)")
    void comentarioConScriptSeEscapa() throws Exception {
        // Arrange
        when(backend.detalle(eq(1L), anyString())).thenReturn(evento(List.of(
                new Comentario(7L, "<i>Diego</i>", "<script>alert('xss')</script>", Instant.parse("2026-11-22T20:00:00Z"), false))));

        // Act
        String html = mvc.perform(get("/eventos/1").with(authentication(sesion())))
                .andReturn().getResponse().getContentAsString();

        // Assert
        assertThat(html).contains("&lt;script&gt;alert(&#39;xss&#39;)&lt;/script&gt;", "&lt;i&gt;Diego&lt;/i&gt;")
                .doesNotContain("<script>").doesNotContain("<i>Diego</i>");
    }

    // Ética: el botón "Reportar" aparece en los comentarios de otras personas y no en los propios,
    // para que nadie use el sistema de reportes sobre sí mismo ni se confunda.
    @Test
    @DisplayName("Ética: \"Reportar\" aparece en comentarios ajenos y no en el propio")
    void reportarSoloEnComentariosAjenos() throws Exception {
        // Arrange
        Instant fecha = Instant.parse("2026-11-22T20:00:00Z");
        when(backend.detalle(eq(1L), anyString())).thenReturn(evento(List.of(
                new Comentario(7L, "Diego", "Comentario ajeno", fecha, false),
                new Comentario(8L, "Camila", "Mi comentario", fecha, true),
                new Comentario(9L, "Ana", "Otro ajeno", fecha, false))));

        // Act
        String html = mvc.perform(get("/eventos/1").with(authentication(sesion())))
                .andReturn().getResponse().getContentAsString();

        // Assert
        assertThat(contar(html, ">Reportar<")).isEqualTo(2);
        assertThat(html).contains("/eventos/1/comentarios/7/reporte", "/eventos/1/comentarios/9/reporte")
                .doesNotContain("/eventos/1/comentarios/8/reporte");
    }

    // ---------- EFT: publicidad y marcas presentes ----------

    @Test
    @DisplayName("La búsqueda muestra la publicidad de la sección BUSQUEDA")
    void busquedaMuestraPublicidad() throws Exception {
        // Arrange
        when(backend.publicidad("BUSQUEDA")).thenReturn(List.of(
                new Publicidad("ByteNet Fibra", "Internet de 1 Gbps para tus partidas", "Primer mes gratis", 3, null)));

        // Act
        String html = mvc.perform(get("/eventos"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        // Assert
        assertThat(html).contains("ByteNet Fibra", "Primer mes gratis", "pub-3");
        verify(backend).publicidad("BUSQUEDA");
    }

    @Test
    @DisplayName("Sin avisos para la búsqueda no se muestra ningún bloque de publicidad")
    void busquedaSinPublicidad() throws Exception {
        // Arrange
        when(backend.publicidad("BUSQUEDA")).thenReturn(List.of());

        // Act
        String html = mvc.perform(get("/eventos")).andReturn().getResponse().getContentAsString();

        // Assert
        assertThat(html).doesNotContain("class=\"publicidad");
    }

    @Test
    @DisplayName("El detalle muestra las marcas presentes en el evento y la publicidad de DETALLE_EVENTO")
    void detalleMuestraMarcasPresentesYPublicidad() throws Exception {
        // Arrange
        when(backend.detalle(eq(1L), anyString())).thenReturn(evento(List.of()));
        when(backend.marcasEnEvento(1L)).thenReturn(List.of(
                new Publicidad("PixelFuel", "Bebida oficial del torneo", null, 2, null)));
        when(backend.publicidad("DETALLE_EVENTO")).thenReturn(List.of(
                new Publicidad("NovaGear", "Periféricos para competir", "20% dcto.", 1, "https://novagear.cl")));

        // Act
        String html = mvc.perform(get("/eventos/1").with(authentication(sesion())))
                .andExpect(status().isOk())
                .andExpect(model().attributeExists("marcasPresentes", "publicidad"))
                .andReturn().getResponse().getContentAsString();

        // Assert
        assertThat(html).contains("Marcas presentes", "PixelFuel · Bebida oficial del torneo",
                "Marcas asociadas", "NovaGear", "href=\"https://novagear.cl\"");
        verify(backend).marcasEnEvento(1L);
        verify(backend).publicidad("DETALLE_EVENTO");
    }

    @Test
    @DisplayName("Un evento sin marcas ni avisos no muestra esas secciones")
    void detalleSinMarcas() throws Exception {
        // Arrange
        when(backend.detalle(eq(1L), anyString())).thenReturn(evento(List.of()));
        when(backend.marcasEnEvento(1L)).thenReturn(List.of());
        when(backend.publicidad("DETALLE_EVENTO")).thenReturn(List.of());

        // Act
        String html = mvc.perform(get("/eventos/1").with(authentication(sesion())))
                .andReturn().getResponse().getContentAsString();

        // Assert
        assertThat(html).doesNotContain("Marcas presentes").doesNotContain("Marcas asociadas");
    }

    // Privacidad: el JWT se guarda en la sesión del servidor y nunca se imprime en el HTML.
    @Test
    @DisplayName("Privacidad: el token JWT de la sesión nunca aparece en la página")
    void tokenNoApareceEnLaPagina() throws Exception {
        // Arrange
        when(backend.detalle(eq(1L), anyString())).thenReturn(evento(List.of()));

        // Act
        String html = mvc.perform(get("/eventos/1").with(authentication(sesion())))
                .andReturn().getResponse().getContentAsString();

        // Assert
        assertThat(html).doesNotContain(TOKEN).doesNotContain("Bearer");
    }
}
