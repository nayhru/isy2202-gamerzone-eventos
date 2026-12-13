package cl.duoc.eventosgamer.api.model;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("EventoFoto: foto validada de un evento")
class EventoFotoTest {

    @Test
    @DisplayName("El constructor guarda los datos y el tamaño máximo es 2 MB")
    void constructorGuardaDatos() {
        // Arrange
        Usuario autor = new Usuario("ana@correo.cl", "Ana", "hash", Rol.USER);
        byte[] bytes = {1, 2, 3};

        // Act
        EventoFoto foto = new EventoFoto(null, "image/png", bytes, "Podio final", autor);

        // Assert
        assertThat(foto.getId()).isNull();
        assertThat(foto.getEvento()).isNull();
        assertThat(foto.getTipo()).isEqualTo("image/png");
        assertThat(foto.getDescripcion()).isEqualTo("Podio final");
        assertThat(foto.getContenido()).containsExactly(1, 2, 3);
        assertThat(EventoFoto.TAMANO_MAXIMO).isEqualTo(2 * 1024 * 1024);
        assertThat(new EventoFoto().getTipo()).isNull();
    }

    @Test
    @DisplayName("El contenido se copia al entrar y al salir: nadie puede alterar la imagen guardada")
    void copiaDefensivaDelContenido() {
        // Arrange
        byte[] original = {10, 20, 30};
        EventoFoto foto = new EventoFoto(null, "image/jpeg", original, "Foto", null);

        // Act
        original[0] = 99;
        byte[] leido = foto.getContenido();
        leido[1] = 99;

        // Assert
        assertThat(foto.getContenido()).containsExactly(10, 20, 30);
    }
}
