package cl.duoc.eventosgamer.api.service;

import java.util.List;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import cl.duoc.eventosgamer.api.dto.Dtos.ComentarioDto;
import cl.duoc.eventosgamer.api.dto.Dtos.ComentarioRequest;
import cl.duoc.eventosgamer.api.dto.Dtos.CompartidoDto;
import cl.duoc.eventosgamer.api.dto.Dtos.CompartirRequest;
import cl.duoc.eventosgamer.api.dto.Dtos.ComunidadDto;
import cl.duoc.eventosgamer.api.dto.Dtos.EventoDetalle;
import cl.duoc.eventosgamer.api.dto.Dtos.EventoNuevoRequest;
import cl.duoc.eventosgamer.api.dto.Dtos.FotoDto;
import cl.duoc.eventosgamer.api.dto.Dtos.VideoDto;
import cl.duoc.eventosgamer.api.dto.Dtos.VideoRequest;
import cl.duoc.eventosgamer.api.model.Comentario;
import cl.duoc.eventosgamer.api.model.Compartido;
import cl.duoc.eventosgamer.api.model.Evento;
import cl.duoc.eventosgamer.api.model.EventoFoto;
import cl.duoc.eventosgamer.api.model.EventoVideo;
import cl.duoc.eventosgamer.api.model.Modalidad;
import cl.duoc.eventosgamer.api.model.Rol;
import cl.duoc.eventosgamer.api.model.Usuario;
import cl.duoc.eventosgamer.api.model.ReporteComentario;
import cl.duoc.eventosgamer.api.model.Valoracion;
import cl.duoc.eventosgamer.api.repository.ComentarioRepository;
import cl.duoc.eventosgamer.api.repository.CompartidoRepository;
import cl.duoc.eventosgamer.api.repository.EventoRepository;
import cl.duoc.eventosgamer.api.repository.FotoRepository;
import cl.duoc.eventosgamer.api.repository.ReporteComentarioRepository;
import cl.duoc.eventosgamer.api.repository.UsuarioRepository;
import cl.duoc.eventosgamer.api.repository.ValoracionRepository;
import cl.duoc.eventosgamer.api.repository.VideoRepository;

// Funcionalidades privadas de la Sumativa 2. El usuario siempre se obtiene del token (nunca de un parámetro)
// y cada acción revisa en el servidor si ese usuario tiene permiso sobre el evento.
@Service
@Transactional
public class ComunidadService {

    static final int MAX_FOTOS = 8;
    static final int MAX_VIDEOS = 5;
    static final int UMBRAL_REPORTES = 3;
    private static final int MAX_COMENTARIOS = 50;
    private static final Set<String> JUEGOS_EXTRA = Set.of("Varios");
    private static final Logger log = LoggerFactory.getLogger(ComunidadService.class);

    private final EventoRepository eventos;
    private final UsuarioRepository usuarios;
    private final FotoRepository fotos;
    private final VideoRepository videos;
    private final ComentarioRepository comentarios;
    private final ValoracionRepository valoraciones;
    private final CompartidoRepository compartidos;
    private final ReporteComentarioRepository reportes;
    private final ModeracionService moderacion;

    @SuppressWarnings("java:S107") // un repositorio por tabla de la comunidad
    public ComunidadService(EventoRepository eventos, UsuarioRepository usuarios, FotoRepository fotos,
                            VideoRepository videos, ComentarioRepository comentarios,
                            ValoracionRepository valoraciones, CompartidoRepository compartidos,
                            ReporteComentarioRepository reportes, ModeracionService moderacion) {
        this.eventos = eventos;
        this.usuarios = usuarios;
        this.fotos = fotos;
        this.videos = videos;
        this.comentarios = comentarios;
        this.valoraciones = valoraciones;
        this.compartidos = compartidos;
        this.reportes = reportes;
        this.moderacion = moderacion;
    }

    // ---------- Publicar eventos ----------

    public EventoDetalle publicar(EventoNuevoRequest r, String email) {
        if (!PerfilService.JUEGOS.contains(r.juego()) && !JUEGOS_EXTRA.contains(r.juego())) {
            throw invalido("El juego no está en la lista");
        }
        String direccion = vacioANulo(r.direccion());
        String enlace = vacioANulo(r.enlaceTransmision());
        if (r.modalidad() == Modalidad.PRESENCIAL && direccion == null) {
            throw invalido("Un evento presencial necesita una dirección");
        }
        if (r.modalidad() == Modalidad.ONLINE && enlace == null) {
            throw invalido("Un evento online necesita un enlace de transmisión https");
        }
        Usuario autor = usuario(email);
        Evento nuevo = eventos.save(new Evento(new Evento.DatosEvento(r.nombre().strip(), r.resumen().strip(),
                r.descripcion().strip(), r.categoria(), r.juego(), r.modalidad(), r.fecha(), r.hora(),
                r.ciudad().strip(), direccion, enlace), autor));
        log.info("Evento {} publicado por el usuario {}", nuevo.getId(), autor.getId());
        return EventoDetalle.de(nuevo, comunidad(nuevo, autor));
    }

    // ---------- Detalle con datos de comunidad ----------

    @Transactional(readOnly = true)
    public EventoDetalle detalle(long eventoId, String email) {
        Evento e = evento(eventoId);
        return EventoDetalle.de(e, comunidad(e, usuario(email)));
    }

    private ComunidadDto comunidad(Evento e, Usuario u) {
        long id = e.getId();
        Double promedio = valoraciones.promedio(id);
        Integer mia = valoraciones.findById(new Valoracion.Clave(id, u.getId())).map(Valoracion::getEstrellas).orElse(null);
        return new ComunidadDto(
                e.getPublicadoPor() != null ? e.getPublicadoPor().getNombre() : "GamerZone",
                puedeAgregarMedios(e, u),
                fotos.listar(id).stream().map(f -> new FotoDto(f.getId(), f.getDescripcion())).toList(),
                videos.findByEventoIdOrderByIdAsc(id).stream().map(v -> new VideoDto(v.getYoutubeId(), v.getTitulo())).toList(),
                promedio == null ? 0 : Math.round(promedio * 10) / 10.0,
                valoraciones.total(id),
                mia,
                comentarios.listar(id, PageRequest.of(0, MAX_COMENTARIOS)).stream()
                        .map(c -> new ComentarioDto(c.getId(), c.getUsuario().getNombre(), c.getTexto(), c.getCreado(),
                                c.getUsuario().getId().equals(u.getId()))).toList(),
                compartidos.countByEventoId(id));
    }

    // ---------- Fotos y videos (solo quien publicó el evento o un ADMIN) ----------

    public FotoDto agregarFoto(long eventoId, byte[] datos, String descripcion, String email) {
        Usuario u = usuario(email);
        Evento e = evento(eventoId);
        exigirPermisoMedios(e, u);
        String desc = descripcion == null ? "" : descripcion.strip();
        if (desc.isEmpty() || desc.length() > 120) {
            throw invalido("La descripción de la foto debe tener entre 1 y 120 caracteres");
        }
        if (fotos.countByEventoId(eventoId) >= MAX_FOTOS) {
            throw invalido("El evento ya tiene el máximo de " + MAX_FOTOS + " fotos");
        }
        ImagenSegura.Resultado img = ImagenSegura.validarYRecodificar(datos);
        EventoFoto foto = fotos.save(new EventoFoto(e, img.tipo(), img.contenido(), desc, u));
        log.info("Foto {} agregada al evento {} por el usuario {}", foto.getId(), eventoId, u.getId());
        return new FotoDto(foto.getId(), foto.getDescripcion());
    }

    @Transactional(readOnly = true)
    public EventoFoto foto(long eventoId, long fotoId) {
        return fotos.findByIdAndEventoId(fotoId, eventoId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Foto no encontrada"));
    }

    public VideoDto agregarVideo(long eventoId, VideoRequest r, String email) {
        Usuario u = usuario(email);
        Evento e = evento(eventoId);
        exigirPermisoMedios(e, u);
        String youtubeId = EnlaceYoutube.extraerId(r.url())
                .orElseThrow(() -> invalido("Solo se aceptan enlaces https de YouTube"));
        if (videos.countByEventoId(eventoId) >= MAX_VIDEOS) {
            throw invalido("El evento ya tiene el máximo de " + MAX_VIDEOS + " videos");
        }
        EventoVideo v = videos.save(new EventoVideo(e, youtubeId, r.titulo().strip(), u));
        log.info("Video {} agregado al evento {} por el usuario {}", v.getId(), eventoId, u.getId());
        return new VideoDto(v.getYoutubeId(), v.getTitulo());
    }

    // ---------- Comentar y valorar (cualquier usuario autenticado) ----------

    // El filtro de moderación se aplica antes de guardar y a todos los roles por igual.
    public void comentar(long eventoId, ComentarioRequest r, String email) {
        Usuario u = usuario(email);
        String texto = r.texto().strip();
        exigirTextoPermitido(texto, u);
        comentarios.save(new Comentario(evento(eventoId), u, texto));
    }

    // Reporte de la comunidad: uno por usuario; al llegar a 3 reportes el comentario se oculta
    // hasta que un administrador lo revise. Nadie puede reportar su propio comentario.
    public void reportar(long eventoId, long comentarioId, String email) {
        Usuario u = usuario(email);
        Comentario c = comentarios.findById(comentarioId)
                .filter(x -> x.getEvento().getId() == eventoId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Comentario no encontrado"));
        if (c.getUsuario().getId().equals(u.getId())) {
            throw invalido("No puedes reportar tu propio comentario");
        }
        ReporteComentario.Clave clave = new ReporteComentario.Clave(comentarioId, u.getId());
        if (reportes.existsById(clave)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya reportaste este comentario");
        }
        reportes.save(new ReporteComentario(comentarioId, u.getId()));
        c.sumarReporte();
        if (c.getReportes() >= UMBRAL_REPORTES && c.getEstado() == Comentario.Estado.PUBLICADO) {
            c.moderar(Comentario.Estado.OCULTO, "Ocultado automáticamente por " + UMBRAL_REPORTES + " reportes, pendiente de revisión");
            log.info("Comentario {} ocultado automáticamente por reportes", comentarioId);
        }
        comentarios.save(c);
    }

    private void exigirTextoPermitido(String texto, Usuario u) {
        ModeracionService.Resultado r = moderacion.revisar(texto);
        if (!r.permitido()) {
            log.info("Texto rechazado por moderación ({}) del usuario {}", r.categoria(), u.getId());
            throw invalido(r.mensaje());
        }
    }

    public void valorar(long eventoId, int estrellas, String email) {
        Usuario u = usuario(email);
        evento(eventoId);
        Valoracion v = valoraciones.findById(new Valoracion.Clave(eventoId, u.getId()))
                .orElseGet(() -> new Valoracion(eventoId, u.getId(), estrellas));
        v.setEstrellas(estrellas);
        valoraciones.save(v);
    }

    // ---------- Compartir en el sitio y en redes sociales ----------

    public void compartir(long eventoId, CompartirRequest r, String email) {
        Usuario u = usuario(email);
        String mensaje = vacioANulo(r.mensaje());
        if (mensaje != null) {
            exigirTextoPermitido(mensaje, u);
        }
        compartidos.save(new Compartido(evento(eventoId), u, r.destino(), mensaje));
    }

    @Transactional(readOnly = true)
    public List<CompartidoDto> compartidosRecientes() {
        return compartidos.recientesEnElSitio(PageRequest.of(0, 6)).stream()
                .map(c -> new CompartidoDto(c.getEvento().getId(), c.getEvento().getNombre(),
                        c.getUsuario().getNombre(), c.getMensaje(), c.getCreado()))
                .toList();
    }

    // ---------- Apoyo ----------

    private static boolean puedeAgregarMedios(Evento e, Usuario u) {
        return u.getRol() == Rol.ADMIN
                || (e.getPublicadoPor() != null && e.getPublicadoPor().getId().equals(u.getId()));
    }

    // Control de acceso a nivel de objeto (OWASP A01 / IDOR): no basta con estar autenticado.
    private static void exigirPermisoMedios(Evento e, Usuario u) {
        if (!puedeAgregarMedios(e, u)) {
            log.warn("Usuario {} intentó agregar fotos o videos al evento {} sin ser su autor", u.getId(), e.getId());
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Solo quien publicó el evento puede agregar fotos y videos");
        }
    }

    private Evento evento(long id) {
        return eventos.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Evento no encontrado"));
    }

    private Usuario usuario(String email) {
        // Una cuenta desactivada por un administrador no puede seguir usando la API aunque su token no haya expirado.
        return usuarios.findByEmail(email)
                .filter(Usuario::isActivo)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuario no válido"));
    }

    private static String vacioANulo(String s) {
        return s == null || s.isBlank() ? null : s.strip();
    }

    private static ResponseStatusException invalido(String mensaje) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, mensaje);
    }
}
