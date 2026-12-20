package cl.duoc.eventosgamer.controller;

import java.security.Principal;
import java.util.List;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import cl.duoc.eventosgamer.backend.ApiDtos.Compartido;
import cl.duoc.eventosgamer.backend.ApiDtos.Inicio;
import cl.duoc.eventosgamer.backend.BackendClient;
import cl.duoc.eventosgamer.config.SesionBackend;

@Controller
public class HomeController {

    private final BackendClient backend;

    public HomeController(BackendClient backend) {
        this.backend = backend;
    }

    @GetMapping({"/", "/home"})
    public String home(Model model, Principal principal) {
        Inicio inicio = backend.inicio();
        model.addAttribute("recientes", inicio.recientes());
        model.addAttribute("populares", inicio.populares());
        // Lo que la comunidad compartió en el sitio solo se muestra a usuarios con sesión.
        List<Compartido> compartidos = principal == null ? List.of()
                : SesionBackend.actual().map(s -> backend.compartidos(s.token())).orElse(List.of());
        model.addAttribute("compartidos", compartidos);
        // EFT: la publicidad la gestionan las empresas desde su portal y se lee de la base de datos.
        model.addAttribute("publicidad", backend.publicidad("INICIO"));
        return "home";
    }

    // Compatibilidad con el enunciado institucional (http://[IP]/recetas): lleva al inicio del sitio gamer.
    @GetMapping("/recetas")
    public String recetas() {
        return "redirect:/home";
    }
}
