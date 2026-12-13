package cl.duoc.eventosgamer.api.repository;

import java.util.List;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import cl.duoc.eventosgamer.api.model.Comentario;

public interface ComentarioRepository extends JpaRepository<Comentario, Long> {

    @Query("SELECT c FROM Comentario c JOIN FETCH c.usuario WHERE c.evento.id = :eventoId ORDER BY c.creado DESC, c.id DESC")
    List<Comentario> listar(@Param("eventoId") long eventoId, Pageable pagina);
}
