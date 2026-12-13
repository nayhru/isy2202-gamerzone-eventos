package cl.duoc.eventosgamer.api.model;

import java.time.Instant;

import org.hibernate.annotations.CreationTimestamp;

import jakarta.persistence.Basic;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "evento_foto")
public class EventoFoto {

    public static final int TAMANO_MAXIMO = 2 * 1024 * 1024;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "evento_id", nullable = false)
    private Evento evento;

    @Column(nullable = false, length = 20)
    private String tipo;

    // Imagen ya validada y recodificada por el servidor; se carga solo cuando se pide la foto.
    @Basic(fetch = FetchType.LAZY)
    @Column(nullable = false, length = TAMANO_MAXIMO)
    private byte[] contenido;

    @Column(nullable = false, length = 120)
    private String descripcion;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "subido_por", nullable = false)
    private Usuario subidoPor;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant creado;

    protected EventoFoto() {
    }

    public EventoFoto(Evento evento, String tipo, byte[] contenido, String descripcion, Usuario subidoPor) {
        this.evento = evento;
        this.tipo = tipo;
        this.contenido = contenido.clone();
        this.descripcion = descripcion;
        this.subidoPor = subidoPor;
    }

    public Long getId() {
        return id;
    }

    public Evento getEvento() {
        return evento;
    }

    public String getTipo() {
        return tipo;
    }

    public byte[] getContenido() {
        return contenido.clone();
    }

    public String getDescripcion() {
        return descripcion;
    }
}
