package cl.duoc.eventosgamer.api.service;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import cl.duoc.eventosgamer.api.dto.Dtos.EventoResumen;
import cl.duoc.eventosgamer.api.dto.Dtos.FiltrosDto;
import cl.duoc.eventosgamer.api.dto.Dtos.InicioDto;
import cl.duoc.eventosgamer.api.model.Categoria;
import cl.duoc.eventosgamer.api.model.Evento;
import cl.duoc.eventosgamer.api.model.Modalidad;
import cl.duoc.eventosgamer.api.repository.EventoRepository;

@Service
@Transactional(readOnly = true)
public class EventoService {

    private final EventoRepository eventos;

    public EventoService(EventoRepository eventos) {
        this.eventos = eventos;
    }

    public InicioDto inicio() {
        return new InicioDto(
                resumen(eventos.findTop4ByFechaGreaterThanEqualOrderByFechaAsc(LocalDate.now())),
                resumen(eventos.findTop4ByOrderByPopularidadDesc()),
                resumen(eventos.findAll().stream().filter(Evento::isDestacado).toList()));
    }

    public List<EventoResumen> buscar(String nombre, Categoria categoria, String juego, String ciudad,
                                      Modalidad modalidad, LocalDate desde) {
        return resumen(eventos.buscar(vacioANulo(nombre), categoria, vacioANulo(juego), vacioANulo(ciudad), modalidad, desde));
    }

    public FiltrosDto filtros() {
        return new FiltrosDto(Arrays.asList(Categoria.values()), eventos.juegos(), eventos.ciudades(),
                Arrays.asList(Modalidad.values()));
    }

    private static List<EventoResumen> resumen(List<Evento> lista) {
        return lista.stream().map(EventoResumen::de).toList();
    }

    private static String vacioANulo(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
