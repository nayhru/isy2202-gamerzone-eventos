package cl.duoc.eventosgamer.api.model;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Usuario: entidad de cuentas")
class UsuarioTest {

    @Test
    @DisplayName("El constructor guarda los datos y la cuenta parte activa y sin id")
    void constructorGuardaDatos() {
        // Arrange - Act
        Usuario u = new Usuario("camila@correo.cl", "Camila Rojas", "$2a$10$hash", Rol.USER);

        // Assert
        assertThat(u.getId()).isNull();
        assertThat(u.getEmail()).isEqualTo("camila@correo.cl");
        assertThat(u.getNombre()).isEqualTo("Camila Rojas");
        assertThat(u.getPasswordHash()).isEqualTo("$2a$10$hash");
        assertThat(u.getRol()).isEqualTo(Rol.USER);
        assertThat(u.isActivo()).isTrue();
    }

    @Test
    @DisplayName("setRol y setActivo permiten promover y desactivar sin borrar la cuenta")
    void settersCambianRolYEstado() {
        // Arrange
        Usuario u = new Usuario("diego@correo.cl", "Diego Muñoz", "hash", Rol.USER);

        // Act
        u.setRol(Rol.ADMIN);
        u.setActivo(false);

        // Assert
        assertThat(u.getRol()).isEqualTo(Rol.ADMIN);
        assertThat(u.isActivo()).isFalse();
        assertThat(u.getEmail()).isEqualTo("diego@correo.cl");
    }

    @Test
    @DisplayName("El constructor protegido de JPA crea una cuenta vacía y activa")
    void constructorJpa() {
        // Arrange - Act
        Usuario u = new Usuario();

        // Assert
        assertThat(u.getEmail()).isNull();
        assertThat(u.isActivo()).isTrue();
    }
}
