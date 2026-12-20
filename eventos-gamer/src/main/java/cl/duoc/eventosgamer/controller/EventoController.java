package cl.duoc.eventosgamer.controller;

import java.time.LocalDate;
import java.util.Arrays;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import cl.duoc.eventosgamer.backend.ApiDtos.Filtros;
import cl.duoc.eventosgamer.backend.BackendClient;
import cl.duoc.eventosgamer.config.SesionBackend;
import cl.duoc.eventosgamer.model.Categoria;
import cl.duoc.eventosgamer.model.Destino;
import cl.duoc.eventosgamer.model.Modalidad;
import cl.duoc.eventosgamer.model.Servicio;

@Controller
public class EventoController {

    private final BackendClient backend;

    public EventoController(BackendClient backend) {
        this.backend = backend;
    }

    // Pública: búsqueda por nombre, categoría, juego, ubicación, fecha y modalidad.
    @GetMapping("/eventos")
    public String buscar(@RequestParam(required = false) String nombre,
                         @RequestParam(required = false) Categoria categoria,
                         @RequestParam(required = false) String juego,
                         @RequestParam(required = false) String ciudad,
                         @RequestParam(required = false) Modalidad modalidad,
                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
                         Model model) {
        String nombreLimpio = nombre == null ? null : nombre.strip();
        if (nombreLimpio != null && nombreLimpio.length() > 60) {
            nombreLimpio = nombreLimpio.substring(0, 60);
        }
        Filtros filtros = backend.filtros();
        // Corrección ZAP (Buffer Overflow / Format String): juego y ciudad solo aceptan valores de la lista
        // que entrega la API; cualquier otro valor se descarta en vez de reenviarse al backend.
        juego = juego != null && filtros.juegos().contains(juego) ? juego : null;
        ciudad = ciudad != null && filtros.ciudades().contains(ciudad) ? ciudad : null;
        model.addAttribute("eventos", backend.buscar(nombreLimpio, categoria, juego, ciudad, modalidad, desde));
        model.addAttribute("filtros", filtros);
        model.addAttribute("nombreSel", nombreLimpio);
        model.addAttribute("categoriaSel", categoria);
        model.addAttribute("juegoSel", juego);
        model.addAttribute("ciudadSel", ciudad);
        model.addAttribute("modalidadSel", modalidad);
        model.addAttribute("desdeSel", desde);
        model.addAttribute("publicidad", backend.publicidad("BUSQUEDA"));
        return "eventos";
    }

    // Privada: el detalle completo solo se obtiene con el token JWT de la sesión.
    @GetMapping("/eventos/{id}")
    public String detalle(@PathVariable long id, Model model) {
        model.addAttribute("evento", backend.detalle(id, SesionBackend.tokenActual()));
        model.addAttribute("marcasPresentes", backend.marcasEnEvento(id));
        model.addAttribute("publicidad", backend.publicidad("DETALLE_EVENTO"));
        model.addAttribute("todosServicios", Servicio.values());
        model.addAttribute("redesSociales", Arrays.stream(Destino.values()).filter(Destino::esRedSocial).toList());
        return "evento-detalle";
    }
}
