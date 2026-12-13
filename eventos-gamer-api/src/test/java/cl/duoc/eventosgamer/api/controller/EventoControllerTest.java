package cl.duoc.eventosgamer.api.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.security.Principal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockMultipartFile;

import cl.duoc.eventosgamer.api.dto.Dtos.ComentarioRequest;
import cl.duoc.eventosgamer.api.dto.Dtos.CompartidoDto;
import cl.duoc.eventosgamer.api.dto.Dtos.CompartirRequest;
import cl.duoc.eventosgamer.api.dto.Dtos.EventoDetalle;
import cl.duoc.eventosgamer.api.dto.Dtos.EventoNuevoRequest;
import cl.duoc.eventosgamer.api.dto.Dtos.EventoResumen;
import cl.duoc.eventosgamer.api.dto.Dtos.FiltrosDto;
import cl.duoc.eventosgamer.api.dto.Dtos.FotoDto;
import cl.duoc.eventosgamer.api.dto.Dtos.InicioDto;
import cl.duoc.eventosgamer.api.dto.Dtos.ValoracionRequest;
import cl.duoc.eventosgamer.api.dto.Dtos.VideoDto;
import cl.duoc.eventosgamer.api.dto.Dtos.VideoRequest;
import cl.duoc.eventosgamer.api.model.Categoria;
import cl.duoc.eventosgamer.api.model.Compartido;
import cl.duoc.eventosgamer.api.model.EventoFoto;
import cl.duoc.eventosgamer.api.model.Modalidad;
import cl.duoc.eventosgamer.api.service.ComunidadService;
import cl.duoc.eventosgamer.api.service.EventoService;

@ExtendWith(MockitoExtension.class)
@DisplayName("EventoController: endpoints públicos y privados de eventos")
class EventoControllerTest {

    @Mock
    private EventoService eventoService;

    @Mock
    private ComunidadService comunidad;

    @InjectMocks
    private EventoController controller;

    private final Principal yo = () -> "gamer@correo.cl";

    @Test
    @DisplayName("inicio, filtros y buscar delegan en el servicio de eventos")
    void endpointsPublicos() {
        // Arrange
        InicioDto inicio = new InicioDto(List.of(), List.of(), List.of());
        FiltrosDto filtros = new FiltrosDto(List.of(Categoria.RETRO), List.of("Tekken 8"), List.of("Arica"), List.of(Modalidad.ONLINE));
        LocalDate desde = LocalDate.now();
        when(eventoService.inicio()).thenReturn(inicio);
        when(eventoService.filtros()).thenReturn(filtros);
        when(eventoService.buscar("copa", Categoria.ESPORTS, "Valorant", "Santiago", Modalidad.ONLINE, desde))
                .thenReturn(List.<EventoResumen>of());

        // Act
        InicioDto i = controller.inicio();
        FiltrosDto f = controller.filtros();
        List<EventoResumen> b = controller.buscar("copa", Categoria.ESPORTS, "Valorant", "Santiago", Modalidad.ONLINE, desde);

        // Assert
        assertThat(i).isSameAs(inicio);
        assertThat(f.ciudades()).containsExactly("Arica");
        assertThat(b).isEmpty();
    }

    @Test
    @DisplayName("detalle y publicar usan el correo del token para identificar al usuario")
    void detalleYPublicar() {
        // Arrange
        EventoDetalle detalle = new EventoDetalle(1L, "N", "R", "D", Categoria.ESPORTS, "Valorant", Modalidad.ONLINE,
                LocalDate.now(), LocalTime.NOON, "Santiago", null, "https://x", "esports.svg", false, List.of(),
                List.of(), List.of(), java.util.Set.of(), List.of(), null);
        EventoNuevoRequest req = new EventoNuevoRequest("Nombre evento", "Resumen del evento", "Descripción suficientemente larga",
                Categoria.ESPORTS, "Valorant", Modalidad.ONLINE, LocalDate.now(), LocalTime.NOON, "Santiago", null, "https://x");
        when(comunidad.detalle(1L, "gamer@correo.cl")).thenReturn(detalle);
        when(comunidad.publicar(req, "gamer@correo.cl")).thenReturn(detalle);

        // Act
        EventoDetalle d = controller.detalle(1L, yo);
        EventoDetalle p = controller.publicar(req, yo);

        // Assert
        assertThat(d).isSameAs(detalle);
        assertThat(p).isSameAs(detalle);
    }

    @Test
    @DisplayName("agregarFoto entrega los bytes del archivo y la foto se sirve con su tipo real, inline y sin caché")
    void fotos() throws Exception {
        // Arrange
        byte[] bytes = {1, 2, 3};
        MockMultipartFile archivo = new MockMultipartFile("archivo", "foto.png", "image/png", bytes);
        when(comunidad.agregarFoto(1L, bytes, "Podio", "gamer@correo.cl")).thenReturn(new FotoDto(4L, "Podio"));
        when(comunidad.foto(1L, 4L)).thenReturn(new EventoFoto(null, "image/png", bytes, "Podio", null));

        // Act
        FotoDto dto = controller.agregarFoto(1L, archivo, "Podio", yo);
        ResponseEntity<byte[]> resp = controller.foto(1L, 4L);

        // Assert
        assertThat(dto.id()).isEqualTo(4L);
        assertThat(resp.getHeaders().getContentType()).isEqualTo(MediaType.IMAGE_PNG);
        assertThat(resp.getHeaders().getFirst(HttpHeaders.CONTENT_DISPOSITION)).isEqualTo("inline");
        assertThat(resp.getHeaders().getCacheControl()).isEqualTo("no-store");
        assertThat(resp.getBody()).containsExactly(1, 2, 3);
    }

    @Test
    @DisplayName("videos, comentarios, reportes, valoraciones y compartidos delegan con el usuario del token")
    void accionesDeComunidad() {
        // Arrange
        VideoRequest video = new VideoRequest("https://youtu.be/dQw4w9WgXcQ", "Tráiler");
        ComentarioRequest comentario = new ComentarioRequest("¡Buen evento!");
        CompartirRequest compartir = new CompartirRequest(Compartido.Destino.SITIO, "¡Vamos!");
        when(comunidad.agregarVideo(1L, video, "gamer@correo.cl")).thenReturn(new VideoDto("dQw4w9WgXcQ", "Tráiler"));
        when(comunidad.compartidosRecientes()).thenReturn(List.<CompartidoDto>of());

        // Act
        VideoDto v = controller.agregarVideo(1L, video, yo);
        controller.comentar(1L, comentario, yo);
        controller.reportar(1L, 2L, yo);
        controller.valorar(1L, new ValoracionRequest(5), yo);
        controller.compartir(1L, compartir, yo);
        List<CompartidoDto> recientes = controller.compartidos();

        // Assert
        assertThat(v.youtubeId()).isEqualTo("dQw4w9WgXcQ");
        assertThat(recientes).isEmpty();
        verify(comunidad).comentar(1L, comentario, "gamer@correo.cl");
        verify(comunidad).reportar(1L, 2L, "gamer@correo.cl");
        verify(comunidad).valorar(1L, 5, "gamer@correo.cl");
        verify(comunidad).compartir(1L, compartir, "gamer@correo.cl");
    }
}
