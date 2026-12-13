package cl.duoc.eventosgamer.api.repository;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;

import cl.duoc.eventosgamer.api.model.ReporteComentario;

@DataJpaTest(properties = "spring.datasource.url=jdbc:h2:mem:repositorios;MODE=MySQL;DB_CLOSE_DELAY=-1")
@DisplayName("ReporteComentarioRepository: un reporte por persona y comentario")
class ReporteComentarioRepositoryTest {

    @Autowired
    private TestEntityManager em;

    @Autowired
    private ReporteComentarioRepository repo;

    @Test
    @DisplayName("existsById detecta que la misma persona ya reportó el comentario")
    void detectaReporteRepetido() {
        // Arrange
        repo.save(new ReporteComentario(50L, 7L));
        em.flush();
        em.clear();

        // Act
        boolean mismaPersona = repo.existsById(new ReporteComentario.Clave(50L, 7L));
        boolean otraPersona = repo.existsById(new ReporteComentario.Clave(50L, 8L));

        // Assert
        assertThat(mismaPersona).isTrue();
        assertThat(otraPersona).isFalse();
        assertThat(repo.findById(new ReporteComentario.Clave(50L, 7L))).get()
                .extracting(r -> r.getId().usuarioId()).isEqualTo(7L);
    }
}
