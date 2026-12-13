package cl.duoc.eventosgamer.api.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.LocalTime;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Comentario: entidad con moderación y reportes")
class ComentarioTest {

    private static Evento evento() {
        return new Evento(new Evento.DatosEvento("Torneo de prueba", "Resumen del torneo", "Descripción larga del torneo",
                Categoria.ESPORTS, "Valorant", Modalidad.ONLINE, LocalDate.now(), LocalTime.NOON, "Santiago", null,
                "https://twitch.tv/gamerzone"), null);
    }

    @Test
    @DisplayName("Un comentario nuevo queda publicado, sin motivo y con cero reportes")
    void comentarioNuevoPublicado() {
        // Arrange
        Evento e = evento();
        Usuario u = new Usuario("ana@correo.cl", "Ana", "hash", Rol.USER);

        // Act
        Comentario c = new Comentario(e, u, "¡Buen torneo!");

        // Assert
        assertThat(c.getId()).isNull();
        assertThat(c.getEvento()).isSameAs(e);
        assertThat(c.getUsuario()).isSameAs(u);
        assertThat(c.getTexto()).isEqualTo("¡Buen torneo!");
        assertThat(c.getCreado()).isNull();
        assertThat(c.getEstado()).isEqualTo(Comentario.Estado.PUBLICADO);
        assertThat(c.getMotivoModeracion()).isNull();
        assertThat(c.getReportes()).isZero();
    }

    @Test
    @DisplayName("sumarReporte incrementa el contador de reportes de uno en uno")
    void sumarReporteIncrementa() {
        // Arrange
        Comentario c = new Comentario(evento(), null, "texto");

        // Act
        c.sumarReporte();
        c.sumarReporte();

        // Assert
        assertThat(c.getReportes()).isEqualTo(2);
    }

    @Test
    @DisplayName("moderar oculta el comentario con un motivo y no borra su texto")
    void moderarOcultaSinBorrar() {
        // Arrange
        Comentario c = new Comentario(evento(), null, "texto original");

        // Act
        c.moderar(Comentario.Estado.OCULTO, "Lenguaje ofensivo");

        // Assert
        assertThat(c.getEstado()).isEqualTo(Comentario.Estado.OCULTO);
        assertThat(c.getMotivoModeracion()).isEqualTo("Lenguaje ofensivo");
        assertThat(c.getTexto()).isEqualTo("texto original");
    }

    @Test
    @DisplayName("El estado de moderación solo puede ser PUBLICADO u OCULTO")
    void estadosPosibles() {
        // Arrange - Act
        Comentario.Estado[] estados = Comentario.Estado.values();

        // Assert
        assertThat(estados).containsExactly(Comentario.Estado.PUBLICADO, Comentario.Estado.OCULTO);
        assertThat(Comentario.Estado.valueOf("OCULTO")).isEqualTo(Comentario.Estado.OCULTO);
        assertThat(new Comentario().getEstado()).isEqualTo(Comentario.Estado.PUBLICADO);
    }
}
