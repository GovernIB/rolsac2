package es.caib.rolsac2.api.interna.v1.model.filters;

import es.caib.rolsac2.api.interna.v1.model.EntidadJson;
import es.caib.rolsac2.api.interna.v1.model.order.CampoOrden;
import es.caib.rolsac2.api.interna.v1.utils.Constantes;
import es.caib.rolsac2.service.model.filtro.TipoUnidadAdministrativaFiltro;
import org.eclipse.microprofile.openapi.annotations.enums.SchemaType;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.xml.bind.annotation.XmlRootElement;

@XmlRootElement
@Schema(name = "FiltroTipoUnidadAdministrativa", type = SchemaType.STRING, description = "Criterios para localizar tipos de unidad administrativa")
public class FiltroTipoUnidadAdministrativa extends EntidadJson<FiltroTipoUnidadAdministrativa> {

    private static final Logger LOG = LoggerFactory.getLogger(FiltroTipoUnidadAdministrativa.class);

    public static final String SAMPLE = Constantes.SALTO_LINEA +
            "{" +
            "\"texto\":\"string\"," + Constantes.SALTO_LINEA +
            "\"idEntidad\":0," + Constantes.SALTO_LINEA +
            "\"filtroPaginacion\":{\"page\":\"0\",\"size\":\"10\"}" +
            "}";

    public static final String SAMPLE_JSON =
            "{" +
                    "\"texto\":null," +
                    "\"idEntidad\":null," +
                    "\"filtroPaginacion\":{\"page\":\"0\",\"size\":\"10\"}" +
                    "}";

    /**
     * texto.
     **/
    @Schema(name = "texto", description = "Texto a buscar en el identificador o descripción del tipo de unidad administrativa", type = SchemaType.STRING, required = false)
    private String texto;

    /**
     * FiltroPaginacion.
     **/
    @Schema(name = "filtroPaginacion", description = "Permite configurar la paginación de los resultados de la consulta. Contiene dos campos:  'page', que indica el número de página que se desea consultar y 'size', que indica el número máximo de elementos que se devolverán por página.", required = false)
    private FiltroPaginacion filtroPaginacion;

    /**
     * Entidad
     */
    @Schema(name = "idEntidad", description = "Código de la entidad asociada al tipo de unidad administrativa", type = SchemaType.INTEGER, required = false)
    private Long idEntidad;

    /**
     * Campo por el que ordenar.
     **/
    @Schema(name = "campoOrden", description = "Campo y sentido de ordenación de los tipos de unidad administrativa que se devolverán", required = false)
    private CampoOrden campoOrden;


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

    public TipoUnidadAdministrativaFiltro toTipoUnidadAdministrativaFiltro() {
        TipoUnidadAdministrativaFiltro resultado = new TipoUnidadAdministrativaFiltro();

        if (this.texto != null && !this.texto.isEmpty()) {
            resultado.setTexto(texto);
        }

        if (this.idEntidad != null) {
            resultado.setIdEntidad(idEntidad);
        }

        if (campoOrden != null) {
            resultado.setOrderBy(campoOrden.getCampo());
            resultado.setAscendente(campoOrden.getTipoOrden() != null && campoOrden.getTipoOrden().equalsIgnoreCase("asc"));
        }

        return resultado;
    }

    public FiltroPaginacion getFiltroPaginacion() {
        return filtroPaginacion;
    }

    public void setFiltroPaginacion(FiltroPaginacion filtroPaginacion) {
        this.filtroPaginacion = filtroPaginacion;
    }

    public Long getIdEntidad() {
        return idEntidad;
    }

    public void setIdEntidad(Long idEntidad) {
        this.idEntidad = idEntidad;
    }

    public CampoOrden getCampoOrden() {
        return campoOrden;
    }

    public void setCampoOrden(CampoOrden campoOrden) {
        this.campoOrden = campoOrden;
    }
}
