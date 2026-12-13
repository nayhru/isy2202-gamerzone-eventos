package cl.duoc.eventosgamer.api.model;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Valoracion: estrellas de un usuario a un evento")
class ValoracionTest {

    @Test
    @DisplayName("Una valoración guarda las estrellas y se puede actualizar")
    void guardaYActualizaEstrellas() {
        // Arrange
        Valoracion v = new Valoracion(1L, 2L, 3);

        // Act
        v.setEstrellas(5);

        // Assert
        assertThat(v.getEstrellas()).isEqualTo(5);
        assertThat(new Valoracion().getEstrellas()).isZero();
    }

    @Test
    @DisplayName("La clave evento + usuario garantiza una sola valoración por persona y evento")
    void claveCompuesta() {
        // Arrange
        Valoracion.Clave a = new Valoracion.Clave(1L, 2L);
        Valoracion.Clave b = new Valoracion.Clave(1L, 2L);

        // Act - Assert
        assertThat(a).isEqualTo(b);
        assertThat(a.eventoId()).isEqualTo(1L);
        assertThat(a.usuarioId()).isEqualTo(2L);
        assertThat(a).isNotEqualTo(new Valoracion.Clave(1L, 3L));
    }
}
