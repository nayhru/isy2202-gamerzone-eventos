package cl.duoc.eventosgamer.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doThrow;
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

import java.time.Instant;
import java.util.Arrays;
import java.util.List;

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
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import cl.duoc.eventosgamer.backend.ApiDtos.ComentarioModeracion;
import cl.duoc.eventosgamer.backend.ApiDtos.CrearUsuarioRequest;
import cl.duoc.eventosgamer.backend.ApiDtos.UsuarioDto;
import cl.duoc.eventosgamer.backend.BackendClient;
import cl.duoc.eventosgamer.backend.BackendException;
import cl.duoc.eventosgamer.config.SesionBackend;

@SpringBootTest(properties = "server.ssl.enabled=false")
@AutoConfigureMockMvc
@DisplayName("AdminController: gestión de usuarios y moderación de comentarios")
class AdminControllerTest {

    private static final String ADMIN = "admin@eventosgamer.cl";
    private static final String TOKEN = "jwt-de-prueba";

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private BackendClient backend;

    private RequestPostProcessor admin;

    @BeforeEach
    void preparar() {
        admin = authentication(sesion(ADMIN, "USER", "ADMIN"));
        when(backend.usuarios(anyString())).thenReturn(List.of(
                new UsuarioDto(1L, "Admin GamerZone", ADMIN, "ADMIN", true),
                new UsuarioDto(2L, "Camila Rojas", "gamer1@eventosgamer.cl", "USER", true),
                new UsuarioDto(3L, "José Ñancupil", "jose@eventosgamer.cl", "USER", false)));
    }

    private static UsernamePasswordAuthenticationToken sesion(String email, String... roles) {
        var auth = new UsernamePasswordAuthenticationToken(email, null,
                Arrays.stream(roles).map(r -> new SimpleGrantedAuthority("ROLE_" + r)).toList());
        auth.setDetails(new SesionBackend(TOKEN, "Prueba"));
        return auth;
    }

    // Devuelve el HTML de la fila <tr> de la tabla que contiene el correo indicado.
    private static String filaDe(String html, String correo) {
        return Arrays.stream(html.split("<tr")).skip(1).filter(f -> f.contains(correo)).findFirst().orElseThrow();
    }

    private static ComentarioModeracion comentario(long id, String texto, String estado, String motivo) {
        return new ComentarioModeracion(id, 1L, "Liga Andina", "Diego", texto, estado, motivo, 3,
                Instant.parse("2026-12-01T12:00:00Z"));
    }

    // ---------- Usuarios ----------

    @Test
    @DisplayName("El listado muestra las cuentas con la contraseña nunca presente y un formulario con rol USER")
    void listadoDeUsuarios() throws Exception {
        // Arrange
        var solicitud = get("/admin/usuarios").with(admin);

        // Act
        String html = mvc.perform(solicitud)
                .andExpect(status().isOk())
                .andExpect(view().name("admin-usuarios"))
                .andExpect(model().attributeExists("nuevo", "usuarios"))
                .andReturn().getResponse().getContentAsString();

        // Assert
        assertThat(html).contains("Camila Rojas", "José Ñancupil", "Desactivada");
        assertThat(html).contains("<option value=\"USER\" selected=\"selected\">");
        verify(backend).usuarios(TOKEN);
    }

    // Ética: un administrador no puede quitarse a sí mismo el rol ni desactivar su propia cuenta (evita
    // dejar el sistema sin administradores y abusos de auto-promoción). La vista oculta las acciones en
    // su propia fila y las muestra en las demás; la API además lo rechaza.
    @Test
    @DisplayName("Ética: el admin no ve \"Desactivar\" ni \"Quitar admin\" en su propia cuenta, pero sí en las demás")
    void adminNoPuedeActuarSobreSuPropiaCuenta() throws Exception {
        // Arrange
        var solicitud = get("/admin/usuarios").with(admin);

        // Act
        String html = mvc.perform(solicitud).andReturn().getResponse().getContentAsString();

        // Assert
        String propia = filaDe(html, ADMIN);
        String otra = filaDe(html, "gamer1@eventosgamer.cl");
        String inactiva = filaDe(html, "jose@eventosgamer.cl");
        assertThat(propia).contains("Tu cuenta").doesNotContain("Desactivar").doesNotContain("Quitar admin")
                .doesNotContain("/admin/usuarios/1/");
        assertThat(otra).contains("Desactivar", "Hacer admin", "/admin/usuarios/2/estado").doesNotContain("Tu cuenta");
        assertThat(inactiva).contains(">Activar<", "fila-inactiva");
    }

    @Test
    @DisplayName("Crear una cuenta válida la envía a la API sin espacios sobrantes")
    void crearCuentaValida() throws Exception {
        // Arrange
        var solicitud = post("/admin/usuarios").with(csrf()).with(admin)
                .param("nombre", "  María José O'Ryan ").param("email", "mj@correo.cl")
                .param("password", "Clave2026").param("rol", "ADMIN");
        ArgumentCaptor<CrearUsuarioRequest> captor = ArgumentCaptor.forClass(CrearUsuarioRequest.class);

        // Act
        mvc.perform(solicitud)
                .andExpect(redirectedUrl("/admin/usuarios"))
                .andExpect(flash().attribute("mensaje", "Cuenta creada para mj@correo.cl"));

        // Assert
        verify(backend).crearUsuario(captor.capture(), eq(TOKEN));
        assertThat(captor.getValue()).isEqualTo(new CrearUsuarioRequest("María José O'Ryan", "mj@correo.cl", "Clave2026", "ADMIN"));
    }

    // EFT: el administrador también puede crear cuentas de empresa para el portal de marcas.
    @Test
    @DisplayName("Crear una cuenta con rol EMPRESA se envía a la API y el formulario ofrece ese rol")
    void crearCuentaDeEmpresa() throws Exception {
        // Arrange
        var solicitud = post("/admin/usuarios").with(csrf()).with(admin)
                .param("nombre", "NovaGear").param("email", "marca@novagear.cl")
                .param("password", "Marca2026").param("rol", "EMPRESA");
        ArgumentCaptor<CrearUsuarioRequest> captor = ArgumentCaptor.forClass(CrearUsuarioRequest.class);

        // Act
        mvc.perform(solicitud).andExpect(redirectedUrl("/admin/usuarios"));
        String html = mvc.perform(get("/admin/usuarios").with(admin)).andReturn().getResponse().getContentAsString();

        // Assert
        verify(backend).crearUsuario(captor.capture(), eq(TOKEN));
        assertThat(captor.getValue().rol()).isEqualTo("EMPRESA");
        assertThat(html).contains("<option value=\"EMPRESA\">EMPRESA</option>");
    }

    // Mínimo privilegio: a una cuenta de empresa no se le ofrece "Hacer admin"; sí se puede desactivar.
    @Test
    @DisplayName("Mínimo privilegio: una cuenta EMPRESA no muestra \"Hacer admin\", pero sí \"Desactivar\"")
    void cuentaDeEmpresaNoSeHaceAdmin() throws Exception {
        // Arrange
        when(backend.usuarios(anyString())).thenReturn(List.of(
                new UsuarioDto(1L, "Admin GamerZone", ADMIN, "ADMIN", true),
                new UsuarioDto(4L, "NovaGear", "marca@novagear.cl", "EMPRESA", true)));

        // Act
        String html = mvc.perform(get("/admin/usuarios").with(admin)).andReturn().getResponse().getContentAsString();

        // Assert
        String fila = filaDe(html, "marca@novagear.cl");
        assertThat(fila).contains("EMPRESA", "Desactivar", "/admin/usuarios/4/estado")
                .doesNotContain("Hacer admin").doesNotContain("/admin/usuarios/4/rol");
    }

    // Ética / mínimo privilegio: solo existen los roles USER, ADMIN y EMPRESA; cualquier otro valor manipulado
    // en el formulario se rechaza en el frontend y nunca llega a la API.
    @ParameterizedTest(name = "rol \"{0}\"")
    @ValueSource(strings = {"SUPERADMIN", "admin", "ROOT", "empresa", ""})
    @DisplayName("Ética: un rol distinto de USER, ADMIN o EMPRESA al crear una cuenta nunca llega a la API")
    void rolInvalidoAlCrearNoLlegaALaApi(String rol) throws Exception {
        // Arrange
        var solicitud = post("/admin/usuarios").with(csrf()).with(admin)
                .param("nombre", "Ana Pérez").param("email", "ana@correo.cl")
                .param("password", "Clave2026").param("rol", rol);

        // Act
        String html = mvc.perform(solicitud)
                .andExpect(status().isOk())
                .andExpect(view().name("admin-usuarios"))
                .andReturn().getResponse().getContentAsString();

        // Assert
        assertThat(html).contains("Elige un rol válido");
        verify(backend, never()).crearUsuario(any(), anyString());
    }

    @Test
    @DisplayName("Datos inválidos muestran los errores sin llamar a la API")
    void datosInvalidosNoLlegaALaApi() throws Exception {
        // Arrange
        var solicitud = post("/admin/usuarios").with(csrf()).with(admin)
                .param("nombre", "<script>").param("email", "no-es-correo").param("password", "corta").param("rol", "USER");

        // Act
        String html = mvc.perform(solicitud).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();

        // Assert
        assertThat(html).contains("Correo no válido").doesNotContain("<script>");
        verify(backend, never()).crearUsuario(any(), anyString());
    }

    @Test
    @DisplayName("Un correo duplicado (409) muestra un mensaje claro")
    void correoDuplicado() throws Exception {
        // Arrange
        when(backend.crearUsuario(any(), anyString())).thenThrow(new BackendException(409, "El dato ya existe"));
        var solicitud = post("/admin/usuarios").with(csrf()).with(admin)
                .param("nombre", "Ana Pérez").param("email", "ana@correo.cl").param("password", "Clave2026").param("rol", "USER");

        // Act
        String html = mvc.perform(solicitud).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();

        // Assert
        assertThat(html).contains("Ya existe una cuenta con ese correo");
    }

    @Test
    @DisplayName("Otros errores de la API se muestran con su mensaje y la contraseña no se devuelve")
    void otroErrorDeLaApi() throws Exception {
        // Arrange
        when(backend.crearUsuario(any(), anyString())).thenThrow(new BackendException(400, "El correo no es válido para la API"));
        var solicitud = post("/admin/usuarios").with(csrf()).with(admin)
                .param("nombre", "Ana Pérez").param("email", "ana@correo.cl").param("password", "Clave2026").param("rol", "USER");

        // Act
        String html = mvc.perform(solicitud).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();

        // Assert
        assertThat(html).contains("El correo no es válido para la API").doesNotContain("Clave2026");
    }

    @Test
    @DisplayName("Si el token expiró al crear (401) se cierra la sesión")
    void tokenExpiradoAlCrear() throws Exception {
        // Arrange
        when(backend.crearUsuario(any(), anyString())).thenThrow(new BackendException(401, "Expirado"));
        var solicitud = post("/admin/usuarios").with(csrf()).with(admin)
                .param("nombre", "Ana Pérez").param("email", "ana@correo.cl").param("password", "Clave2026").param("rol", "USER");

        // Act y Assert
        mvc.perform(solicitud).andExpect(redirectedUrl("/login?expirada"));
    }

    @Test
    @DisplayName("Cambiar el rol a ADMIN o USER se envía a la API")
    void cambiarRolValido() throws Exception {
        // Arrange
        var solicitud = post("/admin/usuarios/2/rol").with(csrf()).with(admin).param("rol", "ADMIN");

        // Act
        mvc.perform(solicitud)
                .andExpect(redirectedUrl("/admin/usuarios"))
                .andExpect(flash().attribute("mensaje", "Rol actualizado"));

        // Assert
        verify(backend).cambiarRol(2L, "ADMIN", TOKEN);
    }

    @ParameterizedTest(name = "rol \"{0}\"")
    @ValueSource(strings = {"SUPERADMIN", "ROLE_ADMIN", "user"})
    @DisplayName("Ética: un rol manipulado al cambiar rol nunca llega a la API")
    void rolManipuladoNoLlegaALaApi(String rol) throws Exception {
        // Arrange
        var solicitud = post("/admin/usuarios/2/rol").with(csrf()).with(admin).param("rol", rol);

        // Act
        mvc.perform(solicitud)
                .andExpect(redirectedUrl("/admin/usuarios"))
                .andExpect(flash().attribute("error", "Rol no válido"));

        // Assert
        verify(backend, never()).cambiarRol(anyLong(), anyString(), anyString());
    }

    @Test
    @DisplayName("Ética: si la API rechaza que el admin se cambie a sí mismo, se muestra el motivo")
    void apiRechazaCambioSobreLaPropiaCuenta() throws Exception {
        // Arrange
        when(backend.cambiarEstado(eq(1L), anyBoolean(), anyString()))
                .thenThrow(new BackendException(400, "No puedes desactivar tu propia cuenta"));
        var solicitud = post("/admin/usuarios/1/estado").with(csrf()).with(admin).param("activo", "false");

        // Act y Assert
        mvc.perform(solicitud)
                .andExpect(redirectedUrl("/admin/usuarios"))
                .andExpect(flash().attribute("error", "No puedes desactivar tu propia cuenta"));
    }

    @Test
    @DisplayName("Activar y desactivar cuentas muestra el mensaje correspondiente")
    void activarYDesactivar() throws Exception {
        // Arrange
        var desactivar = post("/admin/usuarios/2/estado").with(csrf()).with(admin).param("activo", "false");
        var activar = post("/admin/usuarios/3/estado").with(csrf()).with(admin).param("activo", "true");

        // Act y Assert
        mvc.perform(desactivar).andExpect(flash().attribute("mensaje", "Cuenta desactivada"));
        mvc.perform(activar).andExpect(flash().attribute("mensaje", "Cuenta activada"));
        verify(backend).cambiarEstado(2L, false, TOKEN);
        verify(backend).cambiarEstado(3L, true, TOKEN);
    }

    @Test
    @DisplayName("Un 401 de la API al cambiar el rol cierra la sesión")
    void tokenExpiradoAlCambiarRol() throws Exception {
        // Arrange
        when(backend.cambiarRol(anyLong(), anyString(), anyString())).thenThrow(new BackendException(401, "Expirado"));
        var solicitud = post("/admin/usuarios/2/rol").with(csrf()).with(admin).param("rol", "USER");

        // Act y Assert
        mvc.perform(solicitud).andExpect(redirectedUrl("/login?expirada"));
    }

    @Test
    @DisplayName("Un usuario sin rol ADMIN no puede cambiar roles (403)")
    void usuarioComunNoCambiaRoles() throws Exception {
        // Arrange
        var solicitud = post("/admin/usuarios/2/rol").with(csrf())
                .with(authentication(sesion("gamer1@eventosgamer.cl", "USER"))).param("rol", "ADMIN");

        // Act y Assert
        mvc.perform(solicitud).andExpect(status().isForbidden());
        verify(backend, never()).cambiarRol(anyLong(), anyString(), anyString());
    }

    // ---------- Moderación ----------

    // Ética / seguridad: el administrador revisa textos reportados; si contienen código, se muestran
    // escapados para que no se ejecuten en su navegador (XSS almacenado contra el moderador).
    @Test
    @DisplayName("Ética: los comentarios reportados se muestran escapados (sin XSS) con su motivo")
    void moderacionMuestraComentariosEscapados() throws Exception {
        // Arrange
        when(backend.comentariosParaModerar(TOKEN)).thenReturn(List.of(
                comentario(5L, "<script>alert('xss')</script>", "OCULTO", "<b>Ofensivo</b>"),
                comentario(6L, "Comentario normal", "PUBLICADO", null)));

        // Act
        String html = mvc.perform(get("/admin/comentarios").with(admin))
                .andExpect(status().isOk())
                .andExpect(view().name("admin-comentarios"))
                .andReturn().getResponse().getContentAsString();

        // Assert
        assertThat(html).contains("&lt;script&gt;alert(&#39;xss&#39;)&lt;/script&gt;").doesNotContain("<script>alert");
        assertThat(html).contains("Motivo: &lt;b&gt;Ofensivo&lt;/b&gt;");
        assertThat(html).contains("Publicar de nuevo", "Ocultar", "3 reportes");
    }

    @Test
    @DisplayName("Sin comentarios pendientes se informa que no hay nada que revisar")
    void moderacionSinComentarios() throws Exception {
        // Arrange
        when(backend.comentariosParaModerar(TOKEN)).thenReturn(List.of());

        // Act
        String html = mvc.perform(get("/admin/comentarios").with(admin)).andReturn().getResponse().getContentAsString();

        // Assert
        assertThat(html).contains("No hay comentarios para revisar.");
    }

    @Test
    @DisplayName("Ocultar un comentario envía el motivo limpio y recortado a 200 caracteres")
    void ocultarRecortaElMotivo() throws Exception {
        // Arrange
        String motivoLargo = "  " + "m".repeat(250) + "  ";
        var solicitud = post("/admin/comentarios/5").with(csrf()).with(admin)
                .param("estado", "OCULTO").param("motivo", motivoLargo);

        // Act
        mvc.perform(solicitud)
                .andExpect(redirectedUrl("/admin/comentarios"))
                .andExpect(flash().attribute("mensaje", "Comentario ocultado"));

        // Assert
        verify(backend).moderar(5L, "OCULTO", "m".repeat(200), TOKEN);
    }

    @Test
    @DisplayName("Publicar de nuevo funciona sin motivo y con motivo corto")
    void publicarDeNuevoSinMotivo() throws Exception {
        // Arrange
        var sinMotivo = post("/admin/comentarios/5").with(csrf()).with(admin).param("estado", "PUBLICADO");
        var conMotivo = post("/admin/comentarios/6").with(csrf()).with(admin)
                .param("estado", "PUBLICADO").param("motivo", " Revisado ");

        // Act
        mvc.perform(sinMotivo).andExpect(flash().attribute("mensaje", "Comentario publicado de nuevo"));
        mvc.perform(conMotivo).andExpect(flash().attribute("mensaje", "Comentario publicado de nuevo"));

        // Assert
        verify(backend).moderar(eq(5L), eq("PUBLICADO"), isNull(), eq(TOKEN));
        verify(backend).moderar(6L, "PUBLICADO", "Revisado", TOKEN);
    }

    // Ética: la moderación solo oculta o vuelve a publicar; no existe un estado para borrar ni otros
    // estados inventados, así la decisión siempre es reversible.
    @ParameterizedTest(name = "estado \"{0}\"")
    @ValueSource(strings = {"ELIMINADO", "BORRADO", "oculto", ""})
    @DisplayName("Ética: solo se aceptan los estados PUBLICADO y OCULTO")
    void estadoDeModeracionInvalido(String estado) throws Exception {
        // Arrange
        var solicitud = post("/admin/comentarios/5").with(csrf()).with(admin).param("estado", estado);

        // Act
        mvc.perform(solicitud)
                .andExpect(redirectedUrl("/admin/comentarios"))
                .andExpect(flash().attribute("error", "Estado no válido"));

        // Assert
        verify(backend, never()).moderar(anyLong(), anyString(), any(), anyString());
    }

    @Test
    @DisplayName("Un error de la API al moderar se muestra como aviso")
    void errorDeLaApiAlModerar() throws Exception {
        // Arrange
        doThrow(new BackendException(404, "Recurso no encontrado")).when(backend)
                .moderar(anyLong(), anyString(), any(), anyString());
        var solicitud = post("/admin/comentarios/99").with(csrf()).with(admin).param("estado", "OCULTO");

        // Act y Assert
        mvc.perform(solicitud)
                .andExpect(redirectedUrl("/admin/comentarios"))
                .andExpect(flash().attribute("error", "Recurso no encontrado"));
    }

    @Test
    @DisplayName("Si llega un formulario con errores por redirección, se reutiliza en vez de crear uno vacío")
    void formularioRecibidoSeReutiliza() throws Exception {
        // Arrange
        cl.duoc.eventosgamer.model.NuevoUsuarioForm previo = new cl.duoc.eventosgamer.model.NuevoUsuarioForm();
        previo.setNombre("Pía Ñuñoa");

        // Act y Assert
        mvc.perform(get("/admin/usuarios").flashAttr("nuevo", previo).with(admin))
                .andExpect(status().isOk())
                .andExpect(model().attribute("nuevo", previo));
    }
}
