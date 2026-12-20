package cl.duoc.eventosgamer.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import cl.duoc.eventosgamer.backend.ApiDtos.EventoResumen;
import cl.duoc.eventosgamer.backend.ApiDtos.Marca;
import cl.duoc.eventosgamer.backend.ApiDtos.MarcaRequest;
import cl.duoc.eventosgamer.backend.BackendClient;
import cl.duoc.eventosgamer.backend.BackendException;
import cl.duoc.eventosgamer.config.SesionBackend;
import cl.duoc.eventosgamer.model.Categoria;
import cl.duoc.eventosgamer.model.MarcaForm;
import cl.duoc.eventosgamer.model.Modalidad;
import cl.duoc.eventosgamer.model.SeccionPublicidad;

@SpringBootTest(properties = "server.ssl.enabled=false")
@AutoConfigureMockMvc
@DisplayName("EmpresaController: portal de empresas (marcas y publicidad)")
class EmpresaControllerTest {

    private static final String TOKEN = "jwt-de-empresa";

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private BackendClient backend;

    private RequestPostProcessor empresa;

    @BeforeEach
    void preparar() {
        empresa = authentication(sesion("marca@novagear.cl", "EMPRESA"));
        when(backend.buscar(any(), any(), any(), any(), any(), any())).thenReturn(List.of(
                evento(1L, "Liga Andina"), evento(2L, "LAN Retro")));
        when(backend.misMarcas(anyString())).thenReturn(List.of(
                new Marca(5L, "NovaGear", "Periféricos para competir en cada torneo", "20% dcto.", 1,
                        "https://novagear.cl", new LinkedHashSet<>(List.of("INICIO", "BUSQUEDA")), List.of(1L, 99L), true),
                new Marca(6L, "PixelFuel", "La bebida oficial de las LAN parties", null, 2, null,
                        Set.of(), List.of(), false)));
    }

    private static UsernamePasswordAuthenticationToken sesion(String email, String... roles) {
        var auth = new UsernamePasswordAuthenticationToken(email, null,
                Arrays.stream(roles).map(r -> new SimpleGrantedAuthority("ROLE_" + r)).toList());
        auth.setDetails(new SesionBackend(TOKEN, "NovaGear"));
        return auth;
    }

    private static EventoResumen evento(long id, String nombre) {
        return new EventoResumen(id, nombre, "Resumen", Categoria.ESPORTS, "Valorant", Modalidad.PRESENCIAL,
                LocalDate.of(2026, 12, 20), LocalTime.of(18, 0), "Santiago", "esports.svg", 10, false);
    }

    private static MockHttpServletRequestBuilder marcaValida(String url) {
        return post(url).with(csrf())
                .param("nombre", "  NovaGear ").param("mensaje", "  Periféricos para competir en cada torneo ")
                .param("oferta", "20% dcto.").param("tema", "2").param("sitioWeb", "https://novagear.cl")
                .param("secciones", "INICIO", "DETALLE_EVENTO").param("eventos", "2", "1").param("activa", "true");
    }

    // ---------- Listado ----------

    @Test
    @DisplayName("El listado muestra las marcas con sus secciones y eventos legibles, y el enlace \"Mis marcas\"")
    void listadoDeMarcas() throws Exception {
        // Arrange
        var solicitud = get("/empresa/marcas").with(empresa);

        // Act
        String html = mvc.perform(solicitud)
                .andExpect(status().isOk())
                .andExpect(view().name("empresa-marcas"))
                .andExpect(model().attributeExists("marcas", "nombresEventos", "etiquetasSecciones"))
                .andReturn().getResponse().getContentAsString();

        // Assert
        assertThat(html).contains("NovaGear", "Oferta: 20% dcto.", "Página de inicio, ", "Búsqueda de eventos",
                "Liga Andina, ", "Evento 99", "Activa", "Pausada", "ninguna", "ningún evento",
                "/empresa/marcas/5", "/empresa/marcas/6", "Mis marcas");
        assertThat(html).doesNotContain(TOKEN);
        verify(backend).misMarcas(TOKEN);
    }

    @Test
    @DisplayName("Sin marcas registradas se informa que aún no hay ninguna")
    void listadoVacio() throws Exception {
        // Arrange
        when(backend.misMarcas(TOKEN)).thenReturn(List.of());

        // Act
        String html = mvc.perform(get("/empresa/marcas").with(empresa))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();

        // Assert
        assertThat(html).contains("Aún no registras marcas.");
    }

    // Ética / seguridad: el texto que escribe una empresa se muestra como texto, nunca como HTML.
    @Test
    @DisplayName("Ética: el texto de una marca con HTML se muestra escapado (sin XSS)")
    void textoDeMarcaSeEscapa() throws Exception {
        // Arrange
        when(backend.misMarcas(TOKEN)).thenReturn(List.of(new Marca(7L, "<b>Marca</b>",
                "<script>alert('xss')</script>", null, 1, null, Set.of(), List.of(), true)));

        // Act
        String html = mvc.perform(get("/empresa/marcas").with(empresa)).andReturn().getResponse().getContentAsString();

        // Assert
        assertThat(html).contains("&lt;script&gt;alert(&#39;xss&#39;)&lt;/script&gt;", "&lt;b&gt;Marca&lt;/b&gt;")
                .doesNotContain("<script>alert").doesNotContain("<b>Marca</b>");
    }

    // ---------- Control de acceso ----------

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"/empresa/marcas", "/empresa/marcas/nueva", "/empresa/marcas/5"})
    @DisplayName("Sin sesión, el portal de empresas redirige al login")
    void anonimoVaAlLogin(String url) throws Exception {
        // Arrange
        var solicitud = get(url);

        // Act y Assert
        mvc.perform(solicitud).andExpect(redirectedUrl("/login"));
        verify(backend, never()).misMarcas(anyString());
    }

    // Mínimo privilegio: el portal es solo para cuentas de empresa; un gamer o un administrador no gestionan marcas.
    @ParameterizedTest(name = "rol {0}")
    @ValueSource(strings = {"USER", "ADMIN"})
    @DisplayName("Mínimo privilegio: los roles USER y ADMIN reciben 403 en el portal de empresas")
    void otrosRolesSonRechazados(String rol) throws Exception {
        // Arrange
        var otro = authentication(sesion("otro@eventosgamer.cl", rol));

        // Act y Assert
        mvc.perform(get("/empresa/marcas").with(otro)).andExpect(status().isForbidden());
        mvc.perform(marcaValida("/empresa/marcas/nueva").with(otro)).andExpect(status().isForbidden());
        verify(backend, never()).misMarcas(anyString());
        verify(backend, never()).crearMarca(any(), anyString());
    }

    @Test
    @DisplayName("Un formulario sin token CSRF es rechazado y no llega a la API")
    void sinCsrfEsRechazado() throws Exception {
        // Arrange
        var solicitud = post("/empresa/marcas/nueva").with(empresa)
                .param("nombre", "NovaGear").param("mensaje", "Periféricos para competir").param("tema", "1");

        // Act y Assert
        mvc.perform(solicitud).andExpect(redirectedUrl("/login?formulario"));
        verify(backend, never()).crearMarca(any(), anyString());
    }

    // ---------- Registrar marca ----------

    @Test
    @DisplayName("El formulario nuevo parte vacío y ofrece las secciones, los eventos y los tres estilos")
    void formularioNuevo() throws Exception {
        // Arrange
        var solicitud = get("/empresa/marcas/nueva").with(empresa);

        // Act
        String html = mvc.perform(solicitud)
                .andExpect(status().isOk())
                .andExpect(view().name("empresa-marca"))
                .andExpect(model().attribute("marca", org.hamcrest.Matchers.instanceOf(MarcaForm.class)))
                .andExpect(model().attribute("marcaId", org.hamcrest.Matchers.nullValue()))
                .andExpect(model().attribute("secciones", SeccionPublicidad.values()))
                .andExpect(model().attribute("temas", List.of(1, 2, 3)))
                .andReturn().getResponse().getContentAsString();

        // Assert
        assertThat(html).contains("Registrar marca", "action=\"/empresa/marcas/nueva\"", "Página de inicio",
                "Detalle de cada evento", "Liga Andina (20-12-2026)", "LAN Retro", "Índigo", "Verde", "Turquesa");
    }

    @Test
    @DisplayName("Registrar una marca válida la envía a la API sin espacios sobrantes y vuelve al listado")
    void crearMarcaValida() throws Exception {
        // Arrange
        var solicitud = marcaValida("/empresa/marcas/nueva").with(empresa);

        // Act
        mvc.perform(solicitud)
                .andExpect(redirectedUrl("/empresa/marcas"))
                .andExpect(flash().attribute("mensaje",
                        "Marca registrada. Su publicidad ya aparece en las secciones elegidas."));

        // Assert
        ArgumentCaptor<MarcaRequest> captor = ArgumentCaptor.forClass(MarcaRequest.class);
        verify(backend).crearMarca(captor.capture(), eq(TOKEN));
        assertThat(captor.getValue()).isEqualTo(new MarcaRequest("NovaGear", "Periféricos para competir en cada torneo",
                "20% dcto.", 2, "https://novagear.cl", Set.of("INICIO", "DETALLE_EVENTO"), Set.of(1L, 2L), true));
    }

    @Test
    @DisplayName("Sin casillas marcadas la marca se registra pausada, sin secciones ni eventos")
    void crearMarcaSinCasillas() throws Exception {
        // Arrange
        var solicitud = post("/empresa/marcas/nueva").with(csrf()).with(empresa)
                .param("nombre", "PixelFuel").param("mensaje", "La bebida oficial de las LAN parties")
                .param("tema", "1").param("_activa", "on");

        // Act
        mvc.perform(solicitud).andExpect(redirectedUrl("/empresa/marcas"));

        // Assert
        ArgumentCaptor<MarcaRequest> captor = ArgumentCaptor.forClass(MarcaRequest.class);
        verify(backend).crearMarca(captor.capture(), eq(TOKEN));
        assertThat(captor.getValue().secciones()).isEmpty();
        assertThat(captor.getValue().eventos()).isEmpty();
        assertThat(captor.getValue().activa()).isFalse();
    }

    @Test
    @DisplayName("Datos inválidos muestran los mensajes de cada campo sin llamar a la API")
    void datosInvalidosNoLleganALaApi() throws Exception {
        // Arrange
        var solicitud = post("/empresa/marcas/nueva").with(csrf()).with(empresa)
                .param("nombre", "<b>").param("mensaje", "Corto").param("tema", "9")
                .param("sitioWeb", "javascript:alert(1)");

        // Act
        String html = mvc.perform(solicitud)
                .andExpect(status().isOk())
                .andExpect(view().name("empresa-marca"))
                .andReturn().getResponse().getContentAsString();

        // Assert
        assertThat(html).contains("El mensaje debe tener entre 10 y 160 caracteres", "Elige un estilo válido",
                "El sitio web debe comenzar con https://", "Liga Andina");
        verify(backend, never()).crearMarca(any(), anyString());
    }

    @Test
    @DisplayName("Un rechazo de la API (400) se muestra como error general del formulario")
    void rechazoDeLaApiSeMuestra() throws Exception {
        // Arrange
        when(backend.crearMarca(any(), anyString()))
                .thenThrow(new BackendException(400, "Uno de los eventos elegidos no existe"));

        // Act
        String html = mvc.perform(marcaValida("/empresa/marcas/nueva").with(empresa))
                .andExpect(status().isOk())
                .andExpect(view().name("empresa-marca"))
                .andReturn().getResponse().getContentAsString();

        // Assert
        assertThat(html).contains("alerta-error", "Uno de los eventos elegidos no existe", "NovaGear");
    }

    @Test
    @DisplayName("Si el token expiró al registrar (401) se cierra la sesión y se pide iniciar sesión")
    void tokenExpiradoAlCrear() throws Exception {
        // Arrange
        when(backend.crearMarca(any(), anyString())).thenThrow(new BackendException(401, "Sesión expirada"));

        // Act y Assert
        mvc.perform(marcaValida("/empresa/marcas/nueva").with(empresa))
                .andExpect(redirectedUrl("/login?expirada"));
    }

    // ---------- Editar marca ----------

    @Test
    @DisplayName("Editar una marca propia carga sus datos en el formulario")
    void editarMarcaPropia() throws Exception {
        // Arrange
        var solicitud = get("/empresa/marcas/5").with(empresa);

        // Act
        String html = mvc.perform(solicitud)
                .andExpect(status().isOk())
                .andExpect(view().name("empresa-marca"))
                .andExpect(model().attribute("marcaId", 5L))
                .andReturn().getResponse().getContentAsString();

        // Assert
        assertThat(html).contains("Editar marca", "action=\"/empresa/marcas/5\"", "value=\"NovaGear\"",
                "value=\"https://novagear.cl\"", "Guardar cambios");
        assertThat(html).containsPattern("<input[^>]*value=\"INICIO\"[^>]*checked=\"checked\"|<input[^>]*checked=\"checked\"[^>]*value=\"INICIO\"")
                .doesNotContainPattern("<input[^>]*value=\"DETALLE_EVENTO\"[^>]*checked=\"checked\"|<input[^>]*checked=\"checked\"[^>]*value=\"DETALLE_EVENTO\"");
        verify(backend).misMarcas(TOKEN);
    }

    // Seguridad (IDOR): una empresa no puede abrir la marca de otra cambiando el número en la URL.
    @Test
    @DisplayName("Seguridad: abrir una marca que no es de la empresa responde 404 sin mostrar datos")
    void marcaAjenaResponde404() throws Exception {
        // Arrange
        var solicitud = get("/empresa/marcas/42").with(empresa);

        // Act
        String html = mvc.perform(solicitud)
                .andExpect(status().isNotFound())
                .andExpect(view().name("error"))
                .andReturn().getResponse().getContentAsString();

        // Assert
        assertThat(html).contains("Página no encontrada").doesNotContain("NovaGear");
    }

    @Test
    @DisplayName("Guardar cambios de una marca envía el id, los datos y el token, y vuelve al listado")
    void actualizarMarca() throws Exception {
        // Arrange
        var solicitud = marcaValida("/empresa/marcas/5").with(empresa);

        // Act
        mvc.perform(solicitud)
                .andExpect(redirectedUrl("/empresa/marcas"))
                .andExpect(flash().attribute("mensaje", "Cambios guardados."));

        // Assert
        ArgumentCaptor<MarcaRequest> captor = ArgumentCaptor.forClass(MarcaRequest.class);
        verify(backend).actualizarMarca(eq(5L), captor.capture(), eq(TOKEN));
        assertThat(captor.getValue().nombre()).isEqualTo("NovaGear");
        verify(backend, never()).crearMarca(any(), anyString());
    }

    @Test
    @DisplayName("Guardar con errores de validación vuelve al formulario de edición sin llamar a la API")
    void actualizarConErrores() throws Exception {
        // Arrange
        var solicitud = post("/empresa/marcas/5").with(csrf()).with(empresa)
                .param("nombre", "").param("mensaje", "Periféricos para competir").param("tema", "1");

        // Act
        String html = mvc.perform(solicitud)
                .andExpect(status().isOk())
                .andExpect(model().attribute("marcaId", 5L))
                .andReturn().getResponse().getContentAsString();

        // Assert
        assertThat(html).contains("El nombre de la marca es obligatorio", "action=\"/empresa/marcas/5\"");
        verify(backend, never()).actualizarMarca(anyLong(), any(), anyString());
    }

    // Seguridad (IDOR): si se intenta guardar sobre una marca ajena, la API responde 404 y no se muestra el formulario.
    @Test
    @DisplayName("Seguridad: guardar sobre una marca ajena (404 de la API) muestra la página de error")
    void actualizarMarcaAjena() throws Exception {
        // Arrange
        when(backend.actualizarMarca(eq(42L), any(), anyString())).thenThrow(new BackendException(404, "Recurso no encontrado"));

        // Act y Assert
        mvc.perform(marcaValida("/empresa/marcas/42").with(empresa))
                .andExpect(status().isNotFound())
                .andExpect(view().name("error"));
    }
}
