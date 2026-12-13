package cl.duoc.eventosgamer.api.repository;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;

import cl.duoc.eventosgamer.api.model.Valoracion;

@DataJpaTest(properties = "spring.datasource.url=jdbc:h2:mem:repositorios;MODE=MySQL;DB_CLOSE_DELAY=-1")
@DisplayName("ValoracionRepository: promedio y total de estrellas")
class ValoracionRepositoryTest {

    @Autowired
    private TestEntityManager em;

    @Autowired
    private ValoracionRepository repo;

    @Test
    @DisplayName("Calcula el promedio y el total de valoraciones de un evento")
    void promedioYTotal() {
        // Arrange
        repo.save(new Valoracion(700L, 1L, 5));
        repo.save(new Valoracion(700L, 2L, 4));
        repo.save(new Valoracion(701L, 1L, 1));
        em.flush();
        em.clear();

        // Act
        Double promedio = repo.promedio(700L);
        long total = repo.total(700L);

        // Assert
        assertThat(promedio).isEqualTo(4.5);
        assertThat(total).isEqualTo(2);
        assertThat(repo.findById(new Valoracion.Clave(700L, 1L))).get()
                .extracting(Valoracion::getEstrellas).isEqualTo(5);
    }

    @Test
    @DisplayName("Un evento sin valoraciones tiene promedio nulo y total cero")
    void sinValoraciones() {
        // Arrange
        long evento = 799L;

        // Act
        Double promedio = repo.promedio(evento);
        long total = repo.total(evento);

        // Assert
        assertThat(promedio).isNull();
        assertThat(total).isZero();
    }
}
