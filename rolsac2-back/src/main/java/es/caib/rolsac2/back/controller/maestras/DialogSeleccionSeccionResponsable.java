package es.caib.rolsac2.back.controller.maestras;

import es.caib.rolsac2.back.controller.AbstractController;
import es.caib.rolsac2.back.model.DialogResult;
import es.caib.rolsac2.back.utils.UtilJSF;
import es.caib.rolsac2.service.exception.RecursoNoEncontradoException;
import es.caib.rolsac2.service.facade.SeccionResponsableServiceFacade;
import es.caib.rolsac2.service.model.Pagina;
import es.caib.rolsac2.service.model.SeccionResponsableDTO;
import es.caib.rolsac2.service.model.SeccionResponsableGridDTO;
import es.caib.rolsac2.service.model.filtro.SeccionResponsableFiltro;
import es.caib.rolsac2.service.model.types.TypeEstadoSeccionResp;
import es.caib.rolsac2.service.model.types.TypeModoAcceso;
import es.caib.rolsac2.service.model.types.TypeNivelGravedad;
import org.primefaces.model.FilterMeta;
import org.primefaces.model.LazyDataModel;
import org.primefaces.model.SortMeta;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.ejb.EJB;
import javax.faces.view.ViewScoped;
import javax.inject.Named;
import java.io.Serializable;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Map;

@Named
@ViewScoped
public class DialogSeleccionSeccionResponsable extends AbstractController implements Serializable {

    private static final long serialVersionUID = 1L;
    private static final Logger LOG = LoggerFactory.getLogger(DialogSeleccionSeccionResponsable.class);

    @EJB
    private SeccionResponsableServiceFacade seccionResponsableService;

    private SeccionResponsableFiltro filtro;
    private LazyDataModel<SeccionResponsableGridDTO> lazyModel;
    private SeccionResponsableGridDTO datoSeleccionado;

    public void load() {
        setearIdioma();
        filtro = new SeccionResponsableFiltro();
        filtro.setIdioma(sessionBean.getLang());
        filtro.setEstado(TypeEstadoSeccionResp.ACEPTADA);
        filtro.setSoloVigentes(true);
        filtro.setPaginacionActiva(true);
        filtro.setOrderBy("descripcion");
        filtro.setAscendente(true);

        // Al reabrir el diálogo, recuperar la selección del filtro actual.
        Object codigo = UtilJSF.getDialogParam("codigoSeccionResponsable");
        if (codigo != null) {
            try {
                SeccionResponsableDTO seccion = seccionResponsableService.findById(Long.valueOf(codigo.toString()));
                if (esSeleccionable(seccion)) {
                    datoSeleccionado = toGrid(seccion);
                }
            } catch (NumberFormatException | RecursoNoEncontradoException e) {
                // Sección inexistente o eliminada desde que se aplicó el filtro.
                datoSeleccionado = null;
            }
        }

        buscar();
    }

    public void buscar() {
        filtro.setPaginaFirst(0);
        lazyModel = new LazyDataModel<SeccionResponsableGridDTO>() {
            private static final long serialVersionUID = 1L;

            @Override
            public String getRowKey(SeccionResponsableGridDTO fila) {
                return fila.getCodigo().toString();
            }

            @Override
            public SeccionResponsableGridDTO getRowData(String rowKey) {
                if (getWrappedData() != null) {
                    for (SeccionResponsableGridDTO fila : getWrappedData()) {
                        if (getRowKey(fila).equals(rowKey)) {
                            return fila;
                        }
                    }
                }
                // La selección anterior puede estar en otra página.
                if (datoSeleccionado != null && getRowKey(datoSeleccionado).equals(rowKey)) {
                    return datoSeleccionado;
                }
                return null;
            }

            @Override
            public int count(Map<String, FilterMeta> filterBy) {
                // La fachada devuelve los resultados y el total en la misma llamada.
                return getRowCount();
            }

            @Override
            public List<SeccionResponsableGridDTO> load(int first, int pageSize,
                    Map<String, SortMeta> sortBy, Map<String, FilterMeta> filterBy) {
                try {
                    filtro.setIdioma(sessionBean.getLang());
                    filtro.setPaginaFirst(first);
                    filtro.setPaginaTamanyo(pageSize);
                    // No se permite cambiar estos criterios desde la ventana.
                    filtro.setEstado(TypeEstadoSeccionResp.ACEPTADA);
                    filtro.setSoloVigentes(true);

                    Pagina<SeccionResponsableGridDTO> pagina =
                            seccionResponsableService.findByFiltroSinError(filtro);
                    setRowCount(Math.toIntExact(pagina.getTotal()));
                    return pagina.getItems();
                } catch (RuntimeException e) {
                    LOG.error("Error buscando secciones responsables aceptadas", e);
                    UtilJSF.addMessageContext(TypeNivelGravedad.ERROR, getLiteral("error.intern"));
                    setRowCount(0);
                    return Collections.emptyList();
                }
            }
        };
    }

    public void aceptar() {
        if (datoSeleccionado == null) {
            UtilJSF.addMessageContext(TypeNivelGravedad.INFO, getLiteral("msg.seleccioneElemento"));
            return;
        }

        // Comprobar de nuevo por si el estado o la vigencia han cambiado.
        try {
            SeccionResponsableDTO seccion = seccionResponsableService.findById(datoSeleccionado.getCodigo());
            if (!esSeleccionable(seccion)) {
                if (seccion != null && seccion.getEstado() == TypeEstadoSeccionResp.ACEPTADA) {
                    UtilJSF.addMessageContext(TypeNivelGravedad.WARNING, getLiteral("seccionResponsable.caducada"));
                } else {
                    UtilJSF.addMessageContext(TypeNivelGravedad.WARNING, getLiteral("seccionResponsable.validacionNecesaria"));
                }
                datoSeleccionado = null;
                buscar();
                return;
            }
            devolverResultado(toGrid(seccion), false);
        } catch (RecursoNoEncontradoException e) {
            datoSeleccionado = null;
            buscar();
            UtilJSF.addMessageContext(TypeNivelGravedad.INFO, getLiteral("msg.seleccioneElemento"));
        }
    }

    public void limpiarSeleccion() {
        devolverResultado(null, false);
    }

    public void cerrar() {
        devolverResultado(null, true);
    }

    private void devolverResultado(SeccionResponsableGridDTO seleccion, boolean cancelado) {
        DialogResult result = new DialogResult();
        result.setModoAcceso(TypeModoAcceso.EDICION);
        result.setCanceled(cancelado);
        result.setResult(seleccion);
        UtilJSF.closeDialog(result);
    }

    private boolean esSeleccionable(SeccionResponsableDTO seccion) {
        return seccion != null && seccion.getEstado() == TypeEstadoSeccionResp.ACEPTADA
                && (seccion.getFechaCaducidad() == null || !seccion.getFechaCaducidad().before(new Date()));
    }

    private SeccionResponsableGridDTO toGrid(SeccionResponsableDTO seccion) {
        SeccionResponsableGridDTO fila = new SeccionResponsableGridDTO();
        fila.setCodigo(seccion.getCodigo());
        fila.setDescripcion(seccion.getDescripcion());
        fila.setEstado(seccion.getEstado());
        fila.setFechaCreacion(seccion.getFechaCreacion());
        fila.setFechaCaducidad(seccion.getFechaCaducidad());
        return fila;
    }

    public SeccionResponsableFiltro getFiltro() {
        return filtro;
    }

    public LazyDataModel<SeccionResponsableGridDTO> getLazyModel() {
        return lazyModel;
    }

    public SeccionResponsableGridDTO getDatoSeleccionado() {
        return datoSeleccionado;
    }

    public void setDatoSeleccionado(SeccionResponsableGridDTO datoSeleccionado) {
        this.datoSeleccionado = datoSeleccionado;
    }
}
