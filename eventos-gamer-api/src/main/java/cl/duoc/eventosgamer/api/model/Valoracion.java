package cl.duoc.eventosgamer.api.model;

import java.io.Serializable;
import java.time.Instant;

import org.hibernate.annotations.UpdateTimestamp;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

// Una valoración por usuario y evento: la clave primaria compuesta lo garantiza en la base de datos.
@Entity
@Table(name = "valoracion")
public class Valoracion {

    @EmbeddedId
    private Clave id;

    @Column(nullable = false)
    private int estrellas;

    @UpdateTimestamp
    @Column(nullable = false)
    private Instant actualizado;

    protected Valoracion() {
    }

    public Valoracion(long eventoId, long usuarioId, int estrellas) {
        this.id = new Clave(eventoId, usuarioId);
        this.estrellas = estrellas;
    }

    public int getEstrellas() {
        return estrellas;
    }

    public void setEstrellas(int estrellas) {
        this.estrellas = estrellas;
    }

    @Embeddable
    public record Clave(@Column(name = "evento_id") Long eventoId,
                        @Column(name = "usuario_id") Long usuarioId) implements Serializable {
    }
}
