package es.caib.rolsac2.service.model;

import es.caib.rolsac2.service.model.types.TypeEstadoSeccionResp;
import org.eclipse.microprofile.openapi.annotations.media.Schema;

import java.util.Date;
import java.util.List;
import java.util.Objects;

/**
 * El tipo Seccion Responsable dto.
 */
@Schema(name = "SeccionResponsable")
public class SeccionResponsableDTO extends ModelApi {

    /**
     * Codigo.
     */
    private Long codigo;

    /**
     * Fecha creacion.
     */
    private Date fechaCreacion;

    /**
     * Fecha caducidad.
     */
    private Date fechaCaducidad;

    /**
     * Estado de la sección responsable.
     */
    private TypeEstadoSeccionResp estado;

    /**
     * Descripcion.
     */
    private Literal descripcion;

    /**
     * Lista de usuarios asociados a la sección responsable.
     */
    private List<Long> usuarios;

    /**
     * Instancia una nueva Seccion Responsable DTO.
     */
    public SeccionResponsableDTO() {
    }

    /**
     * Instancia una nueva Seccion Responsable DTO.
     *
     * @param codigo codigo
     */
    public SeccionResponsableDTO(Long codigo) {
        this.codigo = codigo;
    }

    /**
     * Estos dos metodos se necesitan para el datatable y el rowKey
     *
     * @return codigo
     */
    public String getIdString() {
        if (codigo == null) {
            return null;
        } else {
            return String.valueOf(codigo);
        }
    }

    /**
     * Establece id string.
     *
     * @param idString codigo to set
     */
    public void setIdString(final String idString) {
        if (idString == null) {
            this.codigo = null;
        } else {
            this.codigo = Long.valueOf(idString);
        }
    }

    /**
     * Create instance seccion responsable dto.
     *
     * @return seccion responsable dto
     */
    public static SeccionResponsableDTO createInstance() {
        SeccionResponsableDTO seccion = new SeccionResponsableDTO();
        seccion.setDescripcion(Literal.createInstance());
        return seccion;
    }

    /**
     * Obtiene codigo.
     *
     * @return codigo
     */
    public Long getCodigo() {
        return codigo;
    }

    /**
     * Establece codigo.
     *
     * @param codigo codigo
     */
    public void setCodigo(Long codigo) {
        this.codigo = codigo;
    }

    /**
     * Obtiene fecha creacion.
     *
     * @return fecha creacion
     */
    public Date getFechaCreacion() {
        return fechaCreacion;
    }

    /**
     * Establece fecha creacion.
     *
     * @param fechaCreacion fecha creacion
     */
    public void setFechaCreacion(Date fechaCreacion) {
        this.fechaCreacion = fechaCreacion;
    }

    /**
     * Obtiene fecha caducidad.
     *
     * @return fecha caducidad
     */
    public Date getFechaCaducidad() {
        return fechaCaducidad;
    }

    /**
     * Establece fecha caducidad.
     *
     * @param fechaCaducidad fecha caducidad
     */
    public void setFechaCaducidad(Date fechaCaducidad) {
        this.fechaCaducidad = fechaCaducidad;
    }

    /**
     * Obtiene estado.
     *
     * @return estado
     */
    public TypeEstadoSeccionResp getEstado() {
        return estado;
    }

    /**
     * Establece estado.
     *
     * @param estado estado
     */
    public void setEstado(TypeEstadoSeccionResp estado) {
        this.estado = estado;
    }

    /**
     * Obtiene descripcion.
     *
     * @return descripcion
     */
    public Literal getDescripcion() {
        return descripcion;
    }

    /**
     * Establece descripcion.
     *
     * @param descripcion descripcion
     */
    public void setDescripcion(Literal descripcion) {
        this.descripcion = descripcion;
    }

    /**
     * Obtiene usuarios.
     *
     * @return usuarios
     */
    public List<Long> getUsuarios() {
        return usuarios;
    }

    /**
     * Establece usuarios.
     *
     * @param usuarios usuarios
     */
    public void setUsuarios(List<Long> usuarios) {
        this.usuarios = usuarios;
    }


    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        SeccionResponsableDTO that = (SeccionResponsableDTO) o;
        return codigo.equals(that.codigo);
    }

    @Override
    public int hashCode() {
        return Objects.hash(codigo);
    }

    @Override
    public String toString() {
        return "SeccionResponsableDTO{" +
                "id=" + codigo +
                '}';
    }

    public int compareTo(final SeccionResponsableDTO seccionResponsableDTO) {
        if (seccionResponsableDTO == null)
            throw new NullPointerException("seccionResponsableDTO");

        return Long.compare(this.getCodigo(), seccionResponsableDTO.getCodigo());
    }
}
