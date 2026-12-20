package cl.duoc.eventosgamer;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

import cl.duoc.eventosgamer.backend.ApiDtos.Comentario;
import cl.duoc.eventosgamer.backend.ApiDtos.Comunidad;
import cl.duoc.eventosgamer.backend.ApiDtos.EventoDetalle;
import cl.duoc.eventosgamer.backend.ApiDtos.Filtros;
import cl.duoc.eventosgamer.backend.ApiDtos.Video;
import cl.duoc.eventosgamer.backend.ApiDtos.Inicio;
import cl.duoc.eventosgamer.backend.ApiDtos.LoginResponse;
import cl.duoc.eventosgamer.backend.BackendClient;
import cl.duoc.eventosgamer.backend.BackendException;
import cl.duoc.eventosgamer.config.SesionBackend;
import cl.duoc.eventosgamer.model.Categoria;
import cl.duoc.eventosgamer.model.Modalidad;

// La API backend se simula con un mock: estas pruebas verifican la seguridad de la capa frontend.
@SpringBootTest(properties = "server.ssl.enabled=false")
@AutoConfigureMockMvc
class EventosGamerApplicationTests {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private BackendClient backend;

    @BeforeEach
    void apiSimulada() {
        when(backend.inicio()).thenReturn(new Inicio(List.of(), List.of(), List.of()));
        when(backend.filtros()).thenReturn(new Filtros(List.of(Categoria.values()), List.of(), List.of(), List.of(Modalidad.values())));
        when(backend.buscar(any(), any(), any(), any(), any(), any())).thenReturn(List.of());
        when(backend.usuarios(anyString())).thenReturn(List.of());
        when(backend.login(eq("gamer1@eventosgamer.cl"), eq("Gamer2026")))
                .thenReturn(new LoginResponse("jwt-de-prueba", "Bearer", 1800, "gamer1@eventosgamer.cl", "Camila Rojas", List.of("USER")));
        when(backend.login(eq("gamer1@eventosgamer.cl"), eq("incorrecta"))).thenThrow(new BackendException(401, "Credenciales inválidas"));
        when(backend.login(eq("bloqueado@eventosgamer.cl"), anyString())).thenThrow(new BackendException(429, "Bloqueado"));
    }

    private static UsernamePasswordAuthenticationToken sesion(String email, String... roles) {
        var auth = new UsernamePasswordAuthenticationToken(email, null,
                java.util.Arrays.stream(roles).map(r -> new SimpleGrantedAuthority("ROLE_" + r)).toList());
        auth.setDetails(new SesionBackend("jwt-de-prueba", "Prueba"));
        return auth;
    }

    @Test
    void paginasPublicasAccesiblesSinSesion() throws Exception {
        mvc.perform(get("/")).andExpect(status().isOk());
        mvc.perform(get("/home")).andExpect(status().isOk());
        mvc.perform(get("/eventos")).andExpect(status().isOk());
        mvc.perform(get("/login")).andExpect(status().isOk());
        mvc.perform(get("/registro")).andExpect(status().isOk());
        mvc.perform(get("/css/styles.css")).andExpect(status().isOk());
    }

    // Hallazgo de ZAP: valores arbitrarios en juego/ciudad llegaban a la API; ahora se descartan.
    @Test
    void filtrosFueraDeLaListaNoSeEnvianALaApi() throws Exception {
        mvc.perform(get("/eventos").param("juego", "ZAP%n%s%n%s".repeat(10)).param("ciudad", "Z".repeat(500)))
                .andExpect(status().isOk());
        verify(backend).buscar(null, null, null, null, null, null);
    }

    // Hallazgo de ZAP (Proxy Disclosure): OPTIONS/TRACE ya no responden ni revelan los métodos aceptados.
    @Test
    void metodosHttpNoUsadosSonRechazados() throws Exception {
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options("/home"))
                .andExpect(status().isMethodNotAllowed());
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request(
                        org.springframework.http.HttpMethod.valueOf("TRACE"), "/home"))
                .andExpect(status().isMethodNotAllowed());
    }

    @Test
    void paginasPrivadasRedirigenAlLogin() throws Exception {
        mvc.perform(get("/eventos/1")).andExpect(redirectedUrl("/login"));
        mvc.perform(get("/perfil")).andExpect(redirectedUrl("/login"));
        mvc.perform(get("/admin/usuarios")).andExpect(redirectedUrl("/login"));
        verify(backend, never()).detalle(org.mockito.ArgumentMatchers.anyLong(), anyString());
    }

    @Test
    void loginValidoContraLaApiAutenticaYGuardaElTokenEnLaSesion() throws Exception {
        mvc.perform(formLogin().user("gamer1@eventosgamer.cl").password("Gamer2026"))
                .andExpect(authenticated().withUsername("gamer1@eventosgamer.cl").withRoles("USER"))
                .andExpect(redirectedUrl("/eventos"));
    }

    @Test
    void credencialesIncorrectasSonRechazadas() throws Exception {
        mvc.perform(formLogin().user("gamer1@eventosgamer.cl").password("incorrecta"))
                .andExpect(unauthenticated())
                .andExpect(redirectedUrl("/login?error"));
    }

    @Test
    void cuentaBloqueadaPorIntentosFallidosMuestraAviso() throws Exception {
        mvc.perform(formLogin().user("bloqueado@eventosgamer.cl").password("cualquiera"))
                .andExpect(unauthenticated())
                .andExpect(redirectedUrl("/login?bloqueado"));
    }

    @Test
    void usuarioSinRolAdminNoEntraAAdministracion() throws Exception {
        mvc.perform(get("/admin/usuarios").with(authentication(sesion("gamer1@eventosgamer.cl", "USER"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminEntraAAdministracion() throws Exception {
        mvc.perform(get("/admin/usuarios").with(authentication(sesion("admin@eventosgamer.cl", "USER", "ADMIN"))))
                .andExpect(status().isOk());
    }

    @Test
    void tokenExpiradoEnLaApiCierraLaSesion() throws Exception {
        when(backend.detalle(eq(1L), anyString())).thenThrow(new BackendException(401, "Expirado"));
        mvc.perform(get("/eventos/1").with(authentication(sesion("gamer1@eventosgamer.cl", "USER"))))
                .andExpect(redirectedUrl("/login?expirada"));
    }

    @Test
    void registroValidoSeEnviaALaApi() throws Exception {
        mvc.perform(post("/registro").with(csrf())
                        .param("nombre", "Usuaria Prueba")
                        .param("correo", "nueva@correo.cl")
                        .param("password", "Clave2026")
                        .param("confirmarPassword", "Clave2026"))
                .andExpect(redirectedUrl("/login?registrado"));
        verify(backend).registrar("Usuaria Prueba", "nueva@correo.cl", "Clave2026");
    }

    @Test
    void formularioSinTokenCsrfEsRechazado() throws Exception {
        mvc.perform(post("/registro")
                        .param("nombre", "Sin Token")
                        .param("correo", "sintoken@correo.cl")
                        .param("password", "Clave2026")
                        .param("confirmarPassword", "Clave2026"))
                .andExpect(redirectedUrl("/login?formulario"));
        verify(backend, never()).registrar(anyString(), anyString(), anyString());
    }

    // ---------- Sumativa 2 ----------

    private static EventoDetalle eventoDePrueba(String comentario) {
        Comunidad comunidad = new Comunidad("Camila Rojas", true, List.of(), List.of(new Video("dQw4w9WgXcQ", "Tráiler")),
                4.5, 2, null, List.of(new Comentario(7L, "Diego", comentario, java.time.Instant.parse("2026-11-22T20:00:00Z"), false)), 1);
        return new EventoDetalle(1L, "Liga Andina", "Resumen", "Descripción", Categoria.ESPORTS, "Valorant",
                Modalidad.PRESENCIAL, LocalDate.of(2026, 12, 14), LocalTime.of(15, 0), "Santiago", "Movistar Arena",
                null, "esports.svg", false, List.of(), List.of(), List.of(), Set.of(), List.of(), comunidad);
    }

    @Test
    void rutaRecetasDeCompatibilidadLlevaAlInicio() throws Exception {
        mvc.perform(get("/recetas")).andExpect(redirectedUrl("/home"));
    }

    @Test
    void publicarEventoEsPrivadoYValidaAntesDeLlamarALaApi() throws Exception {
        mvc.perform(get("/eventos/nuevo")).andExpect(redirectedUrl("/login"));
        mvc.perform(post("/eventos/nuevo").with(csrf()).with(authentication(sesion("gamer1@eventosgamer.cl", "USER")))
                        .param("nombre", "X").param("juego", "Juego inventado").param("modalidad", "ONLINE")
                        .param("enlaceTransmision", "javascript:alert(1)").param("fecha", "2020-01-01"))
                .andExpect(status().isOk());
        verify(backend, never()).publicar(any(), anyString());

        when(backend.publicar(any(), anyString())).thenReturn(eventoDePrueba("ok"));
        mvc.perform(post("/eventos/nuevo").with(csrf()).with(authentication(sesion("gamer1@eventosgamer.cl", "USER")))
                        .param("nombre", "Torneo de Rocket League").param("resumen", "Torneo 2v2 abierto a todo Chile")
                        .param("descripcion", "Torneo online con premios para los tres primeros lugares.")
                        .param("categoria", "ESPORTS").param("juego", "Rocket League").param("modalidad", "ONLINE")
                        .param("fecha", LocalDate.now().plusDays(7).toString()).param("hora", "18:00")
                        .param("ciudad", "Santiago").param("enlaceTransmision", "https://twitch.tv/gamerzone"))
                .andExpect(redirectedUrl("/eventos/1"));
    }

    @Test
    void comentariosSeMuestranEscapadosSinXss() throws Exception {
        when(backend.detalle(eq(1L), anyString())).thenReturn(eventoDePrueba("<script>alert('xss')</script>"));
        String html = mvc.perform(get("/eventos/1").with(authentication(sesion("gamer1@eventosgamer.cl", "USER"))))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(html).contains("&lt;script&gt;alert(&#39;xss&#39;)&lt;/script&gt;").doesNotContain("<script>alert");
        assertThat(html).contains("https://www.youtube.com/watch?v=dQw4w9WgXcQ");
    }

    @Test
    void compartirSoloAceptaRedesDeLaListaYArmaElEnlaceEnElServidor() throws Exception {
        mvc.perform(post("/eventos/1/compartir").with(csrf()).with(authentication(sesion("gamer1@eventosgamer.cl", "USER")))
                        .param("destino", "X"))
                .andExpect(redirectedUrl("/eventos/1"))
                .andExpect(flash().attribute("enlaceCompartir",
                        org.hamcrest.Matchers.startsWith("https://x.com/intent/post?text=")));
        mvc.perform(post("/eventos/1/compartir").with(csrf()).with(authentication(sesion("gamer1@eventosgamer.cl", "USER")))
                        .param("destino", "https://sitio-malicioso.example"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void archivoQueNoEsImagenNoSeEnviaALaApi() throws Exception {
        mvc.perform(multipart("/eventos/1/fotos")
                        .file(new MockMultipartFile("archivo", "pagina.html", "text/html", "<html></html>".getBytes()))
                        .param("descripcion", "No es foto")
                        .with(csrf()).with(authentication(sesion("gamer1@eventosgamer.cl", "USER"))))
                .andExpect(redirectedUrl("/eventos/1"))
                .andExpect(flash().attribute("error", "Sube una imagen JPG o PNG de máximo 2 MB"));
        verify(backend, never()).agregarFoto(org.mockito.ArgumentMatchers.anyLong(), any(), any(), anyString());
    }

    @Test
    void flujosDeComunidadUsanElTokenDeLaSesion() throws Exception {
        var sesion = authentication(sesion("gamer1@eventosgamer.cl", "USER"));
        mvc.perform(multipart("/eventos/1/fotos")
                        .file(new MockMultipartFile("archivo", "f.png", "image/png", new byte[] {(byte) 0x89, 'P', 'N', 'G'}))
                        .param("descripcion", "Escenario").with(csrf()).with(sesion))
                .andExpect(redirectedUrl("/eventos/1")).andExpect(flash().attribute("mensaje", "Foto agregada"));
        verify(backend).agregarFoto(eq(1L), any(), eq("Escenario"), eq("jwt-de-prueba"));

        mvc.perform(post("/eventos/1/videos").param("url", "https://youtu.be/jNQXAC9IVRw").param("titulo", "Tráiler")
                        .with(csrf()).with(sesion))
                .andExpect(flash().attribute("mensaje", "Video agregado"));
        mvc.perform(post("/eventos/1/comentarios").param("texto", "¡Nos vemos!").with(csrf()).with(sesion))
                .andExpect(flash().attribute("mensaje", "Comentario publicado"));
        mvc.perform(post("/eventos/1/comentarios").param("texto", "x").with(csrf()).with(sesion))
                .andExpect(flash().attribute("error", "El comentario debe tener entre 2 y 500 caracteres"));
        mvc.perform(post("/eventos/1/valoracion").param("estrellas", "4").with(csrf()).with(sesion))
                .andExpect(flash().attribute("mensaje", "¡Gracias por tu valoración!"));
        mvc.perform(post("/eventos/1/valoracion").param("estrellas", "9").with(csrf()).with(sesion))
                .andExpect(flash().attribute("error", "La valoración debe ser de 1 a 5 estrellas"));
        mvc.perform(post("/eventos/1/compartir").param("destino", "SITIO").param("mensaje", "¿Vamos?").with(csrf()).with(sesion))
                .andExpect(flash().attribute("mensaje", "Compartiste el evento con la comunidad de GamerZone"));
        verify(backend).compartir(eq(1L), eq(cl.duoc.eventosgamer.model.Destino.SITIO), eq("¿Vamos?"), eq("jwt-de-prueba"));

        // Errores de la API: 403 (no es el autor) y 400 con motivo
        org.mockito.Mockito.doThrow(new BackendException(403, "x")).when(backend)
                .agregarVideo(eq(2L), any(), anyString());
        mvc.perform(post("/eventos/2/videos").param("url", "https://youtu.be/jNQXAC9IVRw").param("titulo", "Video")
                        .with(csrf()).with(sesion))
                .andExpect(flash().attribute("error", "Solo quien publicó el evento puede agregar fotos y videos"));
        org.mockito.Mockito.doThrow(new BackendException(400, "Solo se aceptan enlaces https de YouTube")).when(backend)
                .agregarVideo(eq(3L), any(), anyString());
        mvc.perform(post("/eventos/3/videos").param("url", "https://otro.example").param("titulo", "Video")
                        .with(csrf()).with(sesion))
                .andExpect(flash().attribute("error", "Solo se aceptan enlaces https de YouTube"));
    }

    @Test
    void fotosSeSirvenSoloComoImagenYConSesion() throws Exception {
        mvc.perform(get("/eventos/1/fotos/5")).andExpect(redirectedUrl("/login"));
        when(backend.foto(1L, 5L, "jwt-de-prueba")).thenReturn(org.springframework.http.ResponseEntity.ok()
                .contentType(org.springframework.http.MediaType.IMAGE_PNG).body(new byte[] {1, 2, 3}));
        when(backend.foto(1L, 6L, "jwt-de-prueba")).thenReturn(org.springframework.http.ResponseEntity.ok()
                .contentType(org.springframework.http.MediaType.TEXT_HTML).body("<script>".getBytes()));
        var sesion = authentication(sesion("gamer1@eventosgamer.cl", "USER"));
        mvc.perform(get("/eventos/1/fotos/5").with(sesion))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.header().string("X-Content-Type-Options", "nosniff"));
        mvc.perform(get("/eventos/1/fotos/6").with(sesion)).andExpect(status().isNotFound());
    }

    @Test
    void inicioMuestraCompartidosSoloConSesionYFormularioDePublicar() throws Exception {
        when(backend.compartidos("jwt-de-prueba")).thenReturn(List.of(new cl.duoc.eventosgamer.backend.ApiDtos.Compartido(
                1L, "Liga Andina", "Diego", "<b>¿Vamos?</b>", java.time.Instant.now())));
        String html = mvc.perform(get("/home").with(authentication(sesion("gamer1@eventosgamer.cl", "USER"))))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertThat(html).contains("Compartidos por la comunidad").contains("&lt;b&gt;¿Vamos?&lt;/b&gt;");
        mvc.perform(get("/eventos/nuevo").with(authentication(sesion("gamer1@eventosgamer.cl", "USER"))))
                .andExpect(status().isOk());
        when(backend.publicar(any(), anyString())).thenThrow(new BackendException(400, "El juego no está en la lista"));
        mvc.perform(post("/eventos/nuevo").with(csrf()).with(authentication(sesion("gamer1@eventosgamer.cl", "USER")))
                        .param("nombre", "Torneo de Rocket League").param("resumen", "Torneo 2v2 abierto a todo Chile")
                        .param("descripcion", "Torneo presencial con premios para los tres primeros lugares.")
                        .param("categoria", "ESPORTS").param("juego", "Rocket League").param("modalidad", "PRESENCIAL")
                        .param("fecha", LocalDate.now().plusDays(7).toString()).param("hora", "18:00")
                        .param("ciudad", "Santiago").param("direccion", "Av. Siempre Viva 123"))
                .andExpect(status().isOk());
    }

    @Test
    void registroConDatosInvalidosNoLlegaALaApi() throws Exception {
        mvc.perform(post("/registro").with(csrf())
                        .param("nombre", "X")
                        .param("correo", "no-es-correo")
                        .param("password", "corta")
                        .param("confirmarPassword", "otra"))
                .andExpect(status().isOk());
        verify(backend, never()).registrar(anyString(), anyString(), anyString());
    }
}
