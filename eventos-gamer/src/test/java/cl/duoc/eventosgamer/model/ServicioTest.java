package cl.duoc.eventosgamer.model;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@DisplayName("Servicio: servicios disponibles en un evento")
class ServicioTest {

    @ParameterizedTest(name = "{0}: {1} {2}")
    @CsvSource({
            "ESTACIONAMIENTO, Estacionamiento, 🅿️",
            "LOCOMOCION, Locomoción colectiva, 🚌",
            "COMIDA, Servicio de comidas, 🍔",
            "ALOJAMIENTO, Alojamiento, 🏨"
    })
    @DisplayName("Cada servicio tiene etiqueta e ícono")
    void cadaServicioTieneEtiquetaEIcono(String nombre, String etiqueta, String icono) {
        // Arrange
        Servicio servicio = Servicio.valueOf(nombre);

        // Act
        String etiquetaObtenida = servicio.getEtiqueta();
        String iconoObtenido = servicio.getIcono();

        // Assert
        assertThat(etiquetaObtenida).isEqualTo(etiqueta);
        assertThat(iconoObtenido).isEqualTo(icono);
    }
}
