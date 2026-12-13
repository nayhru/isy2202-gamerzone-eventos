package cl.duoc.eventosgamer.api.model;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("EventoVideo: video de YouTube asociado a un evento")
class EventoVideoTest {

    @Test
    @DisplayName("Solo guarda el identificador del video y su título")
    void guardaIdYTitulo() {
        // Arrange - Act
        EventoVideo v = new EventoVideo(null, "dQw4w9WgXcQ", "Tráiler del torneo", null);

        // Assert
        assertThat(v.getId()).isNull();
        assertThat(v.getYoutubeId()).isEqualTo("dQw4w9WgXcQ").hasSize(11);
        assertThat(v.getTitulo()).isEqualTo("Tráiler del torneo");
        assertThat(new EventoVideo().getYoutubeId()).isNull();
    }
}
