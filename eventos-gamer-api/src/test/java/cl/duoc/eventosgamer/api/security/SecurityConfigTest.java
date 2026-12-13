package cl.duoc.eventosgamer.api.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@DisplayName("SecurityConfig: reglas de acceso, cabeceras y codificación de contraseñas")
class SecurityConfigTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JwtService jwt;

    @Test
    @DisplayName("El codificador de contraseñas es BCrypt: no guarda texto plano y usa sal distinta cada vez")
    void passwordEncoderBcrypt() {
        // Arrange
        PasswordEncoder encoder = new SecurityConfig().passwordEncoder();

        // Act
        String hash1 = encoder.encode("Gamer2026");
        String hash2 = encoder.encode("Gamer2026");

        // Assert
        assertThat(hash1).startsWith("$2").doesNotContain("Gamer2026").isNotEqualTo(hash2);
        assertThat(encoder.matches("Gamer2026", hash1)).isTrue();
        assertThat(encoder.matches("gamer2026", hash1)).isFalse();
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
}
