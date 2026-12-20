package cl.duoc.eventosgamer.api.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Rol: roles de usuario")
class RolTest {

    @Test
    @DisplayName("Solo existen los roles USER, ADMIN y EMPRESA")
    void soloTresRoles() {
        // Arrange - Act
        Rol[] roles = Rol.values();

        // Assert
        assertThat(roles).containsExactly(Rol.USER, Rol.ADMIN, Rol.EMPRESA);
    }

    @Test
    @DisplayName("No se puede inventar un rol con privilegios desde un texto arbitrario")
    void noSeInventanRoles() {
        // Arrange - Act
        Rol admin = Rol.valueOf("ADMIN");
        Rol empresa = Rol.valueOf("EMPRESA");

        // Assert
        assertThat(admin).isEqualTo(Rol.ADMIN);
        assertThat(empresa).isEqualTo(Rol.EMPRESA);
        assertThatThrownBy(() -> Rol.valueOf("SUPERADMIN")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> Rol.valueOf("empresa")).isInstanceOf(IllegalArgumentException.class);
    }
}
