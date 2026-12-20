package cl.duoc.eventosgamer.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;

import cl.duoc.eventosgamer.backend.ApiDtos.Comunidad;
import cl.duoc.eventosgamer.backend.ApiDtos.EventoDetalle;
import cl.duoc.eventosgamer.backend.ApiDtos.EventoNuevo;
import cl.duoc.eventosgamer.backend.ApiDtos.VideoRequest;
import cl.duoc.eventosgamer.backend.BackendClient;
import cl.duoc.eventosgamer.backend.BackendException;
import cl.duoc.eventosgamer.config.SesionBackend;
import cl.duoc.eventosgamer.model.Categoria;
import cl.duoc.eventosgamer.model.Destino;
import cl.duoc.eventosgamer.model.Modalidad;

@SpringBootTest(properties = "server.ssl.enabled=false")
@AutoConfigureMockMvc
@DisplayName("ComunidadController: publicar, fotos, videos, comentarios, reportes, valoraciones y compartir")
class ComunidadControllerTest {

    private static final String TOKEN = "jwt-de-prueba";

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private BackendClient backend;

    private RequestPostProcessor usuario;

    @BeforeEach
    void preparar() {
        usuario = authentication(sesion());
    }

    @AfterEach
    void limpiarContexto() {
        SecurityContextHolder.clearContext();
    }

    private static UsernamePasswordAuthenticationToken sesion() {
        var auth = new UsernamePasswordAuthenticationToken("gamer1@eventosgamer.cl", null,
                List.of(new SimpleGrantedAuthority("ROLE_USER")));
        auth.setDetails(new SesionBackend(TOKEN, "Camila"));
        return auth;
    }

    private static EventoDetalle creado(long id) {
        return new EventoDetalle(id, "Torneo", "Resumen", "Descripción", Categoria.ESPORTS, "Valorant",
                Modalidad.PRESENCIAL, LocalDate.now().plusDays(7), LocalTime.of(18, 0), "Ñuñoa", "Av. Grecia 2001",
                null, null, false, List.of(), List.of(), List.of(), Set.of(), List.of(),
                new Comunidad("Camila", true, List.of(), List.of(), 0, 0, null, List.of(), 0));
    }

    private org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder eventoPresencial() {
        return post("/eventos/nuevo").with(csrf()).with(usuario)
                .param("nombre", "  Torneo de Tekken en Ñuñoa ").param("resumen", " Torneo abierto a todo Chile ")
                .param("descripcion", " Torneo presencial con premios para los tres primeros lugares. ")
                .param("categoria", "ESPORTS").param("juego", "Tekken 8").param("modalidad", "PRESENCIAL")
                .param("fecha", LocalDate.now().plusDays(7).toString()).param("hora", "18:00")
                .param("ciudad", " Ñuñoa ");
    }

    // ---------- Publicar eventos ----------

    @Test
    @DisplayName("Publicar un evento presencial válido limpia los textos y redirige al detalle")
    void publicarEventoPresencial() throws Exception {
        // Arrange
        when(backend.publicar(any(), anyString())).thenReturn(creado(42L));
        ArgumentCaptor<EventoNuevo> captor = ArgumentCaptor.forClass(EventoNuevo.class);

        // Act
        mvc.perform(eventoPresencial().param("direccion", " Av. Grecia 2001 ").param("enlaceTransmision", ""))
                .andExpect(redirectedUrl("/eventos/42"))
                .andExpect(flash().attribute("mensaje", "Evento publicado. Ahora puedes agregarle fotos y videos."));

        // Assert
        verify(backend).publicar(captor.capture(), eq(TOKEN));
        EventoNuevo enviado = captor.getValue();
        assertThat(enviado.nombre()).isEqualTo("Torneo de Tekken en Ñuñoa");
        assertThat(enviado.ciudad()).isEqualTo("Ñuñoa");
        assertThat(enviado.direccion()).isEqualTo("Av. Grecia 2001");
        assertThat(enviado.enlaceTransmision()).isNull();
    }

    @Test
    @DisplayName("Un evento presencial sin dirección no llega a la API")
    void presencialSinDireccion() throws Exception {
        // Arrange
        var solicitud = eventoPresencial();

        // Act
        String html = mvc.perform(solicitud).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();

        // Assert
        assertThat(html).contains("Un evento presencial necesita una dirección");
        verify(backend, never()).publicar(any(), anyString());
    }

    @Test
    @DisplayName("Un evento online sin enlace y con un juego fuera de la lista no llega a la API")
    void onlineSinEnlaceYJuegoInventado() throws Exception {
        // Arrange
        var solicitud = post("/eventos/nuevo").with(csrf()).with(usuario)
                .param("nombre", "Torneo online").param("resumen", "Torneo abierto a todo Chile")
                .param("descripcion", "Torneo online con premios para los tres primeros lugares.")
                .param("categoria", "ESPORTS").param("juego", "Juego inventado").param("modalidad", "ONLINE")
                .param("fecha", LocalDate.now().plusDays(7).toString()).param("hora", "18:00").param("ciudad", "Santiago");

        // Act
        String html = mvc.perform(solicitud).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();

        // Assert
        assertThat(html).contains("Un evento online necesita un enlace https", "Elige un juego de la lista");
        verify(backend, never()).publicar(any(), anyString());
    }

    @Test
    @DisplayName("Si el token expiró al publicar (401) se pide iniciar sesión de nuevo")
    void publicarConTokenExpirado() throws Exception {
        // Arrange
        when(backend.publicar(any(), anyString())).thenThrow(new BackendException(401, "Expirado"));

        // Act y Assert
        mvc.perform(eventoPresencial().param("direccion", "Av. Grecia 2001"))
                .andExpect(redirectedUrl("/login?expirada"));
    }

    // ---------- Fotos y videos ----------

    @Test
    @DisplayName("Fotos vacías o de más de 2 MB se rechazan antes de llamar a la API")
    void fotoVaciaOGrandeEsRechazada() throws Exception {
        // Arrange
        var vacia = multipart("/eventos/1/fotos").file(new MockMultipartFile("archivo", "f.png", "image/png", new byte[0]))
                .param("descripcion", "x").with(csrf()).with(usuario);
        var grande = multipart("/eventos/1/fotos")
                .file(new MockMultipartFile("archivo", "f.jpg", "image/jpeg", new byte[2 * 1024 * 1024 + 1]))
                .param("descripcion", "x").with(csrf()).with(usuario);

        // Act y Assert
        mvc.perform(vacia).andExpect(flash().attribute("error", "Sube una imagen JPG o PNG de máximo 2 MB"));
        mvc.perform(grande).andExpect(flash().attribute("error", "Sube una imagen JPG o PNG de máximo 2 MB"));
        verify(backend, never()).agregarFoto(anyLong(), any(), any(), anyString());
    }

    @Test
    @DisplayName("La descripción de la foto se recorta a 120 caracteres")
    void descripcionDeFotoSeRecorta() throws Exception {
        // Arrange
        var solicitud = multipart("/eventos/1/fotos")
                .file(new MockMultipartFile("archivo", "f.jpg", "image/jpeg", new byte[] {(byte) 0xFF, (byte) 0xD8}))
                .param("descripcion", " " + "d".repeat(150) + " ").with(csrf()).with(usuario);

        // Act
        mvc.perform(solicitud).andExpect(flash().attribute("mensaje", "Foto agregada"));

        // Assert
        verify(backend).agregarFoto(eq(1L), any(), eq("d".repeat(120)), eq(TOKEN));
    }

    @Test
    @DisplayName("Si no se puede leer el archivo se informa sin llamar a la API")
    void archivoIlegible() throws Exception {
        // Arrange
        ComunidadController controlador = new ComunidadController(backend, "https://localhost:8443");
        MultipartFile archivo = mock(MultipartFile.class);
        when(archivo.isEmpty()).thenReturn(false);
        when(archivo.getSize()).thenReturn(10L);
        when(archivo.getContentType()).thenReturn("image/png");
        when(archivo.getBytes()).thenThrow(new IOException("disco"));
        SecurityContextHolder.getContext().setAuthentication(sesion());
        RedirectAttributesModelMap redirect = new RedirectAttributesModelMap();

        // Act
        String vista = controlador.agregarFoto(1L, archivo, "Escenario", redirect);

        // Assert
        assertThat(vista).isEqualTo("redirect:/eventos/1");
        assertThat(redirect.getFlashAttributes().get("error")).isEqualTo("No se pudo leer el archivo");
        verify(backend, never()).agregarFoto(anyLong(), any(), any(), anyString());
    }

    @Test
    @DisplayName("Una foto sin tipo de contenido conocido responde 404 en vez de servirse")
    void fotoSinTipoResponde404() throws Exception {
        // Arrange
        when(backend.foto(1L, 7L, TOKEN)).thenReturn(ResponseEntity.ok().body(new byte[] {1}));
        when(backend.foto(1L, 8L, TOKEN)).thenReturn(ResponseEntity.ok().contentType(MediaType.IMAGE_JPEG).body(new byte[] {2}));

        // Act y Assert
        mvc.perform(get("/eventos/1/fotos/7").with(usuario)).andExpect(status().isNotFound());
        mvc.perform(get("/eventos/1/fotos/8").with(usuario))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", "inline"))
                .andExpect(header().string("Cache-Control", org.hamcrest.Matchers.containsString("no-store")));
    }

    @Test
    @DisplayName("La URL y el título del video se recortan antes de enviarse")
    void videoSeRecorta() throws Exception {
        // Arrange
        var solicitud = post("/eventos/1/videos").with(csrf()).with(usuario)
                .param("url", " https://youtu.be/" + "a".repeat(250)).param("titulo", "t".repeat(130));
        ArgumentCaptor<VideoRequest> captor = ArgumentCaptor.forClass(VideoRequest.class);

        // Act
        mvc.perform(solicitud).andExpect(flash().attribute("mensaje", "Video agregado"));

        // Assert
        verify(backend).agregarVideo(eq(1L), captor.capture(), eq(TOKEN));
        assertThat(captor.getValue().url()).hasSize(200).startsWith("https://youtu.be/");
        assertThat(captor.getValue().titulo()).hasSize(120);
    }

    // ---------- Comentarios y reportes ----------

    @Test
    @DisplayName("Un comentario se envía sin espacios sobrantes y uno nulo se rechaza")
    void comentarioLimpioYNulo() throws Exception {
        // Arrange
        ComunidadController controlador = new ComunidadController(backend, "https://localhost:8443");
        RedirectAttributesModelMap redirect = new RedirectAttributesModelMap();

        // Act
        mvc.perform(post("/eventos/1/comentarios").param("texto", "  ¡Nos vemos ahí!  ").with(csrf()).with(usuario))
                .andExpect(flash().attribute("mensaje", "Comentario publicado"));
        String vista = controlador.comentar(1L, null, redirect);

        // Assert
        verify(backend).comentar(1L, "¡Nos vemos ahí!", TOKEN);
        assertThat(vista).isEqualTo("redirect:/eventos/1");
        assertThat(redirect.getFlashAttributes().get("error")).isEqualTo("El comentario debe tener entre 2 y 500 caracteres");
    }

    @Test
    @DisplayName("Un comentario de más de 500 caracteres no llega a la API")
    void comentarioDemasiadoLargo() throws Exception {
        // Arrange
        var solicitud = post("/eventos/1/comentarios").param("texto", "x".repeat(501)).with(csrf()).with(usuario);

        // Act
        mvc.perform(solicitud).andExpect(flash().attribute("error", "El comentario debe tener entre 2 y 500 caracteres"));

        // Assert
        verify(backend, never()).comentar(anyLong(), anyString(), anyString());
    }

    // Ética: cualquier usuario puede reportar contenido ofensivo de otros; el reporte se envía con su
    // propio token para que la API cuente un reporte por persona (evita reportes masivos anónimos).
    @Test
    @DisplayName("Ética: reportar un comentario lo envía a revisión con el token del usuario")
    void reportarComentario() throws Exception {
        // Arrange
        var solicitud = post("/eventos/1/comentarios/7/reporte").with(csrf()).with(usuario);

        // Act
        mvc.perform(solicitud)
                .andExpect(redirectedUrl("/eventos/1"))
                .andExpect(flash().attribute("mensaje", "Gracias, el comentario fue reportado para revisión"));

        // Assert
        verify(backend).reportarComentario(1L, 7L, TOKEN);
    }

    @Test
    @DisplayName("Ética: si la API rechaza el reporte (propio o repetido) se muestra el motivo")
    void reporteRechazadoPorLaApi() throws Exception {
        // Arrange
        doThrow(new BackendException(409, "Ya reportaste este comentario")).when(backend)
                .reportarComentario(1L, 7L, TOKEN);

        // Act y Assert
        mvc.perform(post("/eventos/1/comentarios/7/reporte").with(csrf()).with(usuario))
                .andExpect(flash().attribute("error", "Ya reportaste este comentario"));
    }

    @Test
    @DisplayName("Reportar exige sesión y token CSRF")
    void reportarExigeSesionYCsrf() throws Exception {
        // Arrange
        var sinSesion = post("/eventos/1/comentarios/7/reporte").with(csrf());
        var sinCsrf = post("/eventos/1/comentarios/7/reporte").with(usuario);

        // Act y Assert
        mvc.perform(sinSesion).andExpect(redirectedUrl("/login"));
        mvc.perform(sinCsrf).andExpect(redirectedUrl("/login?formulario"));
        verify(backend, never()).reportarComentario(anyLong(), anyLong(), anyString());
    }

    @Test
    @DisplayName("Valorar con 0 estrellas se rechaza")
    void valoracionFueraDeRango() throws Exception {
        // Arrange
        var solicitud = post("/eventos/1/valoracion").param("estrellas", "0").with(csrf()).with(usuario);

        // Act y Assert
        mvc.perform(solicitud).andExpect(flash().attribute("error", "La valoración debe ser de 1 a 5 estrellas"));
        verify(backend, never()).valorar(anyLong(), org.mockito.ArgumentMatchers.anyInt(), anyString());
    }

    // ---------- Compartir ----------

    @Test
    @DisplayName("Compartir en Facebook arma el enlace en el servidor con la URL pública del evento")
    void compartirEnFacebook() throws Exception {
        // Arrange
        var solicitud = post("/eventos/5/compartir").param("destino", "FACEBOOK").param("mensaje", " ").with(csrf()).with(usuario);

        // Act
        mvc.perform(solicitud)
                .andExpect(redirectedUrl("/eventos/5"))
                .andExpect(flash().attribute("mensaje", "Listo. Abre el enlace para publicarlo en Facebook"))
                .andExpect(flash().attribute("redCompartir", "Facebook"))
                .andExpect(flash().attribute("enlaceCompartir",
                        org.hamcrest.Matchers.startsWith("https://www.facebook.com/sharer/sharer.php?u=https%3A%2F%2F")));

        // Assert
        verify(backend).compartir(eq(5L), eq(Destino.FACEBOOK), isNull(), eq(TOKEN));
    }

    @Test
    @DisplayName("Compartir sin mensaje en el sitio envía mensaje nulo")
    void compartirSinMensaje() throws Exception {
        // Arrange
        var solicitud = post("/eventos/5/compartir").param("destino", "SITIO").with(csrf()).with(usuario);

        // Act
        mvc.perform(solicitud)
                .andExpect(flash().attribute("mensaje", "Compartiste el evento con la comunidad de GamerZone"))
                .andExpect(flash().attribute("enlaceCompartir", org.hamcrest.Matchers.nullValue()));

        // Assert
        verify(backend).compartir(eq(5L), eq(Destino.SITIO), isNull(), eq(TOKEN));
    }

    @Test
    @DisplayName("Si el token expiró al comentar (401) se pide iniciar sesión de nuevo")
    void comentarConTokenExpirado() throws Exception {
        // Arrange
        doThrow(new BackendException(401, "Expirado")).when(backend).comentar(anyLong(), anyString(), anyString());

        // Act y Assert
        mvc.perform(post("/eventos/1/comentarios").param("texto", "Hola a todos").with(csrf()).with(usuario))
                .andExpect(redirectedUrl("/login?expirada"));
    }

    @Test
    @DisplayName("Sin juego elegido se informa el campo obligatorio")
    void eventoSinJuego() throws Exception {
        // Arrange
        var solicitud = post("/eventos/nuevo").with(csrf()).with(usuario).param("nombre", "Torneo sin juego");

        // Act
        String html = mvc.perform(solicitud).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();

        // Assert
        assertThat(html).contains("Elige un juego").doesNotContain("Elige un juego de la lista");
        verify(backend, never()).publicar(any(), anyString());
    }
}
