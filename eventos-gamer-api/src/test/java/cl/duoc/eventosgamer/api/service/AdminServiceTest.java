package cl.duoc.eventosgamer.api.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import cl.duoc.eventosgamer.api.dto.Dtos.ComentarioModeracionDto;
import cl.duoc.eventosgamer.api.dto.Dtos.CrearUsuarioRequest;
import cl.duoc.eventosgamer.api.dto.Dtos.UsuarioDto;
import cl.duoc.eventosgamer.api.model.Categoria;
import cl.duoc.eventosgamer.api.model.Comentario;
import cl.duoc.eventosgamer.api.model.Evento;
import cl.duoc.eventosgamer.api.model.Modalidad;
import cl.duoc.eventosgamer.api.model.Rol;
import cl.duoc.eventosgamer.api.model.Usuario;
import cl.duoc.eventosgamer.api.repository.ComentarioRepository;
import cl.duoc.eventosgamer.api.repository.UsuarioRepository;

@ExtendWith(MockitoExtension.class)
@DisplayName("AdminService: gestión de usuarios y moderación (S6 y S7)")
class AdminServiceTest {

    private static final String ADMIN = "admin@eventosgamer.cl";

    @Mock
    private UsuarioRepository usuarios;

    @Mock
    private ComentarioRepository comentarios;

    @Mock
    private PasswordEncoder encoder;

    @InjectMocks
    private AdminService servicio;

    private ListAppender<ILoggingEvent> logs;
    private Logger logger;

    @BeforeEach
    void capturarLogs() {
        logger = (Logger) LoggerFactory.getLogger(AdminService.class);
        logs = new ListAppender<>();
        logs.start();
        logger.addAppender(logs);
    }

    @AfterEach
    void soltarLogs() {
        logger.detachAppender(logs);
    }

    private static Usuario usuario(long id, String email, Rol rol) {
        Usuario u = new Usuario(email, "Nombre " + id, "$2a$10$hash", rol);
        ReflectionTestUtils.setField(u, "id", id);
        return u;
    }

    private static Comentario comentario(long id) {
        Evento e = new Evento(new Evento.DatosEvento("Torneo", "Resumen", "Descripción", Categoria.ESPORTS, "Valorant",
                Modalidad.ONLINE, LocalDate.now(), LocalTime.NOON, "Santiago", null, "https://x"), null);
        ReflectionTestUtils.setField(e, "id", 1L);
        Comentario c = new Comentario(e, usuario(2L, "autor@correo.cl", Rol.USER), "texto");
        ReflectionTestUtils.setField(c, "id", id);
        return c;
    }

    @Nested
    @DisplayName("Crear usuarios")
    class Crear {

        @Test
        @DisplayName("Normaliza el correo, guarda solo el hash y no registra la contraseña en el log")
        void creaConHashYSinFiltrarContrasena() {
            // Arrange
            CrearUsuarioRequest req = new CrearUsuarioRequest("  Ñancupil  ", "  Nuevo.Admin@Correo.CL ", "Secreta2026", Rol.ADMIN);
            when(usuarios.existsByEmail("nuevo.admin@correo.cl")).thenReturn(false);
            when(encoder.encode("Secreta2026")).thenReturn("$2a$10$hashgenerado");
            when(usuarios.save(any(Usuario.class))).thenAnswer(inv -> {
                Usuario u = inv.getArgument(0);
                ReflectionTestUtils.setField(u, "id", 10L);
                return u;
            });

            // Act
            UsuarioDto dto = servicio.crearUsuario(req, ADMIN);

            // Assert
            ArgumentCaptor<Usuario> guardado = ArgumentCaptor.forClass(Usuario.class);
            verify(usuarios).save(guardado.capture());
            assertThat(guardado.getValue().getEmail()).isEqualTo("nuevo.admin@correo.cl");
            assertThat(guardado.getValue().getNombre()).isEqualTo("Ñancupil");
            assertThat(guardado.getValue().getPasswordHash()).isEqualTo("$2a$10$hashgenerado");
            assertThat(dto.rol()).isEqualTo("ADMIN");
            assertThat(dto.toString()).doesNotContain("Secreta2026", "hashgenerado");
            assertThat(logs.list).isNotEmpty()
                    .allSatisfy(ev -> assertThat(ev.getFormattedMessage()).doesNotContain("Secreta2026", "hashgenerado"));
        }

        @Test
        @DisplayName("Un correo ya registrado (sin importar mayúsculas) responde 409")
        void correoDuplicado() {
            // Arrange
            CrearUsuarioRequest req = new CrearUsuarioRequest("Ana", "ANA@correo.cl", "Clave2026", Rol.USER);
            when(usuarios.existsByEmail("ana@correo.cl")).thenReturn(true);

            // Act - Assert
            assertThatThrownBy(() -> servicio.crearUsuario(req, ADMIN))
                    .isInstanceOf(ResponseStatusException.class)
                    .extracting(e -> ((ResponseStatusException) e).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
            verify(usuarios, never()).save(any());
        }
    }

    // Ética / gobernanza: un administrador no puede quitarse privilegios ni bloquearse por error,
    // y el sitio nunca queda sin un administrador activo que pueda moderar.
    @Nested
    @DisplayName("Ética: límites del poder del administrador")
    class Limites {

        @Test
        @DisplayName("Un admin no puede cambiar su propio rol (aunque escriba su correo con otras mayúsculas)")
        void noCambiaSuPropioRol() {
            // Arrange
            when(usuarios.findById(1L)).thenReturn(Optional.of(usuario(1L, ADMIN, Rol.ADMIN)));

            // Act - Assert
            assertThatThrownBy(() -> servicio.cambiarRol(1L, Rol.USER, "ADMIN@EventosGamer.cl"))
                    .isInstanceOf(ResponseStatusException.class)
                    .hasMessageContaining("propio rol");
            verify(usuarios, never()).save(any());
        }

        @Test
        @DisplayName("Un admin no puede desactivar su propia cuenta")
        void noSeDesactivaASiMismo() {
            // Arrange
            when(usuarios.findById(1L)).thenReturn(Optional.of(usuario(1L, ADMIN, Rol.ADMIN)));

            // Act - Assert
            assertThatThrownBy(() -> servicio.cambiarEstado(1L, false, ADMIN))
                    .isInstanceOf(ResponseStatusException.class)
                    .hasMessageContaining("desactivar tu propia cuenta");
        }

        @Test
        @DisplayName("No se puede quitar el rol al último administrador activo")
        void noDegradaAlUltimoAdmin() {
            // Arrange
            when(usuarios.findById(2L)).thenReturn(Optional.of(usuario(2L, "otro.admin@correo.cl", Rol.ADMIN)));
            when(usuarios.countByRolAndActivoTrue(Rol.ADMIN)).thenReturn(1L);

            // Act - Assert
            assertThatThrownBy(() -> servicio.cambiarRol(2L, Rol.USER, ADMIN))
                    .isInstanceOf(ResponseStatusException.class)
                    .hasMessageContaining("al menos un administrador activo");
        }

        @Test
        @DisplayName("No se puede desactivar al último administrador activo")
        void noDesactivaAlUltimoAdmin() {
            // Arrange
            when(usuarios.findById(2L)).thenReturn(Optional.of(usuario(2L, "otro.admin@correo.cl", Rol.ADMIN)));
            when(usuarios.countByRolAndActivoTrue(Rol.ADMIN)).thenReturn(1L);

            // Act - Assert
            assertThatThrownBy(() -> servicio.cambiarEstado(2L, false, ADMIN))
                    .isInstanceOf(ResponseStatusException.class)
                    .hasMessageContaining("al menos un administrador activo");
        }

        @Test
        @DisplayName("Un usuario inexistente responde 404")
        void usuarioInexistente() {
            // Arrange
            when(usuarios.findById(99L)).thenReturn(Optional.empty());

            // Act - Assert
            assertThatThrownBy(() -> servicio.cambiarRol(99L, Rol.ADMIN, ADMIN))
                    .isInstanceOf(ResponseStatusException.class)
                    .hasMessageContaining("Usuario no encontrado");
        }
    }

    @Nested
    @DisplayName("Cambios permitidos de rol y estado (nada se borra)")
    class CambiosPermitidos {

        @Test
        @DisplayName("Con otro admin activo se puede degradar a un admin")
        void degradaConOtroAdmin() {
            // Arrange
            Usuario otro = usuario(2L, "otro.admin@correo.cl", Rol.ADMIN);
            when(usuarios.findById(2L)).thenReturn(Optional.of(otro));
            when(usuarios.countByRolAndActivoTrue(Rol.ADMIN)).thenReturn(2L);
            when(usuarios.save(otro)).thenReturn(otro);

            // Act
            UsuarioDto dto = servicio.cambiarRol(2L, Rol.USER, ADMIN);

            // Assert
            assertThat(dto.rol()).isEqualTo("USER");
        }

        @Test
        @DisplayName("Promover a un usuario no requiere revisar el número de admins")
        void promueveUsuario() {
            // Arrange
            Usuario u = usuario(3L, "gamer@correo.cl", Rol.USER);
            when(usuarios.findById(3L)).thenReturn(Optional.of(u));
            when(usuarios.save(u)).thenReturn(u);

            // Act
            UsuarioDto dto = servicio.cambiarRol(3L, Rol.ADMIN, ADMIN);

            // Assert
            assertThat(dto.rol()).isEqualTo("ADMIN");
            verify(usuarios, never()).countByRolAndActivoTrue(any());
        }

        @Test
        @DisplayName("Desactivar una cuenta la marca inactiva sin borrarla, y se puede reactivar")
        void desactivaSinBorrar() {
            // Arrange
            Usuario u = usuario(3L, "gamer@correo.cl", Rol.USER);
            when(usuarios.findById(3L)).thenReturn(Optional.of(u));
            when(usuarios.save(u)).thenReturn(u);

            // Act
            UsuarioDto desactivado = servicio.cambiarEstado(3L, false, ADMIN);
            UsuarioDto reactivado = servicio.cambiarEstado(3L, true, ADMIN);

            // Assert
            assertThat(desactivado.activo()).isFalse();
            assertThat(reactivado.activo()).isTrue();
            verify(usuarios, never()).delete(any());
            verify(usuarios, never()).deleteById(any());
        }

        @Test
        @DisplayName("Desactivar a un admin con otro admin activo está permitido")
        void desactivaAdminConOtroActivo() {
            // Arrange
            Usuario otro = usuario(2L, "otro.admin@correo.cl", Rol.ADMIN);
            when(usuarios.findById(2L)).thenReturn(Optional.of(otro));
            when(usuarios.countByRolAndActivoTrue(Rol.ADMIN)).thenReturn(3L);
            when(usuarios.save(otro)).thenReturn(otro);

            // Act
            UsuarioDto dto = servicio.cambiarEstado(2L, false, ADMIN);

            // Assert
            assertThat(dto.activo()).isFalse();
        }
    }

    @Nested
    @DisplayName("Moderación de comentarios")
    class Moderacion {

        @Test
        @DisplayName("comentarios entrega el panel con autor, evento, estado y reportes")
        void panelDeModeracion() {
            // Arrange
            Comentario c = comentario(5L);
            c.sumarReporte();
            when(comentarios.paraModerar(any(Pageable.class))).thenReturn(List.of(c));

            // Act
            List<ComentarioModeracionDto> panel = servicio.comentarios();

            // Assert
            assertThat(panel).hasSize(1);
            assertThat(panel.get(0).id()).isEqualTo(5L);
            assertThat(panel.get(0).eventoId()).isEqualTo(1L);
            assertThat(panel.get(0).autor()).isEqualTo("Nombre 2");
            assertThat(panel.get(0).estado()).isEqualTo("PUBLICADO");
            assertThat(panel.get(0).reportes()).isEqualTo(1);
        }

        @Test
        @DisplayName("Ocultar sin motivo usa un motivo por defecto; el texto se conserva (no se borra)")
        void ocultarSinMotivo() {
            // Arrange
            Comentario c = comentario(5L);
            when(comentarios.findById(5L)).thenReturn(Optional.of(c));
            when(comentarios.save(c)).thenReturn(c);

            // Act
            ComentarioModeracionDto dto = servicio.moderar(5L, Comentario.Estado.OCULTO, "   ", ADMIN);

            // Assert
            assertThat(dto.estado()).isEqualTo("OCULTO");
            assertThat(dto.motivo()).isEqualTo("Ocultado por un administrador");
            assertThat(dto.texto()).isEqualTo("texto");
            verify(comentarios, never()).delete(any());
        }

        @Test
        @DisplayName("Republicar sin motivo deja el motivo vacío y un motivo escrito se guarda sin espacios")
        void republicarYMotivoEscrito() {
            // Arrange
            Comentario c = comentario(5L);
            when(comentarios.findById(5L)).thenReturn(Optional.of(c));
            when(comentarios.save(c)).thenReturn(c);

            // Act
            ComentarioModeracionDto republicado = servicio.moderar(5L, Comentario.Estado.PUBLICADO, null, ADMIN);
            ComentarioModeracionDto conMotivo = servicio.moderar(5L, Comentario.Estado.OCULTO, "  Spam  ", ADMIN);

            // Assert
            assertThat(republicado.motivo()).isNull();
            assertThat(conMotivo.motivo()).isEqualTo("Spam");
        }

        @Test
        @DisplayName("Moderar un comentario inexistente responde 404")
        void comentarioInexistente() {
            // Arrange
            when(comentarios.findById(77L)).thenReturn(Optional.empty());

            // Act - Assert
            assertThatThrownBy(() -> servicio.moderar(77L, Comentario.Estado.OCULTO, null, ADMIN))
                    .isInstanceOf(ResponseStatusException.class)
                    .hasMessageContaining("Comentario no encontrado");
        }
    }
}
