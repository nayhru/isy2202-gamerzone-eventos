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
import cl.duoc.eventosgamer.api.model.Compartido;
import cl.duoc.eventosgamer.api.model.Evento;
import cl.duoc.eventosgamer.api.model.Modalidad;
import cl.duoc.eventosgamer.api.model.Rol;
import cl.duoc.eventosgamer.api.model.Usuario;

@DataJpaTest(properties = "spring.datasource.url=jdbc:h2:mem:repositorios;MODE=MySQL;DB_CLOSE_DELAY=-1")
@DisplayName("CompartidoRepository: eventos compartidos")
class CompartidoRepositoryTest {

    @Autowired
    private TestEntityManager em;

    @Autowired
    private CompartidoRepository repo;

    @Test
    @DisplayName("Cuenta todas las veces que se compartió un evento y lista solo lo compartido en el sitio")
    void cuentaYListaSoloSitio() {
        // Arrange
        Usuario u = em.persist(new Usuario("compartido@correo.cl", "Carla", "hash", Rol.USER));
        Evento e = em.persist(new Evento(new Evento.DatosEvento("Evento compartido", "Resumen compartido",
                "Descripción del evento compartido", Categoria.INDIE, "Minecraft", Modalidad.PRESENCIAL,
                LocalDate.now().plusDays(3), LocalTime.NOON, "Temuco", "Calle 1", null), u));
        em.persist(new Compartido(e, u, Compartido.Destino.SITIO, "¡Vengan!"));
        em.persist(new Compartido(e, u, Compartido.Destino.WHATSAPP, null));
        em.persist(new Compartido(e, u, Compartido.Destino.X, null));
        em.flush();
        em.clear();

        // Act
        long total = repo.countByEventoId(e.getId());
        List<Compartido> enSitio = repo.recientesEnElSitio(PageRequest.of(0, 50));

        // Assert
        assertThat(total).isEqualTo(3);
        assertThat(enSitio).isNotEmpty().allMatch(c -> c.getDestino() == Compartido.Destino.SITIO);
        assertThat(enSitio).anyMatch(c -> "¡Vengan!".equals(c.getMensaje())
                && "Carla".equals(c.getUsuario().getNombre()) && "Evento compartido".equals(c.getEvento().getNombre()));
    }
}
