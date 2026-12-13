package cl.duoc.eventosgamer.api.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import cl.duoc.eventosgamer.api.dto.Dtos.ComentarioRequest;
import cl.duoc.eventosgamer.api.dto.Dtos.CompartidoDto;
import cl.duoc.eventosgamer.api.dto.Dtos.CompartirRequest;
import cl.duoc.eventosgamer.api.dto.Dtos.EventoDetalle;
import cl.duoc.eventosgamer.api.dto.Dtos.EventoNuevoRequest;
import cl.duoc.eventosgamer.api.dto.Dtos.FotoDto;
import cl.duoc.eventosgamer.api.dto.Dtos.VideoDto;
import cl.duoc.eventosgamer.api.dto.Dtos.VideoRequest;
import cl.duoc.eventosgamer.api.model.Categoria;
import cl.duoc.eventosgamer.api.model.Comentario;
import cl.duoc.eventosgamer.api.model.Compartido;
import cl.duoc.eventosgamer.api.model.Evento;
import cl.duoc.eventosgamer.api.model.EventoFoto;
import cl.duoc.eventosgamer.api.model.EventoVideo;
import cl.duoc.eventosgamer.api.model.Modalidad;
import cl.duoc.eventosgamer.api.model.ReporteComentario;
import cl.duoc.eventosgamer.api.model.Rol;
import cl.duoc.eventosgamer.api.model.Usuario;
import cl.duoc.eventosgamer.api.model.Valoracion;
import cl.duoc.eventosgamer.api.repository.ComentarioRepository;
import cl.duoc.eventosgamer.api.repository.CompartidoRepository;
import cl.duoc.eventosgamer.api.repository.EventoRepository;
import cl.duoc.eventosgamer.api.repository.FotoRepository;
import cl.duoc.eventosgamer.api.repository.ReporteComentarioRepository;
import cl.duoc.eventosgamer.api.repository.UsuarioRepository;
import cl.duoc.eventosgamer.api.repository.ValoracionRepository;
import cl.duoc.eventosgamer.api.repository.VideoRepository;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("ComunidadService: publicar, fotos, videos, comentarios, reportes, valoraciones y compartidos")
class ComunidadServiceTest {

    @Mock private EventoRepository eventos;
    @Mock private UsuarioRepository usuarios;
    @Mock private FotoRepository fotos;
    @Mock private VideoRepository videos;
    @Mock private ComentarioRepository comentarios;
    @Mock private ValoracionRepository valoraciones;
    @Mock private CompartidoRepository compartidos;
    @Mock private ReporteComentarioRepository reportes;

    // Se usa el filtro real (espiado) para comprobar que se aplica igual a todos los roles.
    @Spy private ModeracionService moderacion = new ModeracionService();

    @InjectMocks
    private ComunidadService servicio;

    private Usuario autor;
    private Usuario otro;
    private Usuario admin;
    private Evento evento;

    private static Usuario usuario(long id, String email, String nombre, Rol rol) {
        Usuario u = new Usuario(email, nombre, "hash", rol);
        ReflectionTestUtils.setField(u, "id", id);
        return u;
    }

    private static Evento evento(long id, Usuario publicadoPor) {
        Evento e = new Evento(new Evento.DatosEvento("Copa Valorant", "Resumen de la copa", "Descripción de la copa",
                Categoria.ESPORTS, "Valorant", Modalidad.ONLINE, LocalDate.now().plusDays(3), LocalTime.NOON,
                "Santiago", null, "https://twitch.tv/copa"), publicadoPor);
        ReflectionTestUtils.setField(e, "id", id);
        return e;
    }

    private static Comentario comentario(long id, Evento e, Usuario u) {
        Comentario c = new Comentario(e, u, "Comentario de prueba");
        ReflectionTestUtils.setField(c, "id", id);
        return c;
    }

    private static byte[] png() throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(20, 10, BufferedImage.TYPE_INT_RGB), "png", out);
        return out.toByteArray();
    }

    private static HttpStatus estado(Throwable e) {
        return HttpStatus.valueOf(((ResponseStatusException) e).getStatusCode().value());
    }

    @BeforeEach
    void preparar() {
        autor = usuario(1L, "autor@correo.cl", "Camila Rojas", Rol.USER);
        otro = usuario(2L, "otro@correo.cl", "Diego Muñoz", Rol.USER);
        admin = usuario(3L, "admin@correo.cl", "Admin", Rol.ADMIN);
        evento = evento(10L, autor);
        when(usuarios.findByEmail("autor@correo.cl")).thenReturn(Optional.of(autor));
        when(usuarios.findByEmail("otro@correo.cl")).thenReturn(Optional.of(otro));
        when(usuarios.findByEmail("admin@correo.cl")).thenReturn(Optional.of(admin));
        when(eventos.findById(10L)).thenReturn(Optional.of(evento));
        when(valoraciones.findById(any())).thenReturn(Optional.empty());
    }

    private EventoNuevoRequest solicitud(String juego, Modalidad modalidad, String direccion, String enlace) {
        return new EventoNuevoRequest("  Copa Valorant  ", " Resumen de la copa ", " Descripción de la copa larga ",
                Categoria.ESPORTS, juego, modalidad, LocalDate.now(), LocalTime.NOON, " Santiago ", direccion, enlace);
    }

    @Nested
    @DisplayName("Publicar eventos")
    class Publicar {

        @Test
        @DisplayName("Publica un evento online, limpia espacios y el autor puede agregar medios")
        void publicaEvento() {
            // Arrange
            when(eventos.save(any(Evento.class))).thenAnswer(inv -> {
                Evento e = inv.getArgument(0);
                ReflectionTestUtils.setField(e, "id", 20L);
                return e;
            });

            // Act
            EventoDetalle d = servicio.publicar(solicitud("Valorant", Modalidad.ONLINE, "  ", "https://twitch.tv/copa"), "autor@correo.cl");

            // Assert
            assertThat(d.id()).isEqualTo(20L);
            assertThat(d.nombre()).isEqualTo("Copa Valorant");
            assertThat(d.ciudad()).isEqualTo("Santiago");
            assertThat(d.direccion()).isNull();
            assertThat(d.comunidad().publicadoPor()).isEqualTo("Camila Rojas");
            assertThat(d.comunidad().puedeAgregarMedios()).isTrue();
            assertThat(d.comunidad().promedioEstrellas()).isZero();
        }

        @Test
        @DisplayName("Acepta el juego comodín 'Varios' para eventos presenciales con dirección")
        void aceptaVarios() {
            // Arrange
            when(eventos.save(any(Evento.class))).thenAnswer(inv -> {
                Evento e = inv.getArgument(0);
                ReflectionTestUtils.setField(e, "id", 21L);
                return e;
            });

            // Act
            EventoDetalle d = servicio.publicar(solicitud("Varios", Modalidad.PRESENCIAL, "Av. Siempre Viva 742", null), "autor@correo.cl");

            // Assert
            assertThat(d.juego()).isEqualTo("Varios");
            assertThat(d.direccion()).isEqualTo("Av. Siempre Viva 742");
        }

        @Test
        @DisplayName("Rechaza juegos fuera de la lista, presencial sin dirección y online sin enlace")
        void rechazaDatosInconsistentes() {
            // Arrange
            EventoNuevoRequest juegoInvalido = solicitud("Juego Pirata", Modalidad.ONLINE, null, "https://x.cl");
            EventoNuevoRequest sinDireccion = solicitud("Valorant", Modalidad.PRESENCIAL, null, null);
            EventoNuevoRequest sinEnlace = solicitud("Valorant", Modalidad.ONLINE, "Calle 1", " ");

            // Act - Assert
            assertThatThrownBy(() -> servicio.publicar(juegoInvalido, "autor@correo.cl")).hasMessageContaining("juego");
            assertThatThrownBy(() -> servicio.publicar(sinDireccion, "autor@correo.cl")).hasMessageContaining("dirección");
            assertThatThrownBy(() -> servicio.publicar(sinEnlace, "autor@correo.cl")).hasMessageContaining("enlace");
            verify(eventos, never()).save(any());
        }

        @Test
        @DisplayName("Una cuenta desactivada no puede publicar aunque su token siga vigente")
        void cuentaDesactivada() {
            // Arrange
            autor.setActivo(false);

            // Act - Assert
            assertThatThrownBy(() -> servicio.publicar(solicitud("Valorant", Modalidad.ONLINE, null, "https://x.cl"), "autor@correo.cl"))
                    .satisfies(e -> assertThat(estado(e)).isEqualTo(HttpStatus.UNAUTHORIZED));
        }
    }

    @Nested
    @DisplayName("Detalle con datos de la comunidad")
    class Detalle {

        @Test
        @DisplayName("Calcula promedio redondeado, mi valoración y marca mis comentarios como propios")
        void detalleCompleto() {
            // Arrange
            Comentario mio = comentario(100L, evento, otro);
            Comentario ajeno = comentario(101L, evento, autor);
            when(valoraciones.promedio(10L)).thenReturn(4.26);
            when(valoraciones.total(10L)).thenReturn(7L);
            when(valoraciones.findById(new Valoracion.Clave(10L, 2L))).thenReturn(Optional.of(new Valoracion(10L, 2L, 5)));
            when(comentarios.listar(anyLong(), any())).thenReturn(List.of(mio, ajeno));
            when(compartidos.countByEventoId(10L)).thenReturn(3L);
            when(videos.findByEventoIdOrderByIdAsc(10L)).thenReturn(List.of(new EventoVideo(evento, "dQw4w9WgXcQ", "Tráiler", autor)));
            FotoRepository.FotoInfo info = new FotoRepository.FotoInfo() {
                public Long getId() { return 5L; }
                public String getDescripcion() { return "Podio"; }
            };
            when(fotos.listar(10L)).thenReturn(List.of(info));

            // Act
            EventoDetalle d = servicio.detalle(10L, "otro@correo.cl");

            // Assert
            assertThat(d.comunidad().promedioEstrellas()).isEqualTo(4.3);
            assertThat(d.comunidad().totalValoraciones()).isEqualTo(7L);
            assertThat(d.comunidad().miValoracion()).isEqualTo(5);
            assertThat(d.comunidad().vecesCompartido()).isEqualTo(3L);
            assertThat(d.comunidad().puedeAgregarMedios()).isFalse();
            assertThat(d.comunidad().comentarios()).extracting(c -> c.propio()).containsExactly(true, false);
            assertThat(d.comunidad().fotos()).containsExactly(new FotoDto(5L, "Podio"));
            assertThat(d.comunidad().videos()).containsExactly(new VideoDto("dQw4w9WgXcQ", "Tráiler"));
        }

        @Test
        @DisplayName("Un evento sin autor se muestra como de GamerZone y un ADMIN puede agregarle medios")
        void eventoSinAutor() {
            // Arrange
            Evento institucional = evento(11L, null);
            when(eventos.findById(11L)).thenReturn(Optional.of(institucional));

            // Act
            EventoDetalle paraAdmin = servicio.detalle(11L, "admin@correo.cl");
            EventoDetalle paraUsuario = servicio.detalle(11L, "otro@correo.cl");

            // Assert
            assertThat(paraAdmin.comunidad().publicadoPor()).isEqualTo("GamerZone");
            assertThat(paraAdmin.comunidad().puedeAgregarMedios()).isTrue();
            assertThat(paraUsuario.comunidad().puedeAgregarMedios()).isFalse();
        }

        @Test
        @DisplayName("Un evento inexistente responde 404")
        void eventoInexistente() {
            // Arrange
            when(eventos.findById(99L)).thenReturn(Optional.empty());

            // Act - Assert
            assertThatThrownBy(() -> servicio.detalle(99L, "otro@correo.cl"))
                    .satisfies(e -> assertThat(estado(e)).isEqualTo(HttpStatus.NOT_FOUND));
        }
    }

    @Nested
    @DisplayName("Fotos y videos: solo el autor o un ADMIN (control de acceso por objeto)")
    class Medios {

        @Test
        @DisplayName("Otro usuario autenticado recibe 403 al agregar fotos o videos a un evento ajeno")
        void otroUsuario403() {
            // Arrange
            VideoRequest video = new VideoRequest("https://youtu.be/dQw4w9WgXcQ", "Tráiler");

            // Act - Assert
            assertThatThrownBy(() -> servicio.agregarFoto(10L, new byte[] {1}, "Foto", "otro@correo.cl"))
                    .satisfies(e -> assertThat(estado(e)).isEqualTo(HttpStatus.FORBIDDEN));
            assertThatThrownBy(() -> servicio.agregarVideo(10L, video, "otro@correo.cl"))
                    .satisfies(e -> assertThat(estado(e)).isEqualTo(HttpStatus.FORBIDDEN));
        }

        @Test
        @DisplayName("El autor agrega una foto válida y se guarda recodificada")
        void autorAgregaFoto() throws Exception {
            // Arrange
            when(fotos.countByEventoId(10L)).thenReturn(0L);
            when(fotos.save(any(EventoFoto.class))).thenAnswer(inv -> inv.getArgument(0));

            // Act
            FotoDto dto = servicio.agregarFoto(10L, png(), "  Podio final  ", "autor@correo.cl");

            // Assert
            ArgumentCaptor<EventoFoto> guardada = ArgumentCaptor.forClass(EventoFoto.class);
            verify(fotos).save(guardada.capture());
            assertThat(guardada.getValue().getTipo()).isEqualTo("image/png");
            assertThat(dto.descripcion()).isEqualTo("Podio final");
        }

        @Test
        @DisplayName("Rechaza descripciones vacías o largas y el exceso de fotos")
        void validacionesDeFoto() {
            // Arrange
            when(fotos.countByEventoId(10L)).thenReturn((long) ComunidadService.MAX_FOTOS);

            // Act - Assert
            assertThatThrownBy(() -> servicio.agregarFoto(10L, new byte[] {1}, null, "admin@correo.cl")).hasMessageContaining("descripción");
            assertThatThrownBy(() -> servicio.agregarFoto(10L, new byte[] {1}, "x".repeat(121), "admin@correo.cl")).hasMessageContaining("descripción");
            assertThatThrownBy(() -> servicio.agregarFoto(10L, new byte[] {1}, "Foto", "admin@correo.cl")).hasMessageContaining("máximo");
        }

        @Test
        @DisplayName("foto entrega la imagen del evento o 404 si no pertenece a ese evento")
        void obtenerFoto() {
            // Arrange
            EventoFoto foto = new EventoFoto(evento, "image/png", new byte[] {1}, "Foto", autor);
            when(fotos.findByIdAndEventoId(5L, 10L)).thenReturn(Optional.of(foto));
            when(fotos.findByIdAndEventoId(5L, 11L)).thenReturn(Optional.empty());

            // Act
            EventoFoto encontrada = servicio.foto(10L, 5L);

            // Assert
            assertThat(encontrada).isSameAs(foto);
            assertThatThrownBy(() -> servicio.foto(11L, 5L)).satisfies(e -> assertThat(estado(e)).isEqualTo(HttpStatus.NOT_FOUND));
        }

        @Test
        @DisplayName("El autor agrega un video de YouTube; enlaces no válidos o el exceso de videos se rechazan")
        void videos() {
            // Arrange
            when(videos.countByEventoId(10L)).thenReturn(0L);
            when(videos.save(any(EventoVideo.class))).thenAnswer(inv -> inv.getArgument(0));

            // Act
            VideoDto dto = servicio.agregarVideo(10L, new VideoRequest("https://www.youtube.com/watch?v=dQw4w9WgXcQ", " Tráiler "), "autor@correo.cl");

            // Assert
            assertThat(dto).isEqualTo(new VideoDto("dQw4w9WgXcQ", "Tráiler"));
            assertThatThrownBy(() -> servicio.agregarVideo(10L, new VideoRequest("https://evil.com/watch?v=dQw4w9WgXcQ", "x"), "autor@correo.cl"))
                    .hasMessageContaining("YouTube");
            when(videos.countByEventoId(10L)).thenReturn((long) ComunidadService.MAX_VIDEOS);
            assertThatThrownBy(() -> servicio.agregarVideo(10L, new VideoRequest("https://youtu.be/dQw4w9WgXcQ", "x"), "autor@correo.cl"))
                    .hasMessageContaining("máximo");
        }
    }

    // Trato igualitario: el filtro de moderación se aplica antes de guardar y a todos los roles por igual.
    // Un ADMIN no tiene permiso para publicar lo que a un usuario se le rechaza.
    @Nested
    @DisplayName("Trato igualitario: la moderación aplica igual a ADMIN y USER")
    class ModeracionIgualitaria {

        @ParameterizedTest(name = "Comentario ofensivo de {0} se rechaza")
        @EnumSource(Rol.class)
        @DisplayName("Un comentario ofensivo se rechaza con el mismo mensaje sin importar el rol")
        void comentarioOfensivoRechazadoParaTodos(Rol rol) {
            // Arrange
            String email = rol == Rol.ADMIN ? "admin@correo.cl" : "otro@correo.cl";
            ComentarioRequest req = new ComentarioRequest("Eres un 1mb3cil");

            // Act - Assert
            assertThatThrownBy(() -> servicio.comentar(10L, req, email))
                    .isInstanceOf(ResponseStatusException.class)
                    .hasMessageContaining("normas de la comunidad (lenguaje ofensivo)")
                    .satisfies(e -> assertThat(estado(e)).isEqualTo(HttpStatus.BAD_REQUEST));
            verify(comentarios, never()).save(any());
        }

        @ParameterizedTest(name = "Comentario normal de {0} se guarda")
        @EnumSource(Rol.class)
        @DisplayName("Un comentario normal se guarda igual para cualquier rol")
        void comentarioNormalGuardadoParaTodos(Rol rol) {
            // Arrange
            String email = rol == Rol.ADMIN ? "admin@correo.cl" : "otro@correo.cl";

            // Act
            servicio.comentar(10L, new ComentarioRequest("  ¡Qué buena la final, weón!  "), email);

            // Assert
            ArgumentCaptor<Comentario> guardado = ArgumentCaptor.forClass(Comentario.class);
            verify(comentarios).save(guardado.capture());
            assertThat(guardado.getValue().getTexto()).isEqualTo("¡Qué buena la final, weón!");
            verify(moderacion).revisar("¡Qué buena la final, weón!");
        }

        @ParameterizedTest(name = "Mensaje ofensivo al compartir de {0} se rechaza")
        @EnumSource(Rol.class)
        @DisplayName("El mensaje al compartir pasa por el mismo filtro para todos los roles")
        void compartirOfensivoRechazado(Rol rol) {
            // Arrange
            String email = rol == Rol.ADMIN ? "admin@correo.cl" : "otro@correo.cl";

            // Act - Assert
            assertThatThrownBy(() -> servicio.compartir(10L, new CompartirRequest(Compartido.Destino.SITIO, "te voy a matar"), email))
                    .hasMessageContaining("amenazas");
            verify(compartidos, never()).save(any());
        }
    }

    // Ética: el sistema de reportes no debe permitir que una sola persona oculte comentarios ajenos
    // ni que alguien abuse reportando su propio comentario. Con 3 reportes distintos se oculta hasta revisión.
    @Nested
    @DisplayName("Ética: reportes de la comunidad")
    class Reportes {

        private Comentario c;

        @BeforeEach
        void prepararComentario() {
            c = comentario(100L, evento, autor);
            when(comentarios.findById(100L)).thenReturn(Optional.of(c));
        }

        @Test
        @DisplayName("Un primer reporte suma 1 y el comentario sigue publicado")
        void primerReporte() {
            // Arrange
            when(reportes.existsById(new ReporteComentario.Clave(100L, 2L))).thenReturn(false);

            // Act
            servicio.reportar(10L, 100L, "otro@correo.cl");

            // Assert
            assertThat(c.getReportes()).isEqualTo(1);
            assertThat(c.getEstado()).isEqualTo(Comentario.Estado.PUBLICADO);
            verify(reportes).save(any(ReporteComentario.class));
            verify(comentarios).save(c);
        }

        @Test
        @DisplayName("Al tercer reporte el comentario se oculta automáticamente con un motivo (no se borra)")
        void tercerReporteOculta() {
            // Arrange
            c.sumarReporte();
            c.sumarReporte();

            // Act
            servicio.reportar(10L, 100L, "otro@correo.cl");

            // Assert
            assertThat(c.getEstado()).isEqualTo(Comentario.Estado.OCULTO);
            assertThat(c.getMotivoModeracion()).contains("3 reportes");
            assertThat(c.getTexto()).isEqualTo("Comentario de prueba");
            verify(comentarios, never()).delete(any());
        }

        @Test
        @DisplayName("Un comentario ya ocultado por un admin conserva el motivo del admin")
        void yaOcultoConservaMotivo() {
            // Arrange
            c.moderar(Comentario.Estado.OCULTO, "Motivo del admin");
            c.sumarReporte();
            c.sumarReporte();

            // Act
            servicio.reportar(10L, 100L, "admin@correo.cl");

            // Assert
            assertThat(c.getReportes()).isEqualTo(3);
            assertThat(c.getMotivoModeracion()).isEqualTo("Motivo del admin");
        }

        @Test
        @DisplayName("Nadie puede reportar su propio comentario")
        void noReportaPropio() {
            // Arrange - Act - Assert
            assertThatThrownBy(() -> servicio.reportar(10L, 100L, "autor@correo.cl"))
                    .hasMessageContaining("propio comentario");
            assertThat(c.getReportes()).isZero();
        }

        @Test
        @DisplayName("La misma persona no puede reportar dos veces (409)")
        void noReportaDosVeces() {
            // Arrange
            when(reportes.existsById(new ReporteComentario.Clave(100L, 2L))).thenReturn(true);

            // Act - Assert
            assertThatThrownBy(() -> servicio.reportar(10L, 100L, "otro@correo.cl"))
                    .satisfies(e -> assertThat(estado(e)).isEqualTo(HttpStatus.CONFLICT));
            assertThat(c.getReportes()).isZero();
        }

        @Test
        @DisplayName("Un comentario inexistente o de otro evento responde 404")
        void comentarioDeOtroEvento() {
            // Arrange
            when(comentarios.findById(999L)).thenReturn(Optional.empty());

            // Act - Assert
            assertThatThrownBy(() -> servicio.reportar(11L, 100L, "otro@correo.cl"))
                    .satisfies(e -> assertThat(estado(e)).isEqualTo(HttpStatus.NOT_FOUND));
            assertThatThrownBy(() -> servicio.reportar(10L, 999L, "otro@correo.cl"))
                    .satisfies(e -> assertThat(estado(e)).isEqualTo(HttpStatus.NOT_FOUND));
        }

        @Test
        @DisplayName("El comentario de un ADMIN también se puede reportar (nadie queda exento)")
        void comentarioDeAdminSeReporta() {
            // Arrange
            Comentario deAdmin = comentario(200L, evento, admin);
            when(comentarios.findById(200L)).thenReturn(Optional.of(deAdmin));

            // Act
            servicio.reportar(10L, 200L, "otro@correo.cl");

            // Assert
            assertThat(deAdmin.getReportes()).isEqualTo(1);
        }
    }

    @Nested
    @DisplayName("Valorar y compartir")
    class ValorarYCompartir {

        @Test
        @DisplayName("La primera valoración se crea y una segunda la actualiza")
        void valorar() {
            // Arrange
            Valoracion existente = new Valoracion(10L, 2L, 2);

            // Act
            servicio.valorar(10L, 4, "otro@correo.cl");
            when(valoraciones.findById(new Valoracion.Clave(10L, 2L))).thenReturn(Optional.of(existente));
            servicio.valorar(10L, 5, "otro@correo.cl");

            // Assert
            assertThat(existente.getEstrellas()).isEqualTo(5);
            verify(valoraciones).save(existente);
        }

        @Test
        @DisplayName("Compartir sin mensaje o con mensaje en blanco guarda el mensaje como nulo")
        void compartirSinMensaje() {
            // Arrange
            ArgumentCaptor<Compartido> guardado = ArgumentCaptor.forClass(Compartido.class);

            // Act
            servicio.compartir(10L, new CompartirRequest(Compartido.Destino.WHATSAPP, "   "), "otro@correo.cl");

            // Assert
            verify(compartidos).save(guardado.capture());
            assertThat(guardado.getValue().getMensaje()).isNull();
            verify(moderacion, never()).revisar(any());
        }

        @Test
        @DisplayName("Compartir con un mensaje permitido lo guarda limpio")
        void compartirConMensaje() {
            // Arrange
            ArgumentCaptor<Compartido> guardado = ArgumentCaptor.forClass(Compartido.class);

            // Act
            servicio.compartir(10L, new CompartirRequest(Compartido.Destino.SITIO, "  ¡Nos vemos en la final!  "), "otro@correo.cl");

            // Assert
            verify(compartidos).save(guardado.capture());
            assertThat(guardado.getValue().getMensaje()).isEqualTo("¡Nos vemos en la final!");
        }

        @Test
        @DisplayName("compartidosRecientes arma la lista con evento, autor y mensaje")
        void compartidosRecientes() {
            // Arrange
            when(compartidos.recientesEnElSitio(any())).thenReturn(List.of(new Compartido(evento, otro, Compartido.Destino.SITIO, "¡Vamos!")));

            // Act
            List<CompartidoDto> lista = servicio.compartidosRecientes();

            // Assert
            assertThat(lista).singleElement().satisfies(d -> {
                assertThat(d.eventoId()).isEqualTo(10L);
                assertThat(d.evento()).isEqualTo("Copa Valorant");
                assertThat(d.autor()).isEqualTo("Diego Muñoz");
                assertThat(d.mensaje()).isEqualTo("¡Vamos!");
            });
        }
    }
}
