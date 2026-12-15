package es.caib.rolsac2.persistence.model;

import es.caib.rolsac2.persistence.model.traduccion.JSeccionResponsableTraduccion;

import javax.persistence.*;
import java.util.*;

@Entity
@Table(name = "RS2_SECRESP")
@SequenceGenerator(name = "seccion-responsable-sequence", sequenceName = "RS2_SECRESP_SEQ", allocationSize = 1)
@NamedQueries({@NamedQuery(name = JSeccionResponsable.FIND_BY_ID, query = "select p from JSeccionResponsable p where p.codigo = :id")})
public class JSeccionResponsable extends BaseEntity {

    /**
     * La consulta FIND_BY_ID.
     */
    public static final String FIND_BY_ID = "SeccionResponsable.FIND_BY_ID";

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "seccion-responsable-sequence")
    @Column(name = "SECRESP_CODIGO", nullable = false)
    private Long codigo;

    @Temporal(TemporalType.TIMESTAMP)
    @Column(name = "SECRESP_FECRE", nullable = false)
    private Date fechaCreacion;

    @Temporal(TemporalType.TIMESTAMP)
    @Column(name = "SECRESP_FECAD")
    private Date fechaCaducidad;

    @Column(name = "SECRESP_ESTADO", nullable = false, length = 1)
    private String estado;

    @OneToMany(mappedBy = "seccionResponsable", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<JSeccionResponsableTraduccion> traducciones = new ArrayList<>();

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(name = "RS2_USERSR", joinColumns = @JoinColumn(name = "USERSR_CODSECR"), inverseJoinColumns = @JoinColumn(name = "USERSR_CODUSER"))
    private Set<JUsuario> usuarios = new HashSet<>();

    // Generar getters y setters.

    /**
     * Obtener código de la sección responsable.
     */
    public Long getCodigo() {
        return codigo;
    }

    /**
     * Establecer código de la sección responsable.
     */
    public void setCodigo(Long codigo) {
        this.codigo = codigo;
    }

    /**
     * Obtener fecha de creación de la sección responsable.
     */
    public Date getFechaCreacion() {
        return fechaCreacion;
    }

    /**
     * Establecer fecha de creación de la sección responsable.
     */
    public void setFechaCreacion(Date fechaCreacion) {
        this.fechaCreacion = fechaCreacion;
    }

    /**
     * Obtener fecha de caducidad de la sección responsable.
     */
    public Date getFechaCaducidad() {
        return fechaCaducidad;
    }

    /**
     * Establecer fecha de caducidad de la sección responsable.
     */
    public void setFechaCaducidad(Date fechaCaducidad) {
        this.fechaCaducidad = fechaCaducidad;
    }

    /**
     * Obtener estado de la sección responsable.
     */
    public String getEstado() {
        return estado;
    }

    /**
     * Establecer estado de la sección responsable.
     */
    public void setEstado(String estado) {
        this.estado = estado;
    }

    /**
     * Obtener traducciones de la sección responsable.
     */
    public List<JSeccionResponsableTraduccion> getTraducciones() {
        return traducciones;
    }

    /**
     * Establecer traducciones de la sección responsable.
     */
    public void setTraducciones(List<JSeccionResponsableTraduccion> traducciones) {
        this.traducciones = traducciones;
    }

    /**
     * Obtener usuarios asociados a la sección responsable.
     */
    public Set<JUsuario> getUsuarios() {
        return usuarios;
    }

    /**
     * Establecer usuarios asociados a la sección responsable.
     */
    public void setUsuarios(Set<JUsuario> usuarios) {
        this.usuarios = usuarios;
    }

}