package cl.duoc.eventosgamer.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Set;
import java.util.stream.Collectors;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

@DisplayName("NuevoUsuarioForm: cuentas creadas por el administrador")
class NuevoUsuarioFormTest {

    private static ValidatorFactory fabrica;
    private static Validator validador;

    @BeforeAll
    static void crearValidador() {
        fabrica = Validation.buildDefaultValidatorFactory();
        validador = fabrica.getValidator();
    }

    @AfterAll
    static void cerrarValidador() {
        fabrica.close();
    }

    private static NuevoUsuarioForm formulario(String nombre, String email, String password, String rol) {
        NuevoUsuarioForm f = new NuevoUsuarioForm();
        f.setNombre(nombre);
        f.setEmail(email);
        f.setPassword(password);
        f.setRol(rol);
        return f;
    }

    private static Set<String> camposConError(NuevoUsuarioForm f) {
        return validador.validate(f).stream()
                .map(v -> v.getPropertyPath().toString())
                .collect(Collectors.toSet());
    }

    @Test
    @DisplayName("Un formulario nuevo parte con rol USER (mínimo privilegio)")
    void rolPorDefectoEsUser() {
        // Arrange
        NuevoUsuarioForm f = new NuevoUsuarioForm();

        // Act
        String rol = f.getRol();

        // Assert
        assertThat(rol).isEqualTo("USER");
        assertThat(f.getNombre()).isNull();
        assertThat(f.getEmail()).isNull();
        assertThat(f.getPassword()).isNull();
    }

    @Test
    @DisplayName("Un formulario completo es válido y conserva sus datos")
    void formularioValido() {
        // Arrange
        NuevoUsuarioForm f = formulario("Diego Soto", "diego@correo.cl", "Clave2026", "ADMIN");

        // Act
        Set<String> errores = camposConError(f);

        // Assert
        assertThat(errores).isEmpty();
        assertThat(f.getNombre()).isEqualTo("Diego Soto");
        assertThat(f.getEmail()).isEqualTo("diego@correo.cl");
        assertThat(f.getPassword()).isEqualTo("Clave2026");
        assertThat(f.getRol()).isEqualTo("ADMIN");
    }

    // Ética / sesgo: el administrador crea cuentas con las mismas reglas que el registro público, sin
    // excluir nombres con tildes, ñ, apóstrofos, guiones o apellidos de pueblos originarios.
    @ParameterizedTest(name = "acepta \"{0}\"")
    @ValueSource(strings = {
            "María José O'Ryan",
            "José Ñancupil",
            "Ana Pérez-Cotapos",
            "Pía Ñuñoa",
            "Ayelén Quispe Mamani",
            "Zoë Saldaña"
    })
    @DisplayName("Sesgo: acepta nombres diversos igual que el registro público")
    void aceptaNombresDiversos(String nombre) {
        // Arrange
        NuevoUsuarioForm f = formulario(nombre, "persona@correo.cl", "Clave2026", "USER");
        RegistroForm registro = new RegistroForm();
        registro.setNombre(nombre);

        // Act
        Set<String> errores = camposConError(f);
        boolean registroAceptaElNombre = validador.validateProperty(registro, "nombre").isEmpty();

        // Assert
        assertThat(errores).isEmpty();
        assertThat(registroAceptaElNombre).isTrue();
    }

    @ParameterizedTest(name = "rechaza \"{0}\"")
    @ValueSource(strings = {"", "A", "Ana2", "<b>Ana</b>"})
    @DisplayName("Sesgo: rechaza solo nombres realmente inválidos")
    void rechazaNombresInvalidos(String nombre) {
        // Arrange
        NuevoUsuarioForm f = formulario(nombre, "persona@correo.cl", "Clave2026", "USER");

        // Act
        Set<String> errores = camposConError(f);

        // Assert
        assertThat(errores).containsExactly("nombre");
    }

    // Ética: la exigencia de contraseña es la misma para cualquier rol; un administrador no recibe
    // reglas más laxas ni un usuario común reglas más duras.
    @ParameterizedTest(name = "contraseña \"{0}\"")
    @ValueSource(strings = {"Clave2026", "corta1", "sinnumeros", "12345678"})
    @DisplayName("Ética: las reglas de contraseña son iguales para USER y ADMIN")
    void reglasDePasswordIgualesParaTodosLosRoles(String password) {
        // Arrange
        NuevoUsuarioForm usuario = formulario("Ana Pérez", "ana@correo.cl", password, "USER");
        NuevoUsuarioForm admin = formulario("Ana Pérez", "ana@correo.cl", password, "ADMIN");

        // Act
        Set<String> erroresUsuario = camposConError(usuario);
        Set<String> erroresAdmin = camposConError(admin);

        // Assert
        assertThat(erroresUsuario).isEqualTo(erroresAdmin);
    }

    @Test
    @DisplayName("Correo inválido y contraseña sin números son rechazados")
    void correoYPasswordInvalidos() {
        // Arrange
        NuevoUsuarioForm f = formulario("Ana Pérez", "no-es-correo", "solamenteletras", "USER");

        // Act
        Set<String> errores = camposConError(f);

        // Assert
        assertThat(errores).containsExactlyInAnyOrder("email", "password");
    }
}
