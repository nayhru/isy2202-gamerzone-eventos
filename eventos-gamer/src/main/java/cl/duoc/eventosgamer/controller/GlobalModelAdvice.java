package cl.duoc.eventosgamer.controller;

import java.security.Principal;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import cl.duoc.eventosgamer.backend.BackendException;
import cl.duoc.eventosgamer.model.Catalogos;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

@ControllerAdvice
public class GlobalModelAdvice {

    static final String AVATAR_SESION = "avatarActual";
    private static final Logger log = LoggerFactory.getLogger(GlobalModelAdvice.class);

    // Avatar del usuario conectado para mostrarlo en la barra de navegación.
    @ModelAttribute("avatarActual")
    public String avatarActual(Principal principal, HttpSession session) {
        if (principal == null) {
            return null;
        }
        Object avatar = session.getAttribute(AVATAR_SESION);
        return avatar != null ? Catalogos.AVATARES.getOrDefault(avatar.toString(), "🎮") : "🎮";
    }

    // Archivo más grande que el límite configurado: error claro, sin detalles internos.
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public String archivoMuyGrande(HttpServletResponse response, Model model) {
        response.setStatus(HttpStatus.PAYLOAD_TOO_LARGE.value());
        model.addAttribute("status", HttpStatus.PAYLOAD_TOO_LARGE.value());
        return "error";
    }

    // Token expirado o rechazado por la API: se cierra la sesión local y se pide iniciar sesión de nuevo.
    // Otros errores de la API se muestran con la página de error genérica, sin detalles internos.
    @ExceptionHandler(BackendException.class)
    public String errorBackend(BackendException e, HttpServletRequest request, HttpServletResponse response,
                               Model model) throws ServletException {
        if (e.noAutorizado()) {
            request.logout();
            return "redirect:/login?expirada";
        }
        log.warn("Error de la API: {} {}", e.getStatus(), e.getMessage());
        int status = e.getStatus() >= 400 && e.getStatus() < 600 ? e.getStatus() : HttpStatus.BAD_GATEWAY.value();
        response.setStatus(status);
        model.addAttribute("status", status);
        return "error";
    }
}
