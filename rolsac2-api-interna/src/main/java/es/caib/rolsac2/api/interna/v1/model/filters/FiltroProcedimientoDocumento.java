package es.caib.rolsac2.api.interna.v1.model.filters;

import es.caib.rolsac2.api.interna.v1.model.EntidadJson;
import es.caib.rolsac2.api.interna.v1.model.order.CampoOrden;
import es.caib.rolsac2.api.interna.v1.utils.Constantes;
import es.caib.rolsac2.service.model.FicheroDTO;
import es.caib.rolsac2.service.model.filtro.ProcedimientoDocumentoFiltro;
import org.eclipse.microprofile.openapi.annotations.enums.SchemaType;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.xml.bind.annotation.XmlRootElement;

/**
 * FiltroProcedimientoDocumentos.
 *
 * @author Indra
 */
@XmlRootElement
@Schema(name = "FiltroProcedimientoDocumentos", type = SchemaType.STRING, description = "Criterios para localizar documentos vinculados a procedimientos")
public class FiltroProcedimientoDocumento extends EntidadJson<FiltroProcedimientoDocumento> {

    private static final Logger LOG = LoggerFactory.getLogger(FiltroProcedimientoDocumento.class);

    public static final String CAMPO_ORD_DOC_ORDEN = "orden";

    public static final String SAMPLE = Constantes.SALTO_LINEA + "{" +
            "\"orden\":0," + Constantes.SALTO_LINEA +
            "\"codigoDocumento\":0," + Constantes.SALTO_LINEA +
//			"\"codigoProcedimiento\":0," + Constantes.SALTO_LINEA +
            "\"texto\":\"0\"," + Constantes.SALTO_LINEA +
            "\"filtroPaginacion\":{\"page\":\"0\",\"size\":\"10\"}," + Constantes.SALTO_LINEA +
            "\"campoOrden\":{\"campo\":\"" + CAMPO_ORD_DOC_ORDEN + "\",\"tipoOrden\":\"ASC/DESC\"}" +
            "}";

    public static final String SAMPLE_JSON = "{" +
            "\"orden\":null," +
            "\"codigoDocumento\":null," +
//			"\"codigoProcedimiento\":null,"+
            "\"texto\":null," +
            "\"filtroPaginacion\":{\"page\":\"0\",\"size\":\"10\"}," +
            "\"campoOrden\":{\"campo\":\"orden\",\"tipoOrden\":\"ASC\"}" +
            "}";

    /**
     * Orden
     */
    @Schema(name = "orden", description = "Posición del documento dentro de la relación del procedimiento", type = SchemaType.INTEGER, required = false)
    private Integer orden;

    /**
     * Campo por el que ordenar.
     **/
    @Schema(name = "campoOrden", description = "Campo por el que ordenar", required = false)
    private CampoOrden campoOrden;

    /*Fichero asociado al documento*/
    @Schema(name = "codigoDocumento", description = "Código del documento vinculado al procedimiento", type = SchemaType.INTEGER, required = false)
    private Long codigoDocumento;

//    /**
//     * Procedimiento
//     **/
//	@Schema(name = "procedimientoDTO", description = "procedimientoDTO", type = SchemaType.INTEGER, required = false)
//    private Long codigoProcedimiento;

    /**
     * FiltroPaginacion.
     **/
    @Schema(name = "filtroPaginacion", description = "Permite configurar la paginación de los resultados de la consulta. Contiene dos campos:  'page', que indica el número de página que se desea consultar y 'size', que indica el número máximo de elementos que se devolverán por página.", required = false)
    private FiltroPaginacion filtroPaginacion;

    /**
     * texto.
     **/
    @Schema(name = "texto", description = "Texto a buscar en el título o descripción del documento", type = SchemaType.STRING, required = false)
    private String texto;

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

    public ProcedimientoDocumentoFiltro toProcedimientoDocumentoFiltro() {
        ProcedimientoDocumentoFiltro resultado = new ProcedimientoDocumentoFiltro();

        if (this.texto != null && !this.texto.isEmpty()) {
            resultado.setTexto(texto);
        }

//		if (this.codigoProcedimiento != null) {
//			ProcedimientoDTO procedimientoDTO = new ProcedimientoDTO();
//			procedimientoDTO.setCodigo(codigoProcedimiento);
//			resultado.setProcedimientoDTO(procedimientoDTO);
//		}

        if (this.codigoDocumento != null) {
            FicheroDTO fichero = new FicheroDTO();
            fichero.setCodigo(codigoDocumento);
            resultado.setDocumento(fichero);
        }

        if (this.orden != null) {
            resultado.setOrden(orden);
        }

        return resultado;

    }

    public FiltroPaginacion getFiltroPaginacion() {
        return filtroPaginacion;
    }

    public void setFiltroPaginacion(FiltroPaginacion filtroPaginacion) {
        this.filtroPaginacion = filtroPaginacion;
    }

    public Integer getOrden() {
        return orden;
    }

    public void setOrden(Integer orden) {
        this.orden = orden;
    }

    public void setCodigoDocumento(Long codigoDocumento) {
        this.codigoDocumento = codigoDocumento;
    }

    public CampoOrden getCampoOrden() {
        return campoOrden;
    }

    public void setCampoOrden(CampoOrden campoOrden) {
        this.campoOrden = campoOrden;
    }

    public Long getCodigoDocumento() {
        return codigoDocumento;
    }

//	public Long getCodigoProcedimiento() {
//		return codigoProcedimiento;
//	}

//	public void setCodigoProcedimiento(Long codigoProcedimiento) {
//		this.codigoProcedimiento = codigoProcedimiento;
//	}


}
