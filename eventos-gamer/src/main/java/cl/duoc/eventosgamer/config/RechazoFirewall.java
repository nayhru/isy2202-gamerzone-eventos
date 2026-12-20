package cl.duoc.eventosgamer.config;

import java.util.Collection;
import java.util.Set;
import java.util.regex.Pattern;

import org.springframework.http.HttpStatus;
import org.springframework.security.web.firewall.FirewalledRequest;
import org.springframework.security.web.firewall.RequestRejectedException;
import org.springframework.security.web.firewall.RequestRejectedHandler;
import org.springframework.security.web.firewall.StrictHttpFirewall;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

// Corrección ZAP EFT. Firewall de Spring Security con dos ajustes sobre StrictHttpFirewall:
// - Bypassing 403: una ruta con espacios codificados (/login%20/) se normalizaba y terminaba en una
//   página distinta a la pedida. Ahora se rechaza con 400 antes de llegar a la aplicación.
// - Proxy Disclosure: el rechazo de TRACE, OPTIONS y TRACK respondía con la página de error JSON, que
//   cambia en cada respuesta (timestamp) y crea una sesión. ZAP leía esas diferencias como saltos de un
//   proxy. Ahora el rechazo es un 405 sin cuerpo y sin cookie, idéntico en cada intento.
public final class RechazoFirewall {

    private static final Pattern ESPACIOS = Pattern.compile("(?i)%20|%09|\\s");

    private RechazoFirewall() {
    }

    public static StrictHttpFirewall firewall(Collection<String> metodos) {
        StrictHttpFirewall firewall = new StrictHttpFirewall() {
            @Override
            public FirewalledRequest getFirewalledRequest(HttpServletRequest request) {
                String ruta = request.getRequestURI();
                if (ruta != null && ESPACIOS.matcher(ruta).find()) {
                    throw new RequestRejectedException("La ruta contiene espacios");
                }
                return super.getFirewalledRequest(request);
            }
        };
        firewall.setAllowedHttpMethods(metodos);
        return firewall;
    }

    public static RequestRejectedHandler manejador(Collection<String> metodos) {
        Set<String> admitidos = Set.copyOf(metodos);
        return (HttpServletRequest request, HttpServletResponse response, RequestRejectedException e) ->
                response.setStatus(admitidos.contains(request.getMethod())
                        ? HttpStatus.BAD_REQUEST.value()
                        : HttpStatus.METHOD_NOT_ALLOWED.value());
    }
}
