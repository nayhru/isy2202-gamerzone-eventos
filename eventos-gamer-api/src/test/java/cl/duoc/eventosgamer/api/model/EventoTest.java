package cl.duoc.eventosgamer.api.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.LocalTime;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Evento: entidad principal")
class EventoTest {

    @Test
    @DisplayName("El constructor copia los datos del formulario y deriva el afiche desde la categoría")
    void constructorDesdeDatosEvento() {
        // Arrange
        Usuario autor = new Usuario("autor@correo.cl", "Autora", "hash", Rol.USER);
        LocalDate fecha = LocalDate.of(2027, 3, 15);
        Evento.DatosEvento datos = new Evento.DatosEvento("LAN de Ñuñoa", "LAN party en Ñuñoa",
                "Una LAN party con torneos de varios juegos", Categoria.LAN_PARTY, "Dota 2", Modalidad.PRESENCIAL,
                fecha, LocalTime.of(18, 30), "Ñuñoa", "Av. Irarrázaval 1234", null);

        // Act
        Evento e = new Evento(datos, autor);

        // Assert
        assertThat(e.getId()).isNull();
        assertThat(e.getNombre()).isEqualTo("LAN de Ñuñoa");
        assertThat(e.getResumen()).isEqualTo("LAN party en Ñuñoa");
        assertThat(e.getDescripcion()).isEqualTo("Una LAN party con torneos de varios juegos");
        assertThat(e.getCategoria()).isEqualTo(Categoria.LAN_PARTY);
        assertThat(e.getJuego()).isEqualTo("Dota 2");
        assertThat(e.getModalidad()).isEqualTo(Modalidad.PRESENCIAL);
        assertThat(e.getFecha()).isEqualTo(fecha);
        assertThat(e.getHora()).isEqualTo(LocalTime.of(18, 30));
        assertThat(e.getCiudad()).isEqualTo("Ñuñoa");
        assertThat(e.getDireccion()).isEqualTo("Av. Irarrázaval 1234");
        assertThat(e.getEnlaceTransmision()).isNull();
        assertThat(e.getAfiche()).isEqualTo("lan_party.svg");
        assertThat(e.getPublicadoPor()).isSameAs(autor);
    }

    @Test
    @DisplayName("Un evento nuevo parte sin popularidad, sin destacar y con listas vacías")
    void eventoNuevoConValoresIniciales() {
        // Arrange
        Evento.DatosEvento datos = new Evento.DatosEvento("Retro", "Resumen retro", "Descripción retro",
                Categoria.RETRO, "Tekken 8", Modalidad.ONLINE, LocalDate.now(), LocalTime.NOON, "Valparaíso", null,
                "https://twitch.tv/retro");

        // Act
        Evento e = new Evento(datos, null);

        // Assert
        assertThat(e.getPopularidad()).isZero();
        assertThat(e.isDestacado()).isFalse();
        assertThat(e.getOrganizadores()).isEmpty();
        assertThat(e.getExpositores()).isEmpty();
        assertThat(e.getRequisitos()).isEmpty();
        assertThat(e.getServicios()).isEmpty();
        assertThat(e.getAgenda()).isEmpty();
        assertThat(datos.enlaceTransmision()).isEqualTo("https://twitch.tv/retro");
        assertThat(new Evento().getNombre()).isNull();
    }
}
