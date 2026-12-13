package cl.duoc.eventosgamer.api.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.security.Principal;
import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import cl.duoc.eventosgamer.api.dto.Dtos.CambioEstadoRequest;
import cl.duoc.eventosgamer.api.dto.Dtos.CambioRolRequest;
import cl.duoc.eventosgamer.api.dto.Dtos.ComentarioModeracionDto;
import cl.duoc.eventosgamer.api.dto.Dtos.CrearUsuarioRequest;
import cl.duoc.eventosgamer.api.dto.Dtos.ModerarRequest;
import cl.duoc.eventosgamer.api.dto.Dtos.UsuarioDto;
import cl.duoc.eventosgamer.api.model.Comentario;
import cl.duoc.eventosgamer.api.model.Rol;
import cl.duoc.eventosgamer.api.service.AdminService;
import cl.duoc.eventosgamer.api.service.AuthService;

@ExtendWith(MockitoExtension.class)
@DisplayName("AdminController: gestión de usuarios y moderación")
class AdminControllerTest {

    @Mock
    private AuthService authService;

    @Mock
    private AdminService adminService;

    @InjectMocks
    private AdminController controller;

    private final Principal admin = () -> "admin@eventosgamer.cl";

    private static final UsuarioDto USUARIO = new UsuarioDto(5L, "Diego", "diego@correo.cl", "USER", true);
    private static final ComentarioModeracionDto COMENTARIO = new ComentarioModeracionDto(9L, 1L, "Torneo", "Ana",
            "texto", "OCULTO", "Motivo", 3, Instant.EPOCH);

    @Test
    @DisplayName("usuarios entrega la lista que arma el servicio")
    void listaUsuarios() {
        // Arrange
        when(authService.listar()).thenReturn(List.of(USUARIO));

        // Act
        List<UsuarioDto> lista = controller.usuarios();

        // Assert
        assertThat(lista).containsExactly(USUARIO);
    }

    @Test
    @DisplayName("crear usa el correo del admin autenticado (del token), no uno enviado en el cuerpo")
    void crearUsaPrincipal() {
        // Arrange
        CrearUsuarioRequest req = new CrearUsuarioRequest("Diego", "diego@correo.cl", "Clave2026", Rol.USER);
        when(adminService.crearUsuario(req, "admin@eventosgamer.cl")).thenReturn(USUARIO);

        // Act
        UsuarioDto creado = controller.crear(req, admin);

        // Assert
        assertThat(creado).isEqualTo(USUARIO);
    }

    @Test
    @DisplayName("cambiarRol y cambiarEstado delegan con el id y el admin autenticado")
    void cambiarRolYEstado() {
        // Arrange
        when(adminService.cambiarRol(5L, Rol.ADMIN, "admin@eventosgamer.cl")).thenReturn(USUARIO);
        when(adminService.cambiarEstado(5L, false, "admin@eventosgamer.cl")).thenReturn(USUARIO);

        // Act
        UsuarioDto rol = controller.cambiarRol(5L, new CambioRolRequest(Rol.ADMIN), admin);
        UsuarioDto estado = controller.cambiarEstado(5L, new CambioEstadoRequest(false), admin);

        // Assert
        assertThat(rol).isEqualTo(USUARIO);
        assertThat(estado).isEqualTo(USUARIO);
        verify(adminService).cambiarRol(5L, Rol.ADMIN, "admin@eventosgamer.cl");
        verify(adminService).cambiarEstado(5L, false, "admin@eventosgamer.cl");
    }

    @Test
    @DisplayName("comentarios y moderar delegan en el servicio de administración")
    void comentariosYModerar() {
        // Arrange
        when(adminService.comentarios()).thenReturn(List.of(COMENTARIO));
        when(adminService.moderar(9L, Comentario.Estado.OCULTO, "Spam", "admin@eventosgamer.cl")).thenReturn(COMENTARIO);

        // Act
        List<ComentarioModeracionDto> lista = controller.comentarios();
        ComentarioModeracionDto moderado = controller.moderar(9L, new ModerarRequest(Comentario.Estado.OCULTO, "Spam"), admin);

        // Assert
        assertThat(lista).containsExactly(COMENTARIO);
        assertThat(moderado.estado()).isEqualTo("OCULTO");
    }
}
