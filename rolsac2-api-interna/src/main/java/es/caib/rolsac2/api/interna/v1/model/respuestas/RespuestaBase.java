package es.caib.rolsac2.api.interna.v1.model.respuestas;


import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import org.eclipse.microprofile.openapi.annotations.media.Schema;

import javax.ws.rs.core.Response;
import javax.xml.bind.annotation.XmlRootElement;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * RespuestaBase. Estructura de respuesta que contiene la información comun a todas las respuestas.
 *
 * @author Indra
 */
@XmlRootElement
@JsonPropertyOrder({"dateDownload", "totalCount", "itemsReturned", "pageSize", "totalPages", "page", "items", "tiempo", "status", "mensaje", "resultadoURL", "resultadoLong"})
@Schema(name = "RespuestaBase", description = "Respuesta Base")
public class RespuestaBase {

    /**
     * fecha de descarga (en formato ISO8601, por ejemplo: 2022-07-26T12:58:55+02:00).
     **/
    @Schema(description = "Fecha y hora de generación de la respuesta en formato ISO 8601.")
    private String dateDownload;

    /**
     * Numero total de elementos.
     **/
    @Schema(description = "Número total de elementos de la consulta, sujeto a los límites aplicables.")
    private Integer totalCount;
    /**
     * Numero total de elementos retornados
     */
    @Schema(description = "Número de elementos devueltos en la respuesta actual.")
    private Integer itemsReturned;
    /**
     * tamanyo de la pagina
     **/
    @Schema(description = "Tamaño de página de la consulta, expresado como cadena numérica.")
    private String pageSize;
    /**
     * Numero total de paginas.
     **/
    @Schema(description = "Número total de páginas de resultados.")
    private Integer totalPages;
    /**
     * Numero de la pagina actual.
     **/
    @Schema(description = "Número de página actual, comenzando por 0.")
    private Integer page;

    /**
     * listas de elementos de retorn
     **/
    @Schema(nullable = true, description = "Lista de objetos devueltos por la operación. El tipo de sus elementos depende del recurso consultado.")
    private List<?> items;
    /**
     * Tiempo en milisegundos de realizacion de la consulta
     **/
    @Schema(description = "Tiempo de ejecución de la consulta en milisegundos.")
    private Long tiempo;

    /**
     * Status a retornar.
     **/
    @Schema(required = true, description = "Código de estado de la operación, expresado como cadena de texto.")
    private String status;

    /**
     * Mensaje de  error.
     **/
    @Schema(nullable = true, description = "Mensaje informativo o descripción de un error, cuando corresponda.")
    private String mensaje;

    /**
     * Resultado.
     **/
    @Schema(nullable = true, description = "Resultado textual adicional: URL, código identificador u otro texto, según la operación.")
    private String resultadoURL;

    /**
     * Resultado.
     **/
    @Schema(nullable = true, description = "Resultado numérico adicional, cuyo significado depende de la operación.")
    private Long resultadoLong;


    public RespuestaBase(int total, int size, Integer paginaTamanyo, Integer paginaFirst, String url, List<?> lista, long tiempoMiliSegundos) {
        super();
        this.status = Response.Status.OK.getStatusCode() + "";
        Instant finish = Instant.now();
        ZoneId ZONA = ZoneId.of("Europe/Madrid");
        this.dateDownload = finish.atZone(ZONA).format(DateTimeFormatter.ISO_OFFSET_DATE_TIME);
        this.totalCount = total;
        this.itemsReturned = size;
        this.pageSize = String.valueOf(paginaTamanyo);
        this.totalPages = (paginaTamanyo != null && paginaTamanyo > 0)
                ? (int) Math.ceil((double) total / paginaTamanyo)
                : 0;
        this.page = paginaFirst == 0 ? 0 : paginaFirst / paginaTamanyo;
        this.items = lista;
        this.tiempo = tiempoMiliSegundos;

    }


    public RespuestaBase(
            Integer totalCount, Integer itemsReturned, String pageSize, Integer totalPages,
            Integer page, String url, List<?> items, long tiempoEjecucion) {
        super();
        this.status = Response.Status.OK.getStatusCode() + "";
        Instant finish = Instant.now();
        ZoneId ZONA = ZoneId.of("Europe/Madrid");
        this.dateDownload = finish.atZone(ZONA).format(DateTimeFormatter.ISO_OFFSET_DATE_TIME);
        this.totalCount = totalCount;
        this.itemsReturned = itemsReturned;
        this.pageSize = pageSize;
        this.totalPages = totalPages;
        this.page = page == 0 ? 0 : page / Integer.parseInt(pageSize);
        this.items = items;
        this.tiempo = tiempoEjecucion;
    }


    public RespuestaBase(List<?> items, long tiempoEjecucion) {
        super();
        this.status = Response.Status.OK.getStatusCode() + "";
        Instant finish = Instant.now();
        ZoneId ZONA = ZoneId.of("Europe/Madrid");
        this.dateDownload = finish.atZone(ZONA).format(DateTimeFormatter.ISO_OFFSET_DATE_TIME);
        this.totalCount = items == null ? 0 : items.size();
        this.itemsReturned = items == null ? 0 : items.size();
        this.pageSize = "1";
        this.totalPages = 0;
        this.page = 0;
        this.items = items;
        this.tiempo = tiempoEjecucion;
    }

    public RespuestaBase() {
        this.dateDownload = "";
        this.totalCount = 0;
        this.itemsReturned = 0;
        this.pageSize = "0";
        this.totalPages = 0;
        this.page = 0;
        this.items = null;
        this.tiempo = 0l;
    }


    public RespuestaBase(String status, String mensaje, long tiempo) {
        this.status = status;
        this.mensaje = mensaje;
        this.tiempo = tiempo;
    }


    public String getDateDownload() {
        return dateDownload;
    }

    public void setDateDownload(String dateDownload) {
        this.dateDownload = dateDownload;
    }

    public Integer getTotalCount() {
        return totalCount;
    }

    public void setTotalCount(Integer totalCount) {
        this.totalCount = totalCount;
    }

    public Integer getItemsReturned() {
        return itemsReturned;
    }

    public void setItemsReturned(Integer itemsReturned) {
        this.itemsReturned = itemsReturned;
    }

    public String getPageSize() {
        return pageSize;
    }

    public void setPageSize(String pageSize) {
        this.pageSize = pageSize;
    }

    public Integer getTotalPages() {
        return totalPages;
    }

    public void setTotalPages(Integer totalPages) {
        this.totalPages = totalPages;
    }

    public Integer getPage() {
        return page;
    }

    public void setPage(Integer page) {
        this.page = page;
    }

    public List<?> getItems() {
        return items;
    }

    public void setItems(List<?> items) {
        this.items = items;
    }

    public long getTiempo() {
        return tiempo;
    }

    public void setTiempo(long tiempo) {
        this.tiempo = tiempo;
    }

    public void setTiempo(Long tiempo) {
        this.tiempo = tiempo;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getMensaje() {
        return mensaje;
    }

    public void setMensaje(String mensaje) {
        this.mensaje = mensaje;
    }

    public String getResultadoURL() {
        return resultadoURL;
    }

    public void setResultadoURL(String resultadoURL) {
        this.resultadoURL = resultadoURL;
    }

    public Long getResultadoLong() {
        return resultadoLong;
    }

    public void setResultadoLong(Long resultadoLong) {
        this.resultadoLong = resultadoLong;
    }


}
