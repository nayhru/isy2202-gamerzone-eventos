package cl.duoc.eventosgamer.api.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.Arrays;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import cl.duoc.eventosgamer.api.model.EventoFoto;

@DisplayName("ImagenSegura: validación y recodificación de imágenes subidas")
class ImagenSeguraTest {

    private static byte[] imagen(int ancho, int alto, int tipo, String formato) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(ancho, alto, tipo), formato, out);
        return out.toByteArray();
    }

    private static HttpStatus estado(Throwable e) {
        return HttpStatus.valueOf(((ResponseStatusException) e).getStatusCode().value());
    }

    @Test
    @DisplayName("Un PNG válido se acepta y se recodifica como image/png")
    void pngValido() throws Exception {
        // Arrange
        byte[] png = imagen(30, 20, BufferedImage.TYPE_INT_ARGB, "png");

        // Act
        ImagenSegura.Resultado r = ImagenSegura.validarYRecodificar(png);

        // Assert
        assertThat(r.tipo()).isEqualTo("image/png");
        BufferedImage leida = ImageIO.read(new ByteArrayInputStream(r.contenido()));
        assertThat(leida.getWidth()).isEqualTo(30);
        assertThat(leida.getHeight()).isEqualTo(20);
    }

    @Test
    @DisplayName("Un JPEG válido se acepta y los datos pegados al final del archivo se eliminan al recodificar")
    void jpegValidoSinDatosExtra() throws Exception {
        // Arrange
        byte[] jpeg = imagen(16, 16, BufferedImage.TYPE_INT_RGB, "jpeg");
        byte[] extra = "<?php system($_GET['c']); ?>".getBytes();
        byte[] conExtra = Arrays.copyOf(jpeg, jpeg.length + extra.length);
        System.arraycopy(extra, 0, conExtra, jpeg.length, extra.length);

        // Act
        ImagenSegura.Resultado r = ImagenSegura.validarYRecodificar(conExtra);

        // Assert
        assertThat(r.tipo()).isEqualTo("image/jpeg");
        assertThat(new String(r.contenido())).doesNotContain("<?php");
    }

    @Test
    @DisplayName("El resultado entrega copias: no se puede alterar el contenido desde fuera")
    void resultadoInmutable() {
        // Arrange
        ImagenSegura.Resultado r = new ImagenSegura.Resultado("image/png", new byte[] {1, 2});

        // Act
        r.contenido()[0] = 9;

        // Assert
        assertThat(r.contenido()).containsExactly(1, 2);
    }

    @Test
    @DisplayName("Archivo nulo o vacío responde 400 y uno mayor a 2 MB responde 413")
    void vacioOGrande() {
        // Arrange
        byte[] grande = new byte[EventoFoto.TAMANO_MAXIMO + 1];

        // Act - Assert
        assertThatThrownBy(() -> ImagenSegura.validarYRecodificar(null)).hasMessageContaining("vacío");
        assertThatThrownBy(() -> ImagenSegura.validarYRecodificar(new byte[0])).hasMessageContaining("vacío");
        assertThatThrownBy(() -> ImagenSegura.validarYRecodificar(grande))
                .satisfies(e -> assertThat(((ResponseStatusException) e).getStatusCode().value()).isEqualTo(413));
    }

    @Test
    @DisplayName("Un archivo que no es JPG ni PNG (por su firma real) se rechaza aunque se llame .png")
    void firmaDesconocida() {
        // Arrange
        byte[] gif = "GIF89a\u0001\u0000\u0001\u0000".getBytes();
        byte[] html = "<html><script>alert(1)</script></html>".getBytes();

        // Act - Assert
        assertThatThrownBy(() -> ImagenSegura.validarYRecodificar(gif)).hasMessageContaining("JPG o PNG");
        assertThatThrownBy(() -> ImagenSegura.validarYRecodificar(html)).hasMessageContaining("JPG o PNG");
        assertThatThrownBy(() -> ImagenSegura.validarYRecodificar(new byte[] {(byte) 0x89, 'P', 'N'})).hasMessageContaining("JPG o PNG");
    }

    @Test
    @DisplayName("Una firma correcta con contenido corrupto se rechaza como imagen no válida")
    void contenidoCorrupto() {
        // Arrange
        byte[] pngFalso = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n', 0, 0, 0, 0, 1, 2, 3};
        byte[] jpegFalso = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0, 1, 2, 3};

        // Act - Assert
        assertThatThrownBy(() -> ImagenSegura.validarYRecodificar(pngFalso))
                .satisfies(e -> assertThat(estado(e)).isEqualTo(HttpStatus.BAD_REQUEST))
                .hasMessageContaining("Imagen no válida");
        assertThatThrownBy(() -> ImagenSegura.validarYRecodificar(jpegFalso)).hasMessageContaining("Imagen no válida");
    }

    @Test
    @DisplayName("Imágenes con dimensiones excesivas (bomba de descompresión) se rechazan")
    void dimensionesExcesivas() throws Exception {
        // Arrange
        byte[] ancha = imagen(ImagenSegura.LADO_MAXIMO + 1, 1, BufferedImage.TYPE_BYTE_BINARY, "png");
        byte[] alta = imagen(1, ImagenSegura.LADO_MAXIMO + 1, BufferedImage.TYPE_BYTE_BINARY, "png");
        byte[] muchosPixeles = imagen(4000, 3001, BufferedImage.TYPE_BYTE_BINARY, "png");

        // Act - Assert
        assertThatThrownBy(() -> ImagenSegura.validarYRecodificar(ancha)).hasMessageContaining("demasiado grande");
        assertThatThrownBy(() -> ImagenSegura.validarYRecodificar(alta)).hasMessageContaining("demasiado grande");
        assertThatThrownBy(() -> ImagenSegura.validarYRecodificar(muchosPixeles)).hasMessageContaining("demasiado grande");
    }
}
