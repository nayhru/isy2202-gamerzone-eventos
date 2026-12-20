package cl.duoc.eventosgamer.model;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@DisplayName("SeccionPublicidad: secciones del sitio donde aparece la publicidad")
class SeccionPublicidadTest {

    @Test
    @DisplayName("Existen exactamente las tres secciones que acepta la API, en orden")
    void seccionesDisponibles() {
        // Arrange
        SeccionPublicidad[] esperadas = {SeccionPublicidad.INICIO, SeccionPublicidad.BUSQUEDA,
                SeccionPublicidad.DETALLE_EVENTO};

        // Act
        SeccionPublicidad[] secciones = SeccionPublicidad.values();

        // Assert
        assertThat(secciones).containsExactly(esperadas);
    }

    @ParameterizedTest(name = "{0} -> \"{1}\"")
    @CsvSource(delimiter = '|', textBlock = """
            INICIO         | Página de inicio
            BUSQUEDA       | Búsqueda de eventos
            DETALLE_EVENTO | Detalle de cada evento
            """)
    @DisplayName("Cada sección tiene una etiqueta legible para el formulario de la empresa")
    void etiquetaLegible(String nombre, String etiqueta) {
        // Arrange
        SeccionPublicidad seccion = SeccionPublicidad.valueOf(nombre);

        // Act
        String texto = seccion.getEtiqueta();

        // Assert
        assertThat(texto).isEqualTo(etiqueta);
    }
}
