package cl.duoc.eventosgamer.api.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.EnumSet;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Servicio: servicios disponibles en un evento")
class ServicioTest {

    @Test
    @DisplayName("Contiene los cuatro servicios del lugar del evento")
    void contieneCuatroServicios() {
        // Arrange - Act
        Servicio[] servicios = Servicio.values();

        // Assert
        assertThat(servicios).containsExactly(Servicio.ESTACIONAMIENTO, Servicio.LOCOMOCION, Servicio.COMIDA,
                Servicio.ALOJAMIENTO);
    }

    @Test
    @DisplayName("valueOf permite armar el conjunto de servicios de un evento")
    void valueOfArmaConjunto() {
        // Arrange
        EnumSet<Servicio> conjunto = EnumSet.noneOf(Servicio.class);

        // Act
        conjunto.add(Servicio.valueOf("COMIDA"));
        conjunto.add(Servicio.valueOf("COMIDA"));

        // Assert
        assertThat(conjunto).containsExactly(Servicio.COMIDA);
    }
}
