package cl.duoc.eventosgamer.model;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

// Destinos para compartir un evento. Lista cerrada: las URL de las redes sociales las arma el servidor,
// por lo que no se puede usar esta función para redirigir a un sitio arbitrario (open redirect).
public enum Destino {
    SITIO("GamerZone", null),
    X("X", "https://x.com/intent/post?text=%s&url=%s"),
    FACEBOOK("Facebook", "https://www.facebook.com/sharer/sharer.php?u=%2$s"),
    WHATSAPP("WhatsApp", "https://wa.me/?text=%s%%20%s");

    private final String etiqueta;
    private final String plantilla;

    Destino(String etiqueta, String plantilla) {
        this.etiqueta = etiqueta;
        this.plantilla = plantilla;
    }

    public String getEtiqueta() {
        return etiqueta;
    }

    public boolean esRedSocial() {
        return plantilla != null;
    }

    public String enlace(String texto, String urlEvento) {
        if (plantilla == null) {
            return null;
        }
        return plantilla.formatted(URLEncoder.encode(texto, StandardCharsets.UTF_8),
                URLEncoder.encode(urlEvento, StandardCharsets.UTF_8));
    }
}
