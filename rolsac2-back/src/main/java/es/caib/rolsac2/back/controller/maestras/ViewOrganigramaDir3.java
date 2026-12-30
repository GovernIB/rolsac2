package es.caib.rolsac2.back.controller.maestras;

import es.caib.rolsac2.back.controller.AbstractController;
import es.caib.rolsac2.back.utils.UtilJSF;
import es.caib.rolsac2.commons.organigrama.RevisionOrganigramaFacade;
import es.caib.rolsac2.service.model.types.TypeModoAcceso;
import es.caib.rolsac2.service.model.types.TypeParametroVentana;
import org.primefaces.event.SelectEvent;
import es.caib.rolsac2.commons.plugins.dir3.api.Dir3ErrorException;
import es.caib.rolsac2.commons.plugins.dir3.api.model.ParametrosDir3;
import es.caib.rolsac2.service.facade.ProcesoLogServiceFacade;
import es.caib.rolsac2.service.facade.ProcesoTimerServiceFacade;
import es.caib.rolsac2.service.facade.UnidadAdministrativaServiceFacade;
import es.caib.rolsac2.service.facade.integracion.Dir3ServiceFacade;
import es.caib.rolsac2.service.model.ListaPropiedades;
import es.caib.rolsac2.service.model.UnidadOrganicaDTO;
import es.caib.rolsac2.service.model.types.TypeEstadoDir3;
import es.caib.rolsac2.service.model.types.TypeNivelGravedad;
import es.caib.rolsac2.service.model.types.TypeTipoProceso;
import org.primefaces.PrimeFaces;
import org.primefaces.model.DefaultTreeNode;
import org.primefaces.model.TreeNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.ejb.EJB;
import javax.faces.view.ViewScoped;
import javax.inject.Named;
import java.io.Serializable;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Named
@ViewScoped
public class ViewOrganigramaDir3 extends AbstractController implements Serializable {
    private static final long serialVersionUID = -7992474170848445700L;

    private static final Logger LOG = LoggerFactory.getLogger(ViewOrganigramaDir3.class);

    @EJB
    private UnidadAdministrativaServiceFacade uaService;

    @EJB
    private ProcesoLogServiceFacade procesoLogServiceFacade;

    @EJB
    private Dir3ServiceFacade dir3ServiceFacade;

    @EJB
    private ProcesoTimerServiceFacade procesoTimerServiceFacade;

    private TreeNode rootRolsac;
    private TreeNode arbolRolsacCompleto;
    private Map<Long, String> pendientesRevision = Collections.emptyMap();
    private Map<String, UnidadOrganicaDTO> unidadesDir3Vigentes = Collections.emptyMap();
    private boolean soloPendientes;
    private UnidadOrganicaDTO unidadConsultada;
    private UnidadOrganicaDTO destinoConsultado;
    private boolean confirmarFinalizacion;

    @EJB
    private RevisionOrganigramaFacade revisionOrganigramaFacade;

    private TreeNode rootDir3;

    private TreeNode arbolHistoricos;

    private TreeNode datoSeleccionadoRolsac;

    private TreeNode[] datosSeleccionadosDir3;

    private Date fechaUltimaActualizacion;

    private Boolean cargaArbol = Boolean.FALSE;

    private Boolean showHistorico = Boolean.FALSE;

    public void load() {
        this.setearIdioma();
        permisoAccesoVentana(ViewOrganigramaDir3.class);
        try {
            fechaUltimaActualizacion = procesoLogServiceFacade.obtenerFechaUltimaEjecucionCorrecta(TypeTipoProceso.DIR3.toString(), sessionBean.getEntidad().getCodigo());
            PrimeFaces.current().executeScript("document.getElementById('form:btnCarga').click()");
        } catch (Exception e) {
            UtilJSF.redirectJsfPage("/error/procesoDIR3Exception.xhtml");
        }

    }

    public void cargarArbol() {
        try {
            UnidadOrganicaDTO unidadRaizDir3 = uaService.obtenerUnidadRaizDir3(sessionBean.getEntidad().getCodigo());
            UnidadOrganicaDTO unidadRaizRolsac = uaService.obtenerUnidadRaizRolsac(sessionBean.getEntidad().getCodigo());
            if (unidadRaizDir3 == null || unidadRaizRolsac == null) {
                throw new IllegalStateException("No se ha podido obtener la raíz del organigrama");
            }
            rootDir3 = new DefaultTreeNode(unidadRaizDir3, null);
            construirArbolDesdeRaizDir3(rootDir3, unidadRaizDir3);
            Map<String, UnidadOrganicaDTO> unidadesActuales = new HashMap<>();
            indexarDir3(rootDir3, unidadesActuales);
            unidadesDir3Vigentes = unidadesActuales;
            arbolRolsacCompleto = new DefaultTreeNode(unidadRaizRolsac, null);
            construirArbolDesdeRaizRolsac(arbolRolsacCompleto, unidadRaizRolsac);
            pendientesRevision = revisionOrganigramaFacade.obtenerPendientes(sessionBean.getEntidad().getCodigo());
            aplicarFiltroPendientes();
            cargaArbol = Boolean.TRUE;
        } catch (Exception e) {
            LOG.error("Error al cargar el arbol de unidades administrativas", e);
        }
    }

    public void construirArbolDesdeRaizDir3(TreeNode raiz, UnidadOrganicaDTO padre) {
        List<UnidadOrganicaDTO> unidadesHijas = uaService.obtenerUnidadesHijasDir3(padre.getCodigoDir3(), sessionBean.getEntidad().getCodigo(), sessionBean.getLang());
        if (unidadesHijas == null || unidadesHijas.isEmpty()) {
            return;
        } else {
            Collections.sort(unidadesHijas);
            if (padre.getEstado() == null && unidadesHijas.stream().anyMatch(u -> u.getEstado() != null)) {
                padre.setEstado(TypeEstadoDir3.PADRE_CAMBIO);
            }
            for (UnidadOrganicaDTO unidad : unidadesHijas) {
                TreeNode node = new DefaultTreeNode(unidad, raiz);
                construirArbolDesdeRaizDir3(node, unidad);
            }
        }
    }

    public void construirArbolDesdeRaizRolsac(TreeNode raiz, UnidadOrganicaDTO padre) {
        List<UnidadOrganicaDTO> unidadesHijas = uaService.obtenerUnidadesHijasRolsac(padre.getCodigoDir3(), sessionBean.getEntidad().getCodigo(), sessionBean.getLang());
        if (unidadesHijas == null || unidadesHijas.isEmpty()) {
            return;
        } else {
            Collections.sort(unidadesHijas);
            for (UnidadOrganicaDTO unidad : unidadesHijas) {
                TreeNode node = new DefaultTreeNode(unidad, raiz);
                construirArbolDesdeRaizRolsac(node, unidad);
            }
        }
    }

    public void consultarHistorico(UnidadOrganicaDTO unidadOrganicaDTO) {
        ParametrosDir3 parametrosDir3 = new ParametrosDir3();
        parametrosDir3.setDenominacionCooficial(true);
        parametrosDir3.setCodigo(unidadOrganicaDTO.getCodigoDir3());
        List<UnidadOrganicaDTO> unidadesHistorico = new ArrayList<>();
        try {
            unidadesHistorico = dir3ServiceFacade.obtenerHistoricosFinales(sessionBean.getEntidad().getCodigo(), parametrosDir3);
        } catch (Dir3ErrorException e) {
            UtilJSF.addMessageContext(TypeNivelGravedad.INFO, getLiteral("viewOrganigramaDir3.errorConsulta"));
            return;
        }
        if (!unidadesHistorico.isEmpty()) {
            unidadOrganicaDTO.setAplicacion("ROLSAC2");
            arbolHistoricos = new DefaultTreeNode(unidadOrganicaDTO, null);
            arbolHistoricos.setExpanded(true);
            construirArbolHistoricos(arbolHistoricos, unidadesHistorico);
            showHistorico = Boolean.TRUE;
            PrimeFaces.current().ajax().update(":form:historico");
        }
        // Sin evolución histórica, consultarUnidad muestra la comparación simple.
    }

    private void construirArbolHistoricos(TreeNode raiz, List<UnidadOrganicaDTO> unidadesHistorico) {
        if (unidadesHistorico != null) {
            for (UnidadOrganicaDTO unidad : unidadesHistorico) {
                unidad.setAplicacion("DIR3CAIB");
                TreeNode node = new DefaultTreeNode(unidad, raiz);
                ParametrosDir3 parametrosDir3 = new ParametrosDir3();
                parametrosDir3.setDenominacionCooficial(true);
                parametrosDir3.setCodigo(unidad.getCodigoDir3());
                List<UnidadOrganicaDTO> unidades = new ArrayList<>();
                try {
                    unidades = dir3ServiceFacade.obtenerHistoricosFinales(sessionBean.getEntidad().getCodigo(), parametrosDir3);
                    construirArbolHistoricos(node, unidades);
                } catch (Dir3ErrorException e) {
                    unidades.clear();
                }
            }
        }
    }

    public void filtrarDir3() {
        String script = "document.getElementById('form:dataTable1:dir3Col:filter').value='";
        if (datosSeleccionadosDir3 != null && datosSeleccionadosDir3.length > 0) {
            for (TreeNode dato : datosSeleccionadosDir3) {
                UnidadOrganicaDTO seleccion = (UnidadOrganicaDTO) dato.getData();
                // El nodo informativo "sin destino" no debe añadir un filtro inexistente.
                if (!"ROLSAC2".equals(seleccion.getAplicacion()) && seleccion.getCodigoDir3() != null) {
                    script += seleccion.getCodigoDir3() + ";";
                }
            }
            script += "';";
            PrimeFaces.current().executeScript(script);
            PrimeFaces.current().executeScript("PF('arbolDir3').filter()");
        }
    }

    public boolean filtroDir3Tree(Object value, Object filter, Locale locale) {
        if (filter instanceof String && value instanceof String) {
            if (filtroDir3((String) filter)) {
                List<String> unidadesFiltro = List.of(((String) filter).split(";"));
                String dir3 = findParenthesis((String) value);
                if (unidadesFiltro.contains(dir3)) {
                    return true;
                }
            } else {
                return ((String) value).contains((String) filter);
            }
        }
        return false;
    }

    private boolean filtroDir3(String filtro) {
        Pattern p = Pattern.compile("[A-Z]{1}[0-9]{8}");
        Matcher m = p.matcher(filtro);
        return m.find();
    }

    private String findParenthesis(String exp) {
        String dir3 = "";
        Pattern p = Pattern.compile("\\(.+?\\)");
        Matcher m = p.matcher(exp);
        if (m.find()) {
            dir3 = exp.substring(m.start() + 1, m.start() + 10);
        }
        return dir3;
    }


    public void actualizarOrganigramaDir3() {
        ListaPropiedades listaPropiedades = new ListaPropiedades();
        listaPropiedades.addPropiedad("idEntidad", sessionBean.getEntidad().getCodigo().toString());
        listaPropiedades.addPropiedad("denominacionCooficial", "ca".equals(this.getIdioma()) ? "true" : "false");
        listaPropiedades.addPropiedad("codigoDir3", "A04003003");

        procesoTimerServiceFacade.procesadoManual(TypeTipoProceso.DIR3.toString(), listaPropiedades, sessionBean.getEntidad().getCodigo());
    }

    /**
     * El organigrama DIR3 guardado localmente representa la última fotografía descargada.
     * Su ausencia indica un problema o falta de vigencia que deberá validarse en DIR3CAIB.
     */
    private void indexarDir3(TreeNode nodo, Map<String, UnidadOrganicaDTO> index) {
        UnidadOrganicaDTO unidad = (UnidadOrganicaDTO) nodo.getData();
        if (unidad != null && unidad.getCodigoDir3() != null) {
            index.put(unidad.getCodigoDir3(), unidad);
        }
        for (Object hijo : nodo.getChildren()) {
            indexarDir3((TreeNode) hijo, index);
        }
    }

    /** Conserva antecesores para que los pendientes (incluso de baja) sigan siendo navegables. */
    private TreeNode copiarPendientes(TreeNode origen, TreeNode padre) {
        TreeNode copia = new DefaultTreeNode(origen.getData(), padre);
        boolean incluir = esPendienteRevision((UnidadOrganicaDTO) origen.getData());
        for (Object hijo : origen.getChildren()) {
            if (copiarPendientes((TreeNode) hijo, copia) != null) {
                incluir = true;
            }
        }
        if (!incluir && padre != null) {
            padre.getChildren().remove(copia);
            return null;
        }
        copia.setExpanded(true);
        return copia;
    }

    public void aplicarFiltroPendientes() {
        if (arbolRolsacCompleto == null) {
            return;
        }
        rootRolsac = soloPendientes ? copiarPendientes(arbolRolsacCompleto, null) : arbolRolsacCompleto;
    }

    public boolean esPendienteRevision(UnidadOrganicaDTO unidad) {
        return unidad != null && unidad.getCodigo() != null && pendientesRevision.containsKey(unidad.getCodigo());
    }

    public String getMotivoRevision(UnidadOrganicaDTO unidad) {
        String motivo = unidad == null ? null : pendientesRevision.get(unidad.getCodigo());
        return motivo == null || motivo.trim().isEmpty()
            ? getLiteral("viewOrganigramaDir3.sinMotivoRevision") : motivo;
    }

    public void mostrarInformacion(UnidadOrganicaDTO unidad) {
        unidadConsultada = unidad;
        destinoConsultado = unidad == null ? null : unidadesDir3Vigentes.get(unidad.getCodigoDir3());
        confirmarFinalizacion = false;
    }

    /**
     * Mantiene el árbol histórico original y el filtrado por destinos de DIR3.
     * Si no hay evoluciones históricas muestra igualmente la comparación visual:
     * la unidad ROLSAC2 y su equivalente en la última copia de DIR3CAIB (aunque
     * tengan los mismos datos). Si no hay destino, se indica en el nodo derecho.
     */
    public void consultarUnidad(UnidadOrganicaDTO unidad) {
        mostrarInformacion(unidad);
        showHistorico = Boolean.FALSE;
        arbolHistoricos = null;
        datosSeleccionadosDir3 = null;
        if (unidad == null) {
            return;
        }
        if (TypeEstadoDir3.ELIMINADO.equals(unidad.getEstado())) {
            consultarHistorico(unidad);
        }
        if (arbolHistoricos == null) {
            construirComparacionHistorico(unidad);
        }
    }

    /** Vista horizontal idéntica a la original cuando la consulta no tiene sucesores. */
    private void construirComparacionHistorico(UnidadOrganicaDTO origen) {
        origen.setAplicacion("ROLSAC2");
        arbolHistoricos = new DefaultTreeNode(origen, null);
        arbolHistoricos.setExpanded(true);
        UnidadOrganicaDTO destino = destinoConsultado;
        if (destino == null) {
            destino = new UnidadOrganicaDTO();
            destino.setDenominacion(getLiteral("viewOrganigramaDir3.sinDestinoDir3"));
        }
        destino.setAplicacion("DIR3CAIB");
        new DefaultTreeNode(destino, arbolHistoricos);
        showHistorico = Boolean.TRUE;
    }

    public boolean isPuedeEvolucionar() {
        return isAdministradorEntidad() || isSuperadministrador();
    }

    public boolean puedeEvolucionar(UnidadOrganicaDTO unidad) {
        return isPuedeEvolucionar() && unidad != null && unidad.getCodigo() != null;
    }

    public void evolucionarUnidad(UnidadOrganicaDTO unidad) {
        if (!puedeEvolucionar(unidad)) {
            throw new SecurityException("No tiene permisos para evolucionar la unidad");
        }
        final Map<String, String> params = new HashMap<>();
        params.put(TypeParametroVentana.ID.toString(), unidad.getCodigo().toString());
        UtilJSF.openDialog("dialogEvolucionUnidadAdministrativa", TypeModoAcceso.EDICION, params, true, 775, 485);
    }

    /** Recarga datos después de la operación individual: nunca finaliza revisiones implícitamente. */
    public void volverDeEvolucion(SelectEvent evento) {
        cargarArbol();
    }

    /** Solo una confirmación expresa permite retirar la marca de pendiente. */
    public void finalizarRevision() {
        if (!isPuedeEvolucionar() || !confirmarFinalizacion || unidadConsultada == null
                || !esPendienteRevision(unidadConsultada)) {
            UtilJSF.addMessageContext(TypeNivelGravedad.WARNING, getLiteral("viewOrganigramaDir3.confirmarRevision"));
            return;
        }
        revisionOrganigramaFacade.marcarFinalizada(sessionBean.getEntidad().getCodigo(), unidadConsultada.getCodigo());
        confirmarFinalizacion = false;
        pendientesRevision = revisionOrganigramaFacade.obtenerPendientes(sessionBean.getEntidad().getCodigo());
        aplicarFiltroPendientes();
        UtilJSF.addMessageContext(TypeNivelGravedad.INFO, getLiteral("viewOrganigramaDir3.revisionFinalizada"));
    }

    public boolean isSoloPendientes() {
        return soloPendientes;
    }

    public void setSoloPendientes(boolean soloPendientes) {
        this.soloPendientes = soloPendientes;
    }

    public UnidadOrganicaDTO getUnidadConsultada() {
        return unidadConsultada;
    }

    public UnidadOrganicaDTO getDestinoConsultado() {
        return destinoConsultado;
    }

    public boolean isConfirmarFinalizacion() {
        return confirmarFinalizacion;
    }

    public void setConfirmarFinalizacion(boolean confirmarFinalizacion) {
        this.confirmarFinalizacion = confirmarFinalizacion;
    }

    public int getNumeroPendientes() {
        return pendientesRevision.size();
    }

    public TreeNode getRootRolsac() {
        return rootRolsac;
    }

    public void setRootRolsac(TreeNode rootRolsac) {
        this.rootRolsac = rootRolsac;
    }

    public TreeNode getRootDir3() {
        return rootDir3;
    }

    public void setRootDir3(TreeNode rootDir3) {
        this.rootDir3 = rootDir3;
    }

    public TreeNode getDatoSeleccionadoRolsac() {
        return datoSeleccionadoRolsac;
    }

    public void setDatoSeleccionadoRolsac(TreeNode datoSeleccionadoRolsac) {
        this.datoSeleccionadoRolsac = datoSeleccionadoRolsac;
    }

    public TreeNode[] getDatosSeleccionadosDir3() {
        return datosSeleccionadosDir3;
    }

    public void setDatosSeleccionadosDir3(TreeNode[] datosSeleccionadosDir3) {
        this.datosSeleccionadosDir3 = datosSeleccionadosDir3;
    }

    public Date getFechaUltimaActualizacion() {
        return fechaUltimaActualizacion;
    }

    public void setFechaUltimaActualizacion(Date fechaUltimaActualizacion) {
        this.fechaUltimaActualizacion = fechaUltimaActualizacion;
    }

    public TreeNode getArbolHistoricos() {
        return arbolHistoricos;
    }

    public void setArbolHistoricos(TreeNode arbolHistoricos) {
        this.arbolHistoricos = arbolHistoricos;
    }

    public Boolean getCargaArbol() {
        return cargaArbol;
    }

    public void setCargaArbol(Boolean cargaArbol) {
        this.cargaArbol = cargaArbol;
    }

    public Boolean getShowHistorico() {
        return showHistorico;
    }

    public void setShowHistorico(Boolean showHistorico) {
        this.showHistorico = showHistorico;
    }

}
