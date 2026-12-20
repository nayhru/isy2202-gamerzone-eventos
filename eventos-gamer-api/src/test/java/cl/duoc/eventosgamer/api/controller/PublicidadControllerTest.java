package cl.duoc.eventosgamer.api.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import cl.duoc.eventosgamer.api.dto.Dtos.PublicidadDto;
import cl.duoc.eventosgamer.api.model.SeccionPublicidad;
import cl.duoc.eventosgamer.api.service.MarcaService;

@ExtendWith(MockitoExtension.class)
@DisplayName("PublicidadController: publicidad pública de las marcas")
class PublicidadControllerTest {

    @Mock
    private MarcaService marcaService;

    @InjectMocks
    private PublicidadController controller;

    private static final PublicidadDto AVISO = new PublicidadDto("HyperX", "Audífonos gamer", "2x1", 2, "https://hyperx.cl");

    @Test
    @DisplayName("porSeccion entrega la publicidad de la sección pedida")
    void porSeccion() {
        // Arrange
        when(marcaService.publicidad(SeccionPublicidad.BUSQUEDA)).thenReturn(List.of(AVISO));

        // Act
        List<PublicidadDto> avisos = controller.porSeccion(SeccionPublicidad.BUSQUEDA);

        // Assert
        assertThat(avisos).containsExactly(AVISO);
    }

    @Test
    @DisplayName("presentesEnEvento entrega las marcas del evento pedido")
    void presentesEnEvento() {
        // Arrange
        when(marcaService.presentesEnEvento(12L)).thenReturn(List.of(AVISO));

        // Act
        List<PublicidadDto> marcas = controller.presentesEnEvento(12L);

        // Assert
        assertThat(marcas).singleElement().extracting(PublicidadDto::marca).isEqualTo("HyperX");
    }
}
