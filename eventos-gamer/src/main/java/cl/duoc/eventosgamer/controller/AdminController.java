package cl.duoc.eventosgamer.controller;

import java.util.Set;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import cl.duoc.eventosgamer.backend.ApiDtos.CrearUsuarioRequest;
import cl.duoc.eventosgamer.backend.BackendClient;
import cl.duoc.eventosgamer.backend.BackendException;
import cl.duoc.eventosgamer.config.SesionBackend;
import cl.duoc.eventosgamer.model.NuevoUsuarioForm;
import jakarta.validation.Valid;

// Administración (solo rol ADMIN): lo exige el frontend (SecurityConfig) y también la API (defensa en profundidad).
// S6: gestión de usuarios y administradores. S7: moderación de comentarios.
@Controller
public class AdminController {

    private static final Set<String> ROLES = Set.of("USER", "ADMIN", "EMPRESA");
    private static final Set<String> ESTADOS_COMENTARIO = Set.of("PUBLICADO", "OCULTO");
    private static final String MENSAJE = "mensaje";
    private static final String ERROR = "error";
    private static final String REDIRECT_USUARIOS = "redirect:/admin/usuarios";
    private static final String REDIRECT_COMENTARIOS = "redirect:/admin/comentarios";

    private final BackendClient backend;

    public AdminController(BackendClient backend) {
        this.backend = backend;
    }

    // ---------- Usuarios ----------

    @GetMapping("/admin/usuarios")
    public String usuarios(Model model) {
        if (!model.containsAttribute("nuevo")) {
            model.addAttribute("nuevo", new NuevoUsuarioForm());
        }
        model.addAttribute("usuarios", backend.usuarios(SesionBackend.tokenActual()));
        return "admin-usuarios";
    }

    @PostMapping("/admin/usuarios")
    public String crear(@Valid @ModelAttribute("nuevo") NuevoUsuarioForm form, BindingResult result, Model model,
                        RedirectAttributes redirect) {
        if (!ROLES.contains(form.getRol())) {
            result.rejectValue("rol", "invalido", "Elige un rol válido");
        }
        if (!result.hasErrors()) {
            try {
                backend.crearUsuario(new CrearUsuarioRequest(form.getNombre().strip(), form.getEmail().strip(),
                        form.getPassword(), form.getRol()), SesionBackend.tokenActual());
                redirect.addFlashAttribute(MENSAJE, "Cuenta creada para " + form.getEmail().strip());
                return REDIRECT_USUARIOS;
            } catch (BackendException e) {
                if (e.noAutorizado()) {
                    throw e;
                }
                result.reject("backend", e.getStatus() == 409 ? "Ya existe una cuenta con ese correo" : e.getMessage());
            }
        }
        model.addAttribute("usuarios", backend.usuarios(SesionBackend.tokenActual()));
        return "admin-usuarios";
    }

    @PostMapping("/admin/usuarios/{id}/rol")
    public String cambiarRol(@PathVariable long id, @RequestParam("rol") String rol, RedirectAttributes redirect) {
        if (!ROLES.contains(rol)) {
            redirect.addFlashAttribute(ERROR, "Rol no válido");
            return REDIRECT_USUARIOS;
        }
        return ejecutar(redirect, REDIRECT_USUARIOS, "Rol actualizado",
                () -> backend.cambiarRol(id, rol, SesionBackend.tokenActual()));
    }

    @PostMapping("/admin/usuarios/{id}/estado")
    public String cambiarEstado(@PathVariable long id, @RequestParam("activo") boolean activo, RedirectAttributes redirect) {
        return ejecutar(redirect, REDIRECT_USUARIOS, activo ? "Cuenta activada" : "Cuenta desactivada",
                () -> backend.cambiarEstado(id, activo, SesionBackend.tokenActual()));
    }

    // ---------- Moderación de comentarios ----------

    @GetMapping("/admin/comentarios")
    public String comentarios(Model model) {
        model.addAttribute("comentarios", backend.comentariosParaModerar(SesionBackend.tokenActual()));
        return "admin-comentarios";
    }

    @PostMapping("/admin/comentarios/{id}")
    public String moderar(@PathVariable long id, @RequestParam("estado") String estado,
                          @RequestParam(name = "motivo", required = false) String motivo, RedirectAttributes redirect) {
        if (!ESTADOS_COMENTARIO.contains(estado)) {
            redirect.addFlashAttribute(ERROR, "Estado no válido");
            return REDIRECT_COMENTARIOS;
        }
        String limpio = motivo == null ? null : motivo.strip();
        if (limpio != null && limpio.length() > 200) {
            limpio = limpio.substring(0, 200);
        }
        String razon = limpio;
        return ejecutar(redirect, REDIRECT_COMENTARIOS, "OCULTO".equals(estado) ? "Comentario ocultado" : "Comentario publicado de nuevo",
                () -> backend.moderar(id, estado, razon, SesionBackend.tokenActual()));
    }

    // ---------- Apoyo ----------

    private static String ejecutar(RedirectAttributes redirect, String destino, String exito, Runnable accion) {
        try {
            accion.run();
            redirect.addFlashAttribute(MENSAJE, exito);
        } catch (BackendException e) {
            if (e.noAutorizado()) {
                throw e;
            }
            redirect.addFlashAttribute(ERROR, e.getMessage());
        }
        return destino;
    }
}
