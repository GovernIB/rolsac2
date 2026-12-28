package es.caib.rolsac2.back.controller.maestras;


import es.caib.rolsac2.back.controller.AbstractController;
import es.caib.rolsac2.back.controller.comun.EstadoModoConsulta;
import es.caib.rolsac2.back.controller.comun.UtilsArbolTemas;
import es.caib.rolsac2.back.model.DialogResult;
import es.caib.rolsac2.back.model.RespuestaFlujo;
import es.caib.rolsac2.back.utils.UtilExport;
import es.caib.rolsac2.back.utils.UtilJSF;
import es.caib.rolsac2.back.utils.ValidacionTipoUtils;
import es.caib.rolsac2.service.facade.*;
import es.caib.rolsac2.service.model.*;
import es.caib.rolsac2.service.model.exportar.ExportarCampos;
import es.caib.rolsac2.service.model.exportar.ExportarDatos;
import es.caib.rolsac2.service.model.filtro.ProcedimientoFiltro;
import es.caib.rolsac2.service.model.types.*;
import es.caib.rolsac2.service.utils.UtilJSON;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.BooleanUtils;
import org.primefaces.PrimeFaces;
import org.primefaces.event.SelectEvent;
import org.primefaces.event.TabChangeEvent;
import org.primefaces.event.ToggleEvent;
import org.primefaces.model.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.ejb.EJB;
import javax.faces.context.FacesContext;
import javax.faces.view.ViewScoped;
import javax.inject.Inject;
import javax.inject.Named;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.io.Serializable;
import java.net.URLConnection;
import java.util.*;

@Named
@ViewScoped
public class ViewServicios extends AbstractController implements Serializable {
    private static final Logger LOG = LoggerFactory.getLogger(ViewServicios.class);

    @EJB
    ProcedimientoServiceFacade procedimientoService;

    @EJB
    UnidadAdministrativaServiceFacade uaService;

    @EJB
    private MaestrasSupServiceFacade maestrasSupService;

    @EJB
    PlatTramitElectronicaServiceFacade platTramitElectronicaServiceFacade;

    @EJB
    SystemServiceFacade systemService;

    @EJB
    private TemaServiceFacade temaServiceFacade;

    private SeccionResponsableGridDTO seccionResponsableSeleccionada;
    private ServicioGridDTO datoSeleccionado;
    private ServicioDTO servicioSeleccionado;
    private String uaRaiz;
    private ProcedimientoFiltro filtro;
    private LazyDataModel<ServicioGridDTO> lazyModel;
    private String[] canalesSeleccionados;

    private List<TipoProcedimientoDTO> listTipoProcedimiento;
    private List<TipoSilencioAdministrativoDTO> listTipoSilencio;
    private List<TipoPublicoObjetivoDTO> listTipoPublicoObjetivo;
    private List<TipoFormaInicioDTO> listTipoFormaInicio;
    private List<TipoLegitimacionDTO> listTipoLegitimacion;
    private List<TipoTramitacionDTO> listPlantillas;
    private List<PlatTramitElectronicaDTO> listPlataformas;
    private List<TipoViaDTO> listFinVias;
    private List<TemaGridDTO> temasPadre;
    private List<String> canalesSeleccionadosDetalle = new ArrayList<>();
    private Integer opcionTelematica = null;

    @Inject
    private EstadoModoConsulta estadoModoConsulta;

    //private List<Long> codigosUaDescendientesGestor;

    public LazyDataModel<ServicioGridDTO> getLazyModel() {
        return lazyModel;
    }

    /**
     * Cuando se exporta los datos
     **/
    private ExportarDatos exportarDatos;
    private String idioma;

    /**
     * Pagina detalle
     */
    private String wfProcedimiento;
    private ServicioDTO wfPublicado;
    private ServicioDTO wfModificado;
    private NormativaGridDTO normativaSeleccionada;
    private ProcedimientoDocumentoDTO documentoSeleccionado;
    private ProcedimientoDocumentoDTO documentoLOPDSeleccionado;
    private TreeNode temaSeleccionado;
    private ProcedimientoTramiteDTO tramiteSeleccionado;
    private List<TreeNode> temasTabla;
    private List<TreeNode> roots;
    private List<TemaGridDTO> temasPadreAnyadidos = new ArrayList<>();
    private Literal lopdResponsable;
    private Literal comunUA;

    // Flag para indicar si se puede descargar el fichero exportado.
    private boolean downloadReady;

    // Estado visual de expansión de filas en la tabla de servicios.
    private final Map<Long, Boolean> serviciosExpandidos = new HashMap<>();

    // Códigos del procedimiento sobre el que se va a actuar en el confirmDialog / diálogo de crear-editar.
    // Se guardan cuando se pulsa el botón de acción de una fila para no depender de datoSeleccionado,
    // que puede quedar desincronizado al no requerirse ya la selección explícita de la fila.
    private Long codigoPendiente;
    private Long codigoWFModPendiente;
    private Long codigoWFPubPendiente;
    private Boolean comunPendiente;

    public void load() {
        LOG.debug("load View Servicios");
        permisoAccesoVentana(ViewServicios.class);
        this.limpiarFiltro();
        this.serviciosExpandidos.clear();
        cargarFiltros();
        buscar();
        idioma = sessionBean.getLang();
        roots = new ArrayList<>();//construirArbol();
        comunUA = sessionBean.getEntidad().getUaComun();
        temasTabla = new ArrayList<>();
        for (TemaGridDTO tema : temasPadre) {
            temasTabla.add(new DefaultTreeNode(new TemaGridDTO(), null));
        }
    }


    String wfProcedimientoPrevio = null;

    public void cambiarProcedimientoSeleccionadoWF() {
        /** Nos guardamos el ultimo click **/
        if (wfProcedimiento != null) {
            wfProcedimientoPrevio = wfProcedimiento;
        }

        if (wfProcedimiento == null) {
            if (wfProcedimientoPrevio == null) {
                servicioSeleccionado = ServicioDTO.createInstance(this.sessionBean.getIdiomasObligatoriosList());
                return;
            } else {
                wfProcedimiento = wfProcedimientoPrevio;
            }
        }

        if (wfProcedimiento.equals("P") && wfPublicado != null) {
            servicioSeleccionado = wfPublicado;
        } else if (wfProcedimiento.equals("M") && wfModificado != null) {
            servicioSeleccionado = wfModificado;
        }

        actualizarCanalesOpciones();
    }


    public void onTabChange(TabChangeEvent event) {
        String tabId = event.getTab().getId();
        if ("tabDef".equals(tabId)) {
            servicioSeleccionado = wfPublicado;
        } else if ("tabMod".equals(tabId)) {
            servicioSeleccionado = wfModificado;
        } else {
            servicioSeleccionado = ServicioDTO.createInstance(this.sessionBean.getIdiomasObligatoriosList());
        }
        actualizarCanalesOpciones();
    }

    public void calcularServ() {
        wfPublicado = null;
        wfModificado = null;
        wfProcedimiento = "";

        if (datoSeleccionado == null) {
            servicioSeleccionado = ServicioDTO.createInstance(this.sessionBean.getIdiomasObligatoriosList());
        } else {
            if (datoSeleccionado.getCodigoWFPub() != null) {
                servicioSeleccionado = procedimientoService.findServicioById(datoSeleccionado.getCodigoWFPub());
                uaRaiz = Boolean.valueOf(this.servicioSeleccionado.getUaInstructor() != null && this.servicioSeleccionado.getUaInstructor().esRaiz()).toString();
                wfProcedimiento = "P";
                wfProcedimientoPrevio = "P";
                wfPublicado = servicioSeleccionado;
                if (datoSeleccionado.getCodigoWFMod() != null) {
                    wfModificado = procedimientoService.findServicioById(datoSeleccionado.getCodigoWFMod());
                }
            } else if (datoSeleccionado.getCodigoWFMod() != null) {
                servicioSeleccionado = procedimientoService.findServicioById(datoSeleccionado.getCodigoWFMod());
                uaRaiz = Boolean.valueOf(this.servicioSeleccionado.getUaInstructor() != null && this.servicioSeleccionado.getUaInstructor().esRaiz()).toString();
                wfProcedimiento = "M";
                wfProcedimientoPrevio = "M";
                wfModificado = servicioSeleccionado;
            } else {
                servicioSeleccionado = ServicioDTO.createInstance(this.sessionBean.getIdiomasObligatoriosList());
                uaRaiz = "";
            }

            temasTabla = new ArrayList<>();
            if (servicioSeleccionado.getCodigo() != null) {
                for (TemaGridDTO tema : temasPadre) {
                    temasTabla.add(new DefaultTreeNode(new TemaGridDTO(), null));
                }
                construirArbol();
            }

            actualizarCanalesOpciones();

        }
    }

    private void actualizarCanalesOpciones() {
        canalesSeleccionadosDetalle = new ArrayList<>();
        if (servicioSeleccionado != null && servicioSeleccionado.isTramitPresencial()) {
            canalesSeleccionadosDetalle.add("PRE");
        }
        if (servicioSeleccionado != null && servicioSeleccionado.isTramitElectronica()) {
            canalesSeleccionadosDetalle.add("TEL");
        }
        if (servicioSeleccionado != null && servicioSeleccionado.isTramitTelefonica()) {
            canalesSeleccionadosDetalle.add("TFN");
        }

        if (servicioSeleccionado.isTramitElectronica()) {
            if (servicioSeleccionado.getPlantillaSel() != null && servicioSeleccionado.getPlantillaSel().getCodigo() != null) {
                opcionTelematica = 1;
            } else if (servicioSeleccionado.getTipoTramitacion() != null && servicioSeleccionado.getTipoTramitacion().getTramiteId() != null && !servicioSeleccionado.getTipoTramitacion().getTramiteId().isEmpty()) {
                opcionTelematica = 2;
            } else if (servicioSeleccionado.getTipoTramitacion() != null) {// && data.getTipoTramitacion().getUrl() != null && data.getTipoTramitacion().getUrl().estaCompleto(sessionBean.getIdiomasObligatoriosList())) {
                opcionTelematica = 3;
            }
        }
    }

    public boolean isOpcionTelematicaPlantilla() {
        return canalesSeleccionadosDetalle.contains("TEL") && this.opcionTelematica != null && this.opcionTelematica.compareTo(1) == 0;
    }

    public boolean isOpcionTelematicaDatos() {
        return canalesSeleccionadosDetalle.contains("TEL") && this.opcionTelematica != null && this.opcionTelematica.compareTo(2) == 0;
    }

    public boolean isOpcionTelematicaUrl() {
        return canalesSeleccionadosDetalle.contains("TEL") && this.opcionTelematica != null && this.opcionTelematica.compareTo(3) == 0;
    }

    private void construirArbol() {
        roots = new ArrayList<>();
        UtilsArbolTemas.construirArbol(roots, temasPadre, temasPadreAnyadidos, servicioSeleccionado.getTemas(), temaServiceFacade);
    }


    public void filtroHijasActivasChange() {
        if (filtro.isHijasActivas() && !filtro.isTodasUnidadesOrganicas()) {
            List<Long> idsUasInstructor = uaService.listarDescendientes(sessionBean.getUnidadActiva().getCodigo());
            idsUasInstructor.add(sessionBean.getUnidadActiva().getCodigo());
            filtro.setIdUAsInstructor(idsUasInstructor);
        } else if (filtro.isTodasUnidadesOrganicas()) {
            List<Long> ids = new ArrayList<>();

            for (UnidadAdministrativaDTO ua : sessionBean.obtenerUnidadesAdministrativasUsuario()) {
                if (filtro.isHijasActivas()) {
                    List<Long> idsUa = uaService.listarDescendientes(ua.getCodigo());
                    ids.addAll(idsUa);
                }

                ids.add(ua.getCodigo());
            }
            filtro.setIdUAsInstructor(ids);
        } else {
            filtro.setIdUAsInstructor(null);
            filtro.setIdUAInstructor(sessionBean.getUnidadActiva().getCodigo());
        }
    }

    public void filtroUnidadOrganicasChange() {
        filtroHijasActivasChange();
    }

    public void limpiarFiltro() {
        filtro = new ProcedimientoFiltro();
        seccionResponsableSeleccionada = null;
        filtro.setHijasActivas(true);
        filtro.setTodasUnidadesOrganicas(true);
        filtro.setIdUAInstructor(sessionBean.getUnidadActiva().getCodigo());
        filtroHijasActivasChange();

        filtro.setIdioma(sessionBean.getLang());
        //filtro.setIdEntidad(sessionBean.getEntidad().getCodigo());
        filtro.setEsProcedimiento(Boolean.FALSE);
        filtro.setOrder("DESCENDING");
        filtro.setTipo("S");
        canalesSeleccionados = new String[0];
    }

    private void cargarFiltros() {
        filtro.setEsProcedimiento(Boolean.FALSE);
        listTipoFormaInicio = maestrasSupService.findAllTipoFormaInicio();
        listTipoSilencio = maestrasSupService.findAllTipoSilencio();
        listTipoLegitimacion = maestrasSupService.findAllTipoLegitimacion();
        listTipoProcedimiento = maestrasSupService.findAllTipoProcedimiento(sessionBean.getEntidad().getCodigo());
        listTipoPublicoObjetivo = maestrasSupService.findAllTiposPublicoObjetivo();
        listFinVias = maestrasSupService.findAllTipoVia();
        temasPadre = temaServiceFacade.getGridRoot(sessionBean.getLang(), sessionBean.getEntidad().getCodigo());
        listPlantillas = new ArrayList<>();
        listPlantillas.addAll(maestrasSupService.findPlantillasTiposTramitacion(sessionBean.getEntidad().getCodigo(), null));

        listPlataformas = platTramitElectronicaServiceFacade.findAll(sessionBean.getEntidad().getCodigo());

        Map<String, String> params = FacesContext.getCurrentInstance().getExternalContext().getRequestParameterMap();
        String paramCodigo = params.get("codigoServ");
        if (paramCodigo != null) {
            filtro.setCodigoProc(Long.valueOf(paramCodigo));
        }
    }

    public void nuevoProcedimiento() {
        abrirVentana(TypeModoAcceso.ALTA, null, null);
    }

    public void dblClickProcedimiento() {
        if (datoSeleccionado == null) {
            return;
        }

        if (estadoModoConsulta.isEscrituraRestringida()) {
            if (mostrarConsultar(datoSeleccionado)
                    || mostrarEditar(datoSeleccionado)) {
                consultarProcedimiento();
            }
            return;
        }

        if (mostrarConsultar(datoSeleccionado) && mostrarEditar(datoSeleccionado)) {
            return;
        }

        if (mostrarConsultar(datoSeleccionado)) {
            consultarProcedimiento();
        } else if (mostrarEditar(datoSeleccionado)) {
            editarProcedimiento();
        }
    }

    public void editarProcedimiento() {

        if (estadoModoConsulta.isEscrituraRestringida()) {
            consultarProcedimiento();
            return;
        }

        if (datoSeleccionado == null) {
            UtilJSF.addMessageContext(TypeNivelGravedad.INFO, getLiteral("dict.info"), getLiteral("msg.seleccioneElemento"));
        } else {
            Long idProcMod = this.datoSeleccionado.getCodigoWFMod();
            if (idProcMod == null) {
                // Guardamos los códigos para que editarProcedimientoSinPreguntar() los recupere
                // aunque datoSeleccionado se pise antes de confirmar en el diálogo.
                guardarPendiente(this.datoSeleccionado);
                PrimeFaces.current().executeScript("PF('cdDeseaCrearEditar').show();");
                return;
            }
            ServicioDTO serv = procedimientoService.findServicioById(idProcMod);

            TypeModoAcceso modo = BooleanUtils.isTrue((datoSeleccionado.getComun()) && (this.isGestor() || this.isInformador()) || ((datoSeleccionado.getEstado().equals("PV") || datoSeleccionado.getEstado().equals("PPV")) && this.isGestor())) ? TypeModoAcceso.CONSULTA : TypeModoAcceso.EDICION;
            String estados = procedimientoService.getWorkflowEstados(this.datoSeleccionado.getCodigo());
            abrirVentana(modo, serv, estados);

        }
    }

    public void editarServicioSinPreguntar() {
        // Recupera los códigos guardados al pulsar "Editar" en la fila; si no hay, cae en datoSeleccionado.
        Long codigoProc = codigoPendiente;
        Long idProcMod = codigoWFModPendiente;
        Long idProcPub = codigoWFPubPendiente;
        Boolean comun = comunPendiente;
        if (codigoProc == null && datoSeleccionado != null) {
            codigoProc = datoSeleccionado.getCodigo();
            idProcMod = datoSeleccionado.getCodigoWFMod();
            idProcPub = datoSeleccionado.getCodigoWFPub();
            comun = datoSeleccionado.getComun();
        }
        editarServicioSinPreguntar(codigoProc, idProcMod, idProcPub, comun);
    }

    /**
     * Versión con parámetros explícitos: usada desde el confirmDialog "cdDeseaCrearEditar"
     * para no depender del estado interno de datoSeleccionado.
     */
    public void editarServicioSinPreguntar(Long codigoServ, Long idProcMod, Long idProcPub, Boolean comun) {

        if (estadoModoConsulta.isEscrituraRestringida()) {
            limpiarPendiente();
            UtilJSF.addMessageContext(
                    TypeNivelGravedad.WARNING,
                    getLiteral("modoConsulta.aviso")
            );
            return;
        }
        if (codigoServ == null && idProcMod == null && idProcPub == null) {
            UtilJSF.addMessageContext(TypeNivelGravedad.INFO, getLiteral("dict.info"), getLiteral("msg.seleccioneElemento"));
            return;
        }
        boolean realizarBusqueda = false;
        if (idProcMod == null) {
            String usuario = FacesContext.getCurrentInstance().getExternalContext().getRemoteUser();
            String ruta = systemService.obtenerPropiedadConfiguracion(TypePropiedadConfiguracion.PATH_FICHEROS_EXTERNOS);
            idProcMod = procedimientoService.generarModificacion(idProcPub, usuario, sessionBean.getPerfil(), ruta);
            registrarMensaje(codigoServ, "editar");
            realizarBusqueda = true;
        }
        // Sincronizamos datoSeleccionado para el resto del ciclo (returnDialogo, refresco, etc.).
        if (datoSeleccionado != null && codigoServ != null && codigoServ.equals(datoSeleccionado.getCodigo())) {
            datoSeleccionado.setCodigoWFMod(idProcMod);
        }
        ServicioDTO serv = procedimientoService.findServicioById(idProcMod);

        TypeModoAcceso modo = BooleanUtils.isTrue(comun) && (this.isGestor() || this.isInformador())
                ? TypeModoAcceso.CONSULTA : TypeModoAcceso.EDICION;
        String estados = codigoServ != null ? procedimientoService.getWorkflowEstados(codigoServ) : null;
        abrirVentana(modo, serv, estados);
        if (realizarBusqueda) {
            this.buscar();
        }
        limpiarPendiente();
    }


    public void consultarProcedimiento() {
        if (datoSeleccionado != null) {
            Long idProc = datoSeleccionado.getCodigoWFPub();
            //procedimientoService.getCodigoByWF(datoSeleccionado.getCodigo(), TypeProcedimientoWorkflow.PUBLICADO.getValor());
            if (idProc == null) {
                idProc = datoSeleccionado.getCodigoWFMod();
            }
            if (idProc == null) {
                // Mensaje --> No tiene publicado el dato
                UtilJSF.addMessageContext(TypeNivelGravedad.INFO, getLiteral("viewServicios.error.procNoPublicado"), getLiteral("msg.seleccioneElemento"));
            } else {
                ServicioDTO serv = procedimientoService.findServicioById(idProc);
                String estados = procedimientoService.getWorkflowEstados(this.datoSeleccionado.getCodigo());
                abrirVentana(TypeModoAcceso.CONSULTA, serv, estados);
            }
        }
    }

    public void borrarServicio() {
        // Prioriza los códigos guardados al pulsar el botón de acción de la fila.
        Long codigoSer = codigoPendiente;
        Long idSerMod = codigoWFModPendiente;
        Long idSerPub = codigoWFPubPendiente;
        if (codigoSer == null && datoSeleccionado != null) {
            codigoSer = datoSeleccionado.getCodigo();
            idSerMod = datoSeleccionado.getCodigoWFMod();
            idSerPub = datoSeleccionado.getCodigoWFPub();
        }
        borrarServicio(codigoSer, idSerMod, idSerPub);
    }

    /**
     * Versión con parámetros explícitos: usada desde el confirmDialog para no depender
     * del estado interno de datoSeleccionado.
     */
    public void borrarServicio(Long codigoSer, Long idSerMod, Long idSerPub) {
        if (codigoSer == null && idSerMod == null && idSerPub == null) {
            UtilJSF.addMessageContext(TypeNivelGravedad.INFO, getLiteral("msg.seleccioneElemento"));
            return;
        }
        if (idSerMod != null) {
            if (codigoSer != null) {
                registrarMensaje(codigoSer, "borrar");
            }
            procedimientoService.deleteWF(idSerMod,
                        FacesContext.getCurrentInstance().getExternalContext().getRemoteUser(), sessionBean.getPerfil());
            if (datoSeleccionado != null && codigoSer != null && codigoSer.equals(datoSeleccionado.getCodigo())) {
                this.datoSeleccionado.setCodigoWFMod(null);
            }
            ServicioGridDTO serv = this.datoSeleccionado;
            this.buscar();
            this.seleccionarPorId(serv);
        } else if (idSerPub != null) {
            UtilJSF.addMessageContext(TypeNivelGravedad.INFO, getLiteral("viewServicios.error.borrarPublicado"));
        } else {
            UtilJSF.addMessageContext(TypeNivelGravedad.INFO, getLiteral("msg.seleccioneElemento") + ".");
        }
        limpiarPendiente();
    }


    public void editarServicio(ServicioGridDTO servicio) {
        this.datoSeleccionado = servicio;
        editarProcedimiento();
    }

    public void consultarServicio(ServicioGridDTO servicio) {
        this.datoSeleccionado = servicio;
        consultarProcedimiento();
    }

    public void consultarBorrador(ServicioGridDTO servicio) {
        this.datoSeleccionado = servicio;
        if (this.datoSeleccionado == null) {
            return;
        }

        Long idProcMod = this.datoSeleccionado.getCodigoWFMod();
        if (idProcMod == null) {
            consultarProcedimiento();
            return;
        }

        ServicioDTO serv = procedimientoService.findServicioById(idProcMod);
        String estados = procedimientoService.getWorkflowEstados(this.datoSeleccionado.getCodigo());
        abrirVentana(TypeModoAcceso.CONSULTA, serv, estados);
    }

    public void borrarServicio(ServicioGridDTO servicio) {
        this.datoSeleccionado = servicio;
        guardarPendiente(servicio);
        PrimeFaces.current().executeScript("PF('confirmBorrar').show();");
    }

    public void clonarServicio(ServicioGridDTO servicio) {
        this.datoSeleccionado = servicio;
        clonarServicio();
    }

    public ServicioDTO getBorrador(ServicioGridDTO servicio) {
        if (servicio == null) {
            return null;
        }
        Long idMod = servicio.getCodigoWFMod();
        if (idMod == null) {
            return null;
        }
        try {
            return procedimientoService.findServicioById(idMod);
        } catch (Exception e) {
            LOG.error("Error obteniendo borrador de procedimiento: " + idMod, e);
            return null;
        }
    }

    public void borrarProcedimentoMod() {
        if (datoSeleccionado == null) {
            UtilJSF.addMessageContext(TypeNivelGravedad.INFO, getLiteral("msg.seleccioneElemento"));// UtilJSF.getLiteral("info.borrado.ok"));
        } else {
            Long idProcMod = datoSeleccionado.getCodigoWFMod();
            if (idProcMod == null) {
                UtilJSF.addMessageContext(TypeNivelGravedad.INFO, getLiteral("msg.seleccioneElemento") + " Modificacion");
            } else {
                registrarMensaje(datoSeleccionado.getCodigo(), "borrar");
                procedimientoService.deleteWF(idProcMod,
                        FacesContext.getCurrentInstance().getExternalContext().getRemoteUser(), sessionBean.getPerfil());
                ServicioGridDTO proc = this.datoSeleccionado;
                this.buscar();
                this.seleccionarPorId(proc);
                serviciosExpandidos.remove(proc.getCodigo());
            }
        }
    }


    public void borrarProcedimentoPub() {
        if (datoSeleccionado == null) {
            UtilJSF.addMessageContext(TypeNivelGravedad.INFO, getLiteral("msg.seleccioneElemento"));// UtilJSF.getLiteral("info.borrado.ok"));
        } else {
            Long idProcPub = datoSeleccionado.getCodigoWFPub();
            if (idProcPub == null) {
                UtilJSF.addMessageContext(TypeNivelGravedad.INFO, getLiteral("msg.seleccioneElemento") + " Modificacion");
            } else {
                procedimientoService.deleteWF(idProcPub);
                ServicioGridDTO proc = this.datoSeleccionado;
                this.buscar();
                this.seleccionarPorId(proc);
            }
        }
    }

    private void registrarMensaje(Long codigoProcedimiento, String accion) {
        String mensajesJson = procedimientoService.getMensajesByCodigo(codigoProcedimiento);
        List<Mensaje> mensajes = mensajesJson == null || mensajesJson.isEmpty()
                ? new ArrayList<>() : (List<Mensaje>) UtilJSON.getMensaje(mensajesJson);

        Mensaje mensaje = new Mensaje();
        boolean esAdministradorContenido = isAdministradorContenidos();
        mensaje.setFechaReal(new Date());
        mensaje.setUsuario(FacesContext.getCurrentInstance().getExternalContext().getRemoteUser());
        if ("editar".equals(accion)) {
            mensaje.setMensaje(getLiteral("dialogProcedimientoFlujo.mensajeAutomatico.publicado.publicadoModificacion"));
        } else if ("borrar".equals(accion)) {
            mensaje.setMensaje(getLiteral("dialogProcedimientoFlujo.mensajeAutomatico.borradorDescartado"));
        } else {
            mensaje.setMensaje(null);
        }
        mensaje.setAdmContenido(esAdministradorContenido);
        mensaje.setPendienteMensajesGestor(esAdministradorContenido);
        mensaje.setPendienteMensajesSupervisor(!esAdministradorContenido);
        mensajes.add(0, mensaje);

        ValidacionTipoUtils.normalizarMensajes(mensajes);
        boolean pendienteSupervisor = mensajes.stream().anyMatch(Mensaje::isPendienteMensajesSupervisor);
        boolean pendienteGestor = mensajes.stream().anyMatch(Mensaje::isPendienteMensajesGestor);
        procedimientoService.actualizarMensajes(codigoProcedimiento, UtilJSON.toJSON(mensajes), pendienteSupervisor, pendienteGestor);
    }


    /**
     * Imprime el listado de normativas.
     */
    public void exportar() {
        final Map<String, String> params = new HashMap<>();
        params.put(TypeParametroVentana.TIPO.toString(), "SERV");
        UtilJSF.anyadirMochila("exportar", exportarDatos);
        UtilJSF.openDialog("dialogExportar", TypeModoAcceso.ALTA, params, true, 800, 700);
    }


    /**
     * Devuelve el resultado del dialogo de traspaso.
     *
     * @param event
     */
    public void returnDialogoExportar(final SelectEvent event) {
        final DialogResult respuesta = (DialogResult) event.getObject();
        if (!respuesta.isCanceled()) {
            exportarDatos = (ExportarDatos) respuesta.getResult();
            this.downloadReady = true;
        } else {
            this.downloadReady = false;
        }
    }

    /**
     * Devuelve el fichero
     */
    public StreamedContent getFile() {

        ExportarDatos exportarDatos = this.exportarDatos.clone();

        List<ExportarCampos> campos = new ArrayList<>();
        // Eliminamos los campos no seleccionados
        for (ExportarCampos campo : exportarDatos.getCampos()) {
            if (campo.isSeleccionado()) {
                campos.add(campo);
            }
        }
        exportarDatos.setCampos(campos);
        List<ProcedimientoCompletoDTO> procedimientos = procedimientoService.findExportByFiltro(filtro, exportarDatos);

        Map<String, String> literalesWF = new HashMap<>();
        literalesWF.put("1", getLiteral("dict.wf.1"));
        literalesWF.put("0", getLiteral("dict.wf.0"));

        Map<String, String> literalesEstado = new HashMap<>();
        literalesEstado.put("M", getLiteral("TypeProcedimientoEstado.M"));
        literalesEstado.put("T", getLiteral("TypeProcedimientoEstado.T"));
        literalesEstado.put("PT", getLiteral("TypeProcedimientoEstado.PT"));
        literalesEstado.put("PV", getLiteral("TypeProcedimientoEstado.PV"));
        literalesEstado.put("P", getLiteral("TypeProcedimientoEstado.P"));
        literalesEstado.put("PPV", getLiteral("TypeProcedimientoEstado.PPV"));
        literalesEstado.put("PM", getLiteral("TypeProcedimientoEstado.PM"));
        literalesEstado.put("TPV", getLiteral("TypeProcedimientoEstado.TPV"));
        literalesEstado.put("TM", getLiteral("TypeProcedimientoEstado.TM"));

        Map<String, String> literalesEstadoSIA = new HashMap<>();
        literalesEstadoSIA.put("A", getLiteral("dialogProcedimiento.estadoSIA.A"));
        literalesEstadoSIA.put("B", getLiteral("dialogProcedimiento.estadoSIA.B"));

        String[][] datos = UtilExport.getValoresServsCompletos(procedimientos, exportarDatos, this.getIdioma(), literalesWF, literalesEstado, literalesEstadoSIA, uaService);
        String[] cabecera = UtilExport.getCabecera(exportarDatos);
        return UtilExport.generarStreamedContent("Servei", cabecera, datos, exportarDatos);
    }

    private void seleccionarPorId(ServicioGridDTO idProcSeleccionado) {
        if (idProcSeleccionado == null || this.lazyModel == null) {
            return;
        }

        this.datoSeleccionado = idProcSeleccionado;
    }

    public void clonarServicio() {
        if (datoSeleccionado == null) {
            UtilJSF.addMessageContext(TypeNivelGravedad.INFO, getLiteral("dict.info"), getLiteral("msg.seleccioneElemento"));
        } else {
            final Map<String, String> params = new HashMap<>();
            params.put(TypeParametroVentana.ID.toString(), datoSeleccionado.getCodigo().toString());
            params.put(TypeParametroVentana.TIPO.toString(), "S");
            UtilJSF.openDialog("dialogClonar", TypeModoAcceso.ALTA, params, true, 500, 340);
        }
    }

    public void returnDialogoClonar(final SelectEvent event) {

        final DialogResult respuesta = (DialogResult) event.getObject();

        // Verificamos si se ha modificado
        if (!respuesta.isCanceled()) {
            //ServicioDTO serv = procedimientoService.findServicioById((Long) respuesta.getResult());
            this.buscar();
            filtro.setPaginaFirst(0); //La pongo al principio donde saldra
            ProcedimientoFiltro filtroClonado = filtro.clone();
            filtroClonado.setCodigoWF((Long) respuesta.getResult());
            Pagina<ServicioGridDTO> pagina = procedimientoService.findServiciosByFiltro(filtroClonado);
            if (pagina != null && pagina.getItems() != null && !pagina.getItems().isEmpty()) {
                this.seleccionarPorId(pagina.getItems().get(0));
            }
            //abrirVentana(TypeModoAcceso.EDICION, serv);
        }
    }

    private void abrirVentana(TypeModoAcceso modoAcceso, ServicioDTO serv, String estado) {
        // Muestra dialogo
        final Map<String, String> params = new HashMap<>();
        if (estado != null && !estado.isEmpty()) {
            params.put(TypeParametroVentana.ESTADO_PROCEDIMIENTO.toString(), estado);
        }
        if (serv != null) {
            UtilJSF.anyadirMochila("SERV", serv);
        }
        Integer ancho = 1190;
        /** Anyadimos también los tipos. **/
        UtilJSF.anyadirMochila("listTipoFormaInicio", listTipoFormaInicio);
        UtilJSF.anyadirMochila("listTipoSilencio", listTipoSilencio);
        UtilJSF.anyadirMochila("listTipoLegitimacion", listTipoLegitimacion);
        UtilJSF.anyadirMochila("listTipoProcedimiento", listTipoProcedimiento);
        UtilJSF.anyadirMochila("listFinVias", listFinVias);
        UtilJSF.anyadirMochila("temasPadre", temasPadre);
        UtilJSF.openDialog("dialogServicio", modoAcceso, params, true, ancho, 743);
    }

    /**
     * Devuelve el fichero
     */
    public StreamedContent getFileOld() {

        List<ProcedimientoBaseDTO> servicios = new ArrayList<>(); // procedimientoService.findExportByFiltro(filtro, this.exportarDatos);

        StringBuilder sb = new StringBuilder();

        if (this.exportarDatos.getFormato().equals(TypeExportarFormato.CSV)) {
            //Si exportamos en formato CSV, añadimos la cabecera
            for (ExportarCampos exp : this.exportarDatos.getCampos()) {
                sb.append(exp.getNombreCampo() + ";");
            }

            //Salto de linea
            sb.append(System.lineSeparator());
        }

        String filename = "datos.txt";
        if (this.exportarDatos.getFormato().equals(TypeExportarFormato.CSV)) {
            filename = "servicios.csv";
        } else if (this.exportarDatos.getFormato().equals(TypeExportarFormato.TXT)) {
            filename = "servicios.txt";
        }
        for (ProcedimientoBaseDTO dato : servicios) {
            ServicioDTO servicioDTO = (ServicioDTO) dato;
            if (this.exportarDatos.getFormato().equals(TypeExportarFormato.TXT)) {
                sb.append("SERVICIO: " + servicioDTO.getCodigo() + System.lineSeparator());
            }

            for (ExportarCampos exp : this.exportarDatos.getCampos()) {
                if (!exp.isSeleccionado()) {
                    continue;
                }

                if (this.exportarDatos.getFormato().equals(TypeExportarFormato.TXT)) {
                    sb.append("\t" + getLiteral(exp.getLiteral()) + ": ");
                }

                switch (exp.getCampo()) {
                    case "codigo":
                        sb.append(UtilExport.getValor(servicioDTO.getCodigo(), this.getIdioma()));
                        break;
                    case "codigoSIA":
                        sb.append(UtilExport.getValor(servicioDTO.getCodigoSIA(), this.getIdioma()));
                        break;
                    case "estadoSIA":
                        sb.append(UtilExport.getValor(servicioDTO.getEstadoSIA(), this.getIdioma()));
                        break;
                    case "fechaSIA":
                        sb.append(UtilExport.getValor(servicioDTO.getFechaSIA(), this.getIdioma()));
                        break;
                    case "estado":
                        sb.append(UtilExport.getValor(servicioDTO.getEstado(), this.getIdioma()));
                        break;
                    case "visibilidad":
                        sb.append(UtilExport.getValor(servicioDTO.esVisible(), this.getIdioma()));
                        break;
                    /*case "pendienteValidar":
                        sb.append(UtilExport.getValor(servicioDTO.isPendienteIndexar(), this.getIdioma()));
                        break;*/
                    case "nombreCat":
                        sb.append(UtilExport.getValor(servicioDTO.getNombreProcedimientoWorkFlow(), Constantes.IDIOMA_CATALAN));
                        break;
                    case "nombreEsp":
                        sb.append(UtilExport.getValor(servicioDTO.getNombreProcedimientoWorkFlow(), Constantes.IDIOMA_ESPANYOL));
                        break;
                    case "objetoCat":
                        sb.append(UtilExport.getValor(servicioDTO.getObjeto(), Constantes.IDIOMA_CATALAN));
                        break;
                    case "objetoEsp":
                        sb.append(UtilExport.getValor(servicioDTO.getObjeto(), Constantes.IDIOMA_ESPANYOL));
                        break;
                    case "publicoObjetivo":
                        if (servicioDTO.getPublicosObjetivo() == null || servicioDTO.getPublicosObjetivo().isEmpty()) {
                            sb.append("");
                        } else {
                            String publicoObjetivo = "";
                            for (TipoPublicoObjetivoEntidadGridDTO tipoPublicoObjetivoDTO : servicioDTO.getPublicosObjetivo()) {
                                if (tipoPublicoObjetivoDTO.getDescripcion().getTraduccion(this.getIdioma()) == null) {
                                    publicoObjetivo += tipoPublicoObjetivoDTO.getDescripcion().getTraduccion() + ", ";
                                } else {
                                    publicoObjetivo += tipoPublicoObjetivoDTO.getDescripcion().getTraduccion(this.getIdioma()) + ", ";
                                }
                            }
                            sb.append(UtilExport.getValor(publicoObjetivo, this.getIdioma()));
                        }
                        break;
                    case "unidadAdministrativaInstructora":
                        sb.append(UtilExport.getValor(servicioDTO.getUaInstructor(), this.getIdioma()));
                        break;
                    case "unidadAdministrativaResponsable":
                        sb.append(UtilExport.getValor(servicioDTO.getUaResponsableLiteral(), this.getIdioma()));
                        break;
                    case "unidadAdministrativaCompetente":
                        sb.append(UtilExport.getValor(servicioDTO.getUaCompetente(), this.getIdioma()));
                        break;
                    case "responsable":
                        sb.append(UtilExport.getValor(servicioDTO.getResponsable(), this.getIdioma()));
                        break;
                    case "unidadAdministrativaResolutoria":
                        sb.append(UtilExport.getValor(servicioDTO.getUaCompetente(), this.getIdioma()));
                        break;
                    case "numeroNormas":
                        sb.append(UtilExport.getValor(servicioDTO.getNormativas() == null ? 0 : servicioDTO.getNormativas().size(), this.getIdioma()));
                        break;
                    case "fechaActualizacion":
                        sb.append(UtilExport.getValor(servicioDTO.getFechaActualizacion(), this.getIdioma()));
                        break;
                    case "usuarioUltimaActualizacion":
                        sb.append(UtilExport.getValor(servicioDTO.getUsuarioAuditoria(), this.getIdioma()));
                        break;
                    case "comun":
                        sb.append(UtilExport.getValor(servicioDTO.esComun(), this.getIdioma()));
                        break;
                    case "presencial":
                        sb.append(UtilExport.getValor(servicioDTO.isTramitPresencial(), this.getIdioma()));
                        break;
                    case "telematico":
                        sb.append(UtilExport.getValor(servicioDTO.isTramitElectronica(), this.getIdioma()));
                        break;
                    case "telefonico":
                        sb.append(UtilExport.getValor(servicioDTO.isTramitTelefonica(), this.getIdioma()));
                        break;
                    default:
                        break;
                }

                if (this.exportarDatos.getFormato().equals(TypeExportarFormato.CSV)) {
                    sb.append(";");
                }
                if (this.exportarDatos.getFormato().equals(TypeExportarFormato.TXT)) {
                    sb.append(System.lineSeparator());
                }
            }
            sb.append(System.lineSeparator());
        }


        String mimeType = URLConnection.guessContentTypeFromName(filename);
        InputStream fis = new ByteArrayInputStream(sb.toString().getBytes());
        StreamedContent file = DefaultStreamedContent.builder().name(filename).contentType(mimeType).stream(() -> fis).build();
        return file;
    }


    public void cambiarUAbuscarEvt(UnidadAdministrativaDTO ua) {
        sessionBean.cambiarUnidadAdministrativa(ua);
        buscarEvt();
    }

    /**
     * El buscar desde el evento de seleccionar una UA.
     */
    public void buscarEvt() {
        if (filtro.isTodasUnidadesOrganicas()) {
            filtroUnidadOrganicasChange();
        } else if (filtro.isHijasActivas()) {
            filtroHijasActivasChange();
        }
        if (filtro.getIdUAInstructor() == null || filtro.getIdUAInstructor().compareTo(sessionBean.getUnidadActiva().getCodigo()) != 0) {
            /*if (this.isGestor()) {
                codigosUaDescendientesGestor = uaService.listarDescendientes(sessionBean.getUnidadActiva().getCodigo());
                filtro.setIdUAInstructorOComun(codigosUaDescendientesGestor);
            } else if (this.isInformador()) {
                filtro.setIdUAInstructorOComun(Arrays.asList(sessionBean.getUnidadActiva().getCodigo()));
            } else {
                filtro.setIdUAInstructor(sessionBean.getUnidadActiva() != null ? sessionBean.getUnidadActiva().getCodigo() : null);
            }*/
            filtro.setIdUAInstructor(sessionBean.getUnidadActiva() != null ? sessionBean.getUnidadActiva().getCodigo() : null);
            buscar();
        }
    }

    public void buscar() {
        filtro.setPaginaFirst(0);
        lazyModel = new LazyDataModel<>() {
            private static final long serialVersionUID = 1L;

            @Override
            public String getRowKey(ServicioGridDTO objeto) {
                return objeto.getCodigo().toString();
            }

            @Override
            public ServicioGridDTO getRowData(String rowKey) {
                if (getWrappedData() != null) {
                    for (ServicioGridDTO proc : (List<ServicioGridDTO>) getWrappedData()) {
                        if (proc.getCodigo().toString().equals(rowKey)) return proc;
                    }
                }

                return null;
            }


            public int count(Map<String, FilterMeta> filterBy) {
                return getRowCount();
            }

            @Override
            public List<ServicioGridDTO> load(int first, int pageSize, Map<String, SortMeta> sortBy, Map<String, FilterMeta> filterBy) {
                try {
                    filtro.setPaginaFirst(first);
                    filtro.setPaginaTamanyo(pageSize);
                    if (sortBy != null && !sortBy.isEmpty()) {
                        SortMeta sortMeta = sortBy.values().iterator().next();
                        SortOrder sortOrder = sortMeta.getOrder();
                        if (sortOrder != null) {
                            filtro.setAscendente(sortOrder.equals(SortOrder.ASCENDING));
                        }
                        filtro.setOrderBy(sortMeta.getField());
                    }
                    if (filtro.isHijasActivas() && (CollectionUtils.size(filtro.getIdUAsHijas()) > 1000)) {
                        List<Long> unidadesHijasAux = new ArrayList<>(filtro.getIdUAsHijas());
                        filtro.setIdUAsInstructor(unidadesHijasAux.subList(0, 999));
                        filtro.setIdsUAsHijasAux(unidadesHijasAux.subList(1000, unidadesHijasAux.size() - 1));
                    }
                    if (canalesSeleccionados != null && canalesSeleccionados.length > 0) {
                        filtro.setCanales(Arrays.asList(canalesSeleccionados));
                    }
                    Pagina<ServicioGridDTO> pagina = procedimientoService.findServiciosByFiltro(filtro);

                    setRowCount((int) pagina.getTotal());
                    return pagina.getItems();
                } catch (Exception e) {
                    LOG.error("Error llamando", e);
                    Pagina<ServicioGridDTO> pagina = new Pagina(new ArrayList(), 0);
                    setRowCount((int) pagina.getTotal());
                    return pagina.getItems();
                }
            }
        };
    }

    public void returnDialogo(final SelectEvent event) {
        final DialogResult respuesta = (DialogResult) event.getObject();

        // Verificamos si se ha modificado
        if (respuesta != null && !respuesta.isCanceled() && !TypeModoAcceso.CONSULTA.equals(respuesta.getModoAcceso())) {
            ServicioGridDTO proc = null;
            String recordamos = null;
            try {
                if (respuesta.getResult() != null && respuesta.getResult() instanceof ServicioDTO) {
                    ServicioDTO servActualizado = (ServicioDTO) respuesta.getResult();
                    wfProcedimiento = procedimientoService.getWorkflowEstados(servActualizado.getCodigo());

                    ProcedimientoFiltro filtroX = new ProcedimientoFiltro();
                    filtroX.setCodigo(servActualizado.getCodigo());
                    Pagina<ServicioGridDTO> datos = procedimientoService.findServiciosByFiltro(filtroX);
                    if (datos != null && datos.getItems() != null && !datos.getItems().isEmpty()) {
                        for (ServicioGridDTO servicioGridDTO : datos.getItems()) {
                            if (servicioGridDTO.getCodigo().equals(servActualizado.getCodigo())) {
                                this.datoSeleccionado = servicioGridDTO;
                                break;
                            }
                        }
                    }
                }
                proc = this.datoSeleccionado;
                recordamos = wfProcedimiento;

                calcularServ();
                this.buscar();
                this.seleccionarPorId(proc);
                if (recordamos != null) {
                    wfProcedimiento = recordamos;
                    cambiarProcedimientoSeleccionadoWF();
                }
            } catch (Exception e) {
                LOG.error("Error al refrescar la lista de servicios", e);
                if (recordamos != null) {
                    LOG.error("Recordamos : " + recordamos);
                }
                if (proc != null) {
                    LOG.error("SERV : " + proc);
                }
                if (proc != null) {
                    LOG.error("SERV : " + proc);
                }
            }
        }
    }

    public void seleccionarMaterias() {
        UtilJSF.anyadirMochila("materiasSeleccionadas", filtro.getMaterias());
        UtilJSF.openDialog("tipo/dialogSeleccionMateriaSIA", TypeModoAcceso.EDICION, new HashMap<>(), true, 1040, 460);
    }

    public void seleccionarUaInstructor() {
        if (filtro.getUaInstructorCodigo() != null) {
            UnidadAdministrativaDTO uaInstructor = uaService.findUASimpleByID(filtro.getUaInstructorCodigo(), sessionBean.getLang(), null);
            if (uaInstructor != null) {
                UtilJSF.anyadirMochila("ua", uaInstructor);
            }
        }
        UtilJSF.openDialog("/comun/dialogSeleccionarUA", TypeModoAcceso.EDICION, new HashMap<>(), true, 1040, 750);
    }

    public void seleccionarNormativas() {
        UtilJSF.anyadirMochila("normativasSeleccionadas", filtro.getNormativas());
        UtilJSF.openDialog("tipo/dialogSeleccionNormativa", TypeModoAcceso.EDICION, new HashMap<>(), true, 1200, 750);
    }

    public void seleccionarPubObjetivos() {
        UtilJSF.anyadirMochila("tipoPubObjEntSeleccionadas", filtro.getPublicoObjetivos());
        final Map<String, String> params = new HashMap<>();
        params.put("tipoElemento", "servicio");
        UtilJSF.openDialog("dialogSeleccionTipoPublicoObjetivoEntidad", TypeModoAcceso.EDICION, params, true, 1040, 460);
    }

    public void seleccionarTemas() {
        final Map<String, String> params = new HashMap<>();
        params.put("filtrado", "true");
        UtilJSF.anyadirMochila("temas", filtro.getTemas());
        UtilJSF.openDialog("/comun/dialogSeleccionarTemaMultiple", TypeModoAcceso.EDICION, params, true, 1040, 500);
    }

    public void returnDialogMateria(final SelectEvent event) {
        final DialogResult respuesta = (DialogResult) event.getObject();
        if (!respuesta.isCanceled()) {
            List<TipoMateriaSIAGridDTO> materiasSeleccionadas = (List<TipoMateriaSIAGridDTO>) respuesta.getResult();
            if (materiasSeleccionadas == null) {
                filtro.setMaterias(new ArrayList<>());
            } else {
                if (filtro.getMaterias() == null) {
                    filtro.setMaterias(new ArrayList<>());
                }
                filtro.setMaterias(new ArrayList<>());
                filtro.getMaterias().addAll(materiasSeleccionadas);
            }
        }
    }

    public void returnDialogUaInstructor(final SelectEvent event) {
        final DialogResult respuesta = (DialogResult) event.getObject();
        if (!respuesta.isCanceled()) {
            UnidadAdministrativaDTO uaInstructor = (UnidadAdministrativaDTO) respuesta.getResult();
            if (uaInstructor == null) {
                if (sessionBean.getUnidadActiva() != null) {
                    filtro.setIdUAInstructor(sessionBean.getUnidadActiva().getCodigo());
                } else {
                    filtro.setIdUAInstructor(null);
                }
                filtro.setUaInstructorNombre(null);
            } else {
                filtro.setIdUAInstructor(uaInstructor.getCodigo());
                if (uaInstructor.getNombre() != null) {
                    filtro.setUaInstructorNombre(uaInstructor.getNombre().getTraduccionConValor(sessionBean.getLang()));
                } else {
                    filtro.setUaInstructorNombre(null);
                }
            }
        }
    }

    public void abrirMensajes(Long codigo) {
        final Map<String, String> params = new HashMap<>();
        String mensajes = procedimientoService.getMensajesByCodigo(codigo);
        UtilJSF.anyadirMochila("mensajes", mensajes);
        UtilJSF.anyadirMochila("tipo", "S");
        params.put("SOLO_MENSAJES", "S");
        params.put("ID", codigo.toString());
        //params.put("ESTADO", data.getEstado().toString());
        UtilJSF.openDialog("dialogProcedimientoFlujo", TypeModoAcceso.EDICION, params, true, 830, 500);
    }

    public void returnDialogMensajes(final SelectEvent event) {
        final DialogResult respuesta = (DialogResult) event.getObject();
        if (!respuesta.isCanceled()) {
            RespuestaFlujo respuestaFlujo = (RespuestaFlujo) respuesta.getResult();
            procedimientoService.actualizarMensajes(Long.valueOf(respuestaFlujo.getCodigoProcedimiento()), respuestaFlujo.getMensajes(), respuestaFlujo.isPendienteMensajesSupervisor(), respuestaFlujo.isPendienteMensajesGestor());
            procedimientoService.actualizarMensajes(Long.valueOf(respuestaFlujo.getCodigoProcedimiento()), respuestaFlujo.getMensajes(), respuestaFlujo.isPendienteMensajesSupervisor(), respuestaFlujo.isPendienteMensajesGestor());
        }
    }


    public void returnDialogNormativa(final SelectEvent event) {
        final DialogResult respuesta = (DialogResult) event.getObject();
        if (!respuesta.isCanceled()) {
            List<NormativaGridDTO> normativaG = (List<NormativaGridDTO>) respuesta.getResult();

            if (normativaG == null) {
                filtro.setNormativas(new ArrayList<>());
            } else {
                if (filtro.getNormativas() == null) {
                    filtro.setNormativas(new ArrayList<>());
                }
                filtro.setNormativas(new ArrayList<>());
                filtro.getNormativas().addAll(normativaG);
            }
        }
    }

    public void returnDialogPubObjEnt(final SelectEvent event) {
        final DialogResult respuesta = (DialogResult) event.getObject();
        if (!respuesta.isCanceled()) {
            List<TipoPublicoObjetivoEntidadGridDTO> tipPubObjEntSeleccionadas = (List<TipoPublicoObjetivoEntidadGridDTO>) respuesta.getResult();
            if (tipPubObjEntSeleccionadas == null) {
                filtro.setPublicoObjetivos(new ArrayList<>());
            } else {
                if (filtro.getPublicoObjetivos() == null) {
                    filtro.setPublicoObjetivos(new ArrayList<>());
                }
                filtro.setPublicoObjetivos(new ArrayList<>());
                filtro.getPublicoObjetivos().addAll(tipPubObjEntSeleccionadas);
            }
        }
    }

    public void returnDialogTema(final SelectEvent event) {
        final DialogResult respuesta = (DialogResult) event.getObject();
        if (!respuesta.isCanceled()) {
            List<TemaGridDTO> temas = (List<TemaGridDTO>) respuesta.getResult();

            if (temas == null) {
                filtro.setTemas(new ArrayList<>());
            } else {
                if (filtro.getTemas() == null) {
                    filtro.setTemas(new ArrayList<>());
                }
                filtro.setTemas(new ArrayList<>());
                filtro.getTemas().addAll(temas);
            }
        }
    }

    public void consultarNormativa() {
        if (normativaSeleccionada == null) {
            UtilJSF.addMessageContext(TypeNivelGravedad.INFO, getLiteral("msg.seleccioneElemento"));
        } else {
            final Map<String, String> params = new HashMap<>();
            params.put("ID", normativaSeleccionada.getCodigo().toString());
            UtilJSF.openDialog("dialogNormativa", TypeModoAcceso.CONSULTA, params, true, (Integer.parseInt(sessionBean.getScreenWidth()) - 200), (Integer.parseInt(sessionBean.getScreenHeight()) - 150));
        }
    }

    public void consultarDocumento() {
        if (documentoSeleccionado == null) {
            UtilJSF.addMessageContext(TypeNivelGravedad.INFO, getLiteral("msg.seleccioneElemento"));
        } else {
            final Map<String, String> params = new HashMap<>();
            params.put(TypeParametroVentana.ID.toString(), servicioSeleccionado.getCodigo() == null ? "" : servicioSeleccionado.getCodigoWF().toString());
            UtilJSF.anyadirMochila("documento", this.documentoSeleccionado.clone());
            params.put(TypeParametroVentana.TIPO.toString(), "PROC_DOC");
            UtilJSF.openDialog("dialogDocumentoProcedimiento", TypeModoAcceso.CONSULTA, params, true, 800, 380);
        }
    }

    public void consultarDocumentoLOPD() {
        if (documentoLOPDSeleccionado == null) {
            UtilJSF.addMessageContext(TypeNivelGravedad.INFO, getLiteral("msg.seleccioneElemento"));
        } else {
            final Map<String, String> params = new HashMap<>();
            params.put("ID", servicioSeleccionado.getCodigo() == null ? "" : servicioSeleccionado.getCodigo().toString());
            UtilJSF.anyadirMochila("documento", this.documentoLOPDSeleccionado.clone());
            params.put(TypeParametroVentana.TIPO.toString(), "PROC_DOC");
            UtilJSF.openDialog("dialogDocumentoProcedimientoLOPD", TypeModoAcceso.CONSULTA, params, true, 800, 350);
        }
    }

    public void setFiltro(ProcedimientoFiltro filtro) {
        this.filtro = filtro;
    }

    public ProcedimientoFiltro getFiltro() {
        return filtro;
    }

    public void setDatoSeleccionado(ServicioGridDTO dato) {
        this.datoSeleccionado = dato;
    }

    public ServicioGridDTO getDatoSeleccionado() {
        return datoSeleccionado;
    }

    public List<TipoProcedimientoDTO> getListTipoProcedimiento() {
        return listTipoProcedimiento;
    }

    public void setListTipoProcedimiento(List<TipoProcedimientoDTO> listTipoProcedimiento) {
        this.listTipoProcedimiento = listTipoProcedimiento;
    }

    public List<TipoSilencioAdministrativoDTO> getListTipoSilencio() {
        return listTipoSilencio;
    }

    public void setListTipoSilencio(List<TipoSilencioAdministrativoDTO> listTipoSilencio) {
        this.listTipoSilencio = listTipoSilencio;
    }

    public List<TipoPublicoObjetivoDTO> getListTipoPublicoObjetivo() {
        return listTipoPublicoObjetivo;
    }

    public void setListTipoPublicoObjetivo(List<TipoPublicoObjetivoDTO> listTipoPublicoObjetivo) {
        this.listTipoPublicoObjetivo = listTipoPublicoObjetivo;
    }

    public List<TipoFormaInicioDTO> getListTipoFormaInicio() {
        return listTipoFormaInicio;
    }

    public void setListTipoFormaInicio(List<TipoFormaInicioDTO> listTipoFormaInicio) {
        this.listTipoFormaInicio = listTipoFormaInicio;
    }

    public List<TipoLegitimacionDTO> getListTipoLegitimacion() {
        return listTipoLegitimacion;
    }

    public void setListTipoLegitimacion(List<TipoLegitimacionDTO> listTipoLegitimacion) {
        this.listTipoLegitimacion = listTipoLegitimacion;
    }

    public List<TipoViaDTO> getListFinVias() {
        return listFinVias;
    }

    public void setListFinVias(List<TipoViaDTO> listFinVias) {
        this.listFinVias = listFinVias;
    }

    public List<TipoTramitacionDTO> getListPlantillas() {
        return listPlantillas;
    }

    public void setListPlantillas(List<TipoTramitacionDTO> listPlantillas) {
        this.listPlantillas = listPlantillas;
    }

    public List<PlatTramitElectronicaDTO> getListPlataformas() {
        return listPlataformas;
    }

    public void setListPlataformas(List<PlatTramitElectronicaDTO> listPlataformas) {
        this.listPlataformas = listPlataformas;
    }

    public String[] getCanalesSeleccionados() {
        return canalesSeleccionados;
    }

    public void setCanalesSeleccionados(String[] canalesSeleccionados) {
        this.canalesSeleccionados = canalesSeleccionados;
    }

    public ServicioDTO getServicioSeleccionado() {
        return servicioSeleccionado;
    }

    public void setServicioSeleccionado(ServicioDTO servicioSeleccionado) {
        this.servicioSeleccionado = servicioSeleccionado;
    }

    public String getUaRaiz() {
        return uaRaiz;
    }

    public void setUaRaiz(String uaRaiz) {
        this.uaRaiz = uaRaiz;
    }

    @Override
    public String getIdioma() {
        return idioma;
    }

    @Override
    public void setIdioma(String idioma) {
        this.idioma = idioma;
    }

    public String getWfProcedimiento() {
        return wfProcedimiento;
    }

    public void setWfProcedimiento(String wfProcedimiento) {
        this.wfProcedimiento = wfProcedimiento;
    }

    public ServicioDTO getWfPublicado() {
        return wfPublicado;
    }

    public void setWfPublicado(ServicioDTO wfPublicado) {
        this.wfPublicado = wfPublicado;
    }

    public ServicioDTO getWfModificado() {
        return wfModificado;
    }

    public void setWfModificado(ServicioDTO wfModificado) {
        this.wfModificado = wfModificado;
    }


    public List<TemaGridDTO> getTemasPadre() {
        return temasPadre;
    }

    public void setTemasPadre(List<TemaGridDTO> temasPadre) {
        this.temasPadre = temasPadre;
    }

    public NormativaGridDTO getNormativaSeleccionada() {
        return normativaSeleccionada;
    }

    public void setNormativaSeleccionada(NormativaGridDTO normativaSeleccionada) {
        this.normativaSeleccionada = normativaSeleccionada;
    }

    public ProcedimientoDocumentoDTO getDocumentoSeleccionado() {
        return documentoSeleccionado;
    }

    public void setDocumentoSeleccionado(ProcedimientoDocumentoDTO documentoSeleccionado) {
        this.documentoSeleccionado = documentoSeleccionado;
    }

    public ProcedimientoDocumentoDTO getDocumentoLOPDSeleccionado() {
        return documentoLOPDSeleccionado;
    }

    public void setDocumentoLOPDSeleccionado(ProcedimientoDocumentoDTO documentoLOPDSeleccionado) {
        this.documentoLOPDSeleccionado = documentoLOPDSeleccionado;
    }

    public TreeNode getTemaSeleccionado() {
        return temaSeleccionado;
    }

    public void setTemaSeleccionado(TreeNode temaSeleccionado) {
        this.temaSeleccionado = temaSeleccionado;
    }

    public ProcedimientoTramiteDTO getTramiteSeleccionado() {
        return tramiteSeleccionado;
    }

    public void setTramiteSeleccionado(ProcedimientoTramiteDTO tramiteSeleccionado) {
        this.tramiteSeleccionado = tramiteSeleccionado;
    }

    public List<TreeNode> getTemasTabla() {
        return temasTabla;
    }

    public void setTemasTabla(List<TreeNode> temasTabla) {
        this.temasTabla = temasTabla;
    }

    public List<TreeNode> getRoots() {
        return roots;
    }

    public void setRoots(List<TreeNode> roots) {
        this.roots = roots;
    }

    public List<TemaGridDTO> getTemasPadreAnyadidos() {
        return temasPadreAnyadidos;
    }

    public void setTemasPadreAnyadidos(List<TemaGridDTO> temasPadreAnyadidos) {
        this.temasPadreAnyadidos = temasPadreAnyadidos;
    }

    public Literal getLopdResponsable() {
        return lopdResponsable;
    }

    public void setLopdResponsable(Literal lopdResponsable) {
        this.lopdResponsable = lopdResponsable;
    }

    public Literal getComunUA() {
        return comunUA;
    }

    public void setComunUA(Literal comunUA) {
        this.comunUA = comunUA;
    }

    public ExportarDatos getExportarDatos() {
        return exportarDatos;
    }

    public void setExportarDatos(ExportarDatos exportarDatos) {
        this.exportarDatos = exportarDatos;
    }

    public String getWfProcedimientoPrevio() {
        return wfProcedimientoPrevio;
    }

    public void setWfProcedimientoPrevio(String wfProcedimientoPrevio) {
        this.wfProcedimientoPrevio = wfProcedimientoPrevio;
    }

    public List<String> getCanalesSeleccionadosDetalle() {
        return canalesSeleccionadosDetalle;
    }

    public void setCanalesSeleccionadosDetalle(List<String> canalesSeleccionadosDetalle) {
        this.canalesSeleccionadosDetalle = canalesSeleccionadosDetalle;
    }

    public Integer getOpcionTelematica() {
        return opcionTelematica;
    }

    public void setOpcionTelematica(Integer opcionTelematica) {
        this.opcionTelematica = opcionTelematica;
    }

    public boolean isDownloadReady() {
        return downloadReady;
    }

    public void setDownloadReady(boolean downloadReady) {
        this.downloadReady = downloadReady;
    }

    public boolean isBorradorExpandido(Long codigoServicio) {
        return codigoServicio != null && Boolean.TRUE.equals(serviciosExpandidos.get(codigoServicio));
    }


    public void onRowToggle(ToggleEvent event) {
        ServicioGridDTO servicio = (ServicioGridDTO) event.getData();
        if (servicio == null || servicio.getCodigo() == null) {
            return;
        }

        boolean expandido = Visibility.VISIBLE.equals(event.getVisibility());
        if (expandido) {
            serviciosExpandidos.put(servicio.getCodigo(), Boolean.TRUE);
        } else {
            serviciosExpandidos.remove(servicio.getCodigo());
        }

        // actualizamos por javascript el estado, llamando al update no funciona
        String nuevoEstado = getLiteralEstado(servicio);
        String script = "$('.estado-text-" + servicio.getCodigo() + "').text('" + nuevoEstado + "');";
        PrimeFaces.current().executeScript(script);

    }

    /**
     * Guarda los códigos identificativos del procedimiento sobre el que se va a
     * confirmar una acción (borrar / editar sin preguntar). Evita depender de
     * datoSeleccionado durante el paso por el confirmDialog.
     */
    private void guardarPendiente(ServicioGridDTO servicio) {
        if (servicio == null) {
            limpiarPendiente();
            return;
        }
        this.codigoPendiente = servicio.getCodigo();
        this.codigoWFModPendiente = servicio.getCodigoWFMod();
        this.codigoWFPubPendiente = servicio.getCodigoWFPub();
        this.comunPendiente = servicio.getComun();
    }

    private void limpiarPendiente() {
        this.codigoPendiente = null;
        this.codigoWFModPendiente = null;
        this.codigoWFPubPendiente = null;
        this.comunPendiente = null;
    }


    public String getLiteralEstado(ServicioGridDTO servicio) {
        if (servicio == null || servicio.getEstado() == null) {
            return "";
        }

        TypeProcedimientoEstado estado = TypeProcedimientoEstado.fromString(servicio.getEstado());
        if (estado == null) {
            return servicio.getEstado();
        }

        if (servicio.tieneBorrador()) {
            return getLiteral("TypeProcedimientoEstado." + estado.toString(isBorradorExpandido(servicio.getCodigo())));
        } else {
            return getLiteral("TypeProcedimientoEstado." + estado.toString());
        }
    }


    public boolean mostrarClonar(ServicioGridDTO servicio) {
        return servicio != null && !isModoConsulta() && !(this.isGestor() && BooleanUtils.isTrue(servicio.getComun()));
    }

    public boolean mostrarConsultar(ServicioGridDTO servicio) {
        return ((servicio != null && servicio.getCodigoWFPub() != null)
                || (servicio != null && !isModoConsulta() && "PV".equals(servicio.getEstado()) && this.isGestor()));
    }

    public boolean mostrarEditar(ServicioGridDTO servicio) {
        if (servicio == null || isModoConsulta()) {
            return false;
        }

        String estado = servicio.getEstado();
        return "M".equals(estado) || "P".equals(estado) || ("PV".equals(estado) && !this.isGestor());
    }

    public boolean mostrarBorrar(ServicioGridDTO servicio) {
        return servicio != null && !isModoConsulta() && "M".equals(servicio.getEstado())
                && !(this.isGestor() && BooleanUtils.isTrue(servicio.getComun()));
    }

    public boolean mostrarMenuBorrador(ServicioGridDTO servicio) {
        return servicio != null && !isModoConsulta() && ("PM".equals(servicio.getEstado()) || "PPV".equals(servicio.getEstado()));
    }

    public boolean mostrarEditarBorrador(ServicioGridDTO servicio) {
        return servicio != null && !isModoConsulta()
                && ("PM".equals(servicio.getEstado()) || ("PPV".equals(servicio.getEstado()) && !this.isGestor()));
    }

    public boolean mostrarConsultarBorrador(ServicioGridDTO servicio) {
        return servicio != null && !isModoConsulta() && "PPV".equals(servicio.getEstado()) && this.isGestor();
    }

    public boolean mostrarBorrarBorrador(ServicioGridDTO servicio) {
        return servicio != null && !isModoConsulta() && "PM".equals(servicio.getEstado())
                && !(this.isGestor() && BooleanUtils.isTrue(servicio.getComun()));
    }

    public boolean isEstadoEditable() {
        boolean editable;
        if (this.datoSeleccionado != null && this.datoSeleccionado.getEstado() != null && !this.datoSeleccionado.getEstado().startsWith("PT") && !this.datoSeleccionado.getEstado().startsWith("T")) {
            if (this.isGestor() && BooleanUtils.isTrue(this.datoSeleccionado.getComun())) {
                editable = true;
            } else {
                editable = false;
            }
        } else {
            editable = true;
        }
        return editable;
    }

    public boolean isClonarBorrarDisabled() {
        return this.isGestor() && this.datoSeleccionado.getComun() == true;
    }

    public void seleccionarSeccionResponsable() {
        Map<String, String> params = new HashMap<>();
        if (filtro.getCodigoSeccionResponsable() != null) {
            params.put("codigoSeccionResponsable", filtro.getCodigoSeccionResponsable().toString());
        }
        UtilJSF.openDialog("/maestras/dialogSeleccionSeccionResponsable",
                TypeModoAcceso.EDICION, params, true, 850, 520);
    }

    public void returnDialogSeccionResponsable(final SelectEvent event) {
        final DialogResult respuesta = (DialogResult) event.getObject();
        if (respuesta != null && !respuesta.isCanceled()) {
            seccionResponsableSeleccionada = (SeccionResponsableGridDTO) respuesta.getResult();
            filtro.setCodigoSeccionResponsable(seccionResponsableSeleccionada == null
                    ? null : seccionResponsableSeleccionada.getCodigo());
        }
    }

    public String getDescripcionSeccionResponsable() {
        if (seccionResponsableSeleccionada == null || filtro == null
                || !Objects.equals(filtro.getCodigoSeccionResponsable(), seccionResponsableSeleccionada.getCodigo())
                || seccionResponsableSeleccionada.getDescripcion() == null) {
            return "";
        }
        return seccionResponsableSeleccionada.getDescripcion().getTraduccionConValor(sessionBean.getLang());
    }
}
