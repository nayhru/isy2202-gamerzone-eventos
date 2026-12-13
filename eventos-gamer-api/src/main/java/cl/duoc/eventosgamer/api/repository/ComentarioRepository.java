package cl.duoc.eventosgamer.api.repository;

import java.util.List;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import cl.duoc.eventosgamer.api.model.Comentario;

public interface ComentarioRepository extends JpaRepository<Comentario, Long> {

    @Query("SELECT c FROM Comentario c JOIN FETCH c.usuario WHERE c.evento.id = :eventoId AND c.estado = cl.duoc.eventosgamer.api.model.Comentario.Estado.PUBLICADO ORDER BY c.creado DESC, c.id DESC")
    List<Comentario> listar(@Param("eventoId") long eventoId, Pageable pagina);

    // Panel de moderación: primero los ocultos y los más reportados.
    @Query("SELECT c FROM Comentario c JOIN FETCH c.usuario JOIN FETCH c.evento ORDER BY CASE WHEN c.estado = cl.duoc.eventosgamer.api.model.Comentario.Estado.OCULTO THEN 0 ELSE 1 END, c.reportes DESC, c.creado DESC")
    List<Comentario> paraModerar(Pageable pagina);
}
