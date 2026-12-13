package cl.duoc.eventosgamer.api.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Rol: roles de usuario")
class RolTest {

    @Test
    @DisplayName("Solo existen los roles USER y ADMIN")
    void soloDosRoles() {
        // Arrange - Act
        Rol[] roles = Rol.values();

        // Assert
        assertThat(roles).containsExactly(Rol.USER, Rol.ADMIN);
    }

    @Test
    @DisplayName("No se puede inventar un rol con privilegios desde un texto arbitrario")
    void noSeInventanRoles() {
        // Arrange - Act
        Rol admin = Rol.valueOf("ADMIN");

        // Assert
        assertThat(admin).isEqualTo(Rol.ADMIN);
        assertThatThrownBy(() -> Rol.valueOf("SUPERADMIN")).isInstanceOf(IllegalArgumentException.class);
    }
}
