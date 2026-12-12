package co.portafolio.citas.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "cliente", uniqueConstraints = @UniqueConstraint(columnNames = {"negocio_id", "email"}))
public class Cliente {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "negocio_id")
    private Negocio negocio;

    @Column(nullable = false, length = 100)
    private String nombre;

    @Column(nullable = false, length = 120)
    private String email;

    @Column(length = 30)
    private String telefono;

    @Column(nullable = false)
    private int inasistencias;

    @Column(nullable = false)
    private boolean marcado;

    @Column(name = "exige_confirmacion", nullable = false)
    private boolean exigeConfirmacion;

    public void registrarInasistencia(int limite) {
        inasistencias++;
        if (ReglasAgenda.debeMarcarse(inasistencias, limite)) {
            marcado = true;
        }
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Negocio getNegocio() { return negocio; }
    public void setNegocio(Negocio negocio) { this.negocio = negocio; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getTelefono() { return telefono; }
    public void setTelefono(String telefono) { this.telefono = telefono; }
    public int getInasistencias() { return inasistencias; }
    public void setInasistencias(int inasistencias) { this.inasistencias = inasistencias; }
    public boolean isMarcado() { return marcado; }
    public void setMarcado(boolean marcado) { this.marcado = marcado; }
    public boolean isExigeConfirmacion() { return exigeConfirmacion; }
    public void setExigeConfirmacion(boolean exigeConfirmacion) { this.exigeConfirmacion = exigeConfirmacion; }
}
