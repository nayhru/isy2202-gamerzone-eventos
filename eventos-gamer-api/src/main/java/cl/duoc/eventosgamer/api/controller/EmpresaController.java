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

import cl.duoc.eventosgamer.api.dto.Dtos.MarcaDto;
import cl.duoc.eventosgamer.api.dto.Dtos.MarcaRequest;
import cl.duoc.eventosgamer.api.service.MarcaService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;

// EFT: portal de empresas. Solo rol EMPRESA (ver SecurityConfig); la empresa siempre sale del token, nunca del cuerpo.
@RestController
@Validated
@RequestMapping("/api/empresa/marcas")
public class EmpresaController {

    private final MarcaService marcaService;

    public EmpresaController(MarcaService marcaService) {
        this.marcaService = marcaService;
    }

    @GetMapping
    public List<MarcaDto> mias(Principal empresa) {
        return marcaService.mias(empresa.getName());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public MarcaDto crear(@Valid @RequestBody MarcaRequest marca, Principal empresa) {
        return marcaService.crear(empresa.getName(), marca);
    }

    @PutMapping("/{id}")
    public MarcaDto actualizar(@PathVariable @Positive long id, @Valid @RequestBody MarcaRequest marca, Principal empresa) {
        return marcaService.actualizar(empresa.getName(), id, marca);
    }
}
