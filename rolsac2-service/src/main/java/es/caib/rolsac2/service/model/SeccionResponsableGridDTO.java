package es.caib.rolsac2.service.model;

import es.caib.rolsac2.service.model.types.TypeEstadoSeccionResp;
import org.eclipse.microprofile.openapi.annotations.media.Schema;

import java.util.Date;

/**
 * El tipo Seccion Responsable grid dto.
 */
@Schema(name = "SeccionResponsableGrid")
public class SeccionResponsableGridDTO extends ModelApi {

    /**
     * Codigo
     */
    private Long codigo;

    /**
     * Fecha creacion
     */
    private Date fechaCreacion;

    /**
     * Fecha caducidad
     */
    private Date fechaCaducidad;


    /**
     * Estado
     */
    private TypeEstadoSeccionResp estado;

    /**
     * Descripcion
     */
    private Literal descripcion;

    /**
     * Instancia una nueva Seccion grid dto.
     */
    public SeccionResponsableGridDTO() {
    }

    /**
     * Devuelve el id como String
     *
     * @return
     */
    public String getIdString() {
        return codigo == null ? null : String.valueOf(codigo);
    }

    /**
     * Establece el id a partir de un String
     *
     * @param idString
     */
    public void setIdString(String idString) {
        codigo = idString == null ? null : Long.valueOf(idString);
    }

    /**
     * Devuelve el codigo
     *
     * @return
     */
    public Long getCodigo() {
        return codigo;
    }

    /**
     * Establece el codigo
     *
     * @param codigo
     */
    public void setCodigo(Long codigo) {
        this.codigo = codigo;
    }

    /**
     * Devuelve la fecha de creacion
     *
     * @return
     */
    public Date getFechaCreacion() {
        return fechaCreacion;
    }

    /**
     * Establece la fecha de creacion
     *
     * @param fechaCreacion
     */
    public void setFechaCreacion(Date fechaCreacion) {
        this.fechaCreacion = fechaCreacion;
    }

    /**
     * Devuelve la fecha de caducidad
     *
     * @return
     */
    public Date getFechaCaducidad() {
        return fechaCaducidad;
    }

    /**
     * Establece la fecha de caducidad
     *
     * @param fechaCaducidad
     */
    public void setFechaCaducidad(Date fechaCaducidad) {
        this.fechaCaducidad = fechaCaducidad;
    }

    /**
     * Devuelve el estado
     *
     * @return
     */
    public TypeEstadoSeccionResp getEstado() {
        return estado;
    }

    /**
     * Establece el estado
     *
     * @param estado
     */
    public void setEstado(TypeEstadoSeccionResp estado) {
        this.estado = estado;
    }

    /**
     * Devuelve la descripcion
     *
     * @return
     */
    public Literal getDescripcion() {
        return descripcion;
    }

    /**
     * Establece la descripcion
     *
     * @param descripcion
     */
    public void setDescripcion(Literal descripcion) {
        this.descripcion = descripcion;
    }

}
