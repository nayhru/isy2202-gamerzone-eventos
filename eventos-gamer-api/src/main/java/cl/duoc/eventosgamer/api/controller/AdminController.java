package cl.duoc.eventosgamer.api.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import cl.duoc.eventosgamer.api.dto.Dtos.UsuarioDto;
import cl.duoc.eventosgamer.api.service.AuthService;

// Solo rol ADMIN (ver SecurityConfig).
@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final AuthService authService;

    public AdminController(AuthService authService) {
        this.authService = authService;
    }

    @GetMapping("/usuarios")
    public List<UsuarioDto> usuarios() {
        return authService.listar();
    }
}
