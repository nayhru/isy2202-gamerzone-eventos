package cl.duoc.eventosgamer.api.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("SeccionPublicidad: secciones del sitio donde se muestra la publicidad")
class SeccionPublicidadTest {

    @Test
    @DisplayName("Solo existen las secciones INICIO, BUSQUEDA y DETALLE_EVENTO")
    void soloTresSecciones() {
        // Arrange - Act
        SeccionPublicidad[] secciones = SeccionPublicidad.values();

        // Assert
        assertThat(secciones).containsExactly(SeccionPublicidad.INICIO, SeccionPublicidad.BUSQUEDA,
                SeccionPublicidad.DETALLE_EVENTO);
    }

    @Test
    @DisplayName("valueOf rechaza secciones inventadas o escritas en minúsculas")
    void valueOfEsEstricto() {
        // Arrange - Act
        SeccionPublicidad detalle = SeccionPublicidad.valueOf("DETALLE_EVENTO");

        // Assert
        assertThat(detalle).isEqualTo(SeccionPublicidad.DETALLE_EVENTO);
        assertThatThrownBy(() -> SeccionPublicidad.valueOf("inicio")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> SeccionPublicidad.valueOf("ADMIN")).isInstanceOf(IllegalArgumentException.class);
    }
}
