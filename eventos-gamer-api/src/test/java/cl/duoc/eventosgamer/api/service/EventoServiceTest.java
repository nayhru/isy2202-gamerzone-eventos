package cl.duoc.eventosgamer.api.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import cl.duoc.eventosgamer.api.dto.Dtos.EventoResumen;
import cl.duoc.eventosgamer.api.dto.Dtos.FiltrosDto;
import cl.duoc.eventosgamer.api.dto.Dtos.InicioDto;
import cl.duoc.eventosgamer.api.model.Categoria;
import cl.duoc.eventosgamer.api.model.Evento;
import cl.duoc.eventosgamer.api.model.Modalidad;
import cl.duoc.eventosgamer.api.repository.EventoRepository;

@ExtendWith(MockitoExtension.class)
@DisplayName("EventoService: inicio, búsqueda y filtros públicos")
class EventoServiceTest {

    @Mock
    private EventoRepository eventos;

    @InjectMocks
    private EventoService servicio;

    private static Evento evento(long id, String nombre, boolean destacado) {
        Evento e = new Evento(new Evento.DatosEvento(nombre, "Resumen", "Descripción", Categoria.INDIE, "Minecraft",
                Modalidad.ONLINE, LocalDate.now(), LocalTime.NOON, "Santiago", null, "https://x"), null);
        ReflectionTestUtils.setField(e, "id", id);
        ReflectionTestUtils.setField(e, "destacado", destacado);
        return e;
    }

    @Test
    @DisplayName("inicio arma recientes, populares y solo los eventos destacados")
    void inicio() {
        // Arrange
        Evento a = evento(1L, "A", true);
        Evento b = evento(2L, "B", false);
        when(eventos.findTop4ByFechaGreaterThanEqualOrderByFechaAsc(any())).thenReturn(List.of(a, b));
        when(eventos.findTop4ByOrderByPopularidadDesc()).thenReturn(List.of(b));
        when(eventos.findAll()).thenReturn(List.of(a, b));

        // Act
        InicioDto inicio = servicio.inicio();

        // Assert
        assertThat(inicio.recientes()).extracting(EventoResumen::id).containsExactly(1L, 2L);
        assertThat(inicio.populares()).extracting(EventoResumen::id).containsExactly(2L);
        assertThat(inicio.destacados()).extracting(EventoResumen::id).containsExactly(1L);
    }

    @Test
    @DisplayName("buscar convierte textos vacíos en nulos y recorta espacios antes de consultar")
    void buscarNormalizaFiltros() {
        // Arrange
        LocalDate desde = LocalDate.now();
        when(eventos.buscar(null, Categoria.RETRO, "Tekken 8", null, Modalidad.PRESENCIAL, desde)).thenReturn(List.of());

        // Act
        List<EventoResumen> r = servicio.buscar("   ", Categoria.RETRO, "  Tekken 8 ", null, Modalidad.PRESENCIAL, desde);

        // Assert
        assertThat(r).isEmpty();
        verify(eventos).buscar(null, Categoria.RETRO, "Tekken 8", null, Modalidad.PRESENCIAL, desde);
    }

    @Test
    @DisplayName("filtros entrega todas las categorías y modalidades más juegos y ciudades de la base")
    void filtros() {
        // Arrange
        when(eventos.juegos()).thenReturn(List.of("Minecraft"));
        when(eventos.ciudades()).thenReturn(List.of("Ñuñoa", "Puerto Montt"));

        // Act
        FiltrosDto f = servicio.filtros();

        // Assert
        assertThat(f.categorias()).containsExactly(Categoria.values());
        assertThat(f.modalidades()).containsExactly(Modalidad.values());
        assertThat(f.juegos()).containsExactly("Minecraft");
        assertThat(f.ciudades()).containsExactly("Ñuñoa", "Puerto Montt");
    }
}
