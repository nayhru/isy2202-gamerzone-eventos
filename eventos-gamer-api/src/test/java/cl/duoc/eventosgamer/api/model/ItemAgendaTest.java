package cl.duoc.eventosgamer.api.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalTime;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

@DisplayName("ItemAgenda: actividad de la agenda de un evento")
class ItemAgendaTest {

    @Test
    @DisplayName("Los getters entregan los datos cargados por JPA")
    void gettersEntreganDatos() {
        // Arrange: la entidad solo la crea JPA, así que se simula la carga desde la base de datos
        ItemAgenda item = new ItemAgenda();
        ReflectionTestUtils.setField(item, "id", 7L);
        ReflectionTestUtils.setField(item, "horaInicio", LocalTime.of(10, 0));
        ReflectionTestUtils.setField(item, "horaFin", LocalTime.of(11, 30));
        ReflectionTestUtils.setField(item, "actividad", "Charla de apertura");

        // Act
        Long id = item.getId();
        LocalTime inicio = item.getHoraInicio();
        LocalTime fin = item.getHoraFin();
        String actividad = item.getActividad();

        // Assert
        assertThat(id).isEqualTo(7L);
        assertThat(inicio).isBefore(fin);
        assertThat(fin).isEqualTo(LocalTime.of(11, 30));
        assertThat(actividad).isEqualTo("Charla de apertura");
    }
}
