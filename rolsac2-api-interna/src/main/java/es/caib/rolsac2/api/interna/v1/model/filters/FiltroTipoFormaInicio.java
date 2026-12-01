package es.caib.rolsac2.api.interna.v1.model.filters;

import es.caib.rolsac2.api.interna.v1.model.EntidadJson;
import es.caib.rolsac2.api.interna.v1.utils.Constantes;
import es.caib.rolsac2.service.model.filtro.TipoFormaInicioFiltro;
import org.eclipse.microprofile.openapi.annotations.enums.SchemaType;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.xml.bind.annotation.XmlRootElement;

@XmlRootElement
@Schema(name = "FiltroTipoFormaInicio", type = SchemaType.STRING, description = "Criterios para localizar formas de inicio de los procedimientos")
public class FiltroTipoFormaInicio extends EntidadJson<FiltroTipoFormaInicio> {

    private static final Logger LOG = LoggerFactory.getLogger(FiltroTipoFormaInicio.class);

    public static final String SAMPLE = Constantes.SALTO_LINEA +
            "{" +
            "\"texto\":\"string\"," + Constantes.SALTO_LINEA +
            "\"filtroPaginacion\":{\"page\":\"0\",\"size\":\"10\"}" +
            "}";

    public static final String SAMPLE_JSON =
            "{" +
                    "\"texto\":null," +
                    "\"filtroPaginacion\":{\"page\":\"0\",\"size\":\"10\"}" +
                    "}";

    /**
     * texto.
     **/
    @Schema(name = "texto", description = "Texto a buscar en el identificador o descripción de la forma de inicio", type = SchemaType.STRING, required = false)
    private String texto;

    /**
     * FiltroPaginacion.
     **/
    @Schema(name = "filtroPaginacion", description = "Permite configurar la paginación de los resultados de la consulta. Contiene dos campos:  'page', que indica el número de página que se desea consultar y 'size', que indica el número máximo de elementos que se devolverán por página.", required = false)
    private FiltroPaginacion filtroPaginacion;

//	public static FiltroNormativas valueOf(final String json) {
//		final ObjectMapper objectMapper = new ObjectMapper();
//		final TypeReference<FiltroNormativas> typeRef = new TypeReference<FiltroNormativas>() {
//		};
//		FiltroNormativas obj;
//		try {
//			obj = (FiltroNormativas) objectMapper.readValue(json, typeRef);
//		} catch (final IOException e) {
//			LOG.error(e.getMessage(), e);
//			throw new RuntimeException(e);
//		}
//		return obj;
//	}
//
//	public String toJson() {
//		try {
//			final ObjectMapper objectMapper = new ObjectMapper();
//			objectMapper.configure(SerializationFeature.INDENT_OUTPUT, false);
//			return objectMapper.writeValueAsString(this);
//		} catch (final JsonProcessingException e) {
//			LOG.error(e.getMessage(), e);
//			throw new RuntimeException(e);
//		}
//	}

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

    public TipoFormaInicioFiltro toTipoFormaInicioFiltro() {
        TipoFormaInicioFiltro resultado = new TipoFormaInicioFiltro();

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
