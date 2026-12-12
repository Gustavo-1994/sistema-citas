package co.portafolio.citas.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(name = "negocio")
public class Negocio {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String nombre;

    @Column(nullable = false, unique = true, length = 60)
    private String slug;

    @Column(length = 30)
    private String telefono;

    @Column(length = 150)
    private String direccion;

    @Column(name = "anticipacion_minima_horas", nullable = false)
    private int anticipacionMinimaHoras = 2;

    @Column(name = "horas_cancelacion_gratis", nullable = false)
    private int horasCancelacionGratis = 4;

    @Column(name = "intervalo_slots_min", nullable = false)
    private int intervaloSlotsMin = 15;

    @Column(name = "limite_inasistencias", nullable = false)
    private int limiteInasistencias = 3;

    @Column(name = "creado_en", nullable = false)
    private LocalDateTime creadoEn;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getSlug() { return slug; }
    public void setSlug(String slug) { this.slug = slug; }
    public String getTelefono() { return telefono; }
    public void setTelefono(String telefono) { this.telefono = telefono; }
    public String getDireccion() { return direccion; }
    public void setDireccion(String direccion) { this.direccion = direccion; }
    public int getAnticipacionMinimaHoras() { return anticipacionMinimaHoras; }
    public void setAnticipacionMinimaHoras(int v) { this.anticipacionMinimaHoras = v; }
    public int getHorasCancelacionGratis() { return horasCancelacionGratis; }
    public void setHorasCancelacionGratis(int v) { this.horasCancelacionGratis = v; }
    public int getIntervaloSlotsMin() { return intervaloSlotsMin; }
    public void setIntervaloSlotsMin(int v) { this.intervaloSlotsMin = v; }
    public int getLimiteInasistencias() { return limiteInasistencias; }
    public void setLimiteInasistencias(int v) { this.limiteInasistencias = v; }
    public LocalDateTime getCreadoEn() { return creadoEn; }
    public void setCreadoEn(LocalDateTime creadoEn) { this.creadoEn = creadoEn; }
}
