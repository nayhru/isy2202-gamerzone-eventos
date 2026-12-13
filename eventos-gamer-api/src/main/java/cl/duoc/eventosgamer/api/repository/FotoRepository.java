package cl.duoc.eventosgamer.api.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import cl.duoc.eventosgamer.api.model.EventoFoto;

public interface FotoRepository extends JpaRepository<EventoFoto, Long> {

    // Vista liviana de una foto (sin el contenido binario).
    interface FotoInfo {
        Long getId();

        String getDescripcion();
    }

    @Query("SELECT f.id AS id, f.descripcion AS descripcion FROM EventoFoto f WHERE f.evento.id = :eventoId ORDER BY f.id")
    List<FotoInfo> listar(@Param("eventoId") long eventoId);

    long countByEventoId(long eventoId);

    Optional<EventoFoto> findByIdAndEventoId(long id, long eventoId);
}
