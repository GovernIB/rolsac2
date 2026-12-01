package es.caib.rolsac2.api.interna.v1.model.filters;

import es.caib.rolsac2.api.interna.v1.model.EntidadJson;
import es.caib.rolsac2.api.interna.v1.model.order.CampoOrden;
import es.caib.rolsac2.api.interna.v1.utils.Constantes;
import es.caib.rolsac2.service.model.filtro.UnidadAdministrativaFiltro;
import org.eclipse.microprofile.openapi.annotations.enums.SchemaType;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.xml.bind.annotation.XmlRootElement;

/**
 * FiltroUA.
 *
 * @author indra
 */
@XmlRootElement
@Schema(name = "FiltroUA", description = "Criterios para localizar unidades administrativas por identificación, entidad, estado o relación jerárquica")
public class FiltroUA extends EntidadJson<FiltroUA> {

    private static final Logger LOG = LoggerFactory.getLogger(FiltroUA.class);

    public static final String CAMPO_ORD_UA_ORDEN = "nombre/orden/codigoDIR3/identificador/abreviatura/responsableNombre/presentacion/url/nombrePadre";

    public static final String SAMPLE = Constantes.SALTO_LINEA +
            "{" +
            "\"codigoNormativa\":0," + Constantes.SALTO_LINEA +
            "\"nombre\":\"string\"," + Constantes.SALTO_LINEA +
            "\"identificador\":\"string\"," + Constantes.SALTO_LINEA +
            "\"codEnti\":0," + Constantes.SALTO_LINEA +
            "\"estado\":\"string (V:Vigente, X:Baja)\"," + Constantes.SALTO_LINEA +
            "\"texto\":\"string\"," + Constantes.SALTO_LINEA +
            "\"idUA\":0 . Recupera la UA asociada al código indicado y sus hijas directas (Usar -1 para recuperar las UA que no tienen padre)," + Constantes.SALTO_LINEA +
            "\"filtroPaginacion\":{\"page\":\"0\",\"size\":\"10\"}," + Constantes.SALTO_LINEA +
            "\"orden\":{\"campo\":\"" + CAMPO_ORD_UA_ORDEN + "\",\"tipoOrden\":\"ASC/DESC\"}" +
            "}";

    public static final String SAMPLE_JSON =
            "{" +
                    "\"codigoNormativa\":null," +
                    "\"nombre\":null," +
                    "\"identificador\":null," +
                    "\"codEnti\":null," +
                    "\"texto\":null," +
                    "\"estado\":null," +
                    "\"idUA\":null," +
                    "\"filtroPaginacion\":{\"page\":\"0\",\"size\":\"10\"}," +
                    "\"orden\":{\"campo\":\"orden\",\"tipoOrden\":\"ASC\"}" +
                    "}";

    /**
     * CodigoNormativa.
     **/
    @Schema(name = "codigoNormativa", description = "Código de normativa. Se puede consultar en el método /services/v1/tipos_normativa", type = SchemaType.INTEGER, required = false)
    private Integer codigoNormativa;

    /**
     * texto.
     **/
    @Schema(name = "texto", description = "Compara con identificador del tipo de unidad administrativa, codDIR3, nombre, orden, nombre UA padre, código entidad", type = SchemaType.STRING, required = false)
    private String texto;

    /**
     * nombre.
     **/
    @Schema(name = "nombre", description = "Nombre de la unidad administrativa", type = SchemaType.STRING, required = false)
    private String nombre;

    /**
     * identificador.
     **/
    @Schema(name = "identificador", description = "Identificador de la unidad administrativa", type = SchemaType.STRING, required = false)
    private String identificador;

    /**
     * estado.
     **/
    @Schema(name = "estado", description = "Valores posibles: V – Vigente, X – Baja", type = SchemaType.STRING, required = false)
    private String estado;

    /**
     * codEnti.
     **/
    @Schema(name = "codEnti", description = "Código de la entidad. Se puede consultar en el método /services/v1/entidades", type = SchemaType.INTEGER, required = false)
    private Long codEnti;

    /**
     * idUA.
     **/
    @Schema(name = "idUA", description = "Identificador de la unidad administrativa. Devuelve además sus hijas directas. Si -1 recupera las UA que no tienen padre", type = SchemaType.INTEGER, required = false)
    private Long idUA;

    /**
     * FiltroPaginacion.
     **/
    @Schema(name = "filtroPaginacion", description = "Permite configurar la paginación de los resultados de la consulta. Contiene dos campos:  'page', que indica el número de página que se desea consultar y 'size', que indica el número máximo de elementos que se devolverán por página.", required = false)
    private FiltroPaginacion filtroPaginacion;

    /**
     * Campo por el que ordenar.
     **/
    @Schema(name = "orden", description = "Filtro de orden", required = false)
    private CampoOrden orden;

    public FiltroPaginacion getFiltroPaginacion() {
        return filtroPaginacion;
    }

    public void setFiltroPaginacion(FiltroPaginacion filtroPaginacion) {
        this.filtroPaginacion = filtroPaginacion;
    }

    /**
     * @return the codigoNormativa
     */
    public Integer getCodigoNormativa() {
        return codigoNormativa;
    }


    /**
     * @param codigoNormativa the codigoNormativa to set
     */
    public void setCodigoNormativa(Integer codigoNormativa) {
        this.codigoNormativa = codigoNormativa;
    }


    public UnidadAdministrativaFiltro toUnidadAdministrativaFiltro() {
        UnidadAdministrativaFiltro resultado = new UnidadAdministrativaFiltro();

        if (this.codigoNormativa != null) {
            resultado.setCodigoNormativa(codigoNormativa.longValue());
        }

        if (this.codEnti != null) {
            resultado.setCodEnti(codEnti);
        }

        if (this.identificador != null) {
            resultado.setIdentificador(identificador);
        }

        if (this.nombre != null) {
            resultado.setNombre(nombre);
        }

        if (this.texto != null) {
            resultado.setTexto(texto);
        }

        if (this.idUA != null) {
            resultado.setIdUA(idUA);
        }

        if (this.estado != null) {
            resultado.setEstado(estado);
        }

        if (orden != null) {
            resultado.setOrderBy(orden.getCampo());
            resultado.setAscendente(orden.getTipoOrden() != null && orden.getTipoOrden().equalsIgnoreCase("asc"));
        }

        return resultado;
    }


    public String getTexto() {
        return texto;
    }


    public void setTexto(String texto) {
        this.texto = texto;
    }


    public String getNombre() {
        return nombre;
    }


    public void setNombre(String nombre) {
        this.nombre = nombre;
    }


    public String getIdentificador() {
        return identificador;
    }

    public void setIdentificador(String identificador) {
        this.identificador = identificador;
    }

    public Long getCodEnti() {
        return codEnti;
    }

    public void setCodEnti(Long codEnti) {
        this.codEnti = codEnti;
    }

    /**
     * @return the listaOrden
     */
    public CampoOrden getOrden() {
        return orden;
    }

    /**
     * @param orden the listaOrden to set
     */
    public void setOrden(CampoOrden orden) {
        this.orden = orden;
    }

    public Long getIdUA() {
        return idUA;
    }

    public void setIdUA(Long idUA) {
        this.idUA = idUA;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    @Override
    public String toString() {
        return "FiltroUA{" +
                "codigoNormativa=" + codigoNormativa +
                ", texto='" + texto + '\'' +
                ", nombre='" + nombre + '\'' +
                ", identificador='" + identificador + '\'' +
                ", estado='" + estado + '\'' +
                ", codEnti=" + codEnti +
                ", idUA=" + idUA +
                ", filtroPaginacion=" + filtroPaginacion +
                ", orden=" + orden +
                '}';
    }
}
