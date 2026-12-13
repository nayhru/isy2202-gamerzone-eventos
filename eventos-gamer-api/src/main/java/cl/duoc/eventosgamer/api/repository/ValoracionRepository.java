package cl.duoc.eventosgamer.api.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import cl.duoc.eventosgamer.api.model.Valoracion;

public interface ValoracionRepository extends JpaRepository<Valoracion, Valoracion.Clave> {

    @Query("SELECT AVG(v.estrellas) FROM Valoracion v WHERE v.id.eventoId = :eventoId")
    Double promedio(@Param("eventoId") long eventoId);

    @Query("SELECT COUNT(v) FROM Valoracion v WHERE v.id.eventoId = :eventoId")
    long total(@Param("eventoId") long eventoId);
}
