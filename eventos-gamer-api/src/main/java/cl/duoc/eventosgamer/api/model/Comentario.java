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
@Table(name = "comentario")
public class Comentario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "evento_id", nullable = false)
    private Evento evento;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @Column(nullable = false, length = 500)
    private String texto;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant creado;

    // Moderación (S7): los comentarios no se borran, se ocultan con un motivo visible para el administrador.
    public enum Estado { PUBLICADO, OCULTO }

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 12)
    private Estado estado = Estado.PUBLICADO;

    @Column(name = "motivo_moderacion", length = 200)
    private String motivoModeracion;

    @Column(nullable = false)
    private int reportes;

    protected Comentario() {
    }

    public Evento getEvento() {
        return evento;
    }

    public Estado getEstado() {
        return estado;
    }

    public String getMotivoModeracion() {
        return motivoModeracion;
    }

    public int getReportes() {
        return reportes;
    }

    public void moderar(Estado nuevoEstado, String motivo) {
        this.estado = nuevoEstado;
        this.motivoModeracion = motivo;
    }

    public void sumarReporte() {
        this.reportes++;
    }

    public Comentario(Evento evento, Usuario usuario, String texto) {
        this.evento = evento;
        this.usuario = usuario;
        this.texto = texto;
    }

    public Long getId() {
        return id;
    }

    public Usuario getUsuario() {
        return usuario;
    }

    public String getTexto() {
        return texto;
    }

    public Instant getCreado() {
        return creado;
    }
}
