package cl.duoc.eventosgamer.api.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;

import cl.duoc.eventosgamer.api.model.Rol;
import cl.duoc.eventosgamer.api.model.Usuario;

@DataJpaTest(properties = "spring.datasource.url=jdbc:h2:mem:repositorios;MODE=MySQL;DB_CLOSE_DELAY=-1")
@DisplayName("UsuarioRepository: cuentas de usuario")
class UsuarioRepositoryTest {

    @Autowired
    private TestEntityManager em;

    @Autowired
    private UsuarioRepository repo;

    @Test
    @DisplayName("Busca por correo, verifica existencia y lista ordenado por correo")
    void buscaPorCorreoYLista() {
        // Arrange
        em.persist(new Usuario("zeta@correo.cl", "María José O'Ryan", "hash", Rol.USER));
        em.persist(new Usuario("alfa@correo.cl", "Nguyễn Văn An", "hash", Rol.USER));
        em.flush();
        em.clear();

        // Act
        boolean existe = repo.existsByEmail("zeta@correo.cl");
        List<String> correos = repo.findAllByOrderByEmailAsc().stream().map(Usuario::getEmail).toList();

        // Assert
        assertThat(existe).isTrue();
        assertThat(repo.existsByEmail("nadie@correo.cl")).isFalse();
        assertThat(repo.findByEmail("alfa@correo.cl")).get().extracting(Usuario::getNombre).isEqualTo("Nguyễn Văn An");
        assertThat(correos).isSorted().contains("alfa@correo.cl", "zeta@correo.cl");
    }

    @Test
    @DisplayName("countByRolAndActivoTrue cuenta solo administradores activos")
    void cuentaAdminsActivos() {
        // Arrange
        long antes = repo.countByRolAndActivoTrue(Rol.ADMIN);
        em.persist(new Usuario("admin-activo@correo.cl", "Admin Activo", "hash", Rol.ADMIN));
        Usuario inactivo = new Usuario("admin-inactivo@correo.cl", "Admin Inactivo", "hash", Rol.ADMIN);
        inactivo.setActivo(false);
        em.persist(inactivo);
        em.persist(new Usuario("usuario@correo.cl", "Usuario", "hash", Rol.USER));
        em.flush();

        // Act
        long despues = repo.countByRolAndActivoTrue(Rol.ADMIN);

        // Assert
        assertThat(despues - antes).isEqualTo(1);
    }
}
