package cl.duoc.eventosgamer.api.controller;

import java.security.Principal;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import cl.duoc.eventosgamer.api.dto.Dtos.PerfilDto;
import cl.duoc.eventosgamer.api.service.PerfilService;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/perfil")
public class PerfilController {

    private final PerfilService perfilService;

    public PerfilController(PerfilService perfilService) {
        this.perfilService = perfilService;
    }

    @GetMapping
    public ResponseEntity<PerfilDto> obtener(Principal principal) {
        return ResponseEntity.of(perfilService.obtener(principal.getName()));
    }

    @PutMapping
    public PerfilDto guardar(@Valid @RequestBody PerfilDto perfil, Principal principal) {
        return perfilService.guardar(principal.getName(), perfil);
    }

    @GetMapping("/juegos")
    public List<String> juegosDisponibles() {
        return PerfilService.JUEGOS;
    }
}
