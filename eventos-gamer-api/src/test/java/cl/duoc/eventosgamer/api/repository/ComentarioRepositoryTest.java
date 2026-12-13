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
import org.springframework.data.domain.PageRequest;

import cl.duoc.eventosgamer.api.model.Categoria;
import cl.duoc.eventosgamer.api.model.Comentario;
import cl.duoc.eventosgamer.api.model.Evento;
import cl.duoc.eventosgamer.api.model.Modalidad;
import cl.duoc.eventosgamer.api.model.Rol;
import cl.duoc.eventosgamer.api.model.Usuario;

@DataJpaTest(properties = "spring.datasource.url=jdbc:h2:mem:repositorios;MODE=MySQL;DB_CLOSE_DELAY=-1")
@DisplayName("ComentarioRepository: consultas de comentarios y moderación")
class ComentarioRepositoryTest {

    @Autowired
    private TestEntityManager em;

    @Autowired
    private ComentarioRepository repo;

    private Evento evento(Usuario autor) {
        return em.persist(new Evento(new Evento.DatosEvento("Torneo repositorio", "Resumen del torneo",
                "Descripción del torneo de prueba", Categoria.ESPORTS, "Valorant", Modalidad.ONLINE,
                LocalDate.now().plusDays(5), LocalTime.NOON, "Santiago", null, "https://twitch.tv/x"), autor));
    }

    @Test
    @DisplayName("listar entrega solo los comentarios publicados del evento pedido, del más nuevo al más antiguo")
    void listarSoloPublicadosDelEvento() {
        // Arrange
        Usuario u = em.persist(new Usuario("coment1@correo.cl", "Ana", "hash", Rol.USER));
        Evento e = evento(u);
        Evento otro = evento(u);
        Comentario primero = em.persist(new Comentario(e, u, "Primer comentario"));
        Comentario segundo = em.persist(new Comentario(e, u, "Segundo comentario"));
        Comentario oculto = new Comentario(e, u, "Comentario oculto");
        oculto.moderar(Comentario.Estado.OCULTO, "Lenguaje ofensivo");
        em.persist(oculto);
        em.persist(new Comentario(otro, u, "De otro evento"));
        em.flush();
        em.clear();

        // Act
        List<Comentario> lista = repo.listar(e.getId(), PageRequest.of(0, 10));

        // Assert
        assertThat(lista).extracting(Comentario::getId).containsExactly(segundo.getId(), primero.getId());
        assertThat(lista.get(0).getUsuario().getNombre()).isEqualTo("Ana");
        assertThat(lista.get(0).getCreado()).isNotNull();
    }

    @Test
    @DisplayName("paraModerar muestra primero los ocultos y luego los publicados más reportados")
    void paraModerarIncluyeTodos() {
        // Arrange
        Usuario u = em.persist(new Usuario("coment2@correo.cl", "Beto", "hash", Rol.USER));
        Evento e = evento(u);
        Comentario sinReportes = em.persist(new Comentario(e, u, "Sin reportes"));
        Comentario reportado = new Comentario(e, u, "Reportado dos veces");
        reportado.sumarReporte();
        reportado.sumarReporte();
        em.persist(reportado);
        Comentario oculto = new Comentario(e, u, "Oculto");
        oculto.moderar(Comentario.Estado.OCULTO, "Motivo");
        em.persist(oculto);
        em.flush();
        em.clear();

        // Act
        List<Long> ids = repo.paraModerar(PageRequest.of(0, 100)).stream().map(Comentario::getId).toList();

        // Assert
        assertThat(ids).contains(sinReportes.getId(), reportado.getId(), oculto.getId());
        assertThat(ids.indexOf(reportado.getId())).isLessThan(ids.indexOf(sinReportes.getId()));
        // Regresión: antes el orden alfabético del estado dejaba los ocultos al final del panel.
        assertThat(ids.indexOf(oculto.getId())).isLessThan(ids.indexOf(reportado.getId()));
    }
}
