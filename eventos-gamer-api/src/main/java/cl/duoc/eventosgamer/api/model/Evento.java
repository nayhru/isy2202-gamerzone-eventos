package cl.duoc.eventosgamer.api.model;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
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
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;

@Entity
@Table(name = "evento")
public class Evento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String nombre;

    @Column(nullable = false, length = 255)
    private String resumen;

    @Column(nullable = false, length = 2000)
    private String descripcion;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Categoria categoria;

    @Column(nullable = false, length = 60)
    private String juego;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 15)
    private Modalidad modalidad;

    @Column(nullable = false)
    private LocalDate fecha;

    @Column(nullable = false)
    private LocalTime hora;

    @Column(nullable = false, length = 60)
    private String ciudad;

    @Column(length = 200)
    private String direccion;

    @Column(name = "enlace_transmision", length = 200)
    private String enlaceTransmision;

    @Column(nullable = false, length = 80)
    private String afiche;

    @Column(nullable = false)
    private int popularidad;

    @Column(nullable = false)
    private boolean destacado;

    // Usuario que publicó el evento: solo él (o un ADMIN) puede agregarle fotos y videos.
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "publicado_por")
    private Usuario publicadoPor;

    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "evento_organizador", joinColumns = @JoinColumn(name = "evento_id"))
    @OrderColumn(name = "orden")
    @Column(name = "nombre", nullable = false, length = 120)
    private List<String> organizadores = new ArrayList<>();

    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "evento_expositor", joinColumns = @JoinColumn(name = "evento_id"))
    @OrderColumn(name = "orden")
    @Column(name = "nombre", nullable = false, length = 120)
    private List<String> expositores = new ArrayList<>();

    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "evento_requisito", joinColumns = @JoinColumn(name = "evento_id"))
    @OrderColumn(name = "orden")
    @Column(name = "descripcion", nullable = false, length = 200)
    private List<String> requisitos = new ArrayList<>();

    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "evento_servicio", joinColumns = @JoinColumn(name = "evento_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "servicio", nullable = false, length = 20)
    private Set<Servicio> servicios = EnumSet.noneOf(Servicio.class);

    @OneToMany(mappedBy = "evento", fetch = FetchType.LAZY)
    @OrderBy("horaInicio ASC")
    private List<ItemAgenda> agenda = new ArrayList<>();

    protected Evento() {
    }

    // Evento publicado por un usuario desde el sitio. Los datos llegan ya validados en el DTO.
    public Evento(DatosEvento datos, Usuario publicadoPor) {
        this.nombre = datos.nombre();
        this.resumen = datos.resumen();
        this.descripcion = datos.descripcion();
        this.categoria = datos.categoria();
        this.juego = datos.juego();
        this.modalidad = datos.modalidad();
        this.fecha = datos.fecha();
        this.hora = datos.hora();
        this.ciudad = datos.ciudad();
        this.direccion = datos.direccion();
        this.enlaceTransmision = datos.enlaceTransmision();
        this.afiche = datos.categoria().name().toLowerCase(java.util.Locale.ROOT) + ".svg";
        this.publicadoPor = publicadoPor;
    }

    // Datos que entrega el formulario de publicación.
    public record DatosEvento(String nombre, String resumen, String descripcion, Categoria categoria, String juego,
                              Modalidad modalidad, LocalDate fecha, LocalTime hora, String ciudad,
                              String direccion, String enlaceTransmision) {
    }

    public Long getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }

    public String getResumen() {
        return resumen;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public Categoria getCategoria() {
        return categoria;
    }

    public String getJuego() {
        return juego;
    }

    public Modalidad getModalidad() {
        return modalidad;
    }

    public LocalDate getFecha() {
        return fecha;
    }

    public LocalTime getHora() {
        return hora;
    }

    public String getCiudad() {
        return ciudad;
    }

    public String getDireccion() {
        return direccion;
    }

    public String getEnlaceTransmision() {
        return enlaceTransmision;
    }

    public String getAfiche() {
        return afiche;
    }

    public int getPopularidad() {
        return popularidad;
    }

    public boolean isDestacado() {
        return destacado;
    }

    public Usuario getPublicadoPor() {
        return publicadoPor;
    }

    public List<String> getOrganizadores() {
        return organizadores;
    }

    public List<String> getExpositores() {
        return expositores;
    }

    public List<String> getRequisitos() {
        return requisitos;
    }

    public Set<Servicio> getServicios() {
        return servicios;
    }

    public List<ItemAgenda> getAgenda() {
        return agenda;
    }
}
