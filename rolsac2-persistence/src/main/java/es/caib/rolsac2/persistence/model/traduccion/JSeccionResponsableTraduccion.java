package es.caib.rolsac2.persistence.model.traduccion;

import es.caib.rolsac2.persistence.model.JSeccionResponsable;
import es.caib.rolsac2.service.model.Constantes;

import javax.persistence.*;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "RS2_TRASECR")
@SequenceGenerator(name = "seccion-responsable-trad-sequence", sequenceName = "RS2_TRASECR_SEQ", allocationSize = 1)
public class JSeccionResponsableTraduccion {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "seccion-responsable-trad-sequence")
    @Column(name = "TRASECR_CODIGO", nullable = false)
    private Long codigo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "TRASECR_CODSECR", nullable = false)
    private JSeccionResponsable seccionResponsable;

    @Column(name = "TRASECR_IDIOMA", nullable = false, length = 2)
    private String idioma;

    @Column(name = "TRASECR_DESCR", length = 4000)
    private String descripcion;


    public static List<JSeccionResponsableTraduccion> createInstance() {
        List<JSeccionResponsableTraduccion> traducciones = new ArrayList<>();
        for (String idioma : Constantes.IDIOMAS) {
            JSeccionResponsableTraduccion trad = new JSeccionResponsableTraduccion();
            trad.setIdioma(idioma);
            traducciones.add(trad);
        }
        return traducciones;
    }


    public static List<JSeccionResponsableTraduccion> createInstance(List<String> idiomas) {
        List<JSeccionResponsableTraduccion> traducciones = new ArrayList<>();
        for (String idioma : idiomas) {
            JSeccionResponsableTraduccion trad = new JSeccionResponsableTraduccion();
            trad.setIdioma(idioma);
            traducciones.add(trad);
        }
        return traducciones;
    }

    /**
     * Obtener código de la traducción de la sección responsable.
     */
    public Long getCodigo() {
        return codigo;
    }

    /**
     * Establecer código de la traducción de la sección responsable.
     */
    public void setCodigo(Long codigo) {
        this.codigo = codigo;
    }

    /**
     * Obtener la sección responsable asociada a la traducción.
     */
    public JSeccionResponsable getSeccionResponsable() {
        return seccionResponsable;
    }

    /**
     * Establecer la sección responsable asociada a la traducción.
     */
    public void setSeccionResponsable(JSeccionResponsable seccionResponsable) {
        this.seccionResponsable = seccionResponsable;
    }

    /**
     * Obtener el idioma de la traducción.
     */
    public String getIdioma() {
        return idioma;
    }

    /**
     * Establecer el idioma de la traducción.
     */
    public void setIdioma(String idioma) {
        this.idioma = idioma;
    }

    /**
     * Obtener la descripción de la traducción.
     */
    public String getDescripcion() {
        return descripcion;
    }

    /**
     * Establecer la descripción de la traducción.
     */
    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

}
