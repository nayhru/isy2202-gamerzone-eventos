package cl.duoc.eventosgamer.model;

import java.util.ArrayList;
import java.util.List;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class Perfil {

    @NotBlank(message = "El nombre de usuario es obligatorio")
    @Pattern(regexp = "^[A-Za-z0-9_]{3,20}$",
            message = "Usa entre 3 y 20 caracteres: letras, números o guion bajo")
    private String nombreUsuario;

    @NotBlank(message = "Elige un avatar")
    private String avatar;

    @Size(max = 10, message = "Puedes elegir hasta 10 juegos")
    private List<String> juegos = new ArrayList<>();

    private boolean notificarCorreo;
    private boolean notificarNuevosEventos;
    private boolean notificarRecordatorios;

    public String getNombreUsuario() {
        return nombreUsuario;
    }

    public void setNombreUsuario(String nombreUsuario) {
        this.nombreUsuario = nombreUsuario;
    }

    public String getAvatar() {
        return avatar;
    }

    public void setAvatar(String avatar) {
        this.avatar = avatar;
    }

    public List<String> getJuegos() {
        return juegos;
    }

    public void setJuegos(List<String> juegos) {
        this.juegos = juegos == null ? new ArrayList<>() : juegos;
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
