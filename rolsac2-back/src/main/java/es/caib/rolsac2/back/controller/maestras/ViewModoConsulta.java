package es.caib.rolsac2.back.controller.maestras;

import es.caib.rolsac2.back.controller.AbstractController;
import es.caib.rolsac2.back.utils.UtilJSF;
import es.caib.rolsac2.service.facade.ModoConsultaServiceFacade;
import es.caib.rolsac2.service.model.types.TypeNivelGravedad;

import javax.faces.view.ViewScoped;
import javax.inject.Inject;
import javax.inject.Named;
import java.io.Serializable;

@Named
@ViewScoped
public class ViewModoConsulta extends AbstractController implements Serializable {

    private static final long serialVersionUID = 1L;

    @Inject
    private ModoConsultaServiceFacade modoConsultaServiceFacade;

    private boolean activo;

    private String mensajeAlerta;

    public void load() {
        setearIdioma();
        permisoAccesoVentana(ViewModoConsulta.class);
        actualizarEstado();
    }

    public void actualizarEstado() {
        permisoAccesoVentana(ViewModoConsulta.class);
        activo = modoConsultaServiceFacade.isActivo();
        cargarMensajePorDefecto();
    }

    public void establecerActivo(boolean estadoDeseado) {
        permisoAccesoVentana(ViewModoConsulta.class);

        boolean cambiado = modoConsultaServiceFacade.establecerActivo(estadoDeseado, mensajeAlerta);

        actualizarEstado();

        String claveMensaje = cambiado
                ? "viewModoConsulta.cambioRealizado"
                : "viewModoConsulta.sinCambios";

        UtilJSF.addMessageContext(
                TypeNivelGravedad.INFO,
                getLiteral(claveMensaje)
        );
    }

    public boolean isActivo() {
        return activo;
    }

    public String getMensajeAlerta() {
        return mensajeAlerta;
    }

    public void setMensajeAlerta(String mensajeAlerta) {
        this.mensajeAlerta = mensajeAlerta;
    }


    private void cargarMensajePorDefecto() {
        String clave = activo
                ? "viewModoConsulta.mensajeDesactivar"
                : "viewModoConsulta.mensajeActivar";

        mensajeAlerta = getLiteral(clave);
    }

}