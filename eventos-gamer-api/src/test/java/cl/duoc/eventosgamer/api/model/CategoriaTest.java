package cl.duoc.eventosgamer.api.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Categoria: categorías de los eventos")
class CategoriaTest {

    @Test
    @DisplayName("Contiene las cinco categorías en el orden definido")
    void contieneLasCincoCategorias() {
        // Arrange - Act
        Categoria[] valores = Categoria.values();

        // Assert
        assertThat(valores).containsExactly(Categoria.ESPORTS, Categoria.LAN_PARTY, Categoria.CONVENCION,
                Categoria.RETRO, Categoria.INDIE);
    }

    @Test
    @DisplayName("valueOf convierte el texto de la API en la categoría y rechaza valores desconocidos")
    void valueOfConvierteYRechaza() {
        // Arrange
        String texto = "LAN_PARTY";

        // Act
        Categoria categoria = Categoria.valueOf(texto);

        // Assert
        assertThat(categoria).isEqualTo(Categoria.LAN_PARTY);
        assertThatThrownBy(() -> Categoria.valueOf("CASINO")).isInstanceOf(IllegalArgumentException.class);
    }
}
