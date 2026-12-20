package cl.duoc.eventosgamer.model;

import java.util.ArrayList;
import java.util.List;

import cl.duoc.eventosgamer.backend.ApiDtos.Marca;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

// Formulario del portal de empresas. Se valida aquí para dar mensajes claros y la API lo vuelve a validar.
public class MarcaForm {

    @NotBlank(message = "El nombre de la marca es obligatorio")
    @Size(min = 2, max = 40, message = "El nombre debe tener entre 2 y 40 caracteres")
    @Pattern(regexp = "^[\\p{L}\\d &'’.,!-]+$", message = "El nombre solo puede tener letras, números, espacios y . , ! & ' -")
    private String nombre;

    @NotBlank(message = "El mensaje publicitario es obligatorio")
    @Size(min = 10, max = 160, message = "El mensaje debe tener entre 10 y 160 caracteres")
    private String mensaje;

    @Size(max = 60, message = "La oferta puede tener hasta 60 caracteres")
    private String oferta;

    @NotNull(message = "Elige un estilo")
    @Min(value = 1, message = "Elige un estilo válido")
    @Max(value = 3, message = "Elige un estilo válido")
    private Integer tema = 1;

    @Size(max = 200, message = "El enlace es demasiado largo")
    @Pattern(regexp = "^$|^https://[^\\s<>\"']+$", message = "El sitio web debe comenzar con https://")
    private String sitioWeb;

    private List<SeccionPublicidad> secciones = new ArrayList<>();

    @Size(max = 20, message = "Puedes elegir hasta 20 eventos")
    private List<Long> eventos = new ArrayList<>();

    private boolean activa = true;

    public static MarcaForm de(Marca m) {
        MarcaForm f = new MarcaForm();
        f.nombre = m.nombre();
        f.mensaje = m.mensaje();
        f.oferta = m.oferta();
        f.tema = m.tema();
        f.sitioWeb = m.sitioWeb();
        f.secciones = m.secciones().stream().map(SeccionPublicidad::valueOf).sorted().toList();
        f.eventos = List.copyOf(m.eventos());
        f.activa = m.activa();
        return f;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getMensaje() {
        return mensaje;
    }

    public void setMensaje(String mensaje) {
        this.mensaje = mensaje;
    }

    public String getOferta() {
        return oferta;
    }

    public void setOferta(String oferta) {
        this.oferta = oferta;
    }

    public Integer getTema() {
        return tema;
    }

    public void setTema(Integer tema) {
        this.tema = tema;
    }

    public String getSitioWeb() {
        return sitioWeb;
    }

    public void setSitioWeb(String sitioWeb) {
        this.sitioWeb = sitioWeb;
    }

    public List<SeccionPublicidad> getSecciones() {
        return secciones;
    }

    public void setSecciones(List<SeccionPublicidad> secciones) {
        this.secciones = secciones == null ? new ArrayList<>() : secciones;
    }

    public List<Long> getEventos() {
        return eventos;
    }

    public void setEventos(List<Long> eventos) {
        this.eventos = eventos == null ? new ArrayList<>() : eventos;
    }

    public boolean isActiva() {
        return activa;
    }

    public void setActiva(boolean activa) {
        this.activa = activa;
    }
}
