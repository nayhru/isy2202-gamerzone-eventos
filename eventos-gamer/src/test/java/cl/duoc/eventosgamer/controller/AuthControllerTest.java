package cl.duoc.eventosgamer.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import cl.duoc.eventosgamer.backend.BackendClient;
import cl.duoc.eventosgamer.backend.BackendException;
import cl.duoc.eventosgamer.model.RegistroEmpresaForm;
import cl.duoc.eventosgamer.model.RegistroForm;

@SpringBootTest(properties = "server.ssl.enabled=false")
@AutoConfigureMockMvc
@DisplayName("AuthController: login y registro")
class AuthControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private BackendClient backend;

    private static MockHttpServletRequestBuilder registro(String nombre, String correo, String password, String confirmar) {
        return post("/registro").with(csrf())
                .param("nombre", nombre).param("correo", correo)
                .param("password", password).param("confirmarPassword", confirmar);
    }

    @Test
    @DisplayName("La página de login se muestra sin sesión")
    void paginaDeLogin() throws Exception {
        // Arrange
        var solicitud = get("/login");

        // Act y Assert
        mvc.perform(solicitud).andExpect(status().isOk()).andExpect(view().name("login"));
    }

    @ParameterizedTest(name = "/login?{0}")
    @ValueSource(strings = {"logout", "registrado", "expirada"})
    @DisplayName("Los avisos del login se muestran según el parámetro")
    void avisosDelLogin(String parametro) throws Exception {
        // Arrange
        var solicitud = get("/login").param(parametro, "");

        // Act
        String html = mvc.perform(solicitud).andReturn().getResponse().getContentAsString();

        // Assert
        assertThat(html).containsAnyOf("Cerraste sesión correctamente.", "Cuenta creada. Ya puedes iniciar sesión.",
                "Tu sesión expiró. Inicia sesión nuevamente.");
    }

    // Ética / privacidad: el mensaje de error del login es único y genérico; no dice si lo incorrecto
    // fue el correo o la contraseña, para no revelar qué correos están registrados.
    @Test
    @DisplayName("Ética: /login?error muestra un mensaje genérico que no revela si el correo existe")
    void errorDeLoginEsGenerico() throws Exception {
        // Arrange
        var solicitud = get("/login").param("error", "");

        // Act
        String html = mvc.perform(solicitud).andReturn().getResponse().getContentAsString();

        // Assert
        assertThat(html).contains("Correo o contraseña incorrectos.")
                .doesNotContain("no existe").doesNotContain("no está registrado");
    }

    @Test
    @DisplayName("El formulario de registro parte vacío")
    void formularioDeRegistroVacio() throws Exception {
        // Arrange
        var solicitud = get("/registro");

        // Act y Assert
        mvc.perform(solicitud)
                .andExpect(status().isOk())
                .andExpect(view().name("registro"))
                .andExpect(model().attribute("registroForm", org.hamcrest.Matchers.instanceOf(RegistroForm.class)));
    }

    // Sesgo: el registro debe funcionar para cualquier persona, sin importar tildes, ñ, apóstrofos o guiones.
    @ParameterizedTest(name = "registra a \"{0}\"")
    @ValueSource(strings = {"María José O'Ryan", "José Ñancupil", "Ana Pérez-Cotapos", "Ayelén Quispe Mamani"})
    @DisplayName("Sesgo: el registro de nombres diversos llega a la API tal cual")
    void registroDeNombresDiversos(String nombre) throws Exception {
        // Arrange
        var solicitud = registro("  " + nombre + " ", "persona@correo.cl", "Clave2026", "Clave2026");

        // Act
        mvc.perform(solicitud).andExpect(redirectedUrl("/login?registrado"));

        // Assert
        verify(backend).registrar(nombre, "persona@correo.cl", "Clave2026");
    }

    @Test
    @DisplayName("Si las contraseñas no coinciden no se llama a la API y no se devuelven las contraseñas")
    void passwordsNoCoinciden() throws Exception {
        // Arrange
        var solicitud = registro("Camila Rojas", "camila@correo.cl", "Clave2026", "Otra2026x");

        // Act
        String html = mvc.perform(solicitud).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();

        // Assert
        assertThat(html).contains("Las contraseñas no coinciden").doesNotContain("Clave2026").doesNotContain("Otra2026x");
        verify(backend, never()).registrar(anyString(), anyString(), anyString());
    }

    @Test
    @DisplayName("Sin contraseña se informa el campo obligatorio")
    void sinPassword() throws Exception {
        // Arrange
        var solicitud = post("/registro").with(csrf()).param("nombre", "Camila Rojas").param("correo", "camila@correo.cl");

        // Act
        String html = mvc.perform(solicitud).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();

        // Assert
        assertThat(html).contains("La contraseña es obligatoria");
        verify(backend, never()).registrar(anyString(), anyString(), anyString());
    }

    @Test
    @DisplayName("Un correo ya registrado (409) se informa en el campo correo")
    void correoDuplicado() throws Exception {
        // Arrange
        when(backend.registrar(anyString(), anyString(), anyString())).thenThrow(new BackendException(409, "El dato ya existe"));

        // Act
        String html = mvc.perform(registro("Camila Rojas", "camila@correo.cl", "Clave2026", "Clave2026"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();

        // Assert
        assertThat(html).contains("Ya existe una cuenta con ese correo");
    }

    @Test
    @DisplayName("Otros errores de la API se muestran como error general")
    void otroErrorDeLaApi() throws Exception {
        // Arrange
        when(backend.registrar(anyString(), anyString(), anyString()))
                .thenThrow(new BackendException(503, "El servicio no está disponible en este momento"));

        // Act
        String html = mvc.perform(registro("Camila Rojas", "camila@correo.cl", "Clave2026", "Clave2026"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();

        // Assert
        assertThat(html).contains("El servicio no está disponible en este momento");
    }

    // ---------- EFT: registro de cuentas de empresa ----------

    private static MockHttpServletRequestBuilder registroEmpresa(String nombre, String correo, String password,
                                                                 String confirmar) {
        return post("/registro/empresa").with(csrf())
                .param("nombre", nombre).param("correo", correo)
                .param("password", password).param("confirmarPassword", confirmar);
    }

    @Test
    @DisplayName("El registro de empresa es público, parte vacío y se enlaza desde el registro personal")
    void formularioDeRegistroEmpresa() throws Exception {
        // Arrange
        var solicitud = get("/registro/empresa");

        // Act
        String html = mvc.perform(solicitud)
                .andExpect(status().isOk())
                .andExpect(view().name("registro-empresa"))
                .andExpect(model().attribute("registroEmpresaForm", org.hamcrest.Matchers.instanceOf(RegistroEmpresaForm.class)))
                .andReturn().getResponse().getContentAsString();
        String registroPersonal = mvc.perform(get("/registro")).andReturn().getResponse().getContentAsString();

        // Assert
        assertThat(html).contains("Cuenta de empresa", "action=\"/registro/empresa\"", "_csrf");
        assertThat(registroPersonal).contains("href=\"/registro/empresa\"");
    }

    // Sesgo: los nombres de empresa pueden llevar números, "&" y tildes; deben llegar a la API tal cual.
    @ParameterizedTest(name = "registra a \"{0}\"")
    @ValueSource(strings = {"NovaGear SpA", "Byte & Co.", "3D Ñuñoa Gaming"})
    @DisplayName("Sesgo: el registro de empresas con nombres diversos llega a la API sin espacios sobrantes")
    void registroEmpresaValido(String nombre) throws Exception {
        // Arrange
        var solicitud = registroEmpresa("  " + nombre + " ", "contacto@marca.cl", "Marca2026", "Marca2026");

        // Act
        mvc.perform(solicitud).andExpect(redirectedUrl("/login?registrado"));

        // Assert
        verify(backend).registrarEmpresa(nombre, "contacto@marca.cl", "Marca2026");
        verify(backend, never()).registrar(anyString(), anyString(), anyString());
    }

    @Test
    @DisplayName("Empresa: si las contraseñas no coinciden no se llama a la API y no se devuelven las contraseñas")
    void empresaPasswordsNoCoinciden() throws Exception {
        // Arrange
        var solicitud = registroEmpresa("NovaGear", "contacto@novagear.cl", "Marca2026", "Otra2026x");

        // Act
        String html = mvc.perform(solicitud)
                .andExpect(status().isOk())
                .andExpect(view().name("registro-empresa"))
                .andReturn().getResponse().getContentAsString();

        // Assert
        assertThat(html).contains("Las contraseñas no coinciden", "value=\"NovaGear\"")
                .doesNotContain("Marca2026").doesNotContain("Otra2026x");
        verify(backend, never()).registrarEmpresa(anyString(), anyString(), anyString());
    }

    @Test
    @DisplayName("Empresa: datos inválidos y sin contraseña muestran los errores de cada campo")
    void empresaDatosInvalidos() throws Exception {
        // Arrange
        var solicitud = post("/registro/empresa").with(csrf()).param("nombre", "<script>").param("correo", "no-es-correo");

        // Act
        String html = mvc.perform(solicitud).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();

        // Assert
        assertThat(html).contains("La contraseña es obligatoria", "Ingresa un correo válido", "Confirma tu contraseña")
                .doesNotContain("<script>");
        verify(backend, never()).registrarEmpresa(anyString(), anyString(), anyString());
    }

    @Test
    @DisplayName("Empresa: un correo ya registrado (409) se informa en el campo correo")
    void empresaCorreoDuplicado() throws Exception {
        // Arrange
        when(backend.registrarEmpresa(anyString(), anyString(), anyString()))
                .thenThrow(new BackendException(409, "El dato ya existe"));

        // Act
        String html = mvc.perform(registroEmpresa("NovaGear", "contacto@novagear.cl", "Marca2026", "Marca2026"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();

        // Assert
        assertThat(html).contains("Ya existe una cuenta con ese correo").doesNotContain("Marca2026");
    }

    @Test
    @DisplayName("Empresa: otros errores de la API se muestran como error general")
    void empresaOtroErrorDeLaApi() throws Exception {
        // Arrange
        when(backend.registrarEmpresa(anyString(), anyString(), anyString()))
                .thenThrow(new BackendException(503, "El servicio no está disponible en este momento"));

        // Act
        String html = mvc.perform(registroEmpresa("NovaGear", "contacto@novagear.cl", "Marca2026", "Marca2026"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();

        // Assert
        assertThat(html).contains("alerta-error", "El servicio no está disponible en este momento");
    }
}
