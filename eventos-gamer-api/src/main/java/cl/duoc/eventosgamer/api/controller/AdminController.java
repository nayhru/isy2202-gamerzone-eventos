package cl.duoc.eventosgamer.api.controller;

import java.security.Principal;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import cl.duoc.eventosgamer.api.dto.Dtos.CambioEstadoRequest;
import cl.duoc.eventosgamer.api.dto.Dtos.CambioRolRequest;
import cl.duoc.eventosgamer.api.dto.Dtos.ComentarioModeracionDto;
import cl.duoc.eventosgamer.api.dto.Dtos.CrearUsuarioRequest;
import cl.duoc.eventosgamer.api.dto.Dtos.ModerarRequest;
import cl.duoc.eventosgamer.api.dto.Dtos.UsuarioDto;
import cl.duoc.eventosgamer.api.service.AdminService;
import cl.duoc.eventosgamer.api.service.AuthService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;

// Solo rol ADMIN (ver SecurityConfig): gestión de usuarios (S6) y moderación de comentarios (S7).
@RestController
@Validated
@RequestMapping("/api/admin")
public class AdminController {

    private final AuthService authService;
    private final AdminService adminService;

    public AdminController(AuthService authService, AdminService adminService) {
        this.authService = authService;
        this.adminService = adminService;
    }

    @GetMapping("/usuarios")
    public List<UsuarioDto> usuarios() {
        return authService.listar();
    }

    @PostMapping("/usuarios")
    @ResponseStatus(HttpStatus.CREATED)
    public UsuarioDto crear(@Valid @RequestBody CrearUsuarioRequest usuario, Principal admin) {
        return adminService.crearUsuario(usuario, admin.getName());
    }

    @PutMapping("/usuarios/{id}/rol")
    public UsuarioDto cambiarRol(@PathVariable @Positive long id, @Valid @RequestBody CambioRolRequest cambio, Principal admin) {
        return adminService.cambiarRol(id, cambio.rol(), admin.getName());
    }

    @PutMapping("/usuarios/{id}/estado")
    public UsuarioDto cambiarEstado(@PathVariable @Positive long id, @Valid @RequestBody CambioEstadoRequest cambio, Principal admin) {
        return adminService.cambiarEstado(id, cambio.activo(), admin.getName());
    }

    @GetMapping("/comentarios")
    public List<ComentarioModeracionDto> comentarios() {
        return adminService.comentarios();
    }

    @PutMapping("/comentarios/{id}")
    public ComentarioModeracionDto moderar(@PathVariable @Positive long id, @Valid @RequestBody ModerarRequest moderar, Principal admin) {
        return adminService.moderar(id, moderar.estado(), moderar.motivo(), admin.getName());
    }
}
