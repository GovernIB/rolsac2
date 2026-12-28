package es.caib.rolsac2.service.facade;

public interface ModoConsultaServiceFacade {

    String PROPIEDAD_MODO_CONSULTA = "modo.solo.consulta";

    /**
     * Consulta el estado actual.
     */
    boolean isActivo();

    /**
     * Establece el estado deseado.
     *
     * @return true si el estado ha cambiado; false si ya tenia ese valor.
     */
    boolean establecerActivo(boolean activo, String mensajeAlerta);

    /**
     * Bloquea la fila de configuracion y comprueba si el llamador puede
     * realizar una escritura afectada.
     * <p>
     * Debe ejecutarse dentro de la misma transaccion que la escritura.
     */
    void comprobarEscrituraPermitida();

}
