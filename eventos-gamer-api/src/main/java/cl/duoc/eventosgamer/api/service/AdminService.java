package cl.duoc.eventosgamer.api.service;

import java.util.List;
import java.util.Locale;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import cl.duoc.eventosgamer.api.dto.Dtos.ComentarioModeracionDto;
import cl.duoc.eventosgamer.api.dto.Dtos.CrearUsuarioRequest;
import cl.duoc.eventosgamer.api.dto.Dtos.UsuarioDto;
import cl.duoc.eventosgamer.api.model.Comentario;
import cl.duoc.eventosgamer.api.model.Rol;
import cl.duoc.eventosgamer.api.model.Usuario;
import cl.duoc.eventosgamer.api.repository.ComentarioRepository;
import cl.duoc.eventosgamer.api.repository.UsuarioRepository;

// Administración del sitio (solo rol ADMIN, ver SecurityConfig).
// S6: gestionar usuarios y administradores. S7: moderar comentarios.
// Nada se borra: las cuentas se desactivan y los comentarios se ocultan, y cada acción queda en el log.
@Service
@Transactional
public class AdminService {

    private static final Logger log = LoggerFactory.getLogger(AdminService.class);
    private static final int MAX_COMENTARIOS = 100;

    private final UsuarioRepository usuarios;
    private final ComentarioRepository comentarios;
    private final PasswordEncoder encoder;

    public AdminService(UsuarioRepository usuarios, ComentarioRepository comentarios, PasswordEncoder encoder) {
        this.usuarios = usuarios;
        this.comentarios = comentarios;
        this.encoder = encoder;
    }

    // ---------- Usuarios y administradores ----------

    public UsuarioDto crearUsuario(CrearUsuarioRequest r, String emailAdmin) {
        String email = r.email().trim().toLowerCase(Locale.ROOT);
        if (usuarios.existsByEmail(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya existe una cuenta con ese correo");
        }
        Usuario u = usuarios.save(new Usuario(email, r.nombre().trim(), encoder.encode(r.password()), r.rol()));
        log.info("Admin {} creó la cuenta {} con rol {}", emailAdmin, u.getId(), r.rol());
        return AuthService.aDto(u);
    }

    public UsuarioDto cambiarRol(long id, Rol rol, String emailAdmin) {
        Usuario u = usuario(id);
        exigirQueNoSeaUnoMismo(u, emailAdmin);
        if (u.getRol() == Rol.ADMIN && rol != Rol.ADMIN) {
            exigirOtroAdminActivo();
        }
        u.setRol(rol);
        log.info("Admin {} cambió el rol de la cuenta {} a {}", emailAdmin, id, rol);
        return AuthService.aDto(usuarios.save(u));
    }

    public UsuarioDto cambiarEstado(long id, boolean activo, String emailAdmin) {
        Usuario u = usuario(id);
        exigirQueNoSeaUnoMismo(u, emailAdmin);
        if (!activo && u.getRol() == Rol.ADMIN) {
            exigirOtroAdminActivo();
        }
        u.setActivo(activo);
        log.info("Admin {} {} la cuenta {}", emailAdmin, activo ? "activó" : "desactivó", id);
        return AuthService.aDto(usuarios.save(u));
    }

    // Un administrador no puede quitarse su propio rol ni desactivarse (evita quedar fuera por error).
    private static void exigirQueNoSeaUnoMismo(Usuario u, String emailAdmin) {
        if (u.getEmail().equalsIgnoreCase(emailAdmin)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No puedes cambiar tu propio rol ni desactivar tu propia cuenta");
        }
    }

    // El sitio nunca queda sin al menos un administrador activo.
    private void exigirOtroAdminActivo() {
        if (usuarios.countByRolAndActivoTrue(Rol.ADMIN) <= 1) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El sitio debe mantener al menos un administrador activo");
        }
    }

    private Usuario usuario(long id) {
        return usuarios.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuario no encontrado"));
    }

    // ---------- Moderación de comentarios ----------

    @Transactional(readOnly = true)
    public List<ComentarioModeracionDto> comentarios() {
        return comentarios.paraModerar(PageRequest.of(0, MAX_COMENTARIOS)).stream()
                .map(AdminService::aDto)
                .toList();
    }

    public ComentarioModeracionDto moderar(long id, Comentario.Estado estado, String motivo, String emailAdmin) {
        Comentario c = comentarios.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Comentario no encontrado"));
        String razon = motivo == null || motivo.isBlank()
                ? (estado == Comentario.Estado.OCULTO ? "Ocultado por un administrador" : null)
                : motivo.strip();
        c.moderar(estado, razon);
        log.info("Admin {} cambió el comentario {} a {}", emailAdmin, id, estado);
        return aDto(comentarios.save(c));
    }

    static ComentarioModeracionDto aDto(Comentario c) {
        return new ComentarioModeracionDto(c.getId(), c.getEvento().getId(), c.getEvento().getNombre(),
                c.getUsuario().getNombre(), c.getTexto(), c.getEstado().name(), c.getMotivoModeracion(),
                c.getReportes(), c.getCreado());
    }
}
