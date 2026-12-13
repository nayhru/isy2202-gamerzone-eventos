package cl.duoc.eventosgamer.api.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

@DisplayName("Perfil: perfil gamer del usuario")
class PerfilTest {

    @Test
    @DisplayName("El perfil usa el id del usuario dueño como llave")
    void llaveEsElUsuario() {
        // Arrange - Act
        Perfil p = new Perfil(42L);

        // Assert
        assertThat(p.getUsuarioId()).isEqualTo(42L);
        assertThat(new Perfil().getUsuarioId()).isNull();
    }

    @Test
    @DisplayName("Los setters guardan gamertag, avatar y preferencias de notificación")
    void settersGuardanDatos() {
        // Arrange
        Perfil p = new Perfil(1L);

        // Act
        p.setGamertag("Shadow_99");
        p.setAvatar("dragon");
        p.setNotificarCorreo(true);
        p.setNotificarNuevosEventos(true);
        p.setNotificarRecordatorios(false);

        // Assert
        assertThat(p.getGamertag()).isEqualTo("Shadow_99");
        assertThat(p.getAvatar()).isEqualTo("dragon");
        assertThat(p.isNotificarCorreo()).isTrue();
        assertThat(p.isNotificarNuevosEventos()).isTrue();
        assertThat(p.isNotificarRecordatorios()).isFalse();
    }

    @Test
    @DisplayName("Los juegos se guardan separados por punto y coma y se recuperan como lista")
    void juegosIdaYVuelta() {
        // Arrange
        Perfil p = new Perfil(1L);

        // Act
        p.setJuegos(List.of("Valorant", "Counter-Strike 2", "Super Smash Bros. Ultimate"));

        // Assert
        assertThat(ReflectionTestUtils.getField(p, "juegos")).isEqualTo("Valorant;Counter-Strike 2;Super Smash Bros. Ultimate");
        assertThat(p.getJuegos()).containsExactly("Valorant", "Counter-Strike 2", "Super Smash Bros. Ultimate");
    }

    @Test
    @DisplayName("Sin juegos (nulo o vacío) se entrega una lista vacía y modificable")
    void sinJuegosListaVacia() {
        // Arrange
        Perfil nulo = new Perfil(1L);
        Perfil vacio = new Perfil(2L);
        vacio.setJuegos(List.of());

        // Act
        List<String> deNulo = nulo.getJuegos();
        List<String> deVacio = vacio.getJuegos();
        deVacio.add("Minecraft");

        // Assert
        assertThat(deNulo).isEmpty();
        assertThat(deVacio).containsExactly("Minecraft");
        assertThat(vacio.getJuegos()).isEmpty();
    }
}
