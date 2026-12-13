package cl.duoc.eventosgamer.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Set;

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

@DisplayName("RegistroForm: validación del registro público")
class RegistroFormTest {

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

    private static RegistroForm formulario(String nombre, String correo, String password) {
        RegistroForm f = new RegistroForm();
        f.setNombre(nombre);
        f.setCorreo(correo);
        f.setPassword(password);
        f.setConfirmarPassword(password);
        return f;
    }

    private static Set<String> camposConError(RegistroForm f) {
        return validador.validate(f).stream()
                .map(v -> v.getPropertyPath().toString())
                .collect(java.util.stream.Collectors.toSet());
    }

    @Test
    @DisplayName("Un registro completo y válido no tiene errores")
    void registroValidoNoTieneErrores() {
        // Arrange
        RegistroForm f = formulario("Camila Rojas", "camila@correo.cl", "Gamer2026");

        // Act
        Set<ConstraintViolation<RegistroForm>> errores = validador.validate(f);

        // Assert
        assertThat(errores).isEmpty();
        assertThat(f.getNombre()).isEqualTo("Camila Rojas");
        assertThat(f.getCorreo()).isEqualTo("camila@correo.cl");
        assertThat(f.getPassword()).isEqualTo("Gamer2026");
        assertThat(f.getConfirmarPassword()).isEqualTo("Gamer2026");
    }

    // Ética / sesgo: la validación no debe excluir a nadie por la forma de su nombre. Nombres con tildes,
    // ñ, apóstrofos, guiones o de pueblos originarios son tan válidos como "Juan Pérez".
    @ParameterizedTest(name = "acepta \"{0}\"")
    @ValueSource(strings = {
            // Regresión: apóstrofo tipográfico (teclados de iPhone y Mac)
            "Bernardo O’Higgins",
            "María José O'Ryan",
            "José Ñancupil",
            "Ana Pérez-Cotapos",
            "Pía Ñuñoa",
            "Zoë Saldaña",
            "Nguyễn Văn An",
            "Ayelén Quispe Mamani",
            "D'Arcy St. John",
            "Li"
    })
    @DisplayName("Sesgo: acepta nombres diversos con tildes, ñ, apóstrofos y guiones")
    void aceptaNombresDiversos(String nombre) {
        // Arrange
        RegistroForm f = formulario(nombre, "persona@correo.cl", "Clave2026");

        // Act
        Set<String> errores = camposConError(f);

        // Assert
        assertThat(errores).doesNotContain("nombre");
    }

    // Ética: solo se rechaza lo que realmente es inválido (vacío, demasiado corto, números o código).
    @ParameterizedTest(name = "rechaza \"{0}\"")
    @ValueSource(strings = {"", "   ", "A", "Juan123", "<script>alert(1)</script>", "Robert'); DROP TABLE usuarios;--"})
    @DisplayName("Sesgo: rechaza solo nombres realmente inválidos")
    void rechazaSoloNombresInvalidos(String nombre) {
        // Arrange
        RegistroForm f = formulario(nombre, "persona@correo.cl", "Clave2026");

        // Act
        Set<String> errores = camposConError(f);

        // Assert
        assertThat(errores).contains("nombre");
    }

    @Test
    @DisplayName("Rechaza nombres de más de 60 caracteres")
    void rechazaNombreDemasiadoLargo() {
        // Arrange
        RegistroForm f = formulario("A".repeat(61), "persona@correo.cl", "Clave2026");

        // Act
        Set<String> errores = camposConError(f);

        // Assert
        assertThat(errores).containsExactly("nombre");
    }

    @ParameterizedTest(name = "rechaza la contraseña \"{0}\"")
    @ValueSource(strings = {"corta1", "solamenteletras", "12345678", ""})
    @DisplayName("La contraseña exige 8 a 64 caracteres con letras y números")
    void passwordDebilEsRechazada(String password) {
        // Arrange
        RegistroForm f = formulario("Camila Rojas", "camila@correo.cl", password);

        // Act
        Set<String> errores = camposConError(f);

        // Assert
        assertThat(errores).contains("password");
    }

    @ParameterizedTest(name = "rechaza el correo \"{0}\"")
    @ValueSource(strings = {"no-es-correo", "a@", ""})
    @DisplayName("El correo debe tener un formato válido")
    void correoInvalidoEsRechazado(String correo) {
        // Arrange
        RegistroForm f = formulario("Camila Rojas", correo, "Clave2026");

        // Act
        Set<String> errores = camposConError(f);

        // Assert
        assertThat(errores).contains("correo");
    }

    @Test
    @DisplayName("La confirmación de contraseña es obligatoria")
    void confirmacionObligatoria() {
        // Arrange
        RegistroForm f = formulario("Camila Rojas", "camila@correo.cl", "Clave2026");
        f.setConfirmarPassword(" ");

        // Act
        Set<String> errores = camposConError(f);

        // Assert
        assertThat(errores).containsExactly("confirmarPassword");
    }
}
