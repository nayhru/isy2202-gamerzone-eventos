package cl.duoc.eventosgamer.api.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import cl.duoc.eventosgamer.api.dto.Dtos.ErrorDto;
import jakarta.validation.ConstraintViolationException;

@DisplayName("ManejadorErrores: respuestas de error uniformes y sin detalles internos")
class ManejadorErroresTest {

    private final ManejadorErrores manejador = new ManejadorErrores();

    @Test
    @DisplayName("ResponseStatusException conserva su estado y su motivo")
    void estadoConMotivo() {
        // Arrange
        ResponseStatusException e = new ResponseStatusException(HttpStatus.CONFLICT, "Ya existe una cuenta con ese correo");

        // Act
        ResponseEntity<ErrorDto> resp = manejador.estado(e);

        // Assert
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(resp.getBody().status()).isEqualTo(409);
        assertThat(resp.getBody().mensaje()).isEqualTo("Ya existe una cuenta con ese correo");
    }

    @Test
    @DisplayName("ResponseStatusException sin motivo usa la frase estándar del estado")
    void estadoSinMotivo() {
        // Arrange
        ResponseStatusException e = new ResponseStatusException(HttpStatus.NOT_FOUND);

        // Act
        ResponseEntity<ErrorDto> resp = manejador.estado(e);

        // Assert
        assertThat(resp.getBody().mensaje()).isEqualTo("Not Found");
        assertThat(resp.getBody().error()).isEqualTo("Not Found");
    }

    @Test
    @DisplayName("Una entrada inválida responde 400 con mensaje genérico")
    void entradaInvalida() {
        // Arrange
        ConstraintViolationException e = new ConstraintViolationException("detalle interno", null);

        // Act
        ResponseEntity<ErrorDto> resp = manejador.entradaInvalida(e);

        // Assert
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(resp.getBody().mensaje()).isEqualTo("Datos de entrada inválidos").doesNotContain("detalle interno");
    }

    @Test
    @DisplayName("Un archivo demasiado grande responde 413 y un multipart mal formado 400")
    void archivoInvalido() {
        // Arrange
        MaxUploadSizeExceededException grande = new MaxUploadSizeExceededException(2 * 1024 * 1024);
        MultipartException malFormado = new MultipartException("mal formado");

        // Act
        ResponseEntity<ErrorDto> r413 = manejador.archivoInvalido(grande);
        ResponseEntity<ErrorDto> r400 = manejador.archivoInvalido(malFormado);

        // Assert
        assertThat(r413.getStatusCode()).isEqualTo(HttpStatus.PAYLOAD_TOO_LARGE);
        assertThat(r413.getBody().mensaje()).contains("tamaño máximo");
        assertThat(r400.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    @DisplayName("Un recurso inexistente responde 404")
    void noEncontrado() {
        // Arrange
        NoResourceFoundException e = mock(NoResourceFoundException.class);

        // Act
        ResponseEntity<ErrorDto> resp = manejador.noEncontrado(e);

        // Assert
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(resp.getBody().mensaje()).isEqualTo("Recurso no encontrado");
    }

    @Test
    @DisplayName("Un error inesperado responde 500 sin exponer la clase, la traza ni el mensaje interno")
    void inesperadoNoExponeDetalles() {
        // Arrange
        RuntimeException e = new IllegalStateException("SQL: SELECT * FROM usuario WHERE password_hash");

        // Act
        ResponseEntity<ErrorDto> resp = manejador.inesperado(e);

        // Assert
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(resp.getBody().mensaje()).isEqualTo("Ocurrió un error inesperado");
        assertThat(resp.getBody().toString()).doesNotContain("SQL", "IllegalStateException", "password_hash");
    }
}
