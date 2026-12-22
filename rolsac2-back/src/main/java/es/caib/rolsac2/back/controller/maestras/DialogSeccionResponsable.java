package es.caib.rolsac2.back.controller.maestras;

import es.caib.rolsac2.back.controller.AbstractController;
import es.caib.rolsac2.back.model.DialogResult;
import es.caib.rolsac2.back.utils.UtilJSF;
import es.caib.rolsac2.service.facade.AdministracionEntServiceFacade;
import es.caib.rolsac2.service.facade.SeccionResponsableServiceFacade;
import es.caib.rolsac2.service.model.Literal;
import es.caib.rolsac2.service.model.SeccionResponsableDTO;
import es.caib.rolsac2.service.model.Traduccion;
import es.caib.rolsac2.service.model.UsuarioDTO;
import es.caib.rolsac2.service.model.UsuarioGridDTO;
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
public class DialogSeccionResponsable extends AbstractController implements Serializable {

    private static final long serialVersionUID = 1L;
    private static final Logger LOG = LoggerFactory.getLogger(DialogSeccionResponsable.class);

    @EJB
    private SeccionResponsableServiceFacade service;

    @EJB
    private AdministracionEntServiceFacade administracionEntService;

    private String id;
    private SeccionResponsableDTO data;
    private UsuarioGridDTO usuarioSeleccionado;
    private List<UsuarioGridDTO> usuariosSeleccionados = new ArrayList<>();

    private String mensajeDenegacion;

    private boolean borrador;

    // Como en DialogProcedimiento, activar el resaltado al intentar guardar.
    private boolean checkValores;

    public boolean isCheckValores() {
        if (!checkValores && getContext() != null) {
            String origen = getContext().getExternalContext().getRequestParameterMap().get("javax.faces.source");
            if ("formDialog:btnGuardar".equals(origen) || "formDialog:btnAceptarPropuesta".equals(origen)) {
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
        setearIdioma();

        if (isModoAlta()) {
            data = SeccionResponsableDTO.createInstance();
            data.setEstado(isAltaAceptada()
                    ? TypeEstadoSeccionResp.ACEPTADA
                    : TypeEstadoSeccionResp.PENDIENTE);
            data.setUsuarios(new ArrayList<>());
            return;
        }

        if (isModoEdicion() || isModoConsulta()) {
            data = service.findById(Long.valueOf(id));
            if (data.getDescripcion() == null) {
                data.setDescripcion(Literal.createInstance());
            }
            cargarUsuariosSeleccionados();
            return;
        }

        throw new IllegalStateException(
                "Modo de acceso no soportado: " + getModoAcceso());
    }

    private void cargarUsuariosSeleccionados() {
        usuariosSeleccionados = new ArrayList<>();

        if (data.getUsuarios() == null) {
            return;
        }

        for (Long usuarioId : data.getUsuarios()) {
            UsuarioDTO usuario = administracionEntService.findUsuarioById(usuarioId);
            if (usuario == null) {
                continue;
            }

            UsuarioGridDTO fila = new UsuarioGridDTO();
            fila.setCodigo(usuario.getCodigo());
            fila.setIdentificador(usuario.getIdentificador());
            fila.setNombre(usuario.getNombre());
            fila.setEmail(usuario.getEmail());
            usuariosSeleccionados.add(fila);
        }
    }

    public boolean isAltaAceptada() {
        return isModoAlta() && isAdministradorEntidad();
    }

    public boolean isUsuariosEditables() {
        return !isModoConsulta() && !isAltaAceptada() && data != null
                && data.getEstado() != TypeEstadoSeccionResp.ACEPTADA;
    }

    public void abrirSeleccionUsuario() {
        if (!isUsuariosEditables()) {
            return;
        }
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
        if (!isUsuariosEditables()) {
            return;
        }
        DialogResult resultado = (DialogResult) event.getObject();
        if (resultado == null
                || resultado.isCanceled()
                || resultado.getResult() == null) {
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
        if (!isUsuariosEditables()) {
            return;
        }
        if (usuarioSeleccionado == null) {
            UtilJSF.addMessageContext(
                    TypeNivelGravedad.INFO,
                    getLiteral("msg.seleccioneElemento"));
            return;
        }

        usuariosSeleccionados.removeIf(
                u -> u.getCodigo().equals(usuarioSeleccionado.getCodigo()));
        usuarioSeleccionado = null;
    }

    public void aceptarPropuesta() {
        if (!isPropuestaPendiente()) {
            return;
        }
        if (!validarDescripcion()) {
            return;
        }

        sincronizarUsuarios();

        try {
            service.aceptarPropuesta(data, sessionBean.getEntidad().getCodigo(), getIdioma(),
                    getLiteral("seccionResponsable.aceptacion.introduccion", new Object[]{
                            data.getDescripcion().getTraduccion(getIdioma()),
                            sessionBean.getUsuario().getIdentificador()}));
            data.setEstado(TypeEstadoSeccionResp.ACEPTADA);

            DialogResult resultado = new DialogResult();
            resultado.setModoAcceso(TypeModoAcceso.valueOf(getModoAcceso()));
            resultado.setResult(data);
            UtilJSF.closeDialog(resultado);
        } catch (RuntimeException e) {
            LOG.error("Error guardando sección responsable", e);
            UtilJSF.addMessageContext(TypeNivelGravedad.ERROR, getLiteral("error.intern"));
        }
    }

    public void denegarPropuesta() {
        if (!isPropuestaPendiente()) {
            return;
        }

        if (mensajeDenegacion == null || mensajeDenegacion.trim().isEmpty()) {
            UtilJSF.addMessageContext(
                    TypeNivelGravedad.WARNING,
                    getLiteral("seccionResponsable.denegacion.mensajeObligatorio"));
            return;
        }


        sincronizarUsuarios();

        try {
            service.denegarPropuesta(data, mensajeDenegacion, sessionBean.getEntidad().getCodigo(), getIdioma(), getLiteral("seccionResponsable.denegacion.introduccion", new Object[]{data.getDescripcion().getTraduccion(getIdioma()), sessionBean.getUsuario().getIdentificador()}));

            DialogResult resultado = new DialogResult();
            resultado.setModoAcceso(TypeModoAcceso.valueOf(getModoAcceso()));
            resultado.setResult(data);
            UtilJSF.closeDialog(resultado);
        } catch (RuntimeException e) {
            LOG.error("Error denegando la propuesta de sección responsable", e);
            UtilJSF.addMessageContext(
                    TypeNivelGravedad.ERROR,
                    getLiteral("error.intern"));
        }
    }

    public String getMensajeDenegacion() {
        return mensajeDenegacion;
    }

    public void setMensajeDenegacion(String mensajeDenegacion) {
        this.mensajeDenegacion = mensajeDenegacion;
    }

    public boolean isPropuestaPendiente() {
        return isModoEdicion()
                && data != null
                && data.getCodigo() != null
                && data.getEstado() == TypeEstadoSeccionResp.PENDIENTE;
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

    private void sincronizarUsuarios() {
        List<Long> idsUsuarios = new ArrayList<>();
        for (UsuarioGridDTO usuario : usuariosSeleccionados) {
            idsUsuarios.add(usuario.getCodigo());
        }
        data.setUsuarios(idsUsuarios);
    }

    public void guardar() {
        if (isModoConsulta()) {
            cerrar();
            return;
        }

        if (!validarDescripcion()) {
            return;
        }

        // El alta directa por el administrador de entidad no requiere validación ni avisos.
        if (isAltaAceptada() && data.getCodigo() == null) {
            data.setEstado(TypeEstadoSeccionResp.ACEPTADA);
            data.setUsuarios(new ArrayList<>());
        } else {
            if (data.getEstado() == null) {
                data.setEstado(TypeEstadoSeccionResp.PENDIENTE);
            }
            if (isUsuariosEditables()) {
                sincronizarUsuarios();
            }
        }

        try {
            if (data.getCodigo() == null) {
                Long codigo = service.create(data);
                data.setCodigo(codigo);
                //service.create(data);
                //mandar alerta usuarios
            } else {
                service.update(data);
            }

            DialogResult resultado = new DialogResult();
            resultado.setModoAcceso(TypeModoAcceso.valueOf(getModoAcceso()));
            resultado.setResult(data);
            UtilJSF.closeDialog(resultado);
        } catch (RuntimeException e) {
            LOG.error("Error guardando sección responsable", e);
            UtilJSF.addMessageContext(
                    TypeNivelGravedad.ERROR,
                    getLiteral("error.intern"));
        }
    }

    public void cerrar() {
        DialogResult resultado = new DialogResult();
        resultado.setModoAcceso(
                getModoAcceso() == null
                        ? TypeModoAcceso.CONSULTA
                        : TypeModoAcceso.valueOf(getModoAcceso()));
        resultado.setCanceled(true);
        UtilJSF.closeDialog(resultado);
    }

    public TypeEstadoSeccionResp[] getEstados() {
        return TypeEstadoSeccionResp.values();
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public SeccionResponsableDTO getData() {
        return data;
    }

    public void setData(SeccionResponsableDTO data) {
        this.data = data;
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

    public boolean isBorrador() {
        return borrador;
    }

    public void setBorrador(boolean borrador) {
        this.borrador = borrador;
    }
}
