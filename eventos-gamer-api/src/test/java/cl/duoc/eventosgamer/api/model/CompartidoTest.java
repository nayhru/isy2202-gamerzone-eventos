package cl.duoc.eventosgamer.api.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Compartido: registro de eventos compartidos")
class CompartidoTest {

    @Test
    @DisplayName("El constructor guarda evento, usuario, destino y mensaje")
    void constructorGuardaDatos() {
        // Arrange
        Usuario u = new Usuario("ana@correo.cl", "Ana", "hash", Rol.USER);

        // Act
        Compartido c = new Compartido(null, u, Compartido.Destino.WHATSAPP, "¡Vamos todos!");

        // Assert
        assertThat(c.getEvento()).isNull();
        assertThat(c.getUsuario()).isSameAs(u);
        assertThat(c.getDestino()).isEqualTo(Compartido.Destino.WHATSAPP);
        assertThat(c.getMensaje()).isEqualTo("¡Vamos todos!");
        assertThat(c.getCreado()).isNull();
        assertThat(new Compartido().getDestino()).isNull();
    }

    @Test
    @DisplayName("Los destinos forman una lista cerrada: no se acepta una red arbitraria")
    void destinosListaCerrada() {
        // Arrange - Act
        Compartido.Destino[] destinos = Compartido.Destino.values();

        // Assert
        assertThat(destinos).containsExactly(Compartido.Destino.SITIO, Compartido.Destino.X,
                Compartido.Destino.FACEBOOK, Compartido.Destino.WHATSAPP);
        assertThatThrownBy(() -> Compartido.Destino.valueOf("SITIO_MALICIOSO"))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
