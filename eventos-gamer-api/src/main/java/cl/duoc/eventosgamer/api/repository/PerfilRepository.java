package cl.duoc.eventosgamer.api.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import cl.duoc.eventosgamer.api.model.Perfil;

public interface PerfilRepository extends JpaRepository<Perfil, Long> {

    boolean existsByGamertagIgnoreCaseAndUsuarioIdNot(String gamertag, Long usuarioId);
}
