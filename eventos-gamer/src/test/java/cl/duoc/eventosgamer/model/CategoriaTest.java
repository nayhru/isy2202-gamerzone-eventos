package cl.duoc.eventosgamer.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@DisplayName("Categoria: categorías de eventos")
class CategoriaTest {

    @ParameterizedTest(name = "{0} se muestra como \"{1}\"")
    @CsvSource({
            "ESPORTS, eSports",
            "LAN_PARTY, LAN Party",
            "CONVENCION, Convención",
            "RETRO, Retro gaming",
            "INDIE, Indie y desarrollo"
    })
    @DisplayName("Cada categoría tiene su etiqueta en español para la vista")
    void cadaCategoriaTieneSuEtiqueta(String nombre, String etiqueta) {
        // Arrange
        Categoria categoria = Categoria.valueOf(nombre);

        // Act
        String resultado = categoria.getEtiqueta();

        // Assert
        assertThat(resultado).isEqualTo(etiqueta);
    }

    @Test
    @DisplayName("Solo existen las cinco categorías definidas (lista cerrada)")
    void soloExistenLasCategoriasDefinidas() {
        // Arrange
        String valorInventado = "HACKING";

        // Act
        Categoria[] todas = Categoria.values();

        // Assert
        assertThat(todas).hasSize(5);
        assertThatThrownBy(() -> Categoria.valueOf(valorInventado)).isInstanceOf(IllegalArgumentException.class);
    }
}
