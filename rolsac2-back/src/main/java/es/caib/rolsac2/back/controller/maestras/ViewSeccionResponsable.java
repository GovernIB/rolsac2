package es.caib.rolsac2.back.controller.maestras;

import es.caib.rolsac2.back.controller.AbstractController;
import es.caib.rolsac2.back.model.DialogResult;
import es.caib.rolsac2.back.utils.UtilJSF;
import es.caib.rolsac2.service.exception.BorradoConReferenciasException;
import es.caib.rolsac2.service.facade.SeccionResponsableServiceFacade;
import es.caib.rolsac2.service.model.Pagina;
import es.caib.rolsac2.service.model.SeccionResponsableDTO;
import es.caib.rolsac2.service.model.SeccionResponsableGridDTO;
import es.caib.rolsac2.service.model.filtro.SeccionResponsableFiltro;
import es.caib.rolsac2.service.model.types.TypeEstadoSeccionResp;
import es.caib.rolsac2.service.model.types.TypeModoAcceso;
import es.caib.rolsac2.service.model.types.TypeNivelGravedad;
import es.caib.rolsac2.service.model.types.TypeParametroVentana;
import org.primefaces.event.SelectEvent;
import org.primefaces.model.FilterMeta;
import org.primefaces.model.LazyDataModel;
import org.primefaces.model.SortMeta;
import org.primefaces.model.SortOrder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.ejb.EJB;
import javax.faces.view.ViewScoped;
import javax.inject.Named;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;


@Named
@ViewScoped
public class ViewSeccionResponsable extends AbstractController implements Serializable {

    private static final long serialVersionUID = 1L;
    private static final Logger LOG =
            LoggerFactory.getLogger(ViewSeccionResponsable.class);

    @EJB
    private SeccionResponsableServiceFacade service;

    private LazyDataModel<SeccionResponsableGridDTO> lazyModel;
    private SeccionResponsableGridDTO datoSeleccionado;
    private SeccionResponsableFiltro filtro;

    public void load() {
        setearIdioma();
        permisoAccesoVentana(ViewSeccionResponsable.class);

        filtro = new SeccionResponsableFiltro();
        filtro.setEstado(TypeEstadoSeccionResp.PENDIENTE);
        filtro.setIdioma(sessionBean.getLang());
        buscar();
    }

    public void buscar() {
        if (filtro == null) {
            filtro = new SeccionResponsableFiltro();
        }

        lazyModel = new LazyDataModel<SeccionResponsableGridDTO>() {
            private static final long serialVersionUID = 1L;

            @Override
            public String getRowKey(SeccionResponsableGridDTO row) {
                return String.valueOf(row.getCodigo());
            }

            @Override
            public SeccionResponsableGridDTO getRowData(String rowKey) {
                if (getWrappedData() == null) {
                    return null;
                }
                for (SeccionResponsableGridDTO row
                        : (List<SeccionResponsableGridDTO>) getWrappedData()) {
                    if (String.valueOf(row.getCodigo()).equals(rowKey)) {
                        return row;
                    }
                }
                return null;
            }

            @Override
            public int count(Map<String, FilterMeta> filterBy) {
                return getRowCount();
            }

            @Override
            public List<SeccionResponsableGridDTO> load(
                    int first,
                    int pageSize,
                    Map<String, SortMeta> sortBy,
                    Map<String, FilterMeta> filterBy) {

                try {
                    filtro.setIdioma(sessionBean.getLang());
                    filtro.setPaginaFirst(first);
                    filtro.setPaginaTamanyo(pageSize);

                    if (sortBy != null && !sortBy.isEmpty()) {
                        SortMeta sort = sortBy.values().iterator().next();
                        filtro.setOrderBy(sort.getField());
                        filtro.setAscendente(
                                sort.getOrder() == SortOrder.ASCENDING);
                    }

                    Pagina<SeccionResponsableGridDTO> pagina =
                            service.findByFiltro(filtro);
                    setRowCount(Math.toIntExact(pagina.getTotal()));
                    return pagina.getItems();
                } catch (RuntimeException e) {
                    LOG.error("Error buscando secciones responsables", e);
                    UtilJSF.addMessageContext(
                            TypeNivelGravedad.ERROR,
                            getLiteral("error.intern"));
                    setRowCount(0);
                    return new ArrayList<>();
                }
            }
        };
    }

    public void nueva() {
        abrirDialogo(TypeModoAcceso.ALTA);
    }

    public void editar() {
        if (datoSeleccionado == null) {
            UtilJSF.addMessageContext(
                    TypeNivelGravedad.INFO,
                    getLiteral("msg.seleccioneElemento"));
            return;
        }
        abrirDialogo(TypeModoAcceso.EDICION);
    }

    public void consultar() {
        if (datoSeleccionado == null) {
            UtilJSF.addMessageContext(
                    TypeNivelGravedad.INFO,
                    getLiteral("msg.seleccioneElemento"));
            return;
        }
        abrirDialogo(TypeModoAcceso.CONSULTA);
    }

    public void borrar() {
        if (datoSeleccionado == null) {
            UtilJSF.addMessageContext(
                    TypeNivelGravedad.INFO,
                    getLiteral("msg.seleccioneElemento"));
            return;
        }

        try {
            service.delete(datoSeleccionado.getCodigo());
            datoSeleccionado = null;
            buscar();
            UtilJSF.addMessageContext(
                    TypeNivelGravedad.INFO,
                    getLiteral("msg.eliminaciocorrecta"));
        } catch (BorradoConReferenciasException e) {
            UtilJSF.addMessageContext(
                    TypeNivelGravedad.WARNING,
                    getLiteral("dato.error.delete.proc_asociado"));
        } catch (RuntimeException e) {
            LOG.error("Error borrando sección responsable", e);
            UtilJSF.addMessageContext(
                    TypeNivelGravedad.ERROR,
                    getLiteral("error.intern"));
        }
    }

    public void returnDialogo(SelectEvent event) {
        DialogResult resultado = (DialogResult) event.getObject();
        if (resultado != null
                && !resultado.isCanceled()
                && !TypeModoAcceso.CONSULTA.equals(resultado.getModoAcceso())) {
            // Si el alta directa se ha aceptado, mostrarla aunque el listado filtrara pendientes.
            if (TypeModoAcceso.ALTA.equals(resultado.getModoAcceso())
                    && isAdministradorEntidad()
                    && resultado.getResult() instanceof SeccionResponsableDTO
                    && ((SeccionResponsableDTO) resultado.getResult()).getEstado() == TypeEstadoSeccionResp.ACEPTADA
                    && filtro != null && filtro.getEstado() == TypeEstadoSeccionResp.PENDIENTE) {
                filtro.setEstado(TypeEstadoSeccionResp.ACEPTADA);
            }
            buscar();
        }
    }

    private void abrirDialogo(TypeModoAcceso modo) {
        Map<String, String> params = new HashMap<>();
        if (datoSeleccionado != null
                && (modo == TypeModoAcceso.EDICION
                || modo == TypeModoAcceso.CONSULTA)) {
            params.put(
                    TypeParametroVentana.ID.toString(),
                    datoSeleccionado.getCodigo().toString());
        }

        UtilJSF.openDialog(
                "/superadministrador/dialogSeccionResponsable",
                modo,
                params,
                true,
                950,
                650);
    }

    public LazyDataModel<SeccionResponsableGridDTO> getLazyModel() {
        return lazyModel;
    }

    public SeccionResponsableGridDTO getDatoSeleccionado() {
        return datoSeleccionado;
    }

    public void setDatoSeleccionado(
            SeccionResponsableGridDTO datoSeleccionado) {
        this.datoSeleccionado = datoSeleccionado;
    }

    public SeccionResponsableFiltro getFiltro() {
        return filtro;
    }

    public void setFiltro(SeccionResponsableFiltro filtro) {
        this.filtro = filtro;
    }
}