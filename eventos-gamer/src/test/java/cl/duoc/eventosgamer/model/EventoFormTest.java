package cl.duoc.eventosgamer.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.LocalTime;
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

@DisplayName("EventoForm: formulario para publicar eventos")
class EventoFormTest {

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

    private static EventoForm eventoValido() {
        EventoForm f = new EventoForm();
        f.setNombre("Torneo de Rocket League");
        f.setResumen("Torneo 2v2 abierto a todo Chile");
        f.setDescripcion("Torneo online con premios para los tres primeros lugares.");
        f.setCategoria(Categoria.ESPORTS);
        f.setJuego("Rocket League");
        f.setModalidad(Modalidad.ONLINE);
        f.setFecha(LocalDate.now().plusDays(7));
        f.setHora(LocalTime.of(18, 0));
        f.setCiudad("Santiago");
        f.setDireccion("Av. Libertador Bernardo O'Higgins 1234");
        f.setEnlaceTransmision("https://twitch.tv/gamerzone");
        return f;
    }

    private static Set<String> camposConError(EventoForm f) {
        return validador.validate(f).stream().map(v -> v.getPropertyPath().toString()).collect(Collectors.toSet());
    }

    @Test
    @DisplayName("Un evento completo es válido y los getters devuelven lo asignado")
    void eventoCompletoEsValido() {
        // Arrange
        EventoForm f = eventoValido();

        // Act
        Set<String> errores = camposConError(f);

        // Assert
        assertThat(errores).isEmpty();
        assertThat(f.getNombre()).isEqualTo("Torneo de Rocket League");
        assertThat(f.getResumen()).startsWith("Torneo 2v2");
        assertThat(f.getDescripcion()).endsWith("lugares.");
        assertThat(f.getCategoria()).isEqualTo(Categoria.ESPORTS);
        assertThat(f.getJuego()).isEqualTo("Rocket League");
        assertThat(f.getModalidad()).isEqualTo(Modalidad.ONLINE);
        assertThat(f.getFecha()).isAfter(LocalDate.now());
        assertThat(f.getHora()).isEqualTo(LocalTime.of(18, 0));
        assertThat(f.getCiudad()).isEqualTo("Santiago");
        assertThat(f.getDireccion()).contains("O'Higgins");
        assertThat(f.getEnlaceTransmision()).isEqualTo("https://twitch.tv/gamerzone");
    }

    @Test
    @DisplayName("Un formulario vacío informa todos los campos obligatorios")
    void formularioVacioInformaObligatorios() {
        // Arrange
        EventoForm f = new EventoForm();

        // Act
        Set<String> errores = camposConError(f);

        // Assert
        assertThat(errores).containsExactlyInAnyOrder("nombre", "resumen", "descripcion", "categoria", "juego",
                "modalidad", "fecha", "hora", "ciudad");
    }

    @Test
    @DisplayName("La fecha no puede estar en el pasado")
    void fechaPasadaEsRechazada() {
        // Arrange
        EventoForm f = eventoValido();
        f.setFecha(LocalDate.now().minusDays(1));

        // Act
        Set<String> errores = camposConError(f);

        // Assert
        assertThat(errores).containsExactly("fecha");
    }

    @ParameterizedTest(name = "rechaza el enlace \"{0}\"")
    @ValueSource(strings = {"javascript:alert(1)", "http://twitch.tv/x", "https://ok.cl/\"><script>"})
    @DisplayName("El enlace de transmisión solo acepta https sin caracteres peligrosos")
    void enlaceInseguroEsRechazado(String enlace) {
        // Arrange
        EventoForm f = eventoValido();
        f.setEnlaceTransmision(enlace);

        // Act
        Set<String> errores = camposConError(f);

        // Assert
        assertThat(errores).containsExactly("enlaceTransmision");
    }

    // Sesgo: los nombres de ciudades chilenas con ñ, tildes o apóstrofos deben aceptarse igual que "Santiago".
    @ParameterizedTest(name = "acepta la ciudad \"{0}\"")
    @ValueSource(strings = {"Ñuñoa", "Concón", "Viña del Mar", "Río Ibáñez", "O'Higgins", "Puerto Natales", "O’Higgins"})
    @DisplayName("Sesgo: acepta ciudades con ñ, tildes y apóstrofos")
    void aceptaCiudadesDiversas(String ciudad) {
        // Arrange
        EventoForm f = eventoValido();
        f.setCiudad(ciudad);

        // Act
        Set<String> errores = camposConError(f);

        // Assert
        assertThat(errores).isEmpty();
    }

    @Test
    @DisplayName("La ciudad no acepta números ni símbolos")
    void ciudadConSimbolosEsRechazada() {
        // Arrange
        EventoForm f = eventoValido();
        f.setCiudad("Santiago<1>");

        // Act
        Set<String> errores = camposConError(f);

        // Assert
        assertThat(errores).containsExactly("ciudad");
    }
}
