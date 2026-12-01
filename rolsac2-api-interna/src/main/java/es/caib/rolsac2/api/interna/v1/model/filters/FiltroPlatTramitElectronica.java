package es.caib.rolsac2.api.interna.v1.model.filters;

import es.caib.rolsac2.api.interna.v1.model.EntidadJson;
import es.caib.rolsac2.api.interna.v1.utils.Constantes;
import es.caib.rolsac2.service.model.filtro.PlatTramitElectronicaFiltro;
import org.eclipse.microprofile.openapi.annotations.enums.SchemaType;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.xml.bind.annotation.XmlRootElement;

@XmlRootElement
@Schema(name = "FiltroPlatTramitElectronica", type = SchemaType.STRING, description = "Criterios para localizar plataformas de tramitación electrónica")
public class FiltroPlatTramitElectronica extends EntidadJson<FiltroPlatTramitElectronica> {

    private static final Logger LOG = LoggerFactory.getLogger(FiltroPlatTramitElectronica.class);

    public static final String SAMPLE = Constantes.SALTO_LINEA +
            "{" +
            "\"texto\":\"string\"," + Constantes.SALTO_LINEA +
            "\"idEntidad\":0," + Constantes.SALTO_LINEA +
            "\"filtroPaginacion\":{\"page\":0,\"size\":10}" +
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
    @Schema(name = "texto", description = "Texto a buscar en el identificador o nombre de la plataforma", type = SchemaType.STRING, required = false)
    private String texto;

    /**
     * Indica la entidad
     **/
    @Schema(name = "idEntidad", description = "Código de la entidad a la que pertenece la plataforma", type = SchemaType.INTEGER, required = false)
    private Long idEntidad;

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

    public PlatTramitElectronicaFiltro toPlatTramitElectronicaFiltro() {
        PlatTramitElectronicaFiltro resultado = new PlatTramitElectronicaFiltro();

        if (this.texto != null && !this.texto.isEmpty()) {
            resultado.setTexto(texto);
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

    public Long getIdEntidad() {
        return idEntidad;
    }

    public void setIdEntidad(Long idEntidad) {
        this.idEntidad = idEntidad;
    }
}
