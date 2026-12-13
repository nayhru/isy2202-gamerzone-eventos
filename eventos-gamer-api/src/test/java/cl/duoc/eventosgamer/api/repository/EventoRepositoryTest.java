package cl.duoc.eventosgamer.api.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;

import cl.duoc.eventosgamer.api.model.Categoria;
import cl.duoc.eventosgamer.api.model.Evento;
import cl.duoc.eventosgamer.api.model.Modalidad;

@DataJpaTest(properties = "spring.datasource.url=jdbc:h2:mem:repositorios;MODE=MySQL;DB_CLOSE_DELAY=-1")
@DisplayName("EventoRepository: búsqueda parametrizada de eventos")
class EventoRepositoryTest {

    @Autowired
    private TestEntityManager em;

    @Autowired
    private EventoRepository repo;

    private Evento torneo;
    private Evento lan;

    @BeforeEach
    void preparar() {
        torneo = em.persist(new Evento(new Evento.DatosEvento("Copa Valorant Ñuñoa", "Resumen copa",
                "Descripción de la copa", Categoria.ESPORTS, "Valorant", Modalidad.ONLINE,
                LocalDate.now().plusDays(2), LocalTime.NOON, "Ñuñoa", null, "https://twitch.tv/copa"), null));
        lan = em.persist(new Evento(new Evento.DatosEvento("LAN Puerto Montt", "Resumen LAN",
                "Descripción de la LAN", Categoria.LAN_PARTY, "Dota 2", Modalidad.PRESENCIAL,
                LocalDate.now().plusDays(20), LocalTime.NOON, "Puerto Montt", "Calle 2", null), null));
        em.flush();
    }

    @Test
    @DisplayName("buscar filtra por nombre sin distinguir mayúsculas y combina filtros")
    void buscarConFiltros() {
        // Arrange
        String nombre = "copa VALORANT";

        // Act
        List<Evento> porNombre = repo.buscar(nombre, null, null, null, null, null);
        List<Evento> porVarios = repo.buscar(null, Categoria.LAN_PARTY, "Dota 2", "Puerto Montt",
                Modalidad.PRESENCIAL, LocalDate.now());

        // Assert
        assertThat(porNombre).containsExactly(torneo);
        assertThat(porVarios).containsExactly(lan);
    }

    @Test
    @DisplayName("buscar trata un intento de inyección SQL como texto literal")
    void buscarConInyeccionNoAlteraLaConsulta() {
        // Arrange
        String ataque = "' OR '1'='1";

        // Act
        List<Evento> resultado = repo.buscar(ataque, null, null, null, null, null);

        // Assert
        assertThat(resultado).isEmpty();
    }

    @Test
    @DisplayName("Las listas para filtros entregan ciudades y juegos sin repetir y ordenados")
    void ciudadesYJuegos() {
        // Arrange - Act
        List<String> ciudades = repo.ciudades();
        List<String> juegos = repo.juegos();
        List<Evento> proximos = repo.findTop4ByFechaGreaterThanEqualOrderByFechaAsc(LocalDate.now());
        List<Evento> populares = repo.findTop4ByOrderByPopularidadDesc();

        // Assert
        assertThat(ciudades).contains("Puerto Montt", "Ñuñoa").doesNotHaveDuplicates().isSorted();
        assertThat(juegos).contains("Dota 2", "Valorant").doesNotHaveDuplicates().isSorted();
        assertThat(proximos).hasSizeLessThanOrEqualTo(4).contains(torneo);
        assertThat(populares).hasSizeLessThanOrEqualTo(4);
    }
}
