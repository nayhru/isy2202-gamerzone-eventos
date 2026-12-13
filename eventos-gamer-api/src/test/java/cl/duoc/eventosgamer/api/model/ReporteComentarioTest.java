package cl.duoc.eventosgamer.api.model;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("ReporteComentario: reporte de un comentario por un usuario")
class ReporteComentarioTest {

    @Test
    @DisplayName("El reporte guarda la clave compuesta comentario + usuario")
    void guardaClaveCompuesta() {
        // Arrange - Act
        ReporteComentario r = new ReporteComentario(10L, 3L);

        // Assert
        assertThat(r.getId().comentarioId()).isEqualTo(10L);
        assertThat(r.getId().usuarioId()).isEqualTo(3L);
        assertThat(new ReporteComentario().getId()).isNull();
    }

    @Test
    @DisplayName("Dos reportes de la misma persona al mismo comentario tienen la misma clave (no se duplican)")
    void mismaPersonaMismaClave() {
        // Arrange
        ReporteComentario primero = new ReporteComentario(10L, 3L);
        ReporteComentario segundo = new ReporteComentario(10L, 3L);
        ReporteComentario otraPersona = new ReporteComentario(10L, 4L);

        // Act - Assert: la igualdad de la clave es lo que impide que alguien oculte un comentario reportándolo solo
        assertThat(primero.getId()).isEqualTo(segundo.getId()).hasSameHashCodeAs(segundo.getId());
        assertThat(primero.getId()).isNotEqualTo(otraPersona.getId());
    }
}
