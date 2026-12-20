package cl.duoc.eventosgamer.api.controller;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import cl.duoc.eventosgamer.api.dto.Dtos.LoginRequest;
import cl.duoc.eventosgamer.api.dto.Dtos.LoginResponse;
import cl.duoc.eventosgamer.api.dto.Dtos.RegistroEmpresaRequest;
import cl.duoc.eventosgamer.api.dto.Dtos.RegistroRequest;
import cl.duoc.eventosgamer.api.dto.Dtos.UsuarioDto;
import cl.duoc.eventosgamer.api.service.AuthService;
import io.jsonwebtoken.Claims;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest req) {
        return authService.login(req);
    }

    @PostMapping("/registro")
    @ResponseStatus(HttpStatus.CREATED)
    public UsuarioDto registro(@Valid @RequestBody RegistroRequest req) {
        return authService.registrar(req);
    }

    @PostMapping("/registro-empresa")
    @ResponseStatus(HttpStatus.CREATED)
    public UsuarioDto registroEmpresa(@Valid @RequestBody RegistroEmpresaRequest req) {
        return authService.registrarEmpresa(req);
    }

    // Requieren un token válido y no revocado: los claims los deja JwtAuthFilter en la autenticación.
    @PostMapping("/renovar")
    public LoginResponse renovar(Authentication auth) {
        return authService.renovar((Claims) auth.getDetails());
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(Authentication auth) {
        authService.cerrarSesion((Claims) auth.getDetails());
    }
}
