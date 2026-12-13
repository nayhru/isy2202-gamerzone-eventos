package cl.duoc.eventosgamer.api.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

@DisplayName("JwtService: emisión y validación de tokens")
class JwtServiceTest {

    private static final String SECRETO = "secreto-de-prueba-unitaria-con-mas-de-32-bytes";

    @Test
    @DisplayName("Un token generado se valida y conserva correo, nombre y roles")
    void generarYValidar() {
        // Arrange
        JwtService jwt = new JwtService(SECRETO, 30);

        // Act
        String token = jwt.generar("camila@correo.cl", "Camila Rojas", List.of("USER"));
        Optional<Claims> claims = jwt.validar(token);

        // Assert
        assertThat(claims).isPresent();
        assertThat(claims.get().getSubject()).isEqualTo("camila@correo.cl");
        assertThat(claims.get().get("nombre", String.class)).isEqualTo("Camila Rojas");
        assertThat(claims.get().get("roles", List.class)).containsExactly("USER");
        assertThat(claims.get().getIssuer()).isEqualTo("eventos-gamer-api");
        assertThat(jwt.expiracionEnSegundos()).isEqualTo(1800);
    }

    @Test
    @DisplayName("Un secreto de menos de 32 bytes se rechaza al iniciar")
    void secretoCortoSeRechaza() {
        // Arrange
        String corto = "corto";

        // Act - Assert
        assertThatThrownBy(() -> new JwtService(corto, 30))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("32 bytes");
    }

    @Test
    @DisplayName("Un token expirado no se acepta")
    void tokenExpirado() {
        // Arrange: expiración negativa, el token nace vencido
        JwtService jwt = new JwtService(SECRETO, -1);
        String token = jwt.generar("a@correo.cl", "A", List.of("USER"));

        // Act
        Optional<Claims> claims = jwt.validar(token);

        // Assert
        assertThat(claims).isEmpty();
    }

    @Test
    @DisplayName("Un token alterado, firmado con otra clave, de otro emisor, vacío o nulo no se acepta")
    void tokensInvalidos() {
        // Arrange
        JwtService jwt = new JwtService(SECRETO, 30);
        String valido = jwt.generar("a@correo.cl", "A", List.of("USER"));
        String alterado = valido.substring(0, valido.length() - 3) + (valido.endsWith("AAA") ? "BBB" : "AAA");
        String otraClave = new JwtService("otro-secreto-distinto-de-mas-de-32-bytes!!", 30)
                .generar("a@correo.cl", "A", List.of("ADMIN"));
        String otroEmisor = Jwts.builder().issuer("sitio-malicioso").subject("a@correo.cl")
                .expiration(new Date(System.currentTimeMillis() + 60_000))
                .signWith(Keys.hmacShaKeyFor(SECRETO.getBytes(StandardCharsets.UTF_8)), Jwts.SIG.HS256).compact();

        // Act - Assert
        assertThat(jwt.validar(alterado)).isEmpty();
        assertThat(jwt.validar(otraClave)).isEmpty();
        assertThat(jwt.validar(otroEmisor)).isEmpty();
        assertThat(jwt.validar("")).isEmpty();
        assertThat(jwt.validar(null)).isEmpty();
        assertThat(jwt.validar("no.es.jwt")).isEmpty();
    }
}
