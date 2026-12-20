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

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

@DisplayName("RegistroEmpresaForm: validación del registro de cuentas de empresa")
class RegistroEmpresaFormTest {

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

    private static RegistroEmpresaForm formulario(String nombre, String correo, String password) {
        RegistroEmpresaForm f = new RegistroEmpresaForm();
        f.setNombre(nombre);
        f.setCorreo(correo);
        f.setPassword(password);
        f.setConfirmarPassword(password);
        return f;
    }

    private static Set<String> camposConError(RegistroEmpresaForm f) {
        return validador.validate(f).stream()
                .map(v -> v.getPropertyPath().toString())
                .collect(Collectors.toSet());
    }

    private static Set<String> mensajes(RegistroEmpresaForm f) {
        return validador.validate(f).stream().map(ConstraintViolation::getMessage).collect(Collectors.toSet());
    }

    @Test
    @DisplayName("Un registro de empresa completo y válido no tiene errores")
    void registroValidoNoTieneErrores() {
        // Arrange
        RegistroEmpresaForm f = formulario("NovaGear SpA", "contacto@novagear.cl", "Marca2026");

        // Act
        Set<ConstraintViolation<RegistroEmpresaForm>> errores = validador.validate(f);

        // Assert
        assertThat(errores).isEmpty();
        assertThat(f.getNombre()).isEqualTo("NovaGear SpA");
        assertThat(f.getCorreo()).isEqualTo("contacto@novagear.cl");
        assertThat(f.getPassword()).isEqualTo("Marca2026");
        assertThat(f.getConfirmarPassword()).isEqualTo("Marca2026");
    }

    // Sesgo: a diferencia de una persona, una empresa puede llamarse con números, "&" o puntos; la regla
    // no debe dejar fuera razones sociales reales ni nombres con tildes o ñ.
    @ParameterizedTest(name = "acepta \"{0}\"")
    @ValueSource(strings = {"PixelFuel", "Byte & Co.", "3D Ñuñoa Gaming", "O’Higgins Games Ltda.", "Arcade-90's", "Señal 5G"})
    @DisplayName("Sesgo: acepta nombres de empresa con números, &, puntos, tildes y ñ")
    void aceptaNombresDeEmpresaDiversos(String nombre) {
        // Arrange
        RegistroEmpresaForm f = formulario(nombre, "contacto@marca.cl", "Marca2026");

        // Act
        Set<String> errores = camposConError(f);

        // Assert
        assertThat(errores).doesNotContain("nombre");
    }

    @ParameterizedTest(name = "rechaza \"{0}\"")
    @ValueSource(strings = {"", "   ", "X", "<script>alert(1)</script>", "Marca; DROP TABLE marcas", "Marca\"falsa\""})
    @DisplayName("Rechaza nombres vacíos, demasiado cortos o con caracteres de código")
    void rechazaNombresInvalidos(String nombre) {
        // Arrange
        RegistroEmpresaForm f = formulario(nombre, "contacto@marca.cl", "Marca2026");

        // Act
        Set<String> errores = camposConError(f);

        // Assert
        assertThat(errores).contains("nombre");
    }

    @Test
    @DisplayName("Un nombre de más de 60 caracteres muestra el mensaje de largo")
    void nombreDemasiadoLargo() {
        // Arrange
        RegistroEmpresaForm f = formulario("A".repeat(61), "contacto@marca.cl", "Marca2026");

        // Act
        Set<String> errores = mensajes(f);

        // Assert
        assertThat(errores).containsExactly("El nombre debe tener entre 2 y 60 caracteres");
    }

    @ParameterizedTest(name = "rechaza la contraseña \"{0}\"")
    @ValueSource(strings = {"corta1", "solamenteletras", "12345678", ""})
    @DisplayName("La contraseña exige 8 a 64 caracteres con letras y números")
    void passwordDebilEsRechazada(String password) {
        // Arrange
        RegistroEmpresaForm f = formulario("NovaGear", "contacto@novagear.cl", password);

        // Act
        Set<String> errores = camposConError(f);

        // Assert
        assertThat(errores).contains("password");
    }

    @ParameterizedTest(name = "rechaza el correo \"{0}\"")
    @ValueSource(strings = {"no-es-correo", "a@", ""})
    @DisplayName("El correo de contacto debe tener un formato válido")
    void correoInvalidoEsRechazado(String correo) {
        // Arrange
        RegistroEmpresaForm f = formulario("NovaGear", correo, "Marca2026");

        // Act
        Set<String> errores = camposConError(f);

        // Assert
        assertThat(errores).contains("correo");
    }

    @Test
    @DisplayName("Un correo de más de 100 caracteres se rechaza")
    void correoDemasiadoLargo() {
        // Arrange
        RegistroEmpresaForm f = formulario("NovaGear", "a".repeat(95) + "@marca.cl", "Marca2026");

        // Act
        Set<String> errores = mensajes(f);

        // Assert
        assertThat(errores).contains("El correo es demasiado largo");
    }

    @Test
    @DisplayName("La confirmación de contraseña es obligatoria")
    void confirmacionObligatoria() {
        // Arrange
        RegistroEmpresaForm f = formulario("NovaGear", "contacto@novagear.cl", "Marca2026");
        f.setConfirmarPassword(" ");

        // Act
        Set<String> errores = mensajes(f);

        // Assert
        assertThat(errores).containsExactly("Confirma tu contraseña");
    }
}
