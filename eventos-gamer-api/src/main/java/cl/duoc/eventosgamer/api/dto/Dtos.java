package cl.duoc.eventosgamer.api.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;

import cl.duoc.eventosgamer.api.model.Categoria;
import cl.duoc.eventosgamer.api.model.Comentario;
import cl.duoc.eventosgamer.api.model.Rol;
import cl.duoc.eventosgamer.api.model.Compartido;
import cl.duoc.eventosgamer.api.model.Evento;
import cl.duoc.eventosgamer.api.model.Marca;
import cl.duoc.eventosgamer.api.model.SeccionPublicidad;
import cl.duoc.eventosgamer.api.model.Modalidad;
import cl.duoc.eventosgamer.api.model.Servicio;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

// Objetos de entrada y salida de la API: nunca se exponen las entidades JPA directamente.
public final class Dtos {

    private Dtos() {
    }

    public record LoginRequest(
            @NotBlank @Email @Size(max = 100) String email,
            @NotBlank @Size(max = 64) String password) {
    }

    public record LoginResponse(String token, String tipo, long expiraEnSegundos, String email, String nombre, List<String> roles) {
    }

    public record RegistroRequest(
            @NotBlank @Size(min = 2, max = 60) @Pattern(regexp = "^[\\p{L} '’.-]+$") String nombre,
            @NotBlank @Email @Size(max = 100) String email,
            @NotBlank @Size(min = 8, max = 64) @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).+$") String password) {
    }

    public record UsuarioDto(Long id, String nombre, String email, String rol, boolean activo) {
    }

    // ---- Experiencia 3: gestión de usuarios (S6) y moderación de comentarios (S7) ----

    public record CrearUsuarioRequest(
            @NotBlank @Size(min = 2, max = 60) @Pattern(regexp = "^[\\p{L} '’.-]+$") String nombre,
            @NotBlank @Email @Size(max = 100) String email,
            @NotBlank @Size(min = 8, max = 64) @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).+$") String password,
            @NotNull Rol rol) {
    }

    public record CambioRolRequest(@NotNull Rol rol) {
    }

    public record CambioEstadoRequest(@NotNull Boolean activo) {
    }

    public record ModerarRequest(@NotNull Comentario.Estado estado, @Size(max = 200) String motivo) {
    }

    public record ComentarioModeracionDto(Long id, Long eventoId, String evento, String autor, String texto,
                                          String estado, String motivo, int reportes, Instant creado) {
    }

    public record EventoResumen(Long id, String nombre, String resumen, Categoria categoria, String juego,
                                Modalidad modalidad, LocalDate fecha, LocalTime hora, String ciudad,
                                String afiche, int popularidad, boolean destacado) {

        public static EventoResumen de(Evento e) {
            return new EventoResumen(e.getId(), e.getNombre(), e.getResumen(), e.getCategoria(), e.getJuego(),
                    e.getModalidad(), e.getFecha(), e.getHora(), e.getCiudad(), e.getAfiche(),
                    e.getPopularidad(), e.isDestacado());
        }
    }

    public record ItemAgendaDto(LocalTime horaInicio, LocalTime horaFin, String actividad) {
    }

    public record EventoDetalle(Long id, String nombre, String resumen, String descripcion, Categoria categoria,
                                String juego, Modalidad modalidad, LocalDate fecha, LocalTime hora, String ciudad,
                                String direccion, String enlaceTransmision, String afiche, boolean destacado,
                                List<String> organizadores, List<String> expositores, List<String> requisitos,
                                Set<Servicio> servicios, List<ItemAgendaDto> agenda, ComunidadDto comunidad) {

        public static EventoDetalle de(Evento e, ComunidadDto comunidad) {
            return new EventoDetalle(e.getId(), e.getNombre(), e.getResumen(), e.getDescripcion(), e.getCategoria(),
                    e.getJuego(), e.getModalidad(), e.getFecha(), e.getHora(), e.getCiudad(), e.getDireccion(),
                    e.getEnlaceTransmision(), e.getAfiche(), e.isDestacado(), List.copyOf(e.getOrganizadores()),
                    List.copyOf(e.getExpositores()), List.copyOf(e.getRequisitos()), Set.copyOf(e.getServicios()),
                    e.getAgenda().stream()
                            .map(a -> new ItemAgendaDto(a.getHoraInicio(), a.getHoraFin(), a.getActividad()))
                            .toList(),
                    comunidad);
        }
    }

    // ---- Sumativa 2: publicar eventos, fotos y videos, compartir, comentar y valorar ----

    public record EventoNuevoRequest(
            @NotBlank @Size(min = 5, max = 120) String nombre,
            @NotBlank @Size(min = 10, max = 255) String resumen,
            @NotBlank @Size(min = 20, max = 2000) String descripcion,
            @NotNull Categoria categoria,
            @NotBlank @Size(max = 60) String juego,
            @NotNull Modalidad modalidad,
            @NotNull @FutureOrPresent LocalDate fecha,
            @NotNull LocalTime hora,
            @NotBlank @Size(max = 60) @Pattern(regexp = "^[\\p{L} .'’-]+$") String ciudad,
            @Size(max = 200) String direccion,
            @Size(max = 200) @Pattern(regexp = "^https://[^\\s<>\"']+$") String enlaceTransmision) {
    }

    public record FotoDto(Long id, String descripcion) {
    }

    public record VideoDto(String youtubeId, String titulo) {
    }

    public record ComentarioDto(Long id, String autor, String texto, Instant creado, boolean propio) {
    }

    public record ComunidadDto(String publicadoPor, boolean puedeAgregarMedios, List<FotoDto> fotos,
                               List<VideoDto> videos, double promedioEstrellas, long totalValoraciones,
                               Integer miValoracion, List<ComentarioDto> comentarios, long vecesCompartido) {
    }

    public record VideoRequest(
            @NotBlank @Size(max = 200) String url,
            @NotBlank @Size(min = 3, max = 120) String titulo) {
    }

    public record ComentarioRequest(@NotBlank @Size(min = 2, max = 500) String texto) {
    }

    public record ValoracionRequest(@NotNull @Min(1) @Max(5) Integer estrellas) {
    }

    public record CompartirRequest(@NotNull Compartido.Destino destino, @Size(max = 200) String mensaje) {
    }

    public record CompartidoDto(Long eventoId, String evento, String autor, String mensaje, Instant creado) {
    }

    public record InicioDto(List<EventoResumen> recientes, List<EventoResumen> populares, List<EventoResumen> destacados) {
    }

    public record FiltrosDto(List<Categoria> categorias, List<String> juegos, List<String> ciudades, List<Modalidad> modalidades) {
    }

    public record PerfilDto(
            @NotBlank @Pattern(regexp = "^[A-Za-z0-9_]{3,20}$") String gamertag,
            @NotBlank @Size(max = 20) String avatar,
            @NotNull @Size(max = 10) List<@NotBlank @Size(max = 60) String> juegos,
            boolean notificarCorreo,
            boolean notificarNuevosEventos,
            boolean notificarRecordatorios) {
    }

    public record ErrorDto(int status, String error, String mensaje) {
    }

    // ---- EFT: portal de empresas (marcas, espacios publicitarios y presencia en eventos) ----

    // Nombre de la empresa: se permiten dígitos y "&" (p. ej. "3D Games & Co."), a diferencia del nombre de una persona.
    public record RegistroEmpresaRequest(
            @NotBlank @Size(min = 2, max = 60) @Pattern(regexp = "^[\\p{L}\\d &'’.,-]+$") String nombre,
            @NotBlank @Email @Size(max = 100) String email,
            @NotBlank @Size(min = 8, max = 64) @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).+$") String password) {
    }

    public record MarcaRequest(
            @NotBlank @Size(min = 2, max = 40) @Pattern(regexp = "^[\\p{L}\\d &'’.,!-]+$") String nombre,
            @NotBlank @Size(min = 10, max = 160) String mensaje,
            @Size(max = 60) String oferta,
            @NotNull @Min(1) @Max(3) Integer tema,
            @Size(max = 200) @Pattern(regexp = "^https://[^\\s<>\"']+$") String sitioWeb,
            @NotNull @Size(max = 3) Set<@NotNull SeccionPublicidad> secciones,
            @NotNull @Size(max = 20) Set<@NotNull @Positive Long> eventos,
            boolean activa) {
    }

    public record MarcaDto(Long id, String nombre, String mensaje, String oferta, int tema, String sitioWeb,
                           Set<SeccionPublicidad> secciones, List<Long> eventos, boolean activa) {

        public static MarcaDto de(Marca m) {
            return new MarcaDto(m.getId(), m.getNombre(), m.getMensaje(), m.getOferta(), m.getTema(), m.getSitioWeb(),
                    Set.copyOf(m.getSecciones()), m.getEventos().stream().sorted().toList(), m.isActiva());
        }
    }

    // Lo que se muestra públicamente de una marca: nunca datos de la cuenta de la empresa.
    public record PublicidadDto(String marca, String mensaje, String oferta, int tema, String sitioWeb) {

        public static PublicidadDto de(Marca m) {
            return new PublicidadDto(m.getNombre(), m.getMensaje(), m.getOferta(), m.getTema(), m.getSitioWeb());
        }
    }
}
