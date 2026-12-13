package cl.duoc.eventosgamer.api.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import cl.duoc.eventosgamer.api.dto.Dtos.PerfilDto;
import cl.duoc.eventosgamer.api.model.Perfil;
import cl.duoc.eventosgamer.api.model.Rol;
import cl.duoc.eventosgamer.api.model.Usuario;
import cl.duoc.eventosgamer.api.repository.PerfilRepository;
import cl.duoc.eventosgamer.api.repository.UsuarioRepository;

@ExtendWith(MockitoExtension.class)
@DisplayName("PerfilService: perfil gamer del usuario")
class PerfilServiceTest {

    @Mock
    private PerfilRepository perfiles;

    @Mock
    private UsuarioRepository usuarios;

    @InjectMocks
    private PerfilService servicio;

    private static Usuario usuario(boolean activo) {
        Usuario u = new Usuario("gamer@correo.cl", "Gamer", "hash", Rol.USER);
        ReflectionTestUtils.setField(u, "id", 7L);
        u.setActivo(activo);
        return u;
    }

    private static PerfilDto dto(String avatar, List<String> juegos) {
        return new PerfilDto("Shadow_99", avatar, juegos, true, false, true);
    }

    @Test
    @DisplayName("obtener entrega el perfil del dueño del token o vacío si no existe")
    void obtener() {
        // Arrange
        Perfil p = new Perfil(7L);
        p.setGamertag("Shadow_99");
        p.setAvatar("robot");
        p.setJuegos(List.of("Dota 2"));
        when(usuarios.findByEmail("gamer@correo.cl")).thenReturn(Optional.of(usuario(true)));
        when(perfiles.findById(7L)).thenReturn(Optional.of(p));

        // Act
        Optional<PerfilDto> perfil = servicio.obtener("gamer@correo.cl");

        // Assert
        assertThat(perfil).get().extracting(PerfilDto::avatar).isEqualTo("robot");
        assertThat(perfil.get().juegos()).containsExactly("Dota 2");
    }

    @Test
    @DisplayName("guardar crea el perfil nuevo con los datos de la lista blanca")
    void guardarNuevo() {
        // Arrange
        when(usuarios.findByEmail("gamer@correo.cl")).thenReturn(Optional.of(usuario(true)));
        when(perfiles.existsByGamertagIgnoreCaseAndUsuarioIdNot("Shadow_99", 7L)).thenReturn(false);
        when(perfiles.findById(7L)).thenReturn(Optional.empty());
        when(perfiles.save(any(Perfil.class))).thenAnswer(inv -> inv.getArgument(0));

        // Act
        PerfilDto guardado = servicio.guardar("gamer@correo.cl", dto("dragon", List.of("Valorant", "Minecraft")));

        // Assert
        assertThat(guardado.gamertag()).isEqualTo("Shadow_99");
        assertThat(guardado.juegos()).containsExactly("Valorant", "Minecraft");
        assertThat(guardado.notificarCorreo()).isTrue();
        assertThat(guardado.notificarNuevosEventos()).isFalse();
        assertThat(guardado.notificarRecordatorios()).isTrue();
    }

    @Test
    @DisplayName("guardar actualiza un perfil existente")
    void guardarExistente() {
        // Arrange
        Perfil existente = new Perfil(7L);
        when(usuarios.findByEmail("gamer@correo.cl")).thenReturn(Optional.of(usuario(true)));
        when(perfiles.existsByGamertagIgnoreCaseAndUsuarioIdNot("Shadow_99", 7L)).thenReturn(false);
        when(perfiles.findById(7L)).thenReturn(Optional.of(existente));
        when(perfiles.save(existente)).thenReturn(existente);

        // Act
        servicio.guardar("gamer@correo.cl", dto("mago", List.of()));

        // Assert
        assertThat(existente.getAvatar()).isEqualTo("mago");
        assertThat(existente.getJuegos()).isEmpty();
    }

    @Test
    @DisplayName("Rechaza avatar o juegos fuera de la lista blanca y gamertag ocupado")
    void rechazos() {
        // Arrange
        when(usuarios.findByEmail("gamer@correo.cl")).thenReturn(Optional.of(usuario(true)));
        when(perfiles.existsByGamertagIgnoreCaseAndUsuarioIdNot("Shadow_99", 7L)).thenReturn(true);

        // Act - Assert
        assertThatThrownBy(() -> servicio.guardar("gamer@correo.cl", dto("<img>", List.of())))
                .hasMessageContaining("Avatar no válido");
        assertThatThrownBy(() -> servicio.guardar("gamer@correo.cl", dto("dragon", List.of("Juego Inventado"))))
                .hasMessageContaining("no están en la lista");
        assertThatThrownBy(() -> servicio.guardar("gamer@correo.cl", dto("dragon", List.of("Valorant"))))
                .isInstanceOf(ResponseStatusException.class)
                .extracting(e -> ((ResponseStatusException) e).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        verify(perfiles, never()).save(any());
    }

    @Test
    @DisplayName("Una cuenta desactivada o inexistente no puede leer ni guardar perfil (401)")
    void cuentaNoValida() {
        // Arrange
        when(usuarios.findByEmail("gamer@correo.cl")).thenReturn(Optional.of(usuario(false)));
        when(usuarios.findByEmail("nadie@correo.cl")).thenReturn(Optional.empty());

        // Act - Assert
        assertThatThrownBy(() -> servicio.obtener("gamer@correo.cl"))
                .extracting(e -> ((ResponseStatusException) e).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThatThrownBy(() -> servicio.guardar("nadie@correo.cl", dto("dragon", List.of())))
                .extracting(e -> ((ResponseStatusException) e).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(PerfilService.AVATARES).contains("dragon", "robot");
    }
}
