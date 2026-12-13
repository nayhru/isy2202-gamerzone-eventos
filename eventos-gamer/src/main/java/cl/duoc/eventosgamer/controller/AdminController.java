package cl.duoc.eventosgamer.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import cl.duoc.eventosgamer.backend.BackendClient;
import cl.duoc.eventosgamer.config.SesionBackend;

@Controller
public class AdminController {

    private final BackendClient backend;

    public AdminController(BackendClient backend) {
        this.backend = backend;
    }

    // Solo rol ADMIN: lo exige el frontend (SecurityConfig) y también la API (defensa en profundidad).
    @GetMapping("/admin/usuarios")
    public String usuarios(Model model) {
        model.addAttribute("usuarios", backend.usuarios(SesionBackend.tokenActual()));
        return "admin-usuarios";
    }
}
