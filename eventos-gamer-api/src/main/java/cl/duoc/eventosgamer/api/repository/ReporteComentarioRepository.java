package cl.duoc.eventosgamer.api.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import cl.duoc.eventosgamer.api.model.ReporteComentario;

public interface ReporteComentarioRepository extends JpaRepository<ReporteComentario, ReporteComentario.Clave> {
}
