package cl.duoc.eventosgamer.api.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.web.server.ResponseStatusException;

import cl.duoc.eventosgamer.api.dto.Dtos.LoginRequest;
import cl.duoc.eventosgamer.api.dto.Dtos.LoginResponse;
import cl.duoc.eventosgamer.api.dto.Dtos.RegistroEmpresaRequest;
import cl.duoc.eventosgamer.api.dto.Dtos.RegistroRequest;
import cl.duoc.eventosgamer.api.dto.Dtos.UsuarioDto;
import cl.duoc.eventosgamer.api.service.AuthService;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;

@ExtendWith(MockitoExtension.class)
@DisplayName("AuthController: login, registro, renovación y cierre de sesión")
class AuthControllerTest {

    @Mock
    private AuthService authService;

    @InjectMocks
    private AuthController controller;

    // Autenticación como la deja JwtAuthFilter: el correo como principal y los claims del token como detalle.
    private static UsernamePasswordAuthenticationToken autenticacion(Claims claims) {
        var auth = new UsernamePasswordAuthenticationToken(claims.getSubject(), null, List.of());
        auth.setDetails(claims);
        return auth;
    }

    @Test
    @DisplayName("login entrega la respuesta con el token que genera el servicio")
    void loginDelegaEnServicio() {
        // Arrange
        LoginRequest req = new LoginRequest("gamer@correo.cl", "Gamer2026");
        LoginResponse resp = new LoginResponse("jwt", "Bearer", 1800, "gamer@correo.cl", "Gamer", List.of("USER"));
        when(authService.login(req)).thenReturn(resp);

        // Act
        LoginResponse obtenida = controller.login(req);

        // Assert
        assertThat(obtenida.token()).isEqualTo("jwt");
        assertThat(obtenida.tipo()).isEqualTo("Bearer");
    }

    @Test
    @DisplayName("login propaga el error genérico de credenciales inválidas")
    void loginPropagaError() {
        // Arrange
        when(authService.login(any())).thenThrow(new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Credenciales inválidas"));

        // Act - Assert
        assertThatThrownBy(() -> controller.login(new LoginRequest("x@correo.cl", "Mala1234")))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("Credenciales inválidas");
    }

    @Test
    @DisplayName("registro crea la cuenta mediante el servicio")
    void registroDelegaEnServicio() {
        // Arrange
        RegistroRequest req = new RegistroRequest("María José O'Ryan", "mj@correo.cl", "Clave2026");
        UsuarioDto dto = new UsuarioDto(1L, "María José O'Ryan", "mj@correo.cl", "USER", true);
        when(authService.registrar(req)).thenReturn(dto);

        // Act
        UsuarioDto creado = controller.registro(req);

        // Assert
        assertThat(creado.rol()).isEqualTo("USER");
        assertThat(creado.nombre()).isEqualTo("María José O'Ryan");
    }

    @Test
    @DisplayName("registroEmpresa crea la cuenta de empresa mediante el servicio")
    void registroEmpresaDelegaEnServicio() {
        // Arrange
        RegistroEmpresaRequest req = new RegistroEmpresaRequest("Logitech Chile", "marcas@logitech.cl", "Empresa2026");
        UsuarioDto dto = new UsuarioDto(2L, "Logitech Chile", "marcas@logitech.cl", "EMPRESA", true);
        when(authService.registrarEmpresa(req)).thenReturn(dto);

        // Act
        UsuarioDto creado = controller.registroEmpresa(req);

        // Assert
        assertThat(creado.rol()).isEqualTo("EMPRESA");
    }

    @Test
    @DisplayName("renovar entrega al servicio los claims del token con que se autenticó la petición")
    void renovarUsaClaimsDelToken() {
        // Arrange
        Claims claims = Jwts.claims().subject("gamer@correo.cl").id("jti-1").build();
        LoginResponse resp = new LoginResponse("jwt-nuevo", "Bearer", 1800, "gamer@correo.cl", "Gamer", List.of("USER"));
        when(authService.renovar(claims)).thenReturn(resp);

        // Act
        LoginResponse obtenida = controller.renovar(autenticacion(claims));

        // Assert
        assertThat(obtenida.token()).isEqualTo("jwt-nuevo");
    }

    @Test
    @DisplayName("logout revoca el token con que se autenticó la petición")
    void logoutRevocaToken() {
        // Arrange
        Claims claims = Jwts.claims().subject("gamer@correo.cl").id("jti-2").build();

        // Act
        controller.logout(autenticacion(claims));

        // Assert
        verify(authService).cerrarSesion(claims);
    }
}
