package cl.duoc.eventosgamer.api.repository;

import java.util.List;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import cl.duoc.eventosgamer.api.model.Compartido;

public interface CompartidoRepository extends JpaRepository<Compartido, Long> {

    long countByEventoId(long eventoId);

    @Query("""
            SELECT c FROM Compartido c JOIN FETCH c.usuario JOIN FETCH c.evento
            WHERE c.destino = cl.duoc.eventosgamer.api.model.Compartido.Destino.SITIO
            ORDER BY c.creado DESC, c.id DESC
            """)
    List<Compartido> recientesEnElSitio(Pageable pagina);
}
