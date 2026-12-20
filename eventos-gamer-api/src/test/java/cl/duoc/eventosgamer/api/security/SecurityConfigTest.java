package cl.duoc.eventosgamer.api.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import com.jayway.jsonpath.JsonPath;

import cl.duoc.eventosgamer.api.model.Rol;
import cl.duoc.eventosgamer.api.model.Usuario;
import cl.duoc.eventosgamer.api.repository.UsuarioRepository;
import jakarta.servlet.http.Cookie;

@SpringBootTest
@AutoConfigureMockMvc
@DisplayName("SecurityConfig: reglas de acceso, cabeceras y codificación de contraseñas")
class SecurityConfigTest {

    private static final String CSRF = "token-csrf-de-prueba";

    private static final String MARCA_JSON = """
            {"nombre":"%s","mensaje":"Periféricos gamer para tu próximo torneo","oferta":"","tema":2,
             "sitioWeb":"https://marca.cl","secciones":["INICIO"],"eventos":[],"activa":true}
            """;

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JwtService jwt;

    @Autowired
    private UsuarioRepository usuarios;

    @Autowired
    private PasswordEncoder encoder;

    // Double submit cookie: el mismo valor en la cookie XSRF-TOKEN y en el header X-XSRF-TOKEN, como hace el frontend.
    private static MockHttpServletRequestBuilder conCsrf(MockHttpServletRequestBuilder req) {
        return req.cookie(new Cookie("XSRF-TOKEN", CSRF)).header("X-XSRF-TOKEN", CSRF);
    }

    private static String bearer(String token) {
        return "Bearer " + token;
    }

    // Crea (si no existe) una cuenta activa en la base de pruebas y entrega un token para ella.
    private String tokenDe(String email, Rol rol) {
        if (!usuarios.existsByEmail(email)) {
            usuarios.save(new Usuario(email, "Cuenta de prueba", encoder.encode("Clave2026"), rol));
        }
        return jwt.generar(email, "Cuenta de prueba", List.of(rol.name()));
    }

    @Test
    @DisplayName("El codificador de contraseñas es BCrypt: no guarda texto plano y usa sal distinta cada vez")
    void passwordEncoderBcrypt() {
        // Arrange
        PasswordEncoder bcrypt = new SecurityConfig().passwordEncoder();

        // Act
        String hash1 = bcrypt.encode("Gamer2026");
        String hash2 = bcrypt.encode("Gamer2026");

        // Assert
        assertThat(hash1).startsWith("$2").doesNotContain("Gamer2026").isNotEqualTo(hash2);
        assertThat(bcrypt.matches("Gamer2026", hash1)).isTrue();
        assertThat(bcrypt.matches("gamer2026", hash1)).isFalse();
    }

    @Test
    @DisplayName("Sin token responde 401 en JSON y con cabeceras de seguridad")
    void sinToken401ConCabeceras() throws Exception {
        // Arrange - Act - Assert
        mvc.perform(get("/api/perfil"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.mensaje").value("Token ausente, inválido o expirado"))
                .andExpect(header().string("Content-Security-Policy", "default-src 'none'; frame-ancestors 'none'"))
                .andExpect(header().string("Cross-Origin-Resource-Policy", "same-origin"));
    }

    @Test
    @DisplayName("Un usuario sin rol ADMIN recibe 403 en la administración")
    void usuarioSinAdmin403() throws Exception {
        // Arrange
        String token = jwt.generar("gamer@correo.cl", "Gamer", List.of("USER"));

        // Act - Assert
        mvc.perform(get("/api/admin/usuarios").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.mensaje").value("No tienes permisos para este recurso"));
    }

    @Test
    @DisplayName("El firewall rechaza métodos HTTP no usados con 405")
    void firewallRechazaMetodos() throws Exception {
        // Arrange - Act - Assert
        mvc.perform(request(HttpMethod.DELETE, "/api/eventos")).andExpect(status().isMethodNotAllowed());
        mvc.perform(request(HttpMethod.OPTIONS, "/api/eventos")).andExpect(status().isMethodNotAllowed());
    }

    @Nested
    @DisplayName("EFT: portal de empresas y publicidad")
    class PortalEmpresas {

        @Test
        @DisplayName("El portal de empresas exige rol EMPRESA: sin token 401, USER o ADMIN 403, EMPRESA 200")
        void portalSoloEmpresas() throws Exception {
            // Arrange
            String user = jwt.generar("gamer@correo.cl", "Gamer", List.of("USER"));
            String admin = jwt.generar("admin@correo.cl", "Admin", List.of("ADMIN", "USER"));
            String empresa = tokenDe("seguridad-portal@empresa.cl", Rol.EMPRESA);

            // Act - Assert
            mvc.perform(get("/api/empresa/marcas")).andExpect(status().isUnauthorized());
            mvc.perform(get("/api/empresa/marcas").header("Authorization", bearer(user))).andExpect(status().isForbidden());
            mvc.perform(get("/api/empresa/marcas").header("Authorization", bearer(admin))).andExpect(status().isForbidden());
            mvc.perform(get("/api/empresa/marcas").header("Authorization", bearer(empresa)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$").isArray());
        }

        @Test
        @DisplayName("Un método no admitido en una ruta existente responde 405 y un cuerpo que no es JSON 415, nunca 500")
        void metodoYTipoNoSoportados() throws Exception {
            // Arrange
            String empresa = tokenDe("seguridad-metodos@empresa.cl", Rol.EMPRESA);

            // Act - Assert
            mvc.perform(get("/api/empresa/marcas/1").header("Authorization", bearer(empresa)))
                    .andExpect(status().isMethodNotAllowed())
                    .andExpect(jsonPath("$.status").value(405))
                    .andExpect(jsonPath("$.mensaje").value("Método no permitido"));
            mvc.perform(conCsrf(post("/api/empresa/marcas")).header("Authorization", bearer(empresa))
                            .contentType(MediaType.TEXT_PLAIN).content("nombre=Marca"))
                    .andExpect(status().isUnsupportedMediaType())
                    .andExpect(jsonPath("$.mensaje").value("Tipo de contenido no soportado"));
        }

        @Test
        @DisplayName("La publicidad se consulta sin iniciar sesión")
        void publicidadEsPublica() throws Exception {
            // Arrange - Act - Assert
            mvc.perform(get("/api/publicidad").param("seccion", "INICIO")).andExpect(status().isOk());
            mvc.perform(get("/api/publicidad/eventos/1")).andExpect(status().isOk());
        }

        @Test
        @DisplayName("El registro de empresas es público, exige CSRF y siempre crea una cuenta con rol EMPRESA")
        void registroEmpresaPublico() throws Exception {
            // Arrange
            String cuerpo = """
                    {"nombre":"Razer Chile","email":"seguridad-registro@razer.cl","password":"Empresa2026","rol":"ADMIN"}
                    """;

            // Act - Assert
            mvc.perform(post("/api/auth/registro-empresa").contentType(MediaType.APPLICATION_JSON).content(cuerpo))
                    .andExpect(status().isForbidden());
            mvc.perform(conCsrf(post("/api/auth/registro-empresa")).contentType(MediaType.APPLICATION_JSON).content(cuerpo))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.rol").value("EMPRESA"))
                    .andExpect(jsonPath("$.email").value("seguridad-registro@razer.cl"));
        }

        @Test
        @DisplayName("Una empresa no puede modificar la marca de otra (404) y la publicidad no expone su correo")
        void sinAccesoAMarcasAjenas() throws Exception {
            // Arrange
            String duena = tokenDe("seguridad-duena@empresa.cl", Rol.EMPRESA);
            String otra = tokenDe("seguridad-otra@empresa.cl", Rol.EMPRESA);
            String creada = mvc.perform(conCsrf(post("/api/empresa/marcas")).header("Authorization", bearer(duena))
                            .contentType(MediaType.APPLICATION_JSON).content(MARCA_JSON.formatted("Marca Segura")))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.oferta").doesNotExist())
                    .andReturn().getResponse().getContentAsString();
            int id = JsonPath.read(creada, "$.id");

            // Act - Assert
            mvc.perform(conCsrf(put("/api/empresa/marcas/" + id)).header("Authorization", bearer(otra))
                            .contentType(MediaType.APPLICATION_JSON).content(MARCA_JSON.formatted("Marca Robada")))
                    .andExpect(status().isNotFound());
            mvc.perform(conCsrf(put("/api/empresa/marcas/" + id)).header("Authorization", bearer(duena))
                            .contentType(MediaType.APPLICATION_JSON).content(MARCA_JSON.formatted("Marca Renovada")))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.nombre").value("Marca Renovada"));
            String publicidad = mvc.perform(get("/api/publicidad").param("seccion", "INICIO"))
                    .andExpect(status().isOk())
                    .andReturn().getResponse().getContentAsString();
            assertThat(publicidad).contains("Marca Renovada").doesNotContain("Marca Robada", "seguridad-duena@empresa.cl");
        }
    }

    @Nested
    @DisplayName("Renovación y cierre de sesión con revocación del token")
    class RevocacionDeTokens {

        @Test
        @DisplayName("Renovar entrega un token nuevo y el anterior deja de servir; tras el logout el nuevo tampoco sirve")
        void renovarYCerrarSesion() throws Exception {
            // Arrange
            String original = tokenDe("seguridad-sesion@empresa.cl", Rol.EMPRESA);

            // Act
            String respuesta = mvc.perform(conCsrf(post("/api/auth/renovar")).header("Authorization", bearer(original)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.tipo").value("Bearer"))
                    .andExpect(jsonPath("$.roles[0]").value("EMPRESA"))
                    .andReturn().getResponse().getContentAsString();
            String renovado = JsonPath.read(respuesta, "$.token");

            // Assert
            assertThat(renovado).isNotEqualTo(original);
            mvc.perform(get("/api/empresa/marcas").header("Authorization", bearer(original)))
                    .andExpect(status().isUnauthorized());
            mvc.perform(conCsrf(post("/api/auth/renovar")).header("Authorization", bearer(original)))
                    .andExpect(status().isUnauthorized());
            mvc.perform(get("/api/empresa/marcas").header("Authorization", bearer(renovado)))
                    .andExpect(status().isOk());

            mvc.perform(conCsrf(post("/api/auth/logout")).header("Authorization", bearer(renovado)))
                    .andExpect(status().isNoContent());
            mvc.perform(get("/api/empresa/marcas").header("Authorization", bearer(renovado)))
                    .andExpect(status().isUnauthorized());
        }

        @Test
        @DisplayName("Una sesión iniciada hace más de 8 horas no se puede renovar: hay que volver a ingresar la contraseña")
        void sesionMaximaNoSeRenueva() throws Exception {
            // Arrange
            tokenDe("seguridad-larga@correo.cl", Rol.USER);
            String viejo = jwt.generar("seguridad-larga@correo.cl", "Cuenta de prueba", List.of("USER"),
                    Instant.now().minus(Duration.ofHours(9)));

            // Act - Assert
            mvc.perform(conCsrf(post("/api/auth/renovar")).header("Authorization", bearer(viejo)))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.mensaje").value("La sesión superó su duración máxima"));
        }

        @Test
        @DisplayName("Renovar y cerrar sesión exigen token y protección CSRF")
        void renovarExigeTokenYCsrf() throws Exception {
            // Arrange
            String token = tokenDe("seguridad-csrf@correo.cl", Rol.USER);

            // Act - Assert
            mvc.perform(conCsrf(post("/api/auth/renovar"))).andExpect(status().isUnauthorized());
            mvc.perform(conCsrf(post("/api/auth/logout"))).andExpect(status().isUnauthorized());
            mvc.perform(post("/api/auth/logout").header("Authorization", bearer(token))).andExpect(status().isForbidden());
        }
    }
}
