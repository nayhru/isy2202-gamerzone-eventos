package cl.duoc.eventosgamer.api.controller;

import java.io.IOException;
import java.security.Principal;
import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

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
import cl.duoc.eventosgamer.api.model.EventoFoto;
import cl.duoc.eventosgamer.api.model.Modalidad;
import cl.duoc.eventosgamer.api.service.ComunidadService;
import cl.duoc.eventosgamer.api.service.EventoService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

@RestController
@Validated
@RequestMapping("/api/eventos")
public class EventoController {

    private final EventoService eventoService;
    private final ComunidadService comunidad;

    public EventoController(EventoService eventoService, ComunidadService comunidad) {
        this.eventoService = eventoService;
        this.comunidad = comunidad;
    }

    // Pública: recientes, populares y destacados para la página de inicio.
    @GetMapping("/inicio")
    public InicioDto inicio() {
        return eventoService.inicio();
    }

    // Pública: valores disponibles para los filtros de búsqueda.
    @GetMapping("/filtros")
    public FiltrosDto filtros() {
        return eventoService.filtros();
    }

    // Pública: búsqueda por nombre, categoría, juego, ubicación, modalidad y fecha (solo datos de resumen).
    @GetMapping
    public List<EventoResumen> buscar(@RequestParam(required = false) @Size(max = 60) String nombre,
                                      @RequestParam(required = false) Categoria categoria,
                                      @RequestParam(required = false) @Size(max = 60) String juego,
                                      @RequestParam(required = false) @Size(max = 60) String ciudad,
                                      @RequestParam(required = false) Modalidad modalidad,
                                      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde) {
        return eventoService.buscar(nombre, categoria, juego, ciudad, modalidad, desde);
    }

    // Privada (requiere JWT): detalle completo con agenda, requisitos, lugar o transmisión, afiche,
    // fotos, videos, valoraciones y comentarios.
    @GetMapping("/{id}")
    public EventoDetalle detalle(@PathVariable @Positive long id, Principal principal) {
        return comunidad.detalle(id, principal.getName());
    }

    // Privada: publicar un evento. El autor es el dueño del token.
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EventoDetalle publicar(@Valid @RequestBody EventoNuevoRequest evento, Principal principal) {
        return comunidad.publicar(evento, principal.getName());
    }

    // Privada: agregar una foto (JPG o PNG, máximo 2 MB). Solo el autor del evento o un ADMIN.
    @PostMapping(path = "/{id}/fotos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public FotoDto agregarFoto(@PathVariable @Positive long id, @RequestPart("archivo") MultipartFile archivo,
                               @RequestParam("descripcion") @Size(max = 120) String descripcion,
                               Principal principal) throws IOException {
        return comunidad.agregarFoto(id, archivo.getBytes(), descripcion, principal.getName());
    }

    // Privada: la foto se entrega con su tipo real y nosniff, para que el navegador no la interprete como otra cosa.
    @GetMapping("/{id}/fotos/{fotoId}")
    public ResponseEntity<byte[]> foto(@PathVariable @Positive long id, @PathVariable @Positive long fotoId) {
        EventoFoto foto = comunidad.foto(id, fotoId);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(foto.getTipo()))
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline")
                .cacheControl(CacheControl.noStore())
                .body(foto.getContenido());
    }

    // Privada: agregar un video de YouTube. Solo el autor del evento o un ADMIN.
    @PostMapping("/{id}/videos")
    @ResponseStatus(HttpStatus.CREATED)
    public VideoDto agregarVideo(@PathVariable @Positive long id, @Valid @RequestBody VideoRequest video, Principal principal) {
        return comunidad.agregarVideo(id, video, principal.getName());
    }

    // Privada: comentar un evento.
    @PostMapping("/{id}/comentarios")
    @ResponseStatus(HttpStatus.CREATED)
    public void comentar(@PathVariable @Positive long id, @Valid @RequestBody ComentarioRequest comentario, Principal principal) {
        comunidad.comentar(id, comentario, principal.getName());
    }

    // Privada: reportar un comentario ofensivo o ilegal (S7). Con 3 reportes se oculta hasta revisión.
    @PostMapping("/{id}/comentarios/{comentarioId}/reporte")
    @ResponseStatus(HttpStatus.CREATED)
    public void reportar(@PathVariable @Positive long id, @PathVariable @Positive long comentarioId, Principal principal) {
        comunidad.reportar(id, comentarioId, principal.getName());
    }

    // Privada: valorar un evento de 1 a 5 estrellas (una valoración por usuario; si repite, se actualiza).
    @PutMapping("/{id}/valoracion")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void valorar(@PathVariable @Positive long id, @Valid @RequestBody ValoracionRequest valoracion, Principal principal) {
        comunidad.valorar(id, valoracion.estrellas(), principal.getName());
    }

    // Privada: registrar que el usuario compartió el evento en el sitio o en una red social.
    @PostMapping("/{id}/compartir")
    @ResponseStatus(HttpStatus.CREATED)
    public void compartir(@PathVariable @Positive long id, @Valid @RequestBody CompartirRequest compartir, Principal principal) {
        comunidad.compartir(id, compartir, principal.getName());
    }

    // Privada: lo último que la comunidad compartió en el sitio.
    @GetMapping("/compartidos")
    public List<CompartidoDto> compartidos() {
        return comunidad.compartidosRecientes();
    }
}
