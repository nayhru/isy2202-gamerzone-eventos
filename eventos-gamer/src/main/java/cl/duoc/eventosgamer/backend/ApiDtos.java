package cl.duoc.eventosgamer.backend;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;

import cl.duoc.eventosgamer.model.Categoria;
import cl.duoc.eventosgamer.model.Destino;
import cl.duoc.eventosgamer.model.Modalidad;
import cl.duoc.eventosgamer.model.Servicio;

// Contratos JSON de la API backend (eventos-gamer-api).
public final class ApiDtos {

    private ApiDtos() {
    }

    public record LoginRequest(String email, String password) {
    }

    public record LoginResponse(String token, String tipo, long expiraEnSegundos, String email, String nombre, List<String> roles) {
    }

    public record RegistroRequest(String nombre, String email, String password) {
    }

    public record UsuarioDto(Long id, String nombre, String email, String rol, boolean activo) {
    }

    // ---- Experiencia 3: gestión de usuarios (S6) y moderación de comentarios (S7) ----

    public record CrearUsuarioRequest(String nombre, String email, String password, String rol) {
    }

    public record CambioRolRequest(String rol) {
    }

    public record CambioEstadoRequest(boolean activo) {
    }

    public record ModerarRequest(String estado, String motivo) {
    }

    public record ComentarioModeracion(Long id, Long eventoId, String evento, String autor, String texto,
                                       String estado, String motivo, int reportes, Instant creado) {
    }

    public record EventoResumen(Long id, String nombre, String resumen, Categoria categoria, String juego,
                                Modalidad modalidad, LocalDate fecha, LocalTime hora, String ciudad,
                                String afiche, int popularidad, boolean destacado) {
    }

    public record ItemAgenda(LocalTime horaInicio, LocalTime horaFin, String actividad) {
    }

    public record EventoDetalle(Long id, String nombre, String resumen, String descripcion, Categoria categoria,
                                String juego, Modalidad modalidad, LocalDate fecha, LocalTime hora, String ciudad,
                                String direccion, String enlaceTransmision, String afiche, boolean destacado,
                                List<String> organizadores, List<String> expositores, List<String> requisitos,
                                Set<Servicio> servicios, List<ItemAgenda> agenda, Comunidad comunidad) {
    }

    // ---- Sumativa 2: publicar eventos, fotos y videos, compartir, comentar y valorar ----

    public record EventoNuevo(String nombre, String resumen, String descripcion, Categoria categoria, String juego,
                              Modalidad modalidad, LocalDate fecha, LocalTime hora, String ciudad,
                              String direccion, String enlaceTransmision) {
    }

    public record Foto(Long id, String descripcion) {
    }

    public record Video(String youtubeId, String titulo) {
    }

    public record Comentario(Long id, String autor, String texto, Instant creado, boolean propio) {

        public java.time.LocalDateTime creadoLocal() {
            return creado == null ? null : java.time.LocalDateTime.ofInstant(creado, java.time.ZoneId.of("America/Santiago"));
        }
    }

    public record Comunidad(String publicadoPor, boolean puedeAgregarMedios, List<Foto> fotos, List<Video> videos,
                            double promedioEstrellas, long totalValoraciones, Integer miValoracion,
                            List<Comentario> comentarios, long vecesCompartido) {
    }

    public record VideoRequest(String url, String titulo) {
    }

    public record ComentarioRequest(String texto) {
    }

    public record ValoracionRequest(int estrellas) {
    }

    public record CompartirRequest(Destino destino, String mensaje) {
    }

    public record Compartido(Long eventoId, String evento, String autor, String mensaje, Instant creado) {
    }

    public record Inicio(List<EventoResumen> recientes, List<EventoResumen> populares, List<EventoResumen> destacados) {
    }

    public record Filtros(List<Categoria> categorias, List<String> juegos, List<String> ciudades, List<Modalidad> modalidades) {
    }

    public record PerfilDto(String gamertag, String avatar, List<String> juegos, boolean notificarCorreo,
                            boolean notificarNuevosEventos, boolean notificarRecordatorios) {
    }

    // ---- EFT: portal de empresas ----

    public record RegistroEmpresaRequest(String nombre, String email, String password) {
    }

    public record MarcaRequest(String nombre, String mensaje, String oferta, Integer tema, String sitioWeb,
                               Set<String> secciones, Set<Long> eventos, boolean activa) {
    }

    public record Marca(Long id, String nombre, String mensaje, String oferta, int tema, String sitioWeb,
                        Set<String> secciones, List<Long> eventos, boolean activa) {
    }

    public record Publicidad(String marca, String mensaje, String oferta, int tema, String sitioWeb) {
    }
}
