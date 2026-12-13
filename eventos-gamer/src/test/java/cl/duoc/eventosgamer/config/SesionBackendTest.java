package cl.duoc.eventosgamer.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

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
}