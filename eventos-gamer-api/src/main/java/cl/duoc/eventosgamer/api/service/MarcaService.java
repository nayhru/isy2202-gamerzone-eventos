package cl.duoc.eventosgamer.api.service;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import cl.duoc.eventosgamer.api.dto.Dtos.MarcaDto;
import cl.duoc.eventosgamer.api.dto.Dtos.MarcaRequest;
import cl.duoc.eventosgamer.api.dto.Dtos.PublicidadDto;
import cl.duoc.eventosgamer.api.model.Evento;
import cl.duoc.eventosgamer.api.model.Marca;
import cl.duoc.eventosgamer.api.model.Rol;
import cl.duoc.eventosgamer.api.model.SeccionPublicidad;
import cl.duoc.eventosgamer.api.model.Usuario;
import cl.duoc.eventosgamer.api.repository.EventoRepository;
import cl.duoc.eventosgamer.api.repository.MarcaRepository;
import cl.duoc.eventosgamer.api.repository.UsuarioRepository;

// EFT: portal de empresas. Cada empresa gestiona solo sus marcas, elige dónde se muestra su publicidad
// y en qué eventos estará presente.
@Service
public class MarcaService {

    private static final Logger log = LoggerFactory.getLogger(MarcaService.class);
    static final int MAX_MARCAS = 10;

    private final MarcaRepository marcas;
    private final UsuarioRepository usuarios;
    private final EventoRepository eventos;

    public MarcaService(MarcaRepository marcas, UsuarioRepository usuarios, EventoRepository eventos) {
        this.marcas = marcas;
        this.usuarios = usuarios;
        this.eventos = eventos;
    }

    @Transactional(readOnly = true)
    public List<MarcaDto> mias(String email) {
        return marcas.findByEmpresaEmailOrderByNombreAsc(email).stream().map(MarcaDto::de).toList();
    }

    @Transactional
    public MarcaDto crear(String email, MarcaRequest req) {
        Usuario empresa = usuarios.findByEmail(email)
                .filter(u -> u.getRol() == Rol.EMPRESA && u.isActivo())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "Solo una cuenta de empresa puede registrar marcas"));
        if (marcas.findByEmpresaEmailOrderByNombreAsc(email).size() >= MAX_MARCAS) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Alcanzaste el máximo de " + MAX_MARCAS + " marcas");
        }
        Marca m = new Marca(empresa);
        aplicar(m, req);
        Marca guardada = marcas.save(m);
        log.info("Empresa {} registró la marca {}", email, guardada.getId());
        return MarcaDto.de(guardada);
    }

    // Control de acceso a nivel de objeto (OWASP A01 / IDOR): la marca se busca solo entre las de esta empresa.
    @Transactional
    public MarcaDto actualizar(String email, long id, MarcaRequest req) {
        Marca m = marcas.findByIdAndEmpresaEmail(id, email).orElseThrow(() -> {
            log.warn("Empresa {} intentó modificar la marca {} que no le pertenece o no existe", email, id);
            return new ResponseStatusException(HttpStatus.NOT_FOUND, "Marca no encontrada");
        });
        aplicar(m, req);
        log.info("Empresa {} actualizó la marca {}", email, id);
        return MarcaDto.de(m);
    }

    @Transactional(readOnly = true)
    public List<PublicidadDto> publicidad(SeccionPublicidad seccion) {
        return marcas.activasEnSeccion(seccion).stream().map(PublicidadDto::de).toList();
    }

    @Transactional(readOnly = true)
    public List<PublicidadDto> presentesEnEvento(long eventoId) {
        return marcas.presentesEnEvento(eventoId).stream().map(PublicidadDto::de).toList();
    }

    private void aplicar(Marca m, MarcaRequest req) {
        Set<Long> pedidos = new HashSet<>(req.eventos());
        Set<Long> existentes = new HashSet<>(eventos.findAllById(pedidos).stream().map(Evento::getId).toList());
        if (!existentes.equals(pedidos)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Uno o más eventos seleccionados no existen");
        }
        m.setNombre(req.nombre().trim());
        m.setMensaje(req.mensaje().trim());
        m.setOferta(vacioANulo(req.oferta()));
        m.setTema(req.tema());
        m.setSitioWeb(vacioANulo(req.sitioWeb()));
        m.setActiva(req.activa());
        m.getSecciones().clear();
        m.getSecciones().addAll(req.secciones());
        m.getEventos().clear();
        m.getEventos().addAll(pedidos);
    }

    private static String vacioANulo(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
