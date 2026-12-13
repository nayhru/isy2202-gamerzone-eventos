package cl.duoc.eventosgamer.controller;

import java.io.IOException;
import java.util.Set;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import cl.duoc.eventosgamer.backend.ApiDtos.EventoDetalle;
import cl.duoc.eventosgamer.backend.ApiDtos.EventoNuevo;
import cl.duoc.eventosgamer.backend.ApiDtos.VideoRequest;
import cl.duoc.eventosgamer.backend.BackendClient;
import cl.duoc.eventosgamer.backend.BackendException;
import cl.duoc.eventosgamer.config.SesionBackend;
import cl.duoc.eventosgamer.model.Catalogos;
import cl.duoc.eventosgamer.model.Categoria;
import cl.duoc.eventosgamer.model.Destino;
import cl.duoc.eventosgamer.model.EventoForm;
import cl.duoc.eventosgamer.model.Modalidad;
import jakarta.validation.Valid;

// Funcionalidades privadas de la Sumativa 2: publicar eventos, fotos y videos, compartir, comentar y valorar.
// Todas exigen sesión (SecurityConfig) y usan el token JWT del usuario; la API decide los permisos finales.
@Controller
public class ComunidadController {

    private static final long TAMANO_MAXIMO_FOTO = 2L * 1024 * 1024;
    private static final Set<String> TIPOS_FOTO = Set.of(MediaType.IMAGE_JPEG_VALUE, MediaType.IMAGE_PNG_VALUE);
    private static final String REDIRECT_EVENTO = "redirect:/eventos/";
    private static final String MENSAJE = "mensaje";
    private static final String ERROR = "error";

    private final BackendClient backend;
    private final String urlPublica;

    public ComunidadController(BackendClient backend, @Value("${app.url-publica}") String urlPublica) {
        this.backend = backend;
        this.urlPublica = urlPublica;
    }

    // ---------- Publicar eventos ----------

    @GetMapping("/eventos/nuevo")
    public String formulario(Model model) {
        model.addAttribute("evento", new EventoForm());
        opciones(model);
        return "evento-nuevo";
    }

    @PostMapping("/eventos/nuevo")
    public String publicar(@Valid @ModelAttribute("evento") EventoForm form, BindingResult result, Model model,
                           RedirectAttributes redirect) {
        if (form.getJuego() != null && !form.getJuego().isBlank() && !Catalogos.JUEGOS_EVENTO.contains(form.getJuego())) {
            result.rejectValue("juego", "invalido", "Elige un juego de la lista");
        }
        if (form.getModalidad() == Modalidad.PRESENCIAL && vacio(form.getDireccion())) {
            result.rejectValue("direccion", "requerido", "Un evento presencial necesita una dirección");
        }
        if (form.getModalidad() == Modalidad.ONLINE && vacio(form.getEnlaceTransmision())) {
            result.rejectValue("enlaceTransmision", "requerido", "Un evento online necesita un enlace https");
        }
        if (!result.hasErrors()) {
            try {
                EventoDetalle creado = backend.publicar(new EventoNuevo(form.getNombre().strip(), form.getResumen().strip(),
                        form.getDescripcion().strip(), form.getCategoria(), form.getJuego(), form.getModalidad(),
                        form.getFecha(), form.getHora(), form.getCiudad().strip(), nulo(form.getDireccion()),
                        nulo(form.getEnlaceTransmision())), SesionBackend.tokenActual());
                redirect.addFlashAttribute(MENSAJE, "Evento publicado. Ahora puedes agregarle fotos y videos.");
                return REDIRECT_EVENTO + creado.id();
            } catch (BackendException e) {
                if (e.noAutorizado()) {
                    throw e;
                }
                result.reject("backend", e.getMessage());
            }
        }
        opciones(model);
        return "evento-nuevo";
    }

    // ---------- Fotos y videos ----------

    @PostMapping("/eventos/{id}/fotos")
    public String agregarFoto(@PathVariable long id, @RequestParam("archivo") MultipartFile archivo,
                              @RequestParam("descripcion") String descripcion, RedirectAttributes redirect) throws IOException {
        // Primer filtro en el frontend; la API vuelve a validar el contenido real de la imagen.
        if (archivo.isEmpty() || archivo.getSize() > TAMANO_MAXIMO_FOTO || !TIPOS_FOTO.contains(archivo.getContentType())) {
            redirect.addFlashAttribute(ERROR, "Sube una imagen JPG o PNG de máximo 2 MB");
            return REDIRECT_EVENTO + id;
        }
        return ejecutar(id, redirect, "Foto agregada",
                () -> backend.agregarFoto(id, archivo.getBytes(), recortar(descripcion, 120), SesionBackend.tokenActual()));
    }

    // Las fotos se sirven a través del frontend: solo usuarios con sesión pueden verlas y solo con tipos de imagen.
    @GetMapping("/eventos/{id}/fotos/{fotoId}")
    public ResponseEntity<byte[]> foto(@PathVariable long id, @PathVariable long fotoId) {
        ResponseEntity<byte[]> r = backend.foto(id, fotoId, SesionBackend.tokenActual());
        MediaType tipo = r.getHeaders().getContentType();
        if (tipo == null || !TIPOS_FOTO.contains(tipo.toString())) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok()
                .contentType(tipo)
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline")
                .cacheControl(CacheControl.noStore())
                .body(r.getBody());
    }

    @PostMapping("/eventos/{id}/videos")
    public String agregarVideo(@PathVariable long id, @RequestParam("url") String url,
                               @RequestParam("titulo") String titulo, RedirectAttributes redirect) {
        return ejecutar(id, redirect, "Video agregado",
                () -> backend.agregarVideo(id, new VideoRequest(recortar(url, 200), recortar(titulo, 120)), SesionBackend.tokenActual()));
    }

    // ---------- Comentar y valorar ----------

    @PostMapping("/eventos/{id}/comentarios")
    public String comentar(@PathVariable long id, @RequestParam("texto") String texto, RedirectAttributes redirect) {
        String limpio = texto == null ? "" : texto.strip();
        if (limpio.length() < 2 || limpio.length() > 500) {
            redirect.addFlashAttribute(ERROR, "El comentario debe tener entre 2 y 500 caracteres");
            return REDIRECT_EVENTO + id;
        }
        return ejecutar(id, redirect, "Comentario publicado",
                () -> backend.comentar(id, limpio, SesionBackend.tokenActual()));
    }

    // S7: reportar un comentario ofensivo o ilegal. Con 3 reportes se oculta hasta que un administrador lo revise.
    @PostMapping("/eventos/{id}/comentarios/{comentarioId}/reporte")
    public String reportar(@PathVariable long id, @PathVariable long comentarioId, RedirectAttributes redirect) {
        return ejecutar(id, redirect, "Gracias, el comentario fue reportado para revisión",
                () -> backend.reportarComentario(id, comentarioId, SesionBackend.tokenActual()));
    }

    @PostMapping("/eventos/{id}/valoracion")
    public String valorar(@PathVariable long id, @RequestParam("estrellas") int estrellas, RedirectAttributes redirect) {
        if (estrellas < 1 || estrellas > 5) {
            redirect.addFlashAttribute(ERROR, "La valoración debe ser de 1 a 5 estrellas");
            return REDIRECT_EVENTO + id;
        }
        return ejecutar(id, redirect, "¡Gracias por tu valoración!",
                () -> backend.valorar(id, estrellas, SesionBackend.tokenActual()));
    }

    // ---------- Compartir ----------

    @PostMapping("/eventos/{id}/compartir")
    public String compartir(@PathVariable long id, @RequestParam("destino") Destino destino,
                            @RequestParam(name = "mensaje", required = false) String mensaje, RedirectAttributes redirect) {
        String resultado = ejecutar(id, redirect,
                destino.esRedSocial() ? "Listo. Abre el enlace para publicarlo en " + destino.getEtiqueta()
                        : "Compartiste el evento con la comunidad de GamerZone",
                () -> backend.compartir(id, destino, nulo(recortar(mensaje, 200)), SesionBackend.tokenActual()));
        if (destino.esRedSocial()) {
            // La URL la arma el servidor a partir de una lista cerrada de redes (sin redirección abierta).
            redirect.addFlashAttribute("enlaceCompartir", destino.enlace("Te invito a este evento gamer en GamerZone Eventos",
                    urlPublica + "/eventos/" + id));
            redirect.addFlashAttribute("redCompartir", destino.getEtiqueta());
        }
        return resultado;
    }

    // ---------- Apoyo ----------

    private String ejecutar(long id, RedirectAttributes redirect, String exito, Accion accion) {
        try {
            accion.run();
            redirect.addFlashAttribute(MENSAJE, exito);
        } catch (BackendException e) {
            if (e.noAutorizado()) {
                throw e;
            }
            redirect.addFlashAttribute(ERROR, e.getStatus() == 403
                    ? "Solo quien publicó el evento puede agregar fotos y videos" : e.getMessage());
        } catch (IOException e) {
            redirect.addFlashAttribute(ERROR, "No se pudo leer el archivo");
        }
        return REDIRECT_EVENTO + id;
    }

    @FunctionalInterface
    private interface Accion {
        void run() throws IOException;
    }

    private static void opciones(Model model) {
        model.addAttribute("categorias", Categoria.values());
        model.addAttribute("modalidades", Modalidad.values());
        model.addAttribute("juegos", Catalogos.JUEGOS_EVENTO);
    }

    private static boolean vacio(String s) {
        return s == null || s.isBlank();
    }

    private static String nulo(String s) {
        return vacio(s) ? null : s.strip();
    }

    private static String recortar(String s, int max) {
        if (s == null) {
            return null;
        }
        String limpio = s.strip();
        return limpio.length() > max ? limpio.substring(0, max) : limpio;
    }
}
