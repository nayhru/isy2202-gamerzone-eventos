package cl.duoc.eventosgamer.api.model;

import java.time.Instant;

import org.hibernate.annotations.CreationTimestamp;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

// Solo se guarda el identificador del video de YouTube; la URL la arma el sistema, nunca el usuario.
@Entity
@Table(name = "evento_video")
public class EventoVideo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "evento_id", nullable = false)
    private Evento evento;

    @Column(name = "youtube_id", nullable = false, length = 11)
    private String youtubeId;

    @Column(nullable = false, length = 120)
    private String titulo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "subido_por", nullable = false)
    private Usuario subidoPor;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant creado;

    protected EventoVideo() {
    }

    public EventoVideo(Evento evento, String youtubeId, String titulo, Usuario subidoPor) {
        this.evento = evento;
        this.youtubeId = youtubeId;
        this.titulo = titulo;
        this.subidoPor = subidoPor;
    }

    public Long getId() {
        return id;
    }

    public String getYoutubeId() {
        return youtubeId;
    }

    public String getTitulo() {
        return titulo;
    }
}
