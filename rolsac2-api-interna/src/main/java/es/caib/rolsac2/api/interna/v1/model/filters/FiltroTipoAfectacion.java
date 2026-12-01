package es.caib.rolsac2.api.interna.v1.model.filters;

import es.caib.rolsac2.api.interna.v1.model.EntidadJson;
import es.caib.rolsac2.api.interna.v1.utils.Constantes;
import es.caib.rolsac2.service.model.filtro.TipoAfectacionFiltro;
import org.eclipse.microprofile.openapi.annotations.enums.SchemaType;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.xml.bind.annotation.XmlRootElement;

@XmlRootElement
@Schema(name = "FiltroTipoAfectacion", type = SchemaType.STRING, description = "Criterios para localizar tipos de afectación")
public class FiltroTipoAfectacion extends EntidadJson<FiltroTipoAfectacion> {

    private static final Logger LOG = LoggerFactory.getLogger(FiltroTipoAfectacion.class);

    public static final String SAMPLE = Constantes.SALTO_LINEA +
            "{" +
            "\"texto\":\"string\"," + Constantes.SALTO_LINEA +
            "\"filtroPaginacion\":{\"page\":0,\"size\":10}" +
            "}";

    public static final String SAMPLE_JSON =
            "{" +
                    "\"texto\":null," +
                    "\"filtroPaginacion\":{\"page\":\"0\",\"size\":\"10\"}" +
                    "}";

    /**
     * texto.
     **/
    @Schema(name = "texto", description = "Texto a buscar en el identificador o descripción del tipo de afectación", type = SchemaType.STRING, required = false)
    private String texto;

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

    public TipoAfectacionFiltro toTipoAfectacionFiltro() {
        TipoAfectacionFiltro resultado = new TipoAfectacionFiltro();

        if (this.texto != null && !this.texto.isEmpty()) {
            resultado.setTexto(texto);
        }

        return resultado;

    }

    public FiltroPaginacion getFiltroPaginacion() {
        return filtroPaginacion;
    }

    public void setFiltroPaginacion(FiltroPaginacion filtroPaginacion) {
        this.filtroPaginacion = filtroPaginacion;
    }
}
