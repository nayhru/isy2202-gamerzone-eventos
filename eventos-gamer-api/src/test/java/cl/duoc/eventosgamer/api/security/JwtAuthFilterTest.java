package cl.duoc.eventosgamer.api.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import io.jsonwebtoken.Claims;

@DisplayName("JwtAuthFilter: autenticación por token Bearer")
class JwtAuthFilterTest {

    private final JwtService jwt = new JwtService("secreto-de-prueba-unitaria-con-mas-de-32-bytes", 30);
    private final ListaRevocacion revocados = new ListaRevocacion();
    private final JwtAuthFilter filtro = new JwtAuthFilter(jwt, revocados);

    @AfterEach
    void limpiar() {
        SecurityContextHolder.clearContext();
    }

    private static MockHttpServletRequest peticion(String authorization) {
        MockHttpServletRequest req = new MockHttpServletRequest("GET", "/api/perfil");
        if (authorization != null) {
            req.addHeader("Authorization", authorization);
        }
        return req;
    }

    @Test
    @DisplayName("Un token válido autentica al usuario con sus roles y la petición continúa")
    void tokenValidoAutentica() throws Exception {
        // Arrange
        String token = jwt.generar("admin@correo.cl", "Admin", List.of("ADMIN", "USER"));
        MockFilterChain cadena = new MockFilterChain();

        // Act
        filtro.doFilter(peticion("Bearer " + token), new MockHttpServletResponse(), cadena);

        // Assert
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        assertThat(auth).isNotNull();
        assertThat(auth.getName()).isEqualTo("admin@correo.cl");
        assertThat(auth.getAuthorities()).extracting(GrantedAuthority::getAuthority)
                .containsExactlyInAnyOrder("ROLE_ADMIN", "ROLE_USER");
        assertThat(auth.getDetails()).isInstanceOfSatisfying(Claims.class, c -> {
            assertThat(c.getSubject()).isEqualTo("admin@correo.cl");
            assertThat(c.getId()).isNotBlank();
        });
        assertThat(cadena.getRequest()).isNotNull();
    }

    @Test
    @DisplayName("Un token revocado (sesión cerrada o renovada) no autentica, pero la petición sigue")
    void tokenRevocadoNoAutentica() throws Exception {
        // Arrange
        String token = jwt.generar("empresa@correo.cl", "Empresa", List.of("EMPRESA"));
        Claims claims = jwt.validar(token).orElseThrow();
        revocados.revocar(claims.getId(), claims.getExpiration().toInstant());
        MockFilterChain cadena = new MockFilterChain();

        // Act
        filtro.doFilter(peticion("Bearer " + token), new MockHttpServletResponse(), cadena);

        // Assert
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        assertThat(cadena.getRequest()).isNotNull();
    }

    @Test
    @DisplayName("Un token sin roles autentica sin permisos")
    void tokenSinRoles() throws Exception {
        // Arrange
        String token = jwt.generar("a@correo.cl", "A", null);

        // Act
        filtro.doFilter(peticion("Bearer " + token), new MockHttpServletResponse(), new MockFilterChain());

        // Assert
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        assertThat(auth).isNotNull();
        assertThat(auth.getAuthorities()).isEmpty();
    }

    @Test
    @DisplayName("Sin cabecera, con otro esquema o con token inválido no se autentica, pero la petición sigue")
    void sinTokenValidoNoAutentica() throws Exception {
        // Arrange
        MockFilterChain sinCabecera = new MockFilterChain();
        MockFilterChain basic = new MockFilterChain();
        MockFilterChain invalido = new MockFilterChain();

        // Act
        filtro.doFilter(peticion(null), new MockHttpServletResponse(), sinCabecera);
        filtro.doFilter(peticion("Basic YWRtaW46YWRtaW4="), new MockHttpServletResponse(), basic);
        filtro.doFilter(peticion("Bearer token.falso.123"), new MockHttpServletResponse(), invalido);

        // Assert
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        assertThat(sinCabecera.getRequest()).isNotNull();
        assertThat(basic.getRequest()).isNotNull();
        assertThat(invalido.getRequest()).isNotNull();
    }
}
