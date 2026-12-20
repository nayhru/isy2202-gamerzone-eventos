package cl.duoc.eventosgamer.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

import cl.duoc.eventosgamer.backend.BackendClient;
import cl.duoc.eventosgamer.backend.BackendException;
import cl.duoc.eventosgamer.model.RegistroEmpresaForm;
import cl.duoc.eventosgamer.model.RegistroForm;
import jakarta.validation.Valid;

@Controller
public class AuthController {

    private final BackendClient backend;

    public AuthController(BackendClient backend) {
        this.backend = backend;
    }

    @GetMapping("/login")
    public String login() {
        return "login";
    }

    @GetMapping("/registro")
    public String registro(Model model) {
        model.addAttribute("registroForm", new RegistroForm());
        return "registro";
    }

    // Se valida en el frontend para dar mensajes claros, y la API vuelve a validar (nunca se confía solo en el cliente).
    @PostMapping("/registro")
    public String registrar(@Valid @ModelAttribute RegistroForm registroForm, BindingResult result) {
        if (registroForm.getPassword() != null
                && !registroForm.getPassword().equals(registroForm.getConfirmarPassword())) {
            result.rejectValue("confirmarPassword", "noCoincide", "Las contraseñas no coinciden");
        }
        if (!result.hasErrors()) {
            try {
                backend.registrar(registroForm.getNombre().trim(), registroForm.getCorreo(), registroForm.getPassword());
                return "redirect:/login?registrado";
            } catch (BackendException e) {
                if (e.getStatus() == 409) {
                    result.rejectValue("correo", "duplicado", "Ya existe una cuenta con ese correo");
                } else {
                    result.reject("backend", e.getMessage());
                }
            }
        }
        registroForm.setPassword(null);
        registroForm.setConfirmarPassword(null);
        return "registro";
    }

    // ---- EFT: registro de cuentas de empresa ----

    @GetMapping("/registro/empresa")
    public String registroEmpresa(Model model) {
        model.addAttribute("registroEmpresaForm", new RegistroEmpresaForm());
        return "registro-empresa";
    }

    @PostMapping("/registro/empresa")
    public String registrarEmpresa(@Valid @ModelAttribute RegistroEmpresaForm registroEmpresaForm, BindingResult result) {
        if (registroEmpresaForm.getPassword() != null
                && !registroEmpresaForm.getPassword().equals(registroEmpresaForm.getConfirmarPassword())) {
            result.rejectValue("confirmarPassword", "noCoincide", "Las contraseñas no coinciden");
        }
        if (!result.hasErrors()) {
            try {
                backend.registrarEmpresa(registroEmpresaForm.getNombre().trim(), registroEmpresaForm.getCorreo(),
                        registroEmpresaForm.getPassword());
                return "redirect:/login?registrado";
            } catch (BackendException e) {
                if (e.getStatus() == 409) {
                    result.rejectValue("correo", "duplicado", "Ya existe una cuenta con ese correo");
                } else {
                    result.reject("backend", e.getMessage());
                }
            }
        }
        registroEmpresaForm.setPassword(null);
        registroEmpresaForm.setConfirmarPassword(null);
        return "registro-empresa";
    }
}
