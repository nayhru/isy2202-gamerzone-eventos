package cl.duoc.eventosgamer.api.model;

import java.io.Serializable;
import java.time.Instant;

import org.hibernate.annotations.CreationTimestamp;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

// Reporte de un comentario por un usuario (S7). La clave compuesta impide que una misma persona
// reporte dos veces el mismo comentario y lo oculte sola.
@Entity
@Table(name = "comentario_reporte")
public class ReporteComentario {

    @EmbeddedId
    private Clave id;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant creado;

    protected ReporteComentario() {
    }

    public ReporteComentario(long comentarioId, long usuarioId) {
        this.id = new Clave(comentarioId, usuarioId);
    }

    public Clave getId() {
        return id;
    }

    @Embeddable
    public record Clave(@Column(name = "comentario_id") Long comentarioId,
                        @Column(name = "usuario_id") Long usuarioId) implements Serializable {
    }
}
