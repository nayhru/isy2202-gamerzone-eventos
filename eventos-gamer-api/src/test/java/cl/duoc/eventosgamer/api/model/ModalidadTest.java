package cl.duoc.eventosgamer.api.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Modalidad: presencial u online")
class ModalidadTest {

    @Test
    @DisplayName("Solo existen las modalidades PRESENCIAL y ONLINE")
    void soloDosModalidades() {
        // Arrange - Act
        Modalidad[] valores = Modalidad.values();

        // Assert
        assertThat(valores).containsExactly(Modalidad.PRESENCIAL, Modalidad.ONLINE);
    }

    @Test
    @DisplayName("valueOf distingue mayúsculas y rechaza valores fuera de la lista")
    void valueOfEsEstricto() {
        // Arrange - Act
        Modalidad online = Modalidad.valueOf("ONLINE");

        // Assert
        assertThat(online.name()).isEqualTo("ONLINE");
        assertThatThrownBy(() -> Modalidad.valueOf("online")).isInstanceOf(IllegalArgumentException.class);
    }
}
