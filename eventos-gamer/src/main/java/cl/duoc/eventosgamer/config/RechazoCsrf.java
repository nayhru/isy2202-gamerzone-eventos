package cl.duoc.eventosgamer.config;

import java.io.IOException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.access.AccessDeniedHandlerImpl;
import org.springframework.security.web.csrf.CsrfException;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

// Corrección ZAP EFT (Bypassing 403). Un formulario con el token CSRF ausente o vencido respondía 403, y ZAP
// lo comparaba con la misma página pedida por GET (200) como si fuera un acceso indebido. Ahora el formulario
// se rechaza igual (nunca llega al controlador ni a la API), pero se devuelve al usuario al login con un aviso.
// Los demás accesos denegados (rol sin permiso) siguen respondiendo 403.
public class RechazoCsrf implements AccessDeniedHandler {

    private static final Logger log = LoggerFactory.getLogger(RechazoCsrf.class);

    private final AccessDeniedHandler porDefecto = new AccessDeniedHandlerImpl();

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response, AccessDeniedException e)
            throws IOException, ServletException {
        if (e instanceof CsrfException) {
            log.warn("Formulario rechazado por token CSRF ausente o vencido: {} {}", request.getMethod(),
                    request.getRequestURI());
            response.sendRedirect(request.getContextPath() + "/login?formulario");
            return;
        }
        porDefecto.handle(request, response, e);
    }
}
