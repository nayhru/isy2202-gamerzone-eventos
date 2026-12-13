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
import cl.duoc.eventosgamer.api.model.EventoFoto;
import cl.duoc.eventosgamer.api.model.Modalidad;
import cl.duoc.eventosgamer.api.model.Rol;
import cl.duoc.eventosgamer.api.model.Usuario;

@DataJpaTest(properties = "spring.datasource.url=jdbc:h2:mem:repositorios;MODE=MySQL;DB_CLOSE_DELAY=-1")
@DisplayName("FotoRepository: fotos de eventos")
class FotoRepositoryTest {

    @Autowired
    private TestEntityManager em;

    @Autowired
    private FotoRepository repo;

    @Test
    @DisplayName("listar entrega la vista liviana, cuenta las fotos y busca una foto solo dentro de su evento")
    void listarContarYBuscarPorEvento() {
        // Arrange
        Usuario u = em.persist(new Usuario("fotos@correo.cl", "Fernanda", "hash", Rol.USER));
        Evento e = em.persist(new Evento(new Evento.DatosEvento("Evento con fotos", "Resumen fotos",
                "Descripción del evento con fotos", Categoria.CONVENCION, "Minecraft", Modalidad.PRESENCIAL,
                LocalDate.now().plusDays(1), LocalTime.NOON, "Concepción", "Calle 3", null), u));
        Evento otro = em.persist(new Evento(new Evento.DatosEvento("Otro evento", "Resumen otro",
                "Descripción del otro evento", Categoria.RETRO, "Tekken 8", Modalidad.PRESENCIAL,
                LocalDate.now().plusDays(1), LocalTime.NOON, "Arica", "Calle 4", null), u));
        EventoFoto foto = em.persist(new EventoFoto(e, "image/png", new byte[] {1, 2}, "Escenario", u));
        em.flush();
        em.clear();

        // Act
        List<FotoRepository.FotoInfo> lista = repo.listar(e.getId());
        long total = repo.countByEventoId(e.getId());

        // Assert
        assertThat(lista).hasSize(1);
        assertThat(lista.get(0).getId()).isEqualTo(foto.getId());
        assertThat(lista.get(0).getDescripcion()).isEqualTo("Escenario");
        assertThat(total).isEqualTo(1);
        assertThat(repo.findByIdAndEventoId(foto.getId(), e.getId())).isPresent()
                .get().extracting(EventoFoto::getTipo).isEqualTo("image/png");
        // Control de acceso por objeto: la foto no se obtiene a través de otro evento
        assertThat(repo.findByIdAndEventoId(foto.getId(), otro.getId())).isEmpty();
    }
}
