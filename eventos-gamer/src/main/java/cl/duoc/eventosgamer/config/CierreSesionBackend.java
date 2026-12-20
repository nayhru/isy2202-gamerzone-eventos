package cl.duoc.eventosgamer.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.logout.LogoutHandler;
import org.springframework.stereotype.Component;

import cl.duoc.eventosgamer.backend.BackendClient;
import cl.duoc.eventosgamer.backend.BackendException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

// EFT: al cerrar sesión también se revoca el JWT en la API; aunque alguien lo hubiera copiado, deja de servir.
@Component
public class CierreSesionBackend implements LogoutHandler {

    private static final Logger log = LoggerFactory.getLogger(CierreSesionBackend.class);

    private final BackendClient backend;

    public CierreSesionBackend(BackendClient backend) {
        this.backend = backend;
    }

    @Override
    public void logout(HttpServletRequest request, HttpServletResponse response, Authentication authentication) {
        if (authentication != null && authentication.getDetails() instanceof SesionBackend sesion) {
            try {
                backend.logout(sesion.token());
            } catch (BackendException e) {
                // La sesión local se cierra igual; el token expirará solo en pocos minutos.
                log.warn("No se pudo revocar el token al cerrar sesión: {}", e.getStatus());
            }
        }
    }
}
