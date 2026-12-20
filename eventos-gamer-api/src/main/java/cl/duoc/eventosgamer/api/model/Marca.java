package cl.duoc.eventosgamer.api.model;

import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.Set;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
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

// Marca de una cuenta EMPRESA: su publicidad, las secciones donde se muestra y los eventos donde estará presente.
@Entity
@Table(name = "marca")
public class Marca {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Dueña de la marca: solo esa cuenta puede verla y modificarla (control de acceso por objeto).
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "empresa_id", nullable = false)
    private Usuario empresa;

    @Column(nullable = false, length = 40)
    private String nombre;

    @Column(nullable = false, length = 160)
    private String mensaje;

    @Column(length = 60)
    private String oferta;

    // Estilo visual del aviso (1, 2 o 3): se traduce a una clase CSS fija, nunca a estilos escritos por el usuario.
    @Column(nullable = false)
    private int tema = 1;

    @Column(name = "sitio_web", length = 200)
    private String sitioWeb;

    @Column(nullable = false)
    private boolean activa = true;

    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "marca_seccion", joinColumns = @JoinColumn(name = "marca_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "seccion", nullable = false, length = 20)
    private Set<SeccionPublicidad> secciones = EnumSet.noneOf(SeccionPublicidad.class);

    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "marca_evento", joinColumns = @JoinColumn(name = "marca_id"))
    @Column(name = "evento_id", nullable = false)
    private Set<Long> eventos = new LinkedHashSet<>();

    protected Marca() {
    }

    public Marca(Usuario empresa) {
        this.empresa = empresa;
    }

    public Long getId() {
        return id;
    }

    public Usuario getEmpresa() {
        return empresa;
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

    public int getTema() {
        return tema;
    }

    public void setTema(int tema) {
        this.tema = tema;
    }

    public String getSitioWeb() {
        return sitioWeb;
    }

    public void setSitioWeb(String sitioWeb) {
        this.sitioWeb = sitioWeb;
    }

    public boolean isActiva() {
        return activa;
    }

    public void setActiva(boolean activa) {
        this.activa = activa;
    }

    public Set<SeccionPublicidad> getSecciones() {
        return secciones;
    }

    public Set<Long> getEventos() {
        return eventos;
    }
}
