package cl.duoc.eventosgamer.api.model;

import java.time.Instant;

import org.hibernate.annotations.CreationTimestamp;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "compartido")
public class Compartido {

    // Lista cerrada de destinos: no se acepta una URL o red arbitraria.
    public enum Destino { SITIO, X, FACEBOOK, WHATSAPP }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "evento_id", nullable = false)
    private Evento evento;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 12)
    private Destino destino;

    @Column(length = 200)
    private String mensaje;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant creado;

    protected Compartido() {
    }

    public Compartido(Evento evento, Usuario usuario, Destino destino, String mensaje) {
        this.evento = evento;
        this.usuario = usuario;
        this.destino = destino;
        this.mensaje = mensaje;
    }

    public Evento getEvento() {
        return evento;
    }

    public Usuario getUsuario() {
        return usuario;
    }

    public Destino getDestino() {
        return destino;
    }

    public String getMensaje() {
        return mensaje;
    }

    public Instant getCreado() {
        return creado;
    }
}
