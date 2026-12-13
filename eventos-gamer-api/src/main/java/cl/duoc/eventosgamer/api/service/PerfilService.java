package cl.duoc.eventosgamer.api.service;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import cl.duoc.eventosgamer.api.dto.Dtos.PerfilDto;
import cl.duoc.eventosgamer.api.model.Perfil;
import cl.duoc.eventosgamer.api.model.Usuario;
import cl.duoc.eventosgamer.api.repository.PerfilRepository;
import cl.duoc.eventosgamer.api.repository.UsuarioRepository;

@Service
public class PerfilService {

    // Listas cerradas: solo se aceptan valores conocidos (validación por lista blanca).
    public static final Set<String> AVATARES = Set.of("dragon", "robot", "ninja", "astronauta", "mago", "alien");
    public static final List<String> JUEGOS = List.of(
            "League of Legends", "Valorant", "Counter-Strike 2", "Fortnite", "Minecraft",
            "EA Sports FC", "Street Fighter 6", "Tekken 8", "Rocket League", "Dota 2",
            "Overwatch 2", "Super Smash Bros. Ultimate");

    private final PerfilRepository perfiles;
    private final UsuarioRepository usuarios;

    public PerfilService(PerfilRepository perfiles, UsuarioRepository usuarios) {
        this.perfiles = perfiles;
        this.usuarios = usuarios;
    }

    // El dueño siempre sale del token, nunca de un parámetro: un usuario no puede tocar el perfil de otro.
    @Transactional(readOnly = true)
    public Optional<PerfilDto> obtener(String email) {
        return perfiles.findById(usuario(email).getId()).map(PerfilService::aDto);
    }

    @Transactional
    public PerfilDto guardar(String email, PerfilDto dto) {
        if (!AVATARES.contains(dto.avatar())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Avatar no válido");
        }
        if (!JUEGOS.containsAll(dto.juegos())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Hay juegos que no están en la lista");
        }
        Long id = usuario(email).getId();
        if (perfiles.existsByGamertagIgnoreCaseAndUsuarioIdNot(dto.gamertag(), id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ese nombre de usuario ya está en uso");
        }
        Perfil p = perfiles.findById(id).orElseGet(() -> new Perfil(id));
        p.setGamertag(dto.gamertag());
        p.setAvatar(dto.avatar());
        p.setJuegos(dto.juegos());
        p.setNotificarCorreo(dto.notificarCorreo());
        p.setNotificarNuevosEventos(dto.notificarNuevosEventos());
        p.setNotificarRecordatorios(dto.notificarRecordatorios());
        return aDto(perfiles.save(p));
    }

    private Usuario usuario(String email) {
        return usuarios.findByEmail(email)
                .filter(Usuario::isActivo)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuario no válido"));
    }

    private static PerfilDto aDto(Perfil p) {
        return new PerfilDto(p.getGamertag(), p.getAvatar(), p.getJuegos(), p.isNotificarCorreo(),
                p.isNotificarNuevosEventos(), p.isNotificarRecordatorios());
    }
}
