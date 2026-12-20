package cl.duoc.eventosgamer.api.model;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Marca: marcas de las cuentas de empresa")
class MarcaTest {

    private static Usuario empresa() {
        return new Usuario("contacto@hyperx.cl", "HyperX Chile", "hash", Rol.EMPRESA);
    }

    @Test
    @DisplayName("Una marca nueva queda asociada a su empresa, activa, con tema 1 y sin secciones ni eventos")
    void valoresIniciales() {
        // Arrange
        Usuario duena = empresa();

        // Act
        Marca m = new Marca(duena);

        // Assert
        assertThat(m.getId()).isNull();
        assertThat(m.getEmpresa()).isSameAs(duena);
        assertThat(m.isActiva()).isTrue();
        assertThat(m.getTema()).isEqualTo(1);
        assertThat(m.getSecciones()).isEmpty();
        assertThat(m.getEventos()).isEmpty();
        assertThat(m.getOferta()).isNull();
        assertThat(m.getSitioWeb()).isNull();
    }

    @Test
    @DisplayName("Los setters guardan los datos de la publicidad y las colecciones se pueden modificar")
    void settersYColecciones() {
        // Arrange
        Marca m = new Marca(empresa());

        // Act
        m.setNombre("HyperX");
        m.setMensaje("Audífonos gamer con sonido envolvente");
        m.setOferta("20% de descuento");
        m.setTema(3);
        m.setSitioWeb("https://hyperx.cl");
        m.setActiva(false);
        m.getSecciones().add(SeccionPublicidad.INICIO);
        m.getSecciones().add(SeccionPublicidad.DETALLE_EVENTO);
        m.getEventos().add(7L);
        m.getEventos().add(7L);

        // Assert
        assertThat(m.getNombre()).isEqualTo("HyperX");
        assertThat(m.getMensaje()).isEqualTo("Audífonos gamer con sonido envolvente");
        assertThat(m.getOferta()).isEqualTo("20% de descuento");
        assertThat(m.getTema()).isEqualTo(3);
        assertThat(m.getSitioWeb()).isEqualTo("https://hyperx.cl");
        assertThat(m.isActiva()).isFalse();
        assertThat(m.getSecciones()).containsExactlyInAnyOrder(SeccionPublicidad.INICIO, SeccionPublicidad.DETALLE_EVENTO);
        assertThat(m.getEventos()).as("un evento repetido se guarda una sola vez").containsExactly(7L);
    }

    @Test
    @DisplayName("El constructor protegido de JPA crea una marca sin empresa")
    void constructorJpa() {
        // Arrange - Act
        Marca m = new Marca();

        // Assert
        assertThat(m.getEmpresa()).isNull();
        assertThat(m.isActiva()).isTrue();
    }
}
