package cl.duoc.eventosgamer.controller;

import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import cl.duoc.eventosgamer.backend.ApiDtos.Marca;
import cl.duoc.eventosgamer.backend.ApiDtos.MarcaRequest;
import cl.duoc.eventosgamer.backend.BackendClient;
import cl.duoc.eventosgamer.backend.BackendException;
import cl.duoc.eventosgamer.config.SesionBackend;
import cl.duoc.eventosgamer.model.MarcaForm;
import cl.duoc.eventosgamer.model.SeccionPublicidad;
import jakarta.validation.Valid;

// EFT: portal de empresas (solo rol EMPRESA, lo exige SecurityConfig y también la API).
// La empresa gestiona sus marcas, elige en qué secciones aparece su publicidad y en qué eventos estará presente.
@Controller
public class EmpresaController {

    private static final String VISTA_FORM = "empresa-marca";
    private static final String REDIRECT_LISTA = "redirect:/empresa/marcas";

    private final BackendClient backend;

    public EmpresaController(BackendClient backend) {
        this.backend = backend;
    }

    @GetMapping("/empresa/marcas")
    public String marcas(Model model) {
        model.addAttribute("marcas", backend.misMarcas(SesionBackend.tokenActual()));
        model.addAttribute("nombresEventos", backend.buscar(null, null, null, null, null, null).stream()
                .collect(Collectors.toMap(e -> e.id(), e -> e.nombre())));
        model.addAttribute("etiquetasSecciones", Arrays.stream(SeccionPublicidad.values())
                .collect(Collectors.toMap(Enum::name, SeccionPublicidad::getEtiqueta)));
        return "empresa-marcas";
    }

    @GetMapping("/empresa/marcas/nueva")
    public String nueva(Model model) {
        model.addAttribute("marca", new MarcaForm());
        return formulario(model, null);
    }

    @PostMapping("/empresa/marcas/nueva")
    public String crear(@Valid @ModelAttribute("marca") MarcaForm form, BindingResult result, Model model,
                        RedirectAttributes redirect) {
        return guardar(form, result, model, redirect, null);
    }

    // Si la marca no es de esta empresa, la API responde 404 y se muestra la página de error genérica.
    @GetMapping("/empresa/marcas/{id}")
    public String editar(@PathVariable long id, Model model) {
        Marca marca = backend.misMarcas(SesionBackend.tokenActual()).stream()
                .filter(m -> m.id() == id)
                .findFirst()
                .orElseThrow(() -> new BackendException(404, "Marca no encontrada"));
        model.addAttribute("marca", MarcaForm.de(marca));
        return formulario(model, id);
    }

    @PostMapping("/empresa/marcas/{id}")
    public String actualizar(@PathVariable long id, @Valid @ModelAttribute("marca") MarcaForm form, BindingResult result,
                             Model model, RedirectAttributes redirect) {
        return guardar(form, result, model, redirect, id);
    }

    private String guardar(MarcaForm form, BindingResult result, Model model, RedirectAttributes redirect, Long id) {
        if (!result.hasErrors()) {
            MarcaRequest req = new MarcaRequest(form.getNombre().strip(), form.getMensaje().strip(), form.getOferta(),
                    form.getTema(), form.getSitioWeb(),
                    form.getSecciones().stream().map(Enum::name).collect(Collectors.toCollection(LinkedHashSet::new)),
                    new LinkedHashSet<>(form.getEventos()), form.isActiva());
            try {
                if (id == null) {
                    backend.crearMarca(req, SesionBackend.tokenActual());
                    redirect.addFlashAttribute("mensaje", "Marca registrada. Su publicidad ya aparece en las secciones elegidas.");
                } else {
                    backend.actualizarMarca(id, req, SesionBackend.tokenActual());
                    redirect.addFlashAttribute("mensaje", "Cambios guardados.");
                }
                return REDIRECT_LISTA;
            } catch (BackendException e) {
                if (e.noAutorizado() || e.getStatus() == 404) {
                    throw e;
                }
                result.reject("backend", e.getMessage());
            }
        }
        return formulario(model, id);
    }

    private String formulario(Model model, Long id) {
        model.addAttribute("marcaId", id);
        model.addAttribute("secciones", SeccionPublicidad.values());
        model.addAttribute("eventos", backend.buscar(null, null, null, null, null, null));
        model.addAttribute("temas", List.of(1, 2, 3));
        return VISTA_FORM;
    }
}
