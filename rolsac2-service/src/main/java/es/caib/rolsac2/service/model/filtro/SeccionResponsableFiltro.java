package es.caib.rolsac2.service.model.filtro;


import es.caib.rolsac2.service.model.types.TypeEstadoSeccionResp;

public class SeccionResponsableFiltro extends AbstractFiltro {

    /**
     * Texto.
     */
    private String texto;

    /**
     * Estado.
     */
    private TypeEstadoSeccionResp estado;


    private Boolean soloVigentes;

    /**
     * Instancia una nueva Seccion Responsable filtro.
     */
    public SeccionResponsableFiltro() {
        super();
    }


    /**
     * Instancia una nueva Seccion Responsable filtro.
     *
     * @param texto  texto
     * @param estado estado
     */
    public SeccionResponsableFiltro(String texto, TypeEstadoSeccionResp estado) {
        super();
        this.texto = texto;
        this.estado = estado;
    }

    /**
     * Devuelve el texto.
     *
     * @return texto
     */
    public String getTexto() {
        return texto;
    }

    /**
     * Establece el texto.
     *
     * @param texto texto
     */
    public void setTexto(String texto) {
        this.texto = texto;
    }

    /**
     * Devuelve el estado.
     *
     * @return estado
     */
    public TypeEstadoSeccionResp getEstado() {
        return estado;
    }

    /**
     * Establece el estado.
     *
     * @param estado estado
     */
    public void setEstado(TypeEstadoSeccionResp estado) {
        this.estado = estado;
    }

    /**
     * Devuelve true si el texto está relleno.
     *
     * @return boolean
     */
    public boolean isRellenoTexto() {
        return texto != null && !texto.trim().isEmpty();
    }

    /**
     * Devuelve true si el estado está relleno.
     *
     * @return boolean
     */
    public boolean isRellenoEstado() {
        return estado != null;
    }

    /**
     * Devuelve true si solo se quieren las secciones responsables vigentes.
     *
     * @return boolean
     */
    public Boolean isSoloVigentes() {
        return soloVigentes;
    }

    /**
     * Establece si solo se quieren las secciones responsables vigentes.
     *
     * @param soloVigentes
     */
    public void setSoloVigentes(Boolean soloVigentes) {
        this.soloVigentes = soloVigentes;
    }

    /**
     * Devuelve true si el filtro está relleno.
     *
     * @return boolean
     */
    public boolean isRellenoSoloVigentes() {
        return soloVigentes != null;
    }


    @Override
    protected String getDefaultOrder() {
        return "codigo";
    }

}
