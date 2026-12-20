package cl.duoc.eventosgamer.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.LongStream;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import cl.duoc.eventosgamer.backend.ApiDtos.Marca;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

@DisplayName("MarcaForm: validación del formulario de marcas del portal de empresas")
class MarcaFormTest {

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

    private static MarcaForm valida() {
        MarcaForm f = new MarcaForm();
        f.setNombre("NovaGear");
        f.setMensaje("Periféricos para competir en cada torneo");
        f.setOferta("20% dcto. con GAMERZONE");
        f.setTema(2);
        f.setSitioWeb("https://novagear.cl");
        f.setSecciones(new ArrayList<>(List.of(SeccionPublicidad.INICIO)));
        f.setEventos(new ArrayList<>(List.of(1L, 2L)));
        f.setActiva(true);
        return f;
    }

    private static Set<String> mensajes(MarcaForm f) {
        return validador.validate(f).stream().map(ConstraintViolation::getMessage).collect(Collectors.toSet());
    }

    private static Set<String> camposConError(MarcaForm f) {
        return validador.validate(f).stream().map(v -> v.getPropertyPath().toString()).collect(Collectors.toSet());
    }

    @Test
    @DisplayName("Una marca completa y válida no tiene errores y conserva sus datos")
    void marcaValidaNoTieneErrores() {
        // Arrange
        MarcaForm f = valida();

        // Act
        Set<ConstraintViolation<MarcaForm>> errores = validador.validate(f);

        // Assert
        assertThat(errores).isEmpty();
        assertThat(f.getNombre()).isEqualTo("NovaGear");
        assertThat(f.getMensaje()).isEqualTo("Periféricos para competir en cada torneo");
        assertThat(f.getOferta()).isEqualTo("20% dcto. con GAMERZONE");
        assertThat(f.getTema()).isEqualTo(2);
        assertThat(f.getSitioWeb()).isEqualTo("https://novagear.cl");
        assertThat(f.getSecciones()).containsExactly(SeccionPublicidad.INICIO);
        assertThat(f.getEventos()).containsExactly(1L, 2L);
        assertThat(f.isActiva()).isTrue();
    }

    @Test
    @DisplayName("Un formulario nuevo parte activo, con el estilo 1 y sin secciones ni eventos")
    void valoresPorDefecto() {
        // Arrange y Act
        MarcaForm f = new MarcaForm();

        // Assert
        assertThat(f.isActiva()).isTrue();
        assertThat(f.getTema()).isEqualTo(1);
        assertThat(f.getSecciones()).isEmpty();
        assertThat(f.getEventos()).isEmpty();
    }

    // Si no se marca ninguna casilla, el navegador no envía el campo: la lista queda vacía, nunca null.
    @Test
    @DisplayName("Secciones y eventos nulos se guardan como listas vacías")
    void listasNulasQuedanVacias() {
        // Arrange
        MarcaForm f = valida();

        // Act
        f.setSecciones(null);
        f.setEventos(null);

        // Assert
        assertThat(f.getSecciones()).isNotNull().isEmpty();
        assertThat(f.getEventos()).isNotNull().isEmpty();
        assertThat(validador.validate(f)).isEmpty();
    }

    @Test
    @DisplayName("Se crea desde la marca de la API con las secciones en orden y la lista de eventos copiada")
    void seCreaDesdeLaMarcaDeLaApi() {
        // Arrange
        Set<String> secciones = new LinkedHashSet<>(List.of("DETALLE_EVENTO", "INICIO"));
        List<Long> eventos = new ArrayList<>(List.of(3L, 7L));
        Marca marca = new Marca(5L, "PixelFuel", "La bebida oficial de las LAN parties", null, 3, null,
                secciones, eventos, false);

        // Act
        MarcaForm f = MarcaForm.de(marca);
        eventos.add(99L);

        // Assert
        assertThat(f.getNombre()).isEqualTo("PixelFuel");
        assertThat(f.getMensaje()).isEqualTo("La bebida oficial de las LAN parties");
        assertThat(f.getOferta()).isNull();
        assertThat(f.getTema()).isEqualTo(3);
        assertThat(f.getSitioWeb()).isNull();
        assertThat(f.getSecciones()).containsExactly(SeccionPublicidad.INICIO, SeccionPublicidad.DETALLE_EVENTO);
        assertThat(f.getEventos()).containsExactly(3L, 7L);
        assertThat(f.isActiva()).isFalse();
    }

    // Sesgo: nombres comerciales reales usan números, tildes, ñ, "&" o signos de exclamación.
    @ParameterizedTest(name = "acepta \"{0}\"")
    @ValueSource(strings = {"Byte & Co.", "Ñandú Games", "Level-Up!", "3D Arena", "O’Higgins Play", "PS"})
    @DisplayName("Sesgo: acepta nombres de marca con números, tildes, ñ y signos comunes")
    void aceptaNombresDeMarcaDiversos(String nombre) {
        // Arrange
        MarcaForm f = valida();
        f.setNombre(nombre);

        // Act
        Set<String> errores = camposConError(f);

        // Assert
        assertThat(errores).doesNotContain("nombre");
    }

    @ParameterizedTest(name = "rechaza \"{0}\"")
    @ValueSource(strings = {"", " ", "X", "<b>Marca</b>", "Marca\"falsa\"", "Una marca con un nombre larguísimo de más de 40"})
    @DisplayName("Rechaza nombres vacíos, de un carácter, demasiado largos o con HTML")
    void rechazaNombresInvalidos(String nombre) {
        // Arrange
        MarcaForm f = valida();
        f.setNombre(nombre);

        // Act
        Set<String> errores = camposConError(f);

        // Assert
        assertThat(errores).contains("nombre");
    }

    @Test
    @DisplayName("El mensaje publicitario debe tener entre 10 y 160 caracteres")
    void mensajeConLargoInvalido() {
        // Arrange
        MarcaForm corto = valida();
        corto.setMensaje("Corto");
        MarcaForm largo = valida();
        largo.setMensaje("x".repeat(161));
        MarcaForm vacio = valida();
        vacio.setMensaje("   ");

        // Act
        Set<String> errorCorto = mensajes(corto);
        Set<String> errorLargo = mensajes(largo);
        Set<String> errorVacio = mensajes(vacio);

        // Assert
        assertThat(errorCorto).containsExactly("El mensaje debe tener entre 10 y 160 caracteres");
        assertThat(errorLargo).containsExactly("El mensaje debe tener entre 10 y 160 caracteres");
        assertThat(errorVacio).contains("El mensaje publicitario es obligatorio");
    }

    @Test
    @DisplayName("La oferta es opcional pero tiene un máximo de 60 caracteres")
    void ofertaOpcionalConMaximo() {
        // Arrange
        MarcaForm sinOferta = valida();
        sinOferta.setOferta(null);
        MarcaForm ofertaLarga = valida();
        ofertaLarga.setOferta("o".repeat(61));

        // Act
        Set<String> errorSinOferta = mensajes(sinOferta);
        Set<String> errorLarga = mensajes(ofertaLarga);

        // Assert
        assertThat(errorSinOferta).isEmpty();
        assertThat(errorLarga).containsExactly("La oferta puede tener hasta 60 caracteres");
    }

    // El estilo solo puede ser uno de los tres de la lista; así la clase CSS del aviso nunca sale de texto libre.
    @ParameterizedTest(name = "tema {0}")
    @ValueSource(ints = {0, 4, -1, 99})
    @DisplayName("El estilo del aviso solo acepta los valores 1, 2 o 3")
    void temaFueraDeRango(int tema) {
        // Arrange
        MarcaForm f = valida();
        f.setTema(tema);

        // Act
        Set<String> errores = mensajes(f);

        // Assert
        assertThat(errores).containsExactly("Elige un estilo válido");
    }

    @Test
    @DisplayName("Sin estilo se pide elegir uno")
    void temaObligatorio() {
        // Arrange
        MarcaForm f = valida();
        f.setTema(null);

        // Act
        Set<String> errores = mensajes(f);

        // Assert
        assertThat(errores).containsExactly("Elige un estilo");
    }

    // Seguridad: el enlace del aviso solo puede ser https; se bloquean javascript:, data: y http sin cifrar.
    @ParameterizedTest(name = "rechaza \"{0}\"")
    @ValueSource(strings = {"javascript:alert(1)", "http://novagear.cl", "data:text/html,hola", "https://nova gear.cl",
            "https://novagear.cl/\"onmouseover=\"x", "novagear.cl"})
    @DisplayName("Seguridad: el sitio web solo acepta enlaces https sin espacios ni comillas")
    void sitioWebInseguroEsRechazado(String sitio) {
        // Arrange
        MarcaForm f = valida();
        f.setSitioWeb(sitio);

        // Act
        Set<String> errores = mensajes(f);

        // Assert
        assertThat(errores).contains("El sitio web debe comenzar con https://");
    }

    @Test
    @DisplayName("El sitio web puede quedar vacío, pero no puede superar los 200 caracteres")
    void sitioWebVacioOLargo() {
        // Arrange
        MarcaForm vacio = valida();
        vacio.setSitioWeb("");
        MarcaForm largo = valida();
        largo.setSitioWeb("https://novagear.cl/" + "a".repeat(190));

        // Act
        Set<String> errorVacio = mensajes(vacio);
        Set<String> errorLargo = mensajes(largo);

        // Assert
        assertThat(errorVacio).isEmpty();
        assertThat(errorLargo).containsExactly("El enlace es demasiado largo");
    }

    @Test
    @DisplayName("Se pueden elegir hasta 20 eventos")
    void limiteDeEventos() {
        // Arrange
        MarcaForm veinte = valida();
        veinte.setEventos(LongStream.rangeClosed(1, 20).boxed().toList());
        MarcaForm veintiuno = valida();
        veintiuno.setEventos(LongStream.rangeClosed(1, 21).boxed().toList());

        // Act
        Set<String> errorVeinte = mensajes(veinte);
        Set<String> errorVeintiuno = mensajes(veintiuno);

        // Assert
        assertThat(errorVeinte).isEmpty();
        assertThat(errorVeintiuno).containsExactly("Puedes elegir hasta 20 eventos");
    }
}
