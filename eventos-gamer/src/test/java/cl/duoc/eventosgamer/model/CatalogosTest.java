package cl.duoc.eventosgamer.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Catalogos: listas blancas de avatares y juegos")
class CatalogosTest {

    @Test
    @DisplayName("Los avatares mantienen su orden y su emoji")
    void avataresEnOrdenConSuEmoji() {
        // Arrange
        List<String> esperados = List.of("dragon", "robot", "ninja", "astronauta", "mago", "alien");

        // Act
        List<String> claves = List.copyOf(Catalogos.AVATARES.keySet());

        // Assert
        assertThat(claves).containsExactlyElementsOf(esperados);
        assertThat(Catalogos.AVATARES).containsEntry("dragon", "🐉").containsEntry("alien", "👾");
    }

    @Test
    @DisplayName("Los juegos para eventos son los del perfil más \"Varios\"")
    void juegosDeEventoIncluyenVarios() {
        // Arrange
        int juegosDelPerfil = Catalogos.JUEGOS.size();

        // Act
        List<String> juegosEvento = Catalogos.JUEGOS_EVENTO;

        // Assert
        assertThat(juegosDelPerfil).isEqualTo(12);
        assertThat(juegosEvento).hasSize(juegosDelPerfil + 1)
                .containsAll(Catalogos.JUEGOS)
                .endsWith("Varios");
    }

    @Test
    @DisplayName("Las listas de juegos no se pueden modificar en tiempo de ejecución")
    void listasDeJuegosSonInmutables() {
        // Arrange
        List<String> juegos = Catalogos.JUEGOS;
        List<String> juegosEvento = Catalogos.JUEGOS_EVENTO;

        // Act y Assert
        assertThatThrownBy(() -> juegos.add("Juego inyectado")).isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> juegosEvento.add("Juego inyectado")).isInstanceOf(UnsupportedOperationException.class);
    }
}
