package cl.duoc.eventosgamer.api.repository;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import cl.duoc.eventosgamer.api.model.Categoria;
import cl.duoc.eventosgamer.api.model.Evento;
import cl.duoc.eventosgamer.api.model.Modalidad;

public interface EventoRepository extends JpaRepository<Evento, Long> {

    // Consulta parametrizada: los filtros nunca se concatenan al SQL (previene inyección).
    @Query("""
            SELECT e FROM Evento e
            WHERE (:nombre IS NULL OR LOWER(e.nombre) LIKE LOWER(CONCAT('%', :nombre, '%')))
              AND (:categoria IS NULL OR e.categoria = :categoria)
              AND (:juego IS NULL OR e.juego = :juego)
              AND (:ciudad IS NULL OR e.ciudad = :ciudad)
              AND (:modalidad IS NULL OR e.modalidad = :modalidad)
              AND (:desde IS NULL OR e.fecha >= :desde)
            ORDER BY e.fecha ASC
            """)
    List<Evento> buscar(@Param("nombre") String nombre,
                        @Param("categoria") Categoria categoria,
                        @Param("juego") String juego,
                        @Param("ciudad") String ciudad,
                        @Param("modalidad") Modalidad modalidad,
                        @Param("desde") LocalDate desde);

    List<Evento> findTop4ByFechaGreaterThanEqualOrderByFechaAsc(LocalDate desde);

    List<Evento> findTop4ByOrderByPopularidadDesc();

    @Query("SELECT DISTINCT e.ciudad FROM Evento e ORDER BY e.ciudad")
    List<String> ciudades();

    @Query("SELECT DISTINCT e.juego FROM Evento e ORDER BY e.juego")
    List<String> juegos();
}
