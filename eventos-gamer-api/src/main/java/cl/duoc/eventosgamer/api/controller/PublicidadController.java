package cl.duoc.eventosgamer.api.controller;

import java.util.List;

import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import cl.duoc.eventosgamer.api.dto.Dtos.PublicidadDto;
import cl.duoc.eventosgamer.api.model.SeccionPublicidad;
import cl.duoc.eventosgamer.api.service.MarcaService;
import jakarta.validation.constraints.Positive;

// Publicidad pública de las marcas: por sección del sitio y marcas presentes en un evento.
@RestController
@Validated
@RequestMapping("/api/publicidad")
public class PublicidadController {

    private final MarcaService marcaService;

    public PublicidadController(MarcaService marcaService) {
        this.marcaService = marcaService;
    }

    @GetMapping
    public List<PublicidadDto> porSeccion(@RequestParam SeccionPublicidad seccion) {
        return marcaService.publicidad(seccion);
    }

    @GetMapping("/eventos/{id}")
    public List<PublicidadDto> presentesEnEvento(@PathVariable @Positive long id) {
        return marcaService.presentesEnEvento(id);
    }
}
