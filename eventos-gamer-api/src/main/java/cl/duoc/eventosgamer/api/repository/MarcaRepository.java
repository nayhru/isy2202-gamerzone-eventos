package cl.duoc.eventosgamer.api.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import cl.duoc.eventosgamer.api.model.Marca;
import cl.duoc.eventosgamer.api.model.SeccionPublicidad;

public interface MarcaRepository extends JpaRepository<Marca, Long> {

    List<Marca> findByEmpresaEmailOrderByNombreAsc(String email);

    // Busca la marca solo entre las de la empresa: si es de otra, se responde como si no existiera.
    Optional<Marca> findByIdAndEmpresaEmail(Long id, String email);

    @Query("""
            SELECT DISTINCT m FROM Marca m JOIN m.secciones s
            WHERE m.activa = true AND m.empresa.activo = true AND s = :seccion
            ORDER BY m.nombre
            """)
    List<Marca> activasEnSeccion(@Param("seccion") SeccionPublicidad seccion);

    @Query("""
            SELECT DISTINCT m FROM Marca m JOIN m.eventos e
            WHERE m.activa = true AND m.empresa.activo = true AND e = :eventoId
            ORDER BY m.nombre
            """)
    List<Marca> presentesEnEvento(@Param("eventoId") Long eventoId);
}
