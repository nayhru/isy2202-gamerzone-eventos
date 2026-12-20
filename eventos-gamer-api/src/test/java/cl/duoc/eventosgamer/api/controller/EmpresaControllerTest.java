package cl.duoc.eventosgamer.api.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.security.Principal;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import cl.duoc.eventosgamer.api.dto.Dtos.MarcaDto;
import cl.duoc.eventosgamer.api.dto.Dtos.MarcaRequest;
import cl.duoc.eventosgamer.api.model.SeccionPublicidad;
import cl.duoc.eventosgamer.api.service.MarcaService;

@ExtendWith(MockitoExtension.class)
@DisplayName("EmpresaController: portal de marcas de la empresa")
class EmpresaControllerTest {

    @Mock
    private MarcaService marcaService;

    @InjectMocks
    private EmpresaController controller;

    private final Principal empresa = () -> "marcas@hyperx.cl";

    private static final MarcaRequest SOLICITUD = new MarcaRequest("HyperX", "Audífonos gamer con sonido envolvente",
            null, 1, null, Set.of(SeccionPublicidad.INICIO), Set.of(), true);
    private static final MarcaDto MARCA = new MarcaDto(3L, "HyperX", "Audífonos gamer con sonido envolvente", null, 1,
            null, Set.of(SeccionPublicidad.INICIO), List.of(), true);

    @Test
    @DisplayName("mias lista las marcas de la empresa autenticada (del token)")
    void mias() {
        // Arrange
        when(marcaService.mias("marcas@hyperx.cl")).thenReturn(List.of(MARCA));

        // Act
        List<MarcaDto> lista = controller.mias(empresa);

        // Assert
        assertThat(lista).containsExactly(MARCA);
    }

    @Test
    @DisplayName("crear y actualizar usan el correo del token, nunca uno enviado en el cuerpo")
    void crearYActualizarUsanPrincipal() {
        // Arrange
        when(marcaService.crear("marcas@hyperx.cl", SOLICITUD)).thenReturn(MARCA);
        when(marcaService.actualizar("marcas@hyperx.cl", 3L, SOLICITUD)).thenReturn(MARCA);

        // Act
        MarcaDto creada = controller.crear(SOLICITUD, empresa);
        MarcaDto actualizada = controller.actualizar(3L, SOLICITUD, empresa);

        // Assert
        assertThat(creada).isEqualTo(MARCA);
        assertThat(actualizada).isEqualTo(MARCA);
        verify(marcaService).actualizar("marcas@hyperx.cl", 3L, SOLICITUD);
    }

    @Test
    @DisplayName("actualizar propaga el 404 cuando la marca es de otra empresa")
    void actualizarAjenaPropaga404() {
        // Arrange
        when(marcaService.actualizar("marcas@hyperx.cl", 99L, SOLICITUD))
                .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Marca no encontrada"));

        // Act - Assert
        assertThatThrownBy(() -> controller.actualizar(99L, SOLICITUD, empresa))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("Marca no encontrada");
    }
}
