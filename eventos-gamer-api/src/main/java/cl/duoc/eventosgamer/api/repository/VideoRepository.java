package cl.duoc.eventosgamer.api.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import cl.duoc.eventosgamer.api.model.EventoVideo;

public interface VideoRepository extends JpaRepository<EventoVideo, Long> {

    List<EventoVideo> findByEventoIdOrderByIdAsc(long eventoId);

    long countByEventoId(long eventoId);
}
