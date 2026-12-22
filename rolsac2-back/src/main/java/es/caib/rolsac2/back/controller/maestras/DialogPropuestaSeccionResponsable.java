package es.caib.rolsac2.back.controller.maestras;

import es.caib.rolsac2.back.controller.AbstractController;
import es.caib.rolsac2.back.exception.NoAutorizadoException;
import es.caib.rolsac2.back.model.DialogResult;
import es.caib.rolsac2.back.utils.UtilJSF;
import es.caib.rolsac2.service.facade.SeccionResponsableServiceFacade;
import es.caib.rolsac2.service.model.Literal;
import es.caib.rolsac2.service.model.SeccionResponsableDTO;
import es.caib.rolsac2.service.model.Traduccion;
import es.caib.rolsac2.service.model.UsuarioGridDTO;
import es.caib.rolsac2.service.model.UsuarioDTO;
import es.caib.rolsac2.service.model.types.TypeEstadoSeccionResp;
import es.caib.rolsac2.service.model.types.TypeModoAcceso;
import es.caib.rolsac2.service.model.types.TypeNivelGravedad;
import org.primefaces.event.SelectEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.ejb.EJB;
import javax.faces.component.UIComponent;
import javax.faces.view.ViewScoped;
import javax.inject.Named;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Named
@ViewScoped
public class DialogPropuestaSeccionResponsable
        extends AbstractController implements Serializable {

    private static final long serialVersionUID = 1L;
    private static final Logger LOG = LoggerFactory.getLogger(DialogPropuestaSeccionResponsable.class);

    @EJB
    private SeccionResponsableServiceFacade seccionResponsableService;

    private SeccionResponsableDTO data;
    private UsuarioGridDTO usuarioSeleccionado;
    private List<UsuarioGridDTO> usuariosSeleccionados = new ArrayList<>();

    // Como en DialogProcedimiento, activar el resaltado al intentar guardar.
    private boolean checkValores;

    public boolean isCheckValores() {
        if (!checkValores && getContext() != null) {
            String origen = getContext().getExternalContext().getRequestParameterMap().get("javax.faces.source");
            if ("formDialog:btnGuardar".equals(origen)) {
                checkValores = true;
            }
        }
        return checkValores;
    }

    public boolean isDescripcionVacia() {
        String descripcion = data == null || data.getDescripcion() == null
                ? null : data.getDescripcion().getTraduccion(getIdioma());
        return descripcion == null || descripcion.isBlank();
    }

    public void load() {
        comprobarPermisoPropuesta();
        setearIdioma();

        setModoAcceso(TypeModoAcceso.ALTA.toString());

        data = SeccionResponsableDTO.createInstance();
        data.setEstado(TypeEstadoSeccionResp.PENDIENTE);
        usuariosSeleccionados = new ArrayList<>();
        usuarioSeleccionado = null;
        UsuarioDTO usuario = sessionBean.getUsuario();
        UsuarioGridDTO fila = new UsuarioGridDTO();
        fila.setCodigo(usuario.getCodigo());
        fila.setIdentificador(usuario.getIdentificador());
        fila.setNombre(usuario.getNombre());
        fila.setEmail(usuario.getEmail());
        usuariosSeleccionados.add(fila);
        data.setUsuarios(new ArrayList<>());
        data.getUsuarios().add(usuario.getCodigo());
    }

    private void comprobarPermisoPropuesta() {
        if (!isSuperadministrador()
                && !isAdministradorEntidad()
                && !isAdministradorContenidos()
                && !isGestor()) {
            throw new NoAutorizadoException();
        }
    }

    public void abrirSeleccionUsuario() {
        comprobarPermisoPropuesta();

        Map<String, String> params = new HashMap<>();

        UtilJSF.openDialog(
                "/entidades/dialogSeleccionUsuario",
                TypeModoAcceso.ALTA,
                params,
                true,
                850,
                500);
    }

    public void returnSeleccionUsuario(SelectEvent event) {
        comprobarPermisoPropuesta();

        if (event == null || !(event.getObject() instanceof DialogResult)) {
            return;
        }

        DialogResult resultado = (DialogResult) event.getObject();

        if (resultado.isCanceled() || resultado.getResult() == null) {
            return;
        }

        if (!(resultado.getResult() instanceof UsuarioGridDTO)) {
            UtilJSF.addMessageContext(
                    TypeNivelGravedad.ERROR,
                    getLiteral("error.intern"));
            return;
        }

        UsuarioGridDTO usuario = (UsuarioGridDTO) resultado.getResult();

        boolean yaSeleccionado = usuariosSeleccionados.stream()
                .anyMatch(u -> u.getCodigo().equals(usuario.getCodigo()));

        if (yaSeleccionado) {
            UtilJSF.addMessageContext(
                    TypeNivelGravedad.INFO,
                    getLiteral("msg.elementoRepetido"));
            return;
        }

        usuariosSeleccionados.add(usuario);
    }

    public void quitarUsuario() {
        comprobarPermisoPropuesta();

        if (usuarioSeleccionado == null) {
            UtilJSF.addMessageContext(
                    TypeNivelGravedad.INFO,
                    getLiteral("msg.seleccioneElemento"));
            return;
        }

        if (sessionBean.getUsuario().getCodigo().equals(usuarioSeleccionado.getCodigo())) {
            UtilJSF.addMessageContext(TypeNivelGravedad.INFO,
                    getLiteral("seccionResponsable.usuarioProponenteObligatorio"));
            return;
        }

        usuariosSeleccionados.removeIf(
                u -> u.getCodigo().equals(usuarioSeleccionado.getCodigo()));

        usuarioSeleccionado = null;
    }

    /**
     * El literal compuesto actualiza el modelo al cambiar el texto por AJAX.
     * En un guardado con @form también puede llegar el último texto editado,
     * antes de que se haya ejecutado ese evento. Usar únicamente el valor
     * realmente enviado, sin sustituir el resto de traducciones.
     */
    private void sincronizarDescripcionEnviada() {
        if (data.getDescripcion() == null) {
            data.setDescripcion(Literal.createInstance());
        }
        UIComponent texto = getContext().getViewRoot()
                .findComponent("formDialog:descripcion:texto");
        if (texto != null) {
            Map<String, String> parametros = getContext().getExternalContext().getRequestParameterMap();
            String clientId = texto.getClientId(getContext());
            if (parametros.containsKey(clientId)) {
                data.getDescripcion().add(new Traduccion(getIdioma(), parametros.get(clientId)));
            }
        }
    }

    private boolean validarDescripcion() {
        checkValores = true;
        sincronizarDescripcionEnviada();
        if (isDescripcionVacia()) {
            UtilJSF.addMessageContext(TypeNivelGravedad.ERROR,
                    getLiteral("dict.obligatorio.descripcion"), "");
            getContext().validationFailed();
            return false;
        }
        return true;
    }

    public void guardar() {
        comprobarPermisoPropuesta();

        if (data == null || data.getCodigo() != null) {
            throw new IllegalStateException(
                    "La propuesta debe ser nueva y no tener código");
        }

        if (!validarDescripcion()) {
            return;
        }

        // Las propuestas de servicios y procedimientos no tienen caducidad.
        data.setFechaCaducidad(null);

        List<Long> idsUsuarios = new ArrayList<>();
        for (UsuarioGridDTO usuario : usuariosSeleccionados) {
            idsUsuarios.add(usuario.getCodigo());
        }

        Long codigoUsuario = sessionBean.getUsuario().getCodigo();
        if (!idsUsuarios.contains(codigoUsuario)) {
            idsUsuarios.add(codigoUsuario);
        }
        data.setUsuarios(idsUsuarios);
        data.setEstado(TypeEstadoSeccionResp.PENDIENTE);

        // Guardar la propuesta ahora, sin depender del guardado del procedimiento/servicio.
        try {
            data.setCodigo(seccionResponsableService.crearPropuestaEnTransaccion(data));
        } catch (RuntimeException e) {
            LOG.error("Error guardando la propuesta de sección responsable", e);
            UtilJSF.addMessageContext(TypeNivelGravedad.ERROR, getLiteral("error.intern"));
            getContext().validationFailed();
            return;
        }

        DialogResult resultado = new DialogResult();
        resultado.setModoAcceso(TypeModoAcceso.ALTA);
        resultado.setResult(data);

        UtilJSF.closeDialog(resultado);
    }

    public void cerrar() {
        DialogResult resultado = new DialogResult();
        resultado.setModoAcceso(TypeModoAcceso.ALTA);
        resultado.setCanceled(true);

        UtilJSF.closeDialog(resultado);
    }

    public TypeEstadoSeccionResp[] getEstados() {
        return TypeEstadoSeccionResp.values();
    }

    public SeccionResponsableDTO getData() {
        return data;
    }

    public List<UsuarioGridDTO> getUsuariosSeleccionados() {
        return usuariosSeleccionados;
    }

    public UsuarioGridDTO getUsuarioSeleccionado() {
        return usuarioSeleccionado;
    }

    public void setUsuarioSeleccionado(UsuarioGridDTO usuarioSeleccionado) {
        this.usuarioSeleccionado = usuarioSeleccionado;
    }
}
