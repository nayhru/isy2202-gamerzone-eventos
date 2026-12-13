package cl.duoc.eventosgamer.api.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import java.security.Principal;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import cl.duoc.eventosgamer.api.dto.Dtos.PerfilDto;
import cl.duoc.eventosgamer.api.service.PerfilService;

@ExtendWith(MockitoExtension.class)
@DisplayName("PerfilController: perfil del usuario autenticado")
class PerfilControllerTest {

    @Mock
    private PerfilService perfilService;

    @InjectMocks
    private PerfilController controller;

    private final Principal yo = () -> "gamer@correo.cl";

    private static final PerfilDto PERFIL = new PerfilDto("Shadow_99", "dragon", List.of("Valorant"), true, false, true);

    @Test
    @DisplayName("obtener responde 200 con el perfil del dueño del token")
    void obtenerExistente() {
        // Arrange
        when(perfilService.obtener("gamer@correo.cl")).thenReturn(Optional.of(PERFIL));

        // Act
        ResponseEntity<PerfilDto> resp = controller.obtener(yo);

        // Assert
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody()).isEqualTo(PERFIL);
    }

    @Test
    @DisplayName("obtener responde 404 si el usuario aún no crea su perfil")
    void obtenerInexistente() {
        // Arrange
        when(perfilService.obtener("gamer@correo.cl")).thenReturn(Optional.empty());

        // Act
        ResponseEntity<PerfilDto> resp = controller.obtener(yo);

        // Assert
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    @DisplayName("guardar usa el correo del token y juegosDisponibles entrega la lista blanca")
    void guardarYJuegos() {
        // Arrange
        when(perfilService.guardar("gamer@correo.cl", PERFIL)).thenReturn(PERFIL);

        // Act
        PerfilDto guardado = controller.guardar(PERFIL, yo);
        List<String> juegos = controller.juegosDisponibles();

        // Assert
        assertThat(guardado).isEqualTo(PERFIL);
        assertThat(juegos).isEqualTo(PerfilService.JUEGOS).contains("Valorant");
    }
}
