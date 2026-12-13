package cl.duoc.eventosgamer.api.service;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Iterator;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import cl.duoc.eventosgamer.api.model.EventoFoto;

// Validación de imágenes subidas por usuarios (OWASP: Unrestricted File Upload, CWE-434).
// No se confía en la extensión ni en el Content-Type que envía el cliente: se revisa la firma del archivo,
// se limitan tamaño y dimensiones (evita "bombas" de descompresión) y la imagen se vuelve a codificar,
// lo que elimina metadatos EXIF (ubicación GPS, cámara) y cualquier contenido extra pegado al archivo.
final class ImagenSegura {

    static final int LADO_MAXIMO = 4000;
    private static final long PIXELES_MAXIMOS = 12_000_000L;

    // Corrección SonarQube java:S6218: clase en vez de record, porque un record con un arreglo
    // compara y muestra la referencia del arreglo y no su contenido. Se entrega siempre una copia.
    static final class Resultado {
        private final String tipo;
        private final byte[] contenido;

        Resultado(String tipo, byte[] contenido) {
            this.tipo = tipo;
            this.contenido = contenido.clone();
        }

        String tipo() {
            return tipo;
        }

        byte[] contenido() {
            return contenido.clone();
        }
    }

    private ImagenSegura() {
    }

    static Resultado validarYRecodificar(byte[] datos) {
        if (datos == null || datos.length == 0) {
            throw invalida("El archivo está vacío");
        }
        if (datos.length > EventoFoto.TAMANO_MAXIMO) {
            throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "La imagen supera los 2 MB");
        }
        String formato;
        if (esJpeg(datos)) {
            formato = "jpeg";
        } else if (esPng(datos)) {
            formato = "png";
        } else {
            throw invalida("Solo se aceptan imágenes JPG o PNG");
        }
        try (ImageInputStream in = ImageIO.createImageInputStream(new ByteArrayInputStream(datos))) {
            Iterator<ImageReader> lectores = ImageIO.getImageReadersByFormatName(formato);
            if (in == null || !lectores.hasNext()) {
                throw invalida("Imagen no válida");
            }
            ImageReader lector = lectores.next();
            try {
                lector.setInput(in, true, true);
                int ancho = lector.getWidth(0);
                int alto = lector.getHeight(0);
                if (ancho > LADO_MAXIMO || alto > LADO_MAXIMO || (long) ancho * alto > PIXELES_MAXIMOS) {
                    throw invalida("La imagen es demasiado grande (máximo 4000 x 4000 píxeles)");
                }
                return new Resultado("image/" + formato, recodificar(lector.read(0), formato));
            } finally {
                lector.dispose();
            }
        } catch (IOException | RuntimeException e) {
            if (e instanceof ResponseStatusException rse) {
                throw rse;
            }
            throw invalida("Imagen no válida");
        }
    }

    private static byte[] recodificar(BufferedImage imagen, String formato) throws IOException {
        BufferedImage salida = imagen;
        if ("jpeg".equals(formato) && imagen.getColorModel().hasAlpha()) {
            salida = new BufferedImage(imagen.getWidth(), imagen.getHeight(), BufferedImage.TYPE_INT_RGB);
            salida.createGraphics().drawImage(imagen, 0, 0, null);
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        if (!ImageIO.write(salida, formato, out)) {
            throw invalida("Imagen no válida");
        }
        return out.toByteArray();
    }

    private static boolean esJpeg(byte[] d) {
        return d.length > 3 && (d[0] & 0xFF) == 0xFF && (d[1] & 0xFF) == 0xD8 && (d[2] & 0xFF) == 0xFF;
    }

    private static boolean esPng(byte[] d) {
        byte[] firma = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'};
        if (d.length < firma.length) {
            return false;
        }
        for (int i = 0; i < firma.length; i++) {
            if (d[i] != firma[i]) {
                return false;
            }
        }
        return true;
    }

    private static ResponseStatusException invalida(String mensaje) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, mensaje);
    }
}
