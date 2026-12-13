package cl.duoc.eventosgamer.api.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;

import cl.duoc.eventosgamer.api.model.Categoria;
import cl.duoc.eventosgamer.api.model.Evento;
import cl.duoc.eventosgamer.api.model.EventoVideo;
import cl.duoc.eventosgamer.api.model.Modalidad;
import cl.duoc.eventosgamer.api.model.Rol;
import cl.duoc.eventosgamer.api.model.Usuario;

@DataJpaTest(properties = "spring.datasource.url=jdbc:h2:mem:repositorios;MODE=MySQL;DB_CLOSE_DELAY=-1")
@DisplayName("VideoRepository: videos de eventos")
class VideoRepositoryTest {

    @Autowired
    private TestEntityManager em;

    @Autowired
    private VideoRepository repo;

    @Test
    @DisplayName("Lista los videos del evento en orden de creación y los cuenta")
    void listaYCuenta() {
        // Arrange
        Usuario u = em.persist(new Usuario("videos@correo.cl", "Valentina", "hash", Rol.USER));
        Evento e = em.persist(new Evento(new Evento.DatosEvento("Evento con videos", "Resumen videos",
                "Descripción del evento con videos", Categoria.ESPORTS, "Fortnite", Modalidad.ONLINE,
                LocalDate.now().plusDays(1), LocalTime.NOON, "Santiago", null, "https://twitch.tv/v"), u));
        em.persist(new EventoVideo(e, "dQw4w9WgXcQ", "Primero", u));
        em.persist(new EventoVideo(e, "abcdefghijk", "Segundo", u));
        em.flush();
        em.clear();

        // Act
        List<EventoVideo> videos = repo.findByEventoIdOrderByIdAsc(e.getId());
        long total = repo.countByEventoId(e.getId());

        // Assert
        assertThat(videos).extracting(EventoVideo::getTitulo).containsExactly("Primero", "Segundo");
        assertThat(total).isEqualTo(2);
    }
}
