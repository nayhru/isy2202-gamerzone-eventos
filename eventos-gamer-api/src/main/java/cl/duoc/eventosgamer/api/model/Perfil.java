package cl.duoc.eventosgamer.api.model;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "perfil")
public class Perfil {

    // Un perfil por usuario: la llave es el id del usuario dueño.
    @Id
    @Column(name = "usuario_id")
    private Long usuarioId;

    @Column(nullable = false, unique = true, length = 20)
    private String gamertag;

    @Column(nullable = false, length = 20)
    private String avatar;

    // Juegos separados por ';' (valores validados contra una lista blanca).
    @Column(nullable = false, length = 500)
    private String juegos;

    @Column(name = "notificar_correo", nullable = false)
    private boolean notificarCorreo;

    @Column(name = "notificar_nuevos_eventos", nullable = false)
    private boolean notificarNuevosEventos;

    @Column(name = "notificar_recordatorios", nullable = false)
    private boolean notificarRecordatorios;

    protected Perfil() {
    }

    public Perfil(Long usuarioId) {
        this.usuarioId = usuarioId;
    }

    public Long getUsuarioId() {
        return usuarioId;
    }

    public String getGamertag() {
        return gamertag;
    }

    public void setGamertag(String gamertag) {
        this.gamertag = gamertag;
    }

    public String getAvatar() {
        return avatar;
    }

    public void setAvatar(String avatar) {
        this.avatar = avatar;
    }

    public List<String> getJuegos() {
        return juegos == null || juegos.isBlank() ? new ArrayList<>() : new ArrayList<>(Arrays.asList(juegos.split(";")));
    }

    public void setJuegos(List<String> juegos) {
        this.juegos = String.join(";", juegos);
    }

    public boolean isNotificarCorreo() {
        return notificarCorreo;
    }

    public void setNotificarCorreo(boolean notificarCorreo) {
        this.notificarCorreo = notificarCorreo;
    }

    public boolean isNotificarNuevosEventos() {
        return notificarNuevosEventos;
    }

    public void setNotificarNuevosEventos(boolean notificarNuevosEventos) {
        this.notificarNuevosEventos = notificarNuevosEventos;
    }

    public boolean isNotificarRecordatorios() {
        return notificarRecordatorios;
    }

    public void setNotificarRecordatorios(boolean notificarRecordatorios) {
        this.notificarRecordatorios = notificarRecordatorios;
    }
}
