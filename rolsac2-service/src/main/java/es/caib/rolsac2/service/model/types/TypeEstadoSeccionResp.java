package es.caib.rolsac2.service.model.types;

/**
 * Tipos de gravedad de mensaje
 */
public enum TypeEstadoSeccionResp {
    /**
     * Informacion.
     */
    ACEPTADA("A"),
    /**
     * Warning.
     */
    PENDIENTE("P");

    private final String code;

    TypeEstadoSeccionResp(String code) {
        this.code = code;
    }

    public String getCode() {
        return code;
    }

    public static TypeEstadoSeccionResp fromString(String iValor) {
        TypeEstadoSeccionResp tipo = null;
        for (TypeEstadoSeccionResp typeRol : TypeEstadoSeccionResp.values()) {
            if (typeRol.getCode().equals(iValor)) {
                tipo = typeRol;
                break;
            }
        }
        return tipo;
    }


    /**
     * Devuelve el literal
     *
     * @return literal
     **/
    public String getLiteral() {
        String literal = null;
        switch (this) {
            case ACEPTADA:
                literal = "seccionesResponsable.estado.aceptada";
                break;
            case PENDIENTE:
                literal = "seccionesResponsable.estado.pendiente";
                break;
        }
        return literal;
    }
}
