package cl.duoc.eventosgamer.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import cl.duoc.eventosgamer.backend.ApiDtos.LoginResponse;

@DisplayName("SesionBackend: datos de la sesión autenticada contra la API")
class SesionBackendTest {

    @AfterEach
    void limpiarContexto() {
        SecurityContextHolder.clearContext();
    }

    private static void autenticarCon(Object detalles) {
        var auth = new UsernamePasswordAuthenticationToken("gamer1@eventosgamer.cl", null, List.of());
        auth.setDetails(detalles);
        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    @Test
    @DisplayName("Con sesión autenticada devuelve el token y el nombre del usuario")
    void actualDevuelveLaSesion() {
        // Arrange
        autenticarCon(new SesionBackend("jwt-de-prueba", "Camila Rojas"));

        // Act
        Optional<SesionBackend> sesion = SesionBackend.actual();
        String token = SesionBackend.tokenActual();

        // Assert
        assertThat(sesion).isPresent();
        assertThat(sesion.get().nombre()).isEqualTo("Camila Rojas");
        assertThat(token).isEqualTo("jwt-de-prueba");
    }

    @Test
    @DisplayName("Sin autenticación no hay sesión y pedir el token lanza un error")
    void sinAutenticacionNoHaySesion() {
        // Arrange
        SecurityContextHolder.clearContext();

        // Act
        Optional<SesionBackend> sesion = SesionBackend.actual();

        // Assert
        assertThat(sesion).isEmpty();
        assertThatThrownBy(SesionBackend::tokenActual)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("No hay una sesión autenticada");
    }

    @Test
    @DisplayName("Una autenticación sin datos de la API no entrega token")
    void autenticacionSinDetallesDeLaApi() {
        // Arrange
        autenticarCon("detalles de otro tipo");

        // Act
        Optional<SesionBackend> sesion = SesionBackend.actual();

        // Assert
        assertThat(sesion).isEmpty();
    }

    // Privacidad: el JWT vive en la sesión HTTP del servidor (por eso la clase es serializable) y no
    // en el navegador. Se verifica que sobreviva a la serialización de la sesión sin perder datos.
    @Test
    @DisplayName("Privacidad: la sesión se serializa en el servidor conservando el token")
    void sesionSeSerializaEnElServidor() throws Exception {
        // Arrange
        SesionBackend original = new SesionBackend("jwt-de-prueba", "Camila Rojas");
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();

        // Act
        try (ObjectOutputStream out = new ObjectOutputStream(bytes)) {
            out.writeObject(original);
        }
        Object leido;
        try (ObjectInputStream in = new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()))) {
            leido = in.readObject();
        }

        // Assert
        assertThat(leido).isEqualTo(original);
    }

    // Privacidad: si la sesión llegara a un log, el JWT no debe quedar expuesto.
    @Test
    @DisplayName("toString no expone el token JWT de la sesión")
    void toStringNoExponeElToken() {
        // Arrange
        SesionBackend sesion = new SesionBackend("eyJ.token.secreto", "Camila Rojas");

        // Act
        String texto = sesion.toString();

        // Assert
        org.assertj.core.api.Assertions.assertThat(texto).doesNotContain("eyJ.token.secreto").contains("***", "Camila Rojas");
    }

    // ---- EFT: vencimiento y renovación del JWT ----

    @Test
    @DisplayName("Al crearse desde el login, la sesión vence cuando indica la API")
    void deCalculaElVencimiento() {
        // Arrange
        Instant ahora = Instant.parse("2026-12-20T15:00:00Z");
        LoginResponse login = new LoginResponse("jwt-nuevo", "Bearer", 900, "gamer1@eventosgamer.cl", "Camila Rojas",
                List.of("USER"));

        // Act
        SesionBackend sesion = SesionBackend.de(login, ahora);

        // Assert
        assertThat(sesion).isEqualTo(new SesionBackend("jwt-nuevo", "Camila Rojas",
                Instant.parse("2026-12-20T15:15:00Z")));
        assertThat(sesion.toString()).contains("2026-12-20T15:15:00Z").doesNotContain("jwt-nuevo");
    }

    @Test
    @DisplayName("Una sesión sin vencimiento conocido nunca se renueva por adelantado")
    void sinVencimientoConocidoNoSeRenueva() {
        // Arrange
        SesionBackend sesion = new SesionBackend("jwt", "Camila Rojas");

        // Act
        boolean porExpirar = sesion.porExpirar(Instant.parse("2026-12-20T15:00:00Z"), Duration.ofMinutes(5));

        // Assert
        assertThat(sesion.expira()).isEqualTo(Instant.MAX);
        assertThat(porExpirar).isFalse();
    }

    // Valores límite del margen de renovación (5 minutos) alrededor de un vencimiento a las 15:15.
    @ParameterizedTest(name = "a las {0} -> por expirar: {1}")
    @CsvSource({
            "2026-12-20T15:00:00Z, false",
            "2026-12-20T15:09:59Z, false",
            "2026-12-20T15:10:00Z, true",
            "2026-12-20T15:14:59Z, true",
            "2026-12-20T15:15:00Z, false",
            "2026-12-20T15:30:00Z, false"
    })
    @DisplayName("Solo está por expirar dentro del margen y mientras el token aún no vence")
    void porExpirarRespetaElMargen(String momento, boolean esperado) {
        // Arrange
        SesionBackend sesion = new SesionBackend("jwt", "Camila Rojas", Instant.parse("2026-12-20T15:15:00Z"));

        // Act
        boolean porExpirar = sesion.porExpirar(Instant.parse(momento), Duration.ofMinutes(5));

        // Assert
        assertThat(porExpirar).isEqualTo(esperado);
    }
}