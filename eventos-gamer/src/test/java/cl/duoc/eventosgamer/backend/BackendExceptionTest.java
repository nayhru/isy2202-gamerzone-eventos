package cl.duoc.eventosgamer.backend;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

@DisplayName("BackendException: errores de la API con su código HTTP")
class BackendExceptionTest {

    @Test
    @DisplayName("Conserva el código HTTP y el mensaje para el usuario")
    void conservaStatusYMensaje() {
        // Arrange
        int status = 409;
        String mensaje = "El dato ya existe";

        // Act
        BackendException e = new BackendException(status, mensaje);

        // Assert
        assertThat(e.getStatus()).isEqualTo(409);
        assertThat(e.getMessage()).isEqualTo(mensaje);
        assertThat(e).isInstanceOf(RuntimeException.class);
    }

    @Test
    @DisplayName("Un 401 indica sesión no autorizada o expirada")
    void status401EsNoAutorizado() {
        // Arrange
        BackendException e = new BackendException(401, "Credenciales inválidas o sesión expirada");

        // Act
        boolean noAutorizado = e.noAutorizado();

        // Assert
        assertThat(noAutorizado).isTrue();
    }

    @ParameterizedTest(name = "HTTP {0} no es \"no autorizado\"")
    @ValueSource(ints = {400, 403, 404, 429, 500, 503})
    @DisplayName("Otros códigos no se tratan como sesión expirada")
    void otrosCodigosNoSonNoAutorizado(int status) {
        // Arrange
        BackendException e = new BackendException(status, "x");

        // Act
        boolean noAutorizado = e.noAutorizado();

        // Assert
        assertThat(noAutorizado).isFalse();
    }
}
