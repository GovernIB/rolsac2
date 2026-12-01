package es.caib.rolsac2.api.interna.v1.model.filters;

import es.caib.rolsac2.api.interna.v1.model.EntidadJson;
import es.caib.rolsac2.api.interna.v1.utils.Constantes;
import es.caib.rolsac2.service.model.filtro.TipoTramitacionFiltro;
import org.eclipse.microprofile.openapi.annotations.enums.SchemaType;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.xml.bind.annotation.XmlRootElement;

@XmlRootElement
@Schema(name = "FiltroTipoTramitacion", type = SchemaType.STRING, description = "Criterios para localizar tipos de tramitación y sus fases")
public class FiltroTipoTramitacion extends EntidadJson<FiltroTipoTramitacion> {

    private static final Logger LOG = LoggerFactory.getLogger(FiltroTipoTramitacion.class);

    public static final String SAMPLE = Constantes.SALTO_LINEA + "{" + "\"texto\":\"string\"," + Constantes.SALTO_LINEA
            + "\"faseProc\":0," + Constantes.SALTO_LINEA + "\"codPlatTramitacion\":0," + Constantes.SALTO_LINEA
            + "\"plantilla\":\"0\"," + Constantes.SALTO_LINEA + "\"idEntidad\":0," + Constantes.SALTO_LINEA
            + "\"filtroPaginacion\":{\"page\":0,\"size\":10}" + "}";

    public static final String SAMPLE_JSON = "{" + "\"texto\":null," + "\"plantilla\":null," + "\"faseProc\":null,"
            + "\"codPlatTramitacion\":null," + "\"idEntidad\":null,"
            + "\"filtroPaginacion\":{\"page\":\"0\",\"size\":\"10\"}" + "}";

    /**
     * texto.
     **/
    @Schema(name = "texto", description = "Texto a buscar en el identificador o descripción del tipo de tramitación", type = SchemaType.STRING, required = false)
    private String texto;

    @Schema(name = "faseProc", description = "Código de la fase del procedimiento a la que debe estar asociado el tipo de tramitación", type = SchemaType.INTEGER, required = false)
    private Integer faseProc;

    /**
     * Indica la entidad
     **/
    @Schema(name = "idEntidad", description = "Código de la entidad asociada al tipo de tramitación", type = SchemaType.INTEGER, required = false)
    private Long idEntidad;

    @Schema(name = "codPlatTramitacion", description = "Código de la plataforma donde se realiza la tramitación", type = SchemaType.INTEGER, required = false)
    private Long codPlatTramitacion;

    /**
     * Indica si es de tipo plantilla
     **/
    @Schema(name = "plantilla", description = "Indica si se deben incluir únicamente tipos de tramitación definidos como plantilla: 1 sí, 0 no", type = SchemaType.INTEGER, required = false)
    private Integer plantilla;

    /**
     * FiltroPaginacion.
     **/
    @Schema(name = "filtroPaginacion", description = "Permite configurar la paginación de los resultados de la consulta. Contiene dos campos:  'page', que indica el número de página que se desea consultar y 'size', que indica el número máximo de elementos que se devolverán por página.", required = false)
    private FiltroPaginacion filtroPaginacion;

    /**
     * @return the texto
     */
    public String getTexto() {
        return texto;
    }

    /**
     * @param texto the texto to set
     */
    public void setTexto(String texto) {
        this.texto = texto;
    }

    public TipoTramitacionFiltro toTipoTramitacionFiltro() {
        TipoTramitacionFiltro resultado = new TipoTramitacionFiltro();

        if (this.texto != null && !this.texto.isEmpty()) {
            resultado.setTexto(texto);
        }

        if (this.plantilla != null) {
            resultado.setTipoPlantilla(plantilla == 1);
        }

        if (this.faseProc != null) {
            resultado.setFaseProc(faseProc);
        }

        if (this.codPlatTramitacion != null) {
            resultado.setCodPlatTramitacion(codPlatTramitacion);
        }

        if (this.idEntidad != null) {
            resultado.setIdEntidad(idEntidad);
        }

        return resultado;

    }

    public FiltroPaginacion getFiltroPaginacion() {
        return filtroPaginacion;
    }

    public void setFiltroPaginacion(FiltroPaginacion filtroPaginacion) {
        this.filtroPaginacion = filtroPaginacion;
    }

    public Integer getPlantilla() {
        return plantilla;
    }

    public void setPlantilla(Integer plantilla) {
        this.plantilla = plantilla;
    }

    public Integer getFaseProc() {
        return faseProc;
    }

    public void setFaseProc(Integer faseProc) {
        this.faseProc = faseProc;
    }

    public Long getCodPlatTramitacion() {
        return codPlatTramitacion;
    }

    public void setCodPlatTramitacion(Long codPlatTramitacion) {
        this.codPlatTramitacion = codPlatTramitacion;
    }

    public Long getIdEntidad() {
        return idEntidad;
    }

    public void setIdEntidad(Long idEntidad) {
        this.idEntidad = idEntidad;
    }
}