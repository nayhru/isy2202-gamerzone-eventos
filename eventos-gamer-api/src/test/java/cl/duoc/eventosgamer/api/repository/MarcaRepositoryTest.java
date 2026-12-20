package cl.duoc.eventosgamer.api.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;

import cl.duoc.eventosgamer.api.model.Marca;
import cl.duoc.eventosgamer.api.model.Rol;
import cl.duoc.eventosgamer.api.model.SeccionPublicidad;
import cl.duoc.eventosgamer.api.model.Usuario;

@DataJpaTest(properties = "spring.datasource.url=jdbc:h2:mem:repositorios;MODE=MySQL;DB_CLOSE_DELAY=-1")
@DisplayName("MarcaRepository: marcas de empresas y publicidad visible")
class MarcaRepositoryTest {

    @Autowired
    private TestEntityManager em;

    @Autowired
    private MarcaRepository repo;

    private Usuario hyperx;
    private Usuario logitech;
    private Usuario desactivada;

    @BeforeEach
    void preparar() {
        hyperx = em.persist(new Usuario("marcas@hyperx.cl", "HyperX Chile", "hash", Rol.EMPRESA));
        logitech = em.persist(new Usuario("marcas@logitech.cl", "Logitech Chile", "hash", Rol.EMPRESA));
        desactivada = new Usuario("marcas@cerrada.cl", "Empresa Cerrada", "hash", Rol.EMPRESA);
        desactivada.setActivo(false);
        em.persist(desactivada);
    }

    private Marca marca(Usuario empresa, String nombre, boolean activa, List<SeccionPublicidad> secciones, List<Long> eventos) {
        Marca m = new Marca(empresa);
        m.setNombre(nombre);
        m.setMensaje("Mensaje publicitario de " + nombre);
        m.setActiva(activa);
        m.getSecciones().addAll(secciones);
        m.getEventos().addAll(eventos);
        return em.persist(m);
    }

    private void sincronizar() {
        em.flush();
        em.clear();
    }

    private static List<String> nombres(List<Marca> marcas) {
        return marcas.stream().map(Marca::getNombre).toList();
    }

    @Test
    @DisplayName("Una empresa ve solo sus marcas, ordenadas por nombre")
    void marcasDeLaEmpresa() {
        // Arrange
        marca(hyperx, "Zeta Gaming", true, List.of(), List.of());
        marca(hyperx, "Alfa Audio", false, List.of(), List.of());
        marca(logitech, "Logitech G", true, List.of(), List.of());
        sincronizar();

        // Act
        List<Marca> mias = repo.findByEmpresaEmailOrderByNombreAsc("marcas@hyperx.cl");

        // Assert
        assertThat(nombres(mias)).containsExactly("Alfa Audio", "Zeta Gaming");
        assertThat(repo.findByEmpresaEmailOrderByNombreAsc("nadie@correo.cl")).isEmpty();
    }

    @Test
    @DisplayName("Buscar por id y empresa no encuentra la marca de otra empresa (sin IDOR)")
    void buscarPorIdYEmpresa() {
        // Arrange
        Long id = marca(hyperx, "HyperX", true, List.of(), List.of()).getId();
        sincronizar();

        // Act
        boolean propia = repo.findByIdAndEmpresaEmail(id, "marcas@hyperx.cl").isPresent();
        boolean ajena = repo.findByIdAndEmpresaEmail(id, "marcas@logitech.cl").isPresent();

        // Assert
        assertThat(propia).isTrue();
        assertThat(ajena).isFalse();
    }

    @Test
    @DisplayName("La publicidad de una sección muestra solo marcas activas de empresas activas, sin repetir y por nombre")
    void activasEnSeccion() {
        // Arrange
        marca(logitech, "Logitech G", true, List.of(SeccionPublicidad.INICIO, SeccionPublicidad.BUSQUEDA), List.of());
        marca(hyperx, "HyperX", true, List.of(SeccionPublicidad.INICIO), List.of());
        marca(hyperx, "HyperX Pausada", false, List.of(SeccionPublicidad.INICIO), List.of());
        marca(desactivada, "Marca de Empresa Cerrada", true, List.of(SeccionPublicidad.INICIO), List.of());
        marca(logitech, "Solo Búsqueda", true, List.of(SeccionPublicidad.BUSQUEDA), List.of());
        sincronizar();

        // Act
        List<Marca> inicio = repo.activasEnSeccion(SeccionPublicidad.INICIO);
        List<Marca> busqueda = repo.activasEnSeccion(SeccionPublicidad.BUSQUEDA);
        List<Marca> detalle = repo.activasEnSeccion(SeccionPublicidad.DETALLE_EVENTO);

        // Assert
        assertThat(nombres(inicio)).containsExactly("HyperX", "Logitech G");
        assertThat(nombres(busqueda)).containsExactly("Logitech G", "Solo Búsqueda");
        assertThat(detalle).isEmpty();
    }

    @Test
    @DisplayName("Las marcas presentes en un evento excluyen marcas pausadas y empresas desactivadas")
    void presentesEnEvento() {
        // Arrange
        marca(logitech, "Logitech G", true, List.of(), List.of(10L, 11L));
        marca(hyperx, "HyperX", true, List.of(), List.of(10L));
        marca(hyperx, "HyperX Pausada", false, List.of(), List.of(10L));
        marca(desactivada, "Marca de Empresa Cerrada", true, List.of(), List.of(10L));
        sincronizar();

        // Act
        List<Marca> enDiez = repo.presentesEnEvento(10L);
        List<Marca> enOnce = repo.presentesEnEvento(11L);
        List<Marca> enOtro = repo.presentesEnEvento(99L);

        // Assert
        assertThat(nombres(enDiez)).containsExactly("HyperX", "Logitech G");
        assertThat(nombres(enOnce)).containsExactly("Logitech G");
        assertThat(enOtro).isEmpty();
    }
}
