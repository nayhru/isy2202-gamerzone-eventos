package cl.duoc.eventosgamer.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Modalidad: presencial u online")
class ModalidadTest {

    @Test
    @DisplayName("Las modalidades tienen etiquetas legibles")
    void lasModalidadesTienenEtiqueta() {
        // Arrange
        Modalidad presencial = Modalidad.PRESENCIAL;
        Modalidad online = Modalidad.ONLINE;

        // Act
        String etiquetaPresencial = presencial.getEtiqueta();
        String etiquetaOnline = online.getEtiqueta();

        // Assert
        assertThat(etiquetaPresencial).isEqualTo("Presencial");
        assertThat(etiquetaOnline).isEqualTo("Online");
    }

    @Test
    @DisplayName("Un valor fuera de la lista no se convierte en modalidad")
    void valorFueraDeLaListaEsRechazado() {
        // Arrange
        String valor = "HIBRIDA";

        // Act y Assert
        assertThat(Modalidad.values()).containsExactly(Modalidad.PRESENCIAL, Modalidad.ONLINE);
        assertThatThrownBy(() -> Modalidad.valueOf(valor)).isInstanceOf(IllegalArgumentException.class);
    }
}
