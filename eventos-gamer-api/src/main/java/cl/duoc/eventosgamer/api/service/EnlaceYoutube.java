package cl.duoc.eventosgamer.api.service;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Optional;
import java.util.Set;

// Extrae el identificador de un video de YouTube a partir de una URL.
// Solo se aceptan https y dominios de YouTube (lista blanca): así no se puede guardar un enlace a un sitio
// malicioso ni un esquema peligroso como javascript:. El sistema guarda solo el id de 11 caracteres.
final class EnlaceYoutube {

    private static final Set<String> HOSTS = Set.of("youtube.com", "www.youtube.com", "m.youtube.com");
    private static final String HOST_CORTO = "youtu.be";

    private EnlaceYoutube() {
    }

    static Optional<String> extraerId(String url) {
        URI uri;
        try {
            uri = new URI(url.strip());
        } catch (URISyntaxException e) {
            return Optional.empty();
        }
        if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getHost() == null || uri.getUserInfo() != null) {
            return Optional.empty();
        }
        String host = uri.getHost().toLowerCase(java.util.Locale.ROOT);
        String ruta = uri.getPath() == null ? "" : uri.getPath();
        String id = null;
        if (HOST_CORTO.equals(host)) {
            id = ruta.startsWith("/") ? ruta.substring(1) : ruta;
        } else if (HOSTS.contains(host)) {
            if ("/watch".equals(ruta)) {
                id = parametro(uri.getRawQuery(), "v");
            } else if (ruta.startsWith("/shorts/") || ruta.startsWith("/embed/") || ruta.startsWith("/live/")) {
                id = ruta.substring(ruta.indexOf('/', 1) + 1);
            }
        }
        return Optional.ofNullable(id).filter(EnlaceYoutube::idValido);
    }

    static boolean idValido(String id) {
        if (id == null || id.length() != 11) {
            return false;
        }
        for (char c : id.toCharArray()) {
            boolean permitido = (c >= 'A' && c <= 'Z') || (c >= 'a' && c <= 'z') || (c >= '0' && c <= '9') || c == '_' || c == '-';
            if (!permitido) {
                return false;
            }
        }
        return true;
    }

    private static String parametro(String query, String nombre) {
        if (query == null) {
            return null;
        }
        for (String par : query.split("&")) {
            int igual = par.indexOf('=');
            if (igual > 0 && par.substring(0, igual).equals(nombre)) {
                return par.substring(igual + 1);
            }
        }
        return null;
    }
}
