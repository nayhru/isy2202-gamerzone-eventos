package cl.duoc.eventosgamer.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import cl.duoc.eventosgamer.backend.ApiDtos.Inicio;
import cl.duoc.eventosgamer.backend.BackendClient;
import cl.duoc.eventosgamer.backend.BackendException;

@SpringBootTest(properties = "server.ssl.enabled=false")
@AutoConfigureMockMvc
@DisplayName("SecurityConfig: reglas de acceso, login y cabeceras de seguridad")
class SecurityConfigTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private AuthenticationManager authenticationManager;

    @MockitoBean
    private BackendClient backend;

    @BeforeEach
    void apiSimulada() {
        when(backend.inicio()).thenReturn(new Inicio(List.of(), List.of(), List.of()));
    }

    private static UsernamePasswordAuthenticationToken sesion(String email, String... roles) {
        var auth = new UsernamePasswordAuthenticationToken(email, null,
                java.util.Arrays.stream(roles).map(r -> new SimpleGrantedAuthority("ROLE_" + r)).toList());
        auth.setDetails(new SesionBackend("jwt-de-prueba", "Prueba"));
        return auth;
    }

    @Test
    @DisplayName("El AuthenticationManager delega en el proveedor que consulta la API")
    void authenticationManagerUsaElProveedorDeLaApi() {
        // Arrange
        AuthenticationManager manager = authenticationManager;

        // Act
        ProviderManager providerManager = (ProviderManager) manager;

        // Assert
        assertThat(providerManager.getProviders()).singleElement().isInstanceOf(BackendAuthenticationProvider.class);
    }

    @Test
    @DisplayName("Las respuestas incluyen CSP, HSTS, Referrer-Policy, Permissions-Policy y aislamiento entre orígenes")
    void cabecerasDeSeguridad() throws Exception {
        // Arrange
        var solicitud = get("/home").secure(true);

        // Act y Assert
        mvc.perform(solicitud)
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Security-Policy",
                        org.hamcrest.Matchers.containsString("default-src 'self'")))
                .andExpect(header().string("Content-Security-Policy",
                        org.hamcrest.Matchers.containsString("frame-ancestors 'none'")))
                .andExpect(header().string("Strict-Transport-Security", "max-age=31536000 ; includeSubDomains"))
                .andExpect(header().string("Referrer-Policy", "strict-origin-when-cross-origin"))
                .andExpect(header().string("Permissions-Policy", "camera=(), microphone=(), geolocation=()"))
                .andExpect(header().string("Cross-Origin-Embedder-Policy", "require-corp"))
                .andExpect(header().string("Cross-Origin-Opener-Policy", "same-origin"))
                .andExpect(header().string("Cross-Origin-Resource-Policy", "same-origin"))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"));
    }

    @Test
    @DisplayName("El firewall rechaza con 405 los métodos HTTP no usados (PUT, OPTIONS)")
    void firewallRechazaMetodosNoUsados() throws Exception {
        // Arrange
        var putSolicitud = put("/home");
        var optionsSolicitud = org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options("/home");

        // Act y Assert
        mvc.perform(putSolicitud).andExpect(status().isMethodNotAllowed())
                .andExpect(header().doesNotExist("Allow"));
        mvc.perform(optionsSolicitud).andExpect(status().isMethodNotAllowed());
    }

    @Test
    @DisplayName("Las rutas privadas exigen sesión y /admin exige el rol ADMIN")
    void rutasPrivadasYAdministracion() throws Exception {
        // Arrange
        var usuarioComun = authentication(sesion("gamer1@eventosgamer.cl", "USER"));

        // Act y Assert
        mvc.perform(get("/eventos/nuevo")).andExpect(redirectedUrl("/login"));
        mvc.perform(get("/admin/comentarios")).andExpect(redirectedUrl("/login"));
        mvc.perform(get("/admin/comentarios").with(usuarioComun)).andExpect(status().isForbidden());
    }

    // Ética / privacidad: "correo inexistente" y "contraseña incorrecta" llevan a la misma URL y al mismo
    // mensaje; así un atacante no puede averiguar qué correos tienen cuenta (enumeración de usuarios).
    @Test
    @DisplayName("Ética: login fallido da el mismo mensaje exista o no el correo (sin enumeración)")
    void loginFallidoNoRevelaSiElCorreoExiste() throws Exception {
        // Arrange
        when(backend.login(eq("existe@eventosgamer.cl"), anyString())).thenThrow(new BackendException(401, "Contraseña incorrecta"));
        when(backend.login(eq("noexiste@eventosgamer.cl"), anyString())).thenThrow(new BackendException(401, "Usuario no existe"));

        // Act
        String urlExiste = mvc.perform(formLogin().user("existe@eventosgamer.cl").password("mala"))
                .andExpect(unauthenticated()).andReturn().getResponse().getRedirectedUrl();
        String urlNoExiste = mvc.perform(formLogin().user("noexiste@eventosgamer.cl").password("mala"))
                .andExpect(unauthenticated()).andReturn().getResponse().getRedirectedUrl();
        String pagina = mvc.perform(get("/login").param("error", "")).andReturn().getResponse().getContentAsString();

        // Assert
        assertThat(urlExiste).isEqualTo("/login?error").isEqualTo(urlNoExiste);
        assertThat(pagina).contains("Correo o contraseña incorrectos.")
                .doesNotContain("Contraseña incorrecta").doesNotContain("Usuario no existe");
    }

    @Test
    @DisplayName("Ética: el bloqueo por intentos (429) muestra un aviso genérico en /login?bloqueado")
    void bloqueoMuestraAvisoGenerico() throws Exception {
        // Arrange
        when(backend.login(eq("bloqueado@eventosgamer.cl"), anyString())).thenThrow(new BackendException(429, "Bloqueado"));

        // Act
        String url = mvc.perform(formLogin().user("bloqueado@eventosgamer.cl").password("x"))
                .andReturn().getResponse().getRedirectedUrl();
        String pagina = mvc.perform(get("/login").param("bloqueado", "")).andReturn().getResponse().getContentAsString();

        // Assert
        assertThat(url).isEqualTo("/login?bloqueado");
        assertThat(pagina).contains("Demasiados intentos fallidos. Por seguridad, la cuenta queda bloqueada 15 minutos.");
    }

    @Test
    @DisplayName("Una API caída durante el login no revela detalles y vuelve a /login?error")
    void apiCaidaEnElLogin() throws Exception {
        // Arrange
        when(backend.login(anyString(), anyString())).thenThrow(new BackendException(503, "Servicio no disponible"));

        // Act y Assert
        mvc.perform(formLogin().user("gamer1@eventosgamer.cl").password("x"))
                .andExpect(unauthenticated())
                .andExpect(redirectedUrl("/login?error"));
    }

    @Test
    @DisplayName("Cerrar sesión redirige a /login?logout y borra la cookie de sesión")
    void logoutBorraLaCookie() throws Exception {
        // Arrange
        var usuario = authentication(sesion("gamer1@eventosgamer.cl", "USER"));

        // Act y Assert
        mvc.perform(post("/logout").with(csrf()).with(usuario))
                .andExpect(redirectedUrl("/login?logout"))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie().maxAge("JSESSIONID", 0));
    }
}
