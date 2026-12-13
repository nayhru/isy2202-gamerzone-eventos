package cl.duoc.eventosgamer.controller;

import java.util.Optional;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import cl.duoc.eventosgamer.backend.ApiDtos.PerfilDto;
import cl.duoc.eventosgamer.backend.BackendClient;
import cl.duoc.eventosgamer.backend.BackendException;
import cl.duoc.eventosgamer.config.SesionBackend;
import cl.duoc.eventosgamer.model.Catalogos;
import cl.duoc.eventosgamer.model.Perfil;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;

@Controller
public class PerfilController {

    private final BackendClient backend;

    public PerfilController(BackendClient backend) {
        this.backend = backend;
    }

    // La API identifica al dueño del perfil por el token, nunca por un parámetro de la URL.
    @GetMapping("/perfil")
    public String ver(Model model, HttpSession session) {
        Optional<PerfilDto> perfil = backend.perfil(SesionBackend.tokenActual());
        perfil.ifPresent(p -> session.setAttribute(GlobalModelAdvice.AVATAR_SESION, p.avatar()));
        model.addAttribute("perfil", perfil.map(PerfilController::aFormulario).orElseGet(Perfil::new));
        model.addAttribute("tienePerfil", perfil.isPresent());
        agregarOpciones(model);
        return "perfil";
    }

    @PostMapping("/perfil")
    public String guardar(@Valid @ModelAttribute Perfil perfil, BindingResult result, Model model,
                          HttpSession session, RedirectAttributes redirect) {
        if (perfil.getAvatar() != null && !perfil.getAvatar().isBlank() && !Catalogos.AVATARES.containsKey(perfil.getAvatar())) {
            result.rejectValue("avatar", "invalido", "Avatar no válido");
        }
        if (!Catalogos.JUEGOS.containsAll(perfil.getJuegos())) {
            result.rejectValue("juegos", "invalido", "Hay juegos que no están en la lista");
        }
        if (!result.hasErrors()) {
            try {
                PerfilDto guardado = backend.guardarPerfil(new PerfilDto(perfil.getNombreUsuario(), perfil.getAvatar(),
                        perfil.getJuegos(), perfil.isNotificarCorreo(), perfil.isNotificarNuevosEventos(),
                        perfil.isNotificarRecordatorios()), SesionBackend.tokenActual());
                session.setAttribute(GlobalModelAdvice.AVATAR_SESION, guardado.avatar());
                redirect.addFlashAttribute("mensaje", "Perfil guardado correctamente");
                return "redirect:/perfil";
            } catch (BackendException e) {
                if (e.noAutorizado()) {
                    throw e;
                }
                if (e.getStatus() == 409) {
                    result.rejectValue("nombreUsuario", "ocupado", "Ese nombre de usuario ya está en uso");
                } else {
                    result.reject("backend", e.getMessage());
                }
            }
        }
        model.addAttribute("tienePerfil", false);
        agregarOpciones(model);
        return "perfil";
    }

    private static void agregarOpciones(Model model) {
        model.addAttribute("avatares", Catalogos.AVATARES);
        model.addAttribute("juegosDisponibles", Catalogos.JUEGOS);
        SesionBackend.actual().ifPresent(s -> model.addAttribute("nombreUsuarioSesion", s.nombre()));
    }

    private static Perfil aFormulario(PerfilDto dto) {
        Perfil p = new Perfil();
        p.setNombreUsuario(dto.gamertag());
        p.setAvatar(dto.avatar());
        p.setJuegos(dto.juegos());
        p.setNotificarCorreo(dto.notificarCorreo());
        p.setNotificarNuevosEventos(dto.notificarNuevosEventos());
        p.setNotificarRecordatorios(dto.notificarRecordatorios());
        return p;
    }
}
