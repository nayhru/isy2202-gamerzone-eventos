package cl.duoc.eventosgamer.api.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;

import cl.duoc.eventosgamer.api.model.Perfil;

@DataJpaTest(properties = "spring.datasource.url=jdbc:h2:mem:repositorios;MODE=MySQL;DB_CLOSE_DELAY=-1")
@DisplayName("PerfilRepository: perfiles gamer")
class PerfilRepositoryTest {

    @Autowired
    private TestEntityManager em;

    @Autowired
    private PerfilRepository repo;

    @Test
    @DisplayName("El gamertag se considera ocupado sin importar mayúsculas, salvo para su propio dueño")
    void gamertagOcupadoIgnorandoMayusculas() {
        // Arrange
        Perfil p = new Perfil(900L);
        p.setGamertag("Shadow_99");
        p.setAvatar("ninja");
        p.setJuegos(List.of("Valorant"));
        em.persist(p);
        em.flush();
        em.clear();

        // Act
        boolean ocupadoParaOtro = repo.existsByGamertagIgnoreCaseAndUsuarioIdNot("SHADOW_99", 901L);
        boolean ocupadoParaDueno = repo.existsByGamertagIgnoreCaseAndUsuarioIdNot("shadow_99", 900L);

        // Assert
        assertThat(ocupadoParaOtro).isTrue();
        assertThat(ocupadoParaDueno).isFalse();
        assertThat(repo.findById(900L)).get().extracting(Perfil::getJuegos).isEqualTo(List.of("Valorant"));
    }
}
