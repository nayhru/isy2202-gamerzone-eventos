package cl.duoc.eventosgamer.api.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import cl.duoc.eventosgamer.api.model.Usuario;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByEmail(String email);

    boolean existsByEmail(String email);

    List<Usuario> findAllByOrderByEmailAsc();

    long countByRolAndActivoTrue(cl.duoc.eventosgamer.api.model.Rol rol);
}
