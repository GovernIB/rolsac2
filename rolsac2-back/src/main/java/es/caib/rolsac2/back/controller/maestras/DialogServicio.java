package es.caib.rolsac2.back.controller.maestras;

import es.caib.rolsac2.back.controller.AbstractController;
import es.caib.rolsac2.back.controller.comun.EstadoModoConsulta;
import es.caib.rolsac2.back.controller.comun.UtilsArbolTemas;
import es.caib.rolsac2.back.model.DialogResult;
import es.caib.rolsac2.back.model.RespuestaFlujo;
import es.caib.rolsac2.back.utils.UtilJSF;
import es.caib.rolsac2.service.exception.SeccionResponsableCaducadaException;
import es.caib.rolsac2.service.exception.SeccionResponsablePendienteException;
import es.caib.rolsac2.service.facade.*;
import es.caib.rolsac2.service.model.*;
import es.caib.rolsac2.service.model.filtro.SeccionResponsableFiltro;
import es.caib.rolsac2.service.model.types.*;
import es.caib.rolsac2.service.model.util.SiaCumpleEnviable;
import org.primefaces.PrimeFaces;
import org.primefaces.component.datatable.DataTable;
import org.primefaces.event.SelectEvent;
import org.primefaces.model.DefaultTreeNode;
import org.primefaces.model.TreeNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.ejb.EJB;
import javax.faces.context.FacesContext;
import javax.faces.event.ComponentSystemEvent;
import javax.faces.view.ViewScoped;
import javax.inject.Inject;
import javax.inject.Named;
import java.io.Serializable;
import java.util.*;

@Named
@ViewScoped
public class DialogServicio extends AbstractController implements Serializable {


    // Se activa al intentar guardar o avanzar el flujo; false al abrir el dialogo.
    private boolean checkValores = false;
    // Independiente de checkValores: Guardar no exige documento LOPD.
    private boolean validarDocumentosLopdFlujo = false;

    private ServicioDTO data;
    private ServicioDTO dataOriginal;
    private String estadoProcedimiento;
    private String estadosProcedimiento;
    private String objeto;


    private String destinatarios;

    private String termino;

    private String legitimacion;

    private String validacion;

    private String tipoProcedimientoSeleccionado;


    private TipoMateriaSIAGridDTO materiaSIAGridSeleccionada;

    private NormativaDTO normativaSeleccionada;
    private NormativaGridDTO normativaGridSeleccionada;
    private ProcedimientoDocumentoDTO documentoSeleccionado;
    private ProcedimientoDocumentoDTO documentoLOPDSeleccionado;

    private List<TipoFormaInicioDTO> listTipoFormaInicio;
    private List<TipoSilencioAdministrativoDTO> listTipoSilencio;
    private List<TipoLegitimacionDTO> listTipoLegitimacion;

    private List<TipoProcedimientoDTO> listTipoProcedimiento;
    private List<TipoViaDTO> listTipoVia;

    private ProcedimientoTramiteDTO tramiteSeleccionado;
    private TipoPublicoObjetivoEntidadGridDTO tipoPubObjEntGridSeleccionado;
    private TasaServicioDTO tasaServicioSeleccionada;

    private List<TemaGridDTO> temasPadre;

    private TreeNode temaSeleccionado;

    private List<TreeNode> roots;

    private List<TreeNode> temasTabla;

    private List<TemaGridDTO> temasPadreAnyadidos;

    private List<Long> uasInstructor = new ArrayList<>();

    @EJB
    private SeccionResponsableServiceFacade seccionResponsableService;

    @EJB
    private SystemServiceFacade systemServiceFacade;
    @EJB
    private ProcedimientoServiceFacade procedimientoServiceFacade;

    @EJB
    private MaestrasSupServiceFacade maestrasSupService;

    @EJB
    private UnidadAdministrativaServiceFacade uaService;

    @EJB
    private ProcesoTimerServiceFacade procesoTimerServiceFacade;

    @EJB
    private SystemServiceFacade systemService;

    private String id = "";

    private String textoValor;
    private Literal comunLOPD;
    private Literal comunUA;
    private Literal responsableUA;
    private Literal lopdResponsable;
    private String uaRaiz;

    private static final Logger LOG = LoggerFactory.getLogger(DialogServicio.class);
    private List<PlatTramitElectronicaDTO> platTramitElectronica;

    private List<String> canalesSeleccionados;
    @EJB
    private PlatTramitElectronicaServiceFacade platTramitElectronicaServiceFacade;

    @EJB
    private MaestrasSupServiceFacade maestrasSupServiceFacade;

    @EJB
    private TemaServiceFacade temaServiceFacade;

    private Literal lopdDerechos;
    private Literal lopdInfoAdicional;


    /**
     * Variable booleana para saber si es guardar o flujo
     **/
    boolean esSoloGuardar;
    private Integer opcionTelematica = null;
    private boolean mostrarRefreshSIA = false;

    @Inject
    protected EstadoModoConsulta estadoModoConsulta;

    public boolean isCheckValores() {
        // En JSF, si falla un required, el metodo action puede no ejecutarse.
        // Detectamos el boton que origino el AJAX para conservar el estado rojo.
        if (!checkValores && javax.faces.context.FacesContext.getCurrentInstance() != null) {
            String origen = javax.faces.context.FacesContext.getCurrentInstance()
                    .getExternalContext().getRequestParameterMap().get("javax.faces.source");
            if ("formDialog:btnGuardar".equals(origen) || "formDialog:btnGuardarFlujo".equals(origen)) {
                checkValores = true;
            }
        }
        return checkValores;
    }

    public void setCheckValores(boolean checkValores) {
        this.checkValores = checkValores;
    }

    public boolean isValidarDocumentosLopdFlujo() {
        // La accion puede no ejecutarse si JSF detecta un campo required vacio.
        FacesContext context = FacesContext.getCurrentInstance();
        if (context != null) {
            String origen = context.getExternalContext()
                    .getRequestParameterMap().get("javax.faces.source");
            if ("formDialog:btnGuardarFlujo".equals(origen)) {
                validarDocumentosLopdFlujo = true;
            } else if ("formDialog:btnGuardar".equals(origen)) {
                validarDocumentosLopdFlujo = false;
            }
        }
        return validarDocumentosLopdFlujo;
    }

    public void load() {
        LOG.debug("init");
        // Inicializamos combos/desplegables/inputs
        // De momento, no tenemos desplegables.
        this.setearIdioma();

        estadosProcedimiento = estadoProcedimiento;
        canalesSeleccionados = new ArrayList<>();
        platTramitElectronica = platTramitElectronicaServiceFacade.findAll(sessionBean.getEntidad().getCodigo());

        this.setLopdDerechos((Literal) sessionBean.getEntidad().getLopdDerechos().clone());
        this.setLopdInfoAdicional(new Literal());

        if (this.isModoAlta()) {
            data = ServicioDTO.createInstance(sessionBean.getIdiomasPermitidosList());
            data.setUaInstructor(sessionBean.getUnidadActiva());
            data.setUaCompetente(sessionBean.getUnidadActiva());
            this.setLopdResponsable(uaService.obtenerPadreDir3(UtilJSF.getSessionBean().getUnidadActiva().getCodigo()));
            if (this.getLopdResponsable() != null) {
                data.setLopdResponsable(this.getLopdResponsable().getTraduccionConValor(sessionBean.getLang()));
            } else {
                data.setLopdResponsable(uaService.obtenerPadreDir3(UtilJSF.getSessionBean().getUnidadActiva().getCodigo(), UtilJSF.getSessionBean().getLang()));
            }
            data.setTemas(new ArrayList<>());
            data.setHabilitadoFuncionario("N");
            data.setLopdFinalidad((Literal) sessionBean.getEntidad().getLopdFinalidad().clone());
            data.setLopdDestinatario((Literal) sessionBean.getEntidad().getLopdDestinatario().clone());
            if (data.getTipoTramitacion() != null && data.getTipoTramitacion().getEntidad() == null) {
                data.getTipoTramitacion().setEntidad(UtilJSF.getSessionBean().getEntidad());
            }
        } else if (this.isModoEdicion() || this.isModoConsulta()) {
            if (id != null && !id.isEmpty()) {
                data = procedimientoServiceFacade.findServicioById(Long.valueOf(id));
            } else {
                data = (ServicioDTO) UtilJSF.getValorMochilaByKey("SERV");
            }

            this.setLopdResponsable(uaService.obtenerPadreDir3(data.getUaInstructor().getCodigo()));
            if (this.getLopdResponsable() != null) {
                this.data.setLopdResponsable(this.getLopdResponsable().getTraduccionConValor(sessionBean.getLang()));
            }

            /*if (data.getTipoTramitacion() == null) {
                data.setTipoTramitacion(TipoTramitacionDTO.createInstance(sessionBean.getIdiomasPermitidosList()));
            }*/

            if (data.isTramitElectronica()) {
                if (data.getTipoTramitacion() != null && data.getTipoTramitacion().getTramiteId() != null && !data.getTipoTramitacion().getTramiteId().isEmpty()) {
                    opcionTelematica = 1;
                } else if (data.getTipoTramitacion() != null) {// && data.getTipoTramitacion().getUrl() != null && data.getTipoTramitacion().getUrl().estaCompleto(sessionBean.getIdiomasObligatoriosList())) {
                    opcionTelematica = 2;
                }
            }
            UtilJSF.vaciarMochila();
        }

        uaRaiz = Boolean.valueOf(this.data.getUaInstructor() != null && this.data.getUaInstructor().esRaiz()).toString();


        if (data != null) {
            if (data.isTramitPresencial()) {
                canalesSeleccionados.add("PRE");
            }
            if (data.isTramitElectronica()) {
                canalesSeleccionados.add("TEL");
            }
            if (data.isTramitTelefonica()) {
                canalesSeleccionados.add("TFN");
            }
        }

        String usuario = FacesContext.getCurrentInstance().getExternalContext().getRemoteUser();
        data.setUsuarioAuditoria(usuario);
        comunUA = sessionBean.getEntidad().getUaComun();
        comunLOPD = sessionBean.getEntidad().getLopdComun();
        cargarListas();

        temasPadreAnyadidos = new ArrayList<>();
        temasTabla = new ArrayList<>();
        for (TemaGridDTO tema : temasPadre) {
            temasTabla.add(new DefaultTreeNode(new TemaGridDTO(), null));
        }
        this.construirArbol();

        if (this.data.getTipoTramitacion() == null) {
            this.data.setTipoTramitacion(TipoTramitacionDTO.createInstance(sessionBean.getIdiomasPermitidosList()));
            this.data.getTipoTramitacion().setEntidad(UtilJSF.getSessionBean().getEntidad());
        }

        /** Si es alta y hay un tipo legitimacion por defecto, lo setea **/
        if (this.isModoAlta() && listTipoLegitimacion != null && !listTipoLegitimacion.isEmpty()) {
            for (TipoLegitimacionDTO tipoLegitimacion : listTipoLegitimacion) {
                if (tipoLegitimacion.isPorDefecto()) {
                    this.data.setDatosPersonalesLegitimacion(tipoLegitimacion);
                    break;
                }
            }
        }

        dataOriginal = (ServicioDTO) data.clone();

        //Eso es para cargar las uas del instructor
        calcularUAhijosPadres();
    }


    private void calcularUAhijosPadres() {
        uasInstructor = new ArrayList<>();
        if (data.getUaInstructor() == null) {
            return;
        }
        List<Long> idHijos = uaService.listarDescendientes(data.getUaInstructor().getCodigo());
        List<Long> idPadres = uaService.listarPadres(data.getUaInstructor().getCodigo());

        uasInstructor.add(data.getUaInstructor().getCodigo());
        uasInstructor.addAll(idHijos);
        uasInstructor.addAll(idPadres);
    }

    private void cargarListas() {
        listTipoFormaInicio = (List<TipoFormaInicioDTO>) UtilJSF.getValorMochilaByKey("listTipoFormaInicio");
        listTipoSilencio = (List<TipoSilencioAdministrativoDTO>) UtilJSF.getValorMochilaByKey("listTipoSilencio");
        listTipoLegitimacion = (List<TipoLegitimacionDTO>) UtilJSF.getValorMochilaByKey("listTipoLegitimacion");
        listTipoProcedimiento = (List<TipoProcedimientoDTO>) UtilJSF.getValorMochilaByKey("listTipoProcedimiento");
        listTipoVia = (List<TipoViaDTO>) UtilJSF.getValorMochilaByKey("listFinVias");
        temasPadre = (List<TemaGridDTO>) UtilJSF.getValorMochilaByKey("temasPadre");

        if (listTipoFormaInicio == null || listTipoFormaInicio.isEmpty()) {
            listTipoFormaInicio = maestrasSupService.findAllTipoFormaInicio();
        }
        if (listTipoSilencio == null || listTipoSilencio.isEmpty()) {
            listTipoSilencio = maestrasSupService.findAllTipoSilencio();
        }
        if (listTipoLegitimacion == null || listTipoLegitimacion.isEmpty()) {
            listTipoLegitimacion = maestrasSupService.findAllTipoLegitimacion();
        }
        if (listTipoProcedimiento == null || listTipoProcedimiento.isEmpty()) {
            listTipoProcedimiento = maestrasSupService.findAllTipoProcedimiento(sessionBean.getEntidad().getCodigo());
        }
        if (listTipoVia == null || listTipoVia.isEmpty()) {
            listTipoVia = maestrasSupService.findAllTipoVia();
        }
        if (temasPadre == null || temasPadre.isEmpty()) {
            temasPadre = temaServiceFacade.getGridRoot(sessionBean.getLang(), sessionBean.getEntidad().getCodigo());
        }
    }


    private void revisarLiterales() {
        List<String> idiomas = sessionBean.getIdiomasPermitidosList();

        if (data.getNombreProcedimientoWorkFlow() == null) {
            data.setNombreProcedimientoWorkFlow(Literal.createInstance(idiomas));
        }
        if (data.getRequisitos() == null) {
            data.setRequisitos(Literal.createInstance(idiomas));
        }
        if (data.getObjeto() == null) {
            data.setObjeto(Literal.createInstance(idiomas));
        }
        if (data.getDestinatarios() == null) {
            data.setDestinatarios(Literal.createInstance(idiomas));
        }
        if (data.getTerminoResolucion() == null) {
            data.setTerminoResolucion(Literal.createInstance(idiomas));
        }
        if (data.getObservaciones() == null) {
            data.setObservaciones(Literal.createInstance(idiomas));
        }
        if (data.getKeywords() == null) {
            data.setKeywords(Literal.createInstance(idiomas));
        }
    }


    public boolean isOpcionTelematicaDatos() {
        return canalesSeleccionados.contains("TEL") && this.opcionTelematica != null && this.opcionTelematica.compareTo(1) == 0;
    }

    public boolean isOpcionTelematicaUrl() {
        return canalesSeleccionados.contains("TEL") && this.opcionTelematica != null && this.opcionTelematica.compareTo(2) == 0;
    }


    /**
     * Enviado a SIA para que se indexe.
     */
    public void enviarSIA() {
        if (impedirEscrituraPorModoConsulta()) {
            return;
        }
        if (data.getCodigo() != null && data.getCodigoSIA() == null) {
            if (this.data.compareTo(this.dataOriginal) != 0) {
                PrimeFaces.current().executeScript("PF('cdSalirSinGuardarSIA').show();");
                return;
            }

            enviarSIAsincomprobar();
        }
    }

    public void enviarSIAsincomprobar() {
        try {
            if (impedirEscrituraPorModoConsulta()) {
                return;
            }
            if (!checkObligatorio()) {
                return;
            }
            guardarSinCheck(false);

            //Volvemos a clonarlo
            dataOriginal = (ServicioDTO) data.clone();

            SiaCumpleEnviable dato = procedimientoServiceFacade.isProcServEnviableCumpleDatos(data, this.getIdioma());
            if (dato.isCorrecto()) {
                ListaPropiedades listaPropiedades = new ListaPropiedades();
                Long idEntidad = UtilJSF.getSessionBean().getEntidad().getCodigo();
                listaPropiedades.addPropiedad("accion", Constantes.INDEXAR_SIA_PROCEDIMIENTO_PUNTUAL);
                listaPropiedades.addPropiedad("id", data.getCodigo().toString());
                listaPropiedades.addPropiedad("tipo", "S");
                procesoTimerServiceFacade.procesadoManual("SIA_PUNT", listaPropiedades, idEntidad);
                UtilJSF.addMessageContext(TypeNivelGravedad.INFO, getLiteral("dialogProcedimiento.procesoLanzado"));
                mostrarRefreshSIA = true;
            } else {
                UtilJSF.addMessageContext(TypeNivelGravedad.ERROR, getLiteral("dialogProcedimiento.error.enviarSIA") + dato.getMensaje());
            }
        } finally {
            PrimeFaces.current().ajax().update("formDialog:messagesDialog", "formDialog:formDatosSIA", "formDialog:panelBotonesSIA");
        }
    }

    /**
     * Refresca los datos por si ya se ha indexado
     */
    public void refrescarSIA() {
        ProcedimientoBaseDTO proc = procedimientoServiceFacade.findProcedimientoBaseById(data.getCodigo());
        this.data.setCodigoSIA(proc.getCodigoSIA());
        this.data.setEstadoSIA(proc.getEstadoSIA());
        this.data.setErrorSIA(proc.getErrorSIA());
        this.data.setFechaSIA(proc.getFechaSIA());
    }

    public void traducir() {
        //UtilJSF.addMessageContext(TypeNivelGravedad.ERROR, "No está implementado la traduccion", true);
        final Map<String, String> params = new HashMap<>();
        UtilJSF.anyadirMochila("dataTraduccion", data);
        String url = "/entidades/dialogTraduccion";
        UtilJSF.openDialog(url, TypeModoAcceso.ALTA, params, true, 800, 500);
    }

    public void verAuditorias() {
        //UtilJSF.addMessageContext(TypeNivelGravedad.ERROR, "No está implementado la traduccion", true);
        final Map<String, String> params = new HashMap<>();
        params.put("ID", data.getCodigo().toString());
        params.put("TIPO", "PROC");
        UtilJSF.openDialog("/comun/dialogAuditoria", TypeModoAcceso.CONSULTA, params, true, 800, 600);
    }

    public void returnDialogTraducir(final SelectEvent event) {
        final DialogResult respuesta = (DialogResult) event.getObject();
        ServicioDTO datoDTO = (ServicioDTO) respuesta.getResult();

        if (datoDTO != null) {
            data.setLopdInfoAdicional(datoDTO.getLopdInfoAdicional());
        }
    }

    /**
     * Obtiene el literal a mostrar
     *
     * @return
     */
    public String getEstadoSIA() {
        if (data.getEstadoSIA() == null || data.getEstadoSIA().isEmpty()) {
            return "";
        }

        return getLiteral("dialogProcedimiento.estadoSIA." + data.getEstadoSIA());
    }


    public void abrirVentanaUAInstr() {
        if (!this.isAdministradorContenidos()) {
            UtilJSF.anyadirMochila("uAsRaiz", sessionBean.obtenerUasEntidad());
        }
        abrirVentanaUA(this.data.getUaInstructor());
    }


    private void abrirVentanaUA(UnidadAdministrativaDTO ua) {
        final Map<String, String> params = new HashMap<>();
        /*
         * if (this.datoSeleccionado != null && (modoAcceso == TypeModoAcceso.EDICION || modoAcceso ==
         * TypeModoAcceso.CONSULTA)) { params.put(TypeParametroVentana.ID.toString(),
         * this.datoSeleccionado.getId().toString()); }
         */

        params.put(TypeParametroVentana.MODO_ACCESO.toString(), this.getModoAcceso());
        String direccion = "/comun/dialogSeleccionarUA";

        UtilJSF.anyadirMochila("ua", ua);
        //params.put("esCabecera", null);
        UtilJSF.openDialog(direccion, TypeModoAcceso.valueOf(this.getModoAcceso()), params, true, 850, 575);
    }


    public void returnDialogoUA(final SelectEvent event) {
        final DialogResult respuesta = (DialogResult) event.getObject();

        // Verificamos si se ha modificado
        if (respuesta != null && !respuesta.isCanceled() && !TypeModoAcceso.CONSULTA.equals(respuesta.getModoAcceso())) {
            UnidadAdministrativaDTO uaSeleccionada = (UnidadAdministrativaDTO) respuesta.getResult();
            if (uaSeleccionada != null) {
                this.data.setUaInstructor(uaSeleccionada);
                boolean misma = uaSeleccionada.getCodigo().compareTo(data.getUaInstructor().getCodigo()) == 0;
                uaRaiz = Boolean.valueOf(uaSeleccionada.esRaiz()).toString();
                if (!uaSeleccionada.esRaiz()) {
                    this.data.setComun(0); //Es raro que lo estuviese como comun pero por si acaso
                }
                if (!misma) {
                    calcularUAhijosPadres();
                }
            }
        }
    }


    public void guardarFlujo() {
        if (impedirEscrituraPorModoConsulta()) {
            return;
        }

        if (isPropuestaSeccionSinGuardar()) {
            UtilJSF.addMessageContext(TypeNivelGravedad.WARNING, getLiteral("seccionResponsable.validacionNecesaria"));
            return;
        }

        checkValores = true;
        validarDocumentosLopdFlujo = true;
        esSoloGuardar = false;

        // Comprobar campos obligatorios y documento LOPD al intentar mover
        // el flujo; no condicionar esta comprobacion a que fallen otros campos.
        boolean camposCorrectos = checkObligatorio();
        boolean seccionCorrecta = comprobarCaducidadSeccionParaFlujo();
        boolean documentoLopdCorrecto = !data.isActivoLOPD()
                || (data.getDocumentosLOPD() != null && !data.getDocumentosLOPD().isEmpty());
        if (!documentoLopdCorrecto) {
            UtilJSF.addMessageContext(TypeNivelGravedad.WARNING,
                    getLiteral("dialogProcedimiento.obligatorio.flujo.documentosLOPD"));
        }

        boolean temasCorrectos = true;
        if (data.getTemas() == null || data.getTemas().isEmpty()) {
            UtilJSF.addMessageContext(TypeNivelGravedad.WARNING, getLiteral("dialogProcedimiento.obligatorio.flujo.sinTemas"));
            temasCorrectos = false;
        }

        if (temasCorrectos) {
            for (TemaGridDTO temaPadre : temasPadre) {
                if (!temaFlujoCompleto(temaPadre)) {
                    UtilJSF.addMessageContext(TypeNivelGravedad.WARNING, getLiteral("dialogProcedimiento.obligatorio.flujo.sinTemas"));
                    temasCorrectos = false;
                    break;
                }
            }
        }

        if (!camposCorrectos || !seccionCorrecta || !documentoLopdCorrecto || !temasCorrectos) {
            return;
        }

        guardarFlujoSinCheck();
    }

    /**
     * Indica si un tema padre tiene al menos una asignacion tematica.
     * Se utiliza tanto para la validacion de flujo como para pintar
     * el estado de cada modulo lateral (sin efectos secundarios).
     */
    public boolean temaFlujoCompleto(TemaGridDTO temaPadre) {
        if (temaPadre == null || temaPadre.getCodigo() == null
                || data == null || data.getTemas() == null) {
            return false;
        }
        String codigoPadre = temaPadre.getCodigo().toString();
        for (TemaGridDTO asignacion : data.getTemas()) {
            if (asignacion == null || asignacion.getMathPath() == null) {
                continue;
            }
            String ruta = asignacion.getMathPath();
            int separador = ruta.indexOf(';');
            String raiz = separador >= 0 ? ruta.substring(0, separador) : ruta;
            if (codigoPadre.equals(raiz)) {
                return true;
            }
        }
        return false;
    }

    public void guardarFlujoSinCheck() {
        if (impedirEscrituraPorModoConsulta()) {
            return;
        }

        if (!comprobarCaducidadSeccionParaFlujo()) {
            return;
        }
        final Map<String, String> params = new HashMap<>();


        /*if (sessionBean.getPerfil() == TypePerfiles.GESTOR) {

            if (data.getEstado() != TypeProcedimientoEstado.MODIFICACION) {
                UtilJSF.addMessageContext(TypeNivelGravedad.WARNING, getLiteral("dialogProcedimiento.obligatorio.flujo.soloEstadoModificacion"));
                return;
            }
        }*/

        if (data.isActivoLOPD() && (data.getDocumentosLOPD() == null || data.getDocumentosLOPD().isEmpty())) {
            UtilJSF.addMessageContext(TypeNivelGravedad.WARNING, getLiteral("dialogProcedimiento.obligatorio.flujo.documentosLOPD"));
            return;
        }

        if (data.getTemas() == null || data.getTemas().isEmpty()) {
            UtilJSF.addMessageContext(TypeNivelGravedad.WARNING, getLiteral("dialogProcedimiento.obligatorio.flujo.sinTemas"));
            return;
        }

        for (TemaGridDTO temaPadre : temasPadre) {
            if (!temaFlujoCompleto(temaPadre)) {
                UtilJSF.addMessageContext(TypeNivelGravedad.WARNING, getLiteral("dialogProcedimiento.obligatorio.flujo.sinTemas"));
                return;
            }
        }

        /*
        if (this.data.getCodigo() == null) {
            guardarSinCheck(false);
            dataOriginal = (ServicioDTO) this.data.clone();
        }*/

        UtilJSF.anyadirMochila("mensajes", this.data.getMensajes());
        UtilJSF.anyadirMochila("tipo", "S");
        params.put("ID", this.data.getCodigo() == null ? "" : this.data.getCodigo().toString());
        params.put("ESTADO", data.getEstado().toString());
        if (estadosProcedimiento != null) {
            params.put("ESTADO_PROCEDIMIENTO", estadosProcedimiento);
        }
        UtilJSF.openDialog("dialogProcedimientoFlujo", TypeModoAcceso.EDICION, params, true, 830, 500);
    }

    public void verMensajes() {
        final Map<String, String> params = new HashMap<>();
        UtilJSF.anyadirMochila("mensajes", this.data.getMensajes());
        UtilJSF.anyadirMochila("tipo", "S");
        params.put("SOLO_MENSAJES", "S");
        params.put("ESTADO", data.getEstado().toString());
        params.put("ID", this.data.getCodigo().toString());
        if (estadosProcedimiento != null) {
            params.put("ESTADO_PROCEDIMIENTO", estadosProcedimiento);
        }
        UtilJSF.openDialog("dialogProcedimientoFlujo", TypeModoAcceso.EDICION, params, true, 830, 500);
    }

    public void returnDialogFlujo(final SelectEvent event) {
        if (impedirEscrituraPorModoConsulta()) {
            return;
        }
        final DialogResult respuesta = (DialogResult) event.getObject();
        if (!respuesta.isCanceled()) {
            RespuestaFlujo respuestaFlujo = (RespuestaFlujo) respuesta.getResult();
            resetearOrdenListas();
            String ruta = systemService.obtenerPropiedadConfiguracion(TypePropiedadConfiguracion.PATH_FICHEROS_EXTERNOS);
            ProcedimientoBaseDTO dataDefinitivo = null;

            if (this.data.getCodigo() == null) {
                guardarSinCheck(false);
                dataOriginal = (ServicioDTO) this.data.clone();
            }
            if (data.getWorkflow() != TypeProcedimientoWorkflow.DEFINITIVO) {
                Long codigoWF = procedimientoServiceFacade.getCodigoPublicado(data.getCodigo());
                if (codigoWF != null) {
                    dataDefinitivo = procedimientoServiceFacade.findServicioById(codigoWF);
                }
            }
            try {
                procedimientoServiceFacade.guardarFlujo(
                        data,
                        dataDefinitivo,
                        respuestaFlujo.getEstadoDestino(),
                        respuestaFlujo.getMensajes(),
                        sessionBean.getPerfil(),
                        respuestaFlujo.isPendienteMensajesSupervisor(),
                        respuestaFlujo.isPendienteMensajesGestor(),
                        UtilJSF.getSessionBean().getEntidad().getCodigo(),
                        ruta);
            } catch (SeccionResponsableCaducadaException e) {
                // La sección puede haber caducado después de abrir el diálogo de flujo.
                UtilJSF.addMessageContext(TypeNivelGravedad.WARNING,
                        getLiteral("seccionResponsable.cambiarCaducada"));
                return;
            } catch (SeccionResponsablePendienteException e) {
                UtilJSF.addMessageContext(
                        TypeNivelGravedad.WARNING,
                        getLiteral("seccionResponsable.validacionNecesaria"));
                return;
            }
            final DialogResult result = new DialogResult();
            if (this.getModoAcceso() != null) {
                result.setModoAcceso(TypeModoAcceso.valueOf(this.getModoAcceso()));
            } else {
                result.setModoAcceso(TypeModoAcceso.CONSULTA);
            }
            data.setEstado(respuestaFlujo.getEstadoDestino());
            data.setMensajes(respuestaFlujo.getMensajes());

            this.data.setTramitPresencial(canalesSeleccionados.contains("PRE"));
            this.data.setTramitElectronica(canalesSeleccionados.contains("TEL"));
            this.data.setTramitTelefonica(canalesSeleccionados.contains("TFN"));

            result.setResult(data);
            UtilJSF.closeDialog(result);
        }
    }

    public void returnDialogMensajes(final SelectEvent event) {
        if (impedirEscrituraPorModoConsulta()) {
            return;
        }
        final DialogResult respuesta = (DialogResult) event.getObject();
        RespuestaFlujo respuestaFlujo = (RespuestaFlujo) respuesta.getResult();
        if (!respuesta.isCanceled()) {
            procedimientoServiceFacade.actualizarMensajes(data.getCodigo(), respuestaFlujo.getMensajes(), respuestaFlujo.isPendienteMensajesSupervisor(), respuestaFlujo.isPendienteMensajesGestor());
        }
        // Sincronizar mensajes para que se actualicen en el padre
        if (respuestaFlujo != null) {
            data.setMensajes(respuestaFlujo.getMensajes());
        }
    }

    public void guardar() {
        if (impedirEscrituraPorModoConsulta()) {
            return;
        }
        checkValores = true;
        validarDocumentosLopdFlujo = false;

        esSoloGuardar = true;
        this.data.setTramitPresencial(canalesSeleccionados.contains("PRE"));
        this.data.setTramitElectronica(canalesSeleccionados.contains("TEL"));
        this.data.setTramitTelefonica(canalesSeleccionados.contains("TFN"));

        // No intentar guardar con TEL activo si el select ha quedado sin opcion.
        // Evita el autounboxing de Integer null y muestra un aviso al usuario.
        if (data.isTramitElectronica() && opcionTelematica == null) {
            UtilJSF.addMessageContext(TypeNivelGravedad.WARNING,
                    getLiteral("dict.obligatorio.opcionTelematica"));
            return;
        }

        if (data.isTramitElectronica()) {
            //Es para borrar datos antiguos que ya no se utilizan
            if (Integer.valueOf(1).equals(opcionTelematica) && data.getTipoTramitacion() != null) {
                //Introducimos datos
                data.getTipoTramitacion().setUrl(Literal.createInstance(sessionBean.getIdiomasPermitidosList()));
            } else if (Integer.valueOf(2).equals(opcionTelematica) && data.getTipoTramitacion() != null) {
                //Introducimos url
                data.getTipoTramitacion().setTramiteId(null);
                data.getTipoTramitacion().setTramiteVersion(null);
                data.getTipoTramitacion().setTramiteParametros(null);
                data.getTipoTramitacion().setCodPlatTramitacion(null);
            }
        } else {
            this.data.setTipoTramitacion(null);
        }

        if (this.data.getTipoTramitacion() != null) {
            this.data.getTipoTramitacion().setEntidad(sessionBean.getEntidad());
        }

        if (!checkObligatorio()) {
            return;
        }
        guardarSinCheck(true);
    }

    public void accionSin() {
        if (impedirEscrituraPorModoConsulta()) {
            return;
        }
        if (esSoloGuardar) {
            guardarSinCheck(true);
        } else {
            guardarFlujoSinCheck();
        }
    }

    public void validacionListaNoVacia(ComponentSystemEvent event) {
        List<Object> datos = (List<Object>) ((DataTable) event.getSource()).getValue();
        if (datos.isEmpty()) {
            String msgError = (String) event.getComponent().getAttributes().get("paramMsgError");
            if (msgError == null || msgError.isEmpty()) {
                msgError = "Lista vacía, debe introducir algun dato";
            }
            UtilJSF.addMessageContext(TypeNivelGravedad.ERROR, msgError);
            FacesContext.getCurrentInstance().validationFailed();
            //throw new ValidatorException(new FacesMessage(msgError));

        }
    }

    public void guardarSinCheck(boolean cerrar) {

        resetearOrdenListas();
        String ruta = systemService.obtenerPropiedadConfiguracion(TypePropiedadConfiguracion.PATH_FICHEROS_EXTERNOS);
        if (this.data.getCodigo() == null) {
            procedimientoServiceFacade.create(this.data, sessionBean.getPerfil(), ruta);
        } else {
            procedimientoServiceFacade.update(this.data, this.dataOriginal, UtilJSF.getSessionBean().getPerfil(), UtilJSF.getSessionBean().getEntidad().getCodigo(), ruta);
        }

        if (data.getPropuestaSeccionResponsable() != null) {
            ServicioDTO guardado =
                    procedimientoServiceFacade.findServicioById(data.getCodigoWF());

            data.setSeccionResponsable(guardado.getSeccionResponsable());
            data.setPropuestaSeccionResponsable(null);
        }

        if (cerrar) {
            final DialogResult result = new DialogResult();
            if (this.getModoAcceso() != null) {
                result.setModoAcceso(TypeModoAcceso.valueOf(this.getModoAcceso()));
            } else {
                result.setModoAcceso(TypeModoAcceso.CONSULTA);
            }
            result.setResult(data);
            UtilJSF.closeDialog(result);
        }
    }


    private void resetearOrdenListas() {
        if (data.getNormativas() != null && !data.getNormativas().isEmpty()) {
            int posicion = 0;
            for (NormativaGridDTO normativaGridDTO : data.getNormativas()) {
                normativaGridDTO.setOrden(posicion);
                posicion++;
            }
        }

        if (data.getDocumentos() != null && !data.getDocumentos().isEmpty()) {
            int posicion = 0;
            for (ProcedimientoDocumentoDTO doc : data.getDocumentos()) {
                doc.setOrden(posicion);
                posicion++;
            }
        }

        if (data.getDocumentosLOPD() != null && !data.getDocumentosLOPD().isEmpty()) {
            int posicion = 0;
            for (ProcedimientoDocumentoDTO doc : data.getDocumentosLOPD()) {
                doc.setOrden(posicion);
                posicion++;
            }
        }

    }

    private boolean checkObligatorio() {
        boolean retorno = true;
        if (this.data.getUaInstructor() == null || this.data.getUaInstructor().getCodigo() == null) {
            UtilJSF.addMessageContext(TypeNivelGravedad.WARNING, getLiteral("dialogProcedimiento.obligatorio.uaInstructor"));
            retorno = false;
        }

        if (this.data.getFechaPublicacion() != null && this.data.getFechaCaducidad() != null && data.getFechaCaducidad().before(this.data.getFechaPublicacion())) {
            UtilJSF.addMessageContext(TypeNivelGravedad.WARNING, getLiteral("dialogProcedimiento.fechas.fechaPublicacionCaducidad"));
            retorno = false;
        }

        // El usuario cambia los canales en canalesSeleccionados. No usar los flags
        // del DTO aqui: al pulsar Mover flujo pueden conservar los valores anteriores.
        if (canalesSeleccionados == null || canalesSeleccionados.isEmpty()) {
            UtilJSF.addMessageContext(TypeNivelGravedad.WARNING, getLiteral("dialogProcedimiento.error.algunCanalPresentacion"));
            retorno = false;
        }

        if (this.data.getPublicosObjetivo() == null || this.data.getPublicosObjetivo().isEmpty()) {
            UtilJSF.addMessageContext(TypeNivelGravedad.WARNING, getLiteral("dialogServicio.error.algunPublicoObjetivo"));
            retorno = false;
        }

        if (this.data.getTasaServicio() != null) {
            List<String> idiomasObligatorios = sessionBean.getIdiomasObligatoriosList();
            if (this.data.getTasaServicio().getIdentificador() == null || !this.data.getTasaServicio().getIdentificador().estaCompleto(idiomasObligatorios)) {
                UtilJSF.addMessageContext(TypeNivelGravedad.WARNING, getLiteral("dialogServicio.error.tasa.identificador"));
                retorno = false;
            }
        }

        /*
        if (this.data.getPublicosObjetivo() != null && !this.data.getPublicosObjetivo().isEmpty()) {
            boolean empleadoPublico = this.data.getPublicosObjetivo().get(0).isEmpleadoPublico();
            if ((empleadoPublico && this.data.isHabilitadoApoderado()) || (!empleadoPublico && !this.data.isHabilitadoApoderado())) {
                PrimeFaces.current().executeScript("PF('cdApoderado').show();");
                return retorno;
            }
        }*/

        if (canalesSeleccionados != null && canalesSeleccionados.contains("TEL")) {
            if (opcionTelematica == null) {
                UtilJSF.addMessageContext(TypeNivelGravedad.WARNING,
                        getLiteral("dict.obligatorio.opcionTelematica"));
                return false;
            }
            if (Integer.valueOf(1).equals(opcionTelematica)
                    && (this.data.getTipoTramitacion() == null
                    || this.data.getTipoTramitacion().getCodPlatTramitacion() == null
                    || this.data.getTipoTramitacion().getTramiteId() == null
                    || this.data.getTipoTramitacion().getTramiteVersion() == null)) {
                UtilJSF.addMessageContext(TypeNivelGravedad.WARNING, getLiteral("dialogProcedimiento.error.faltaPlataformaTramitacion"));
                return false;
            }
            if (Integer.valueOf(2).equals(opcionTelematica)
                    && (this.data.getTipoTramitacion() == null
                    || this.data.getTipoTramitacion().getUrl() == null
                    || !this.data.getTipoTramitacion().getUrl().estaCompleto(sessionBean.getIdiomasObligatoriosList()))) {
                UtilJSF.addMessageContext(TypeNivelGravedad.WARNING, getLiteral("dialogProcedimiento.error.faltaUrlTramitacion"));
                return false;
            }
        }
        return retorno;
    }

    public void cerrar() {

        this.data.setTramitPresencial(canalesSeleccionados.contains("PRE"));
        this.data.setTramitElectronica(canalesSeleccionados.contains("TEL"));
        this.data.setTramitTelefonica(canalesSeleccionados.contains("TFN"));

        if (this.getModoAcceso() != null && !this.getModoAcceso().equals(TypeModoAcceso.CONSULTA.toString()) && (this.data.compareTo(this.dataOriginal) != 0 || isPropuestaSeccionSinGuardar())) {
            PrimeFaces.current().executeScript("PF('cdSalirSinGuardar').show();");
            return;
        }

        cerrarSinCheck();
    }

    public void cerrarSinCheck() {
        final DialogResult result = new DialogResult();
        if (this.getModoAcceso() != null) {
            result.setModoAcceso(TypeModoAcceso.valueOf(this.getModoAcceso()));
        } else {
            result.setModoAcceso(TypeModoAcceso.CONSULTA);
        }
        result.setCanceled(true);
        UtilJSF.closeDialog(result);
    }

    //PUBLICO OBJETIVO

    public void returnDialogPubObjEnt(final SelectEvent event) {
        final DialogResult respuesta = (DialogResult) event.getObject();
        if (!respuesta.isCanceled()) {
            List<TipoPublicoObjetivoEntidadGridDTO> tipPubObjEntSeleccionadas = (List<TipoPublicoObjetivoEntidadGridDTO>) respuesta.getResult();
            if (tipPubObjEntSeleccionadas == null) {
                data.setPublicosObjetivo(new ArrayList<>());
            } else {
                if (data.getPublicosObjetivo() == null) {
                    data.setPublicosObjetivo(new ArrayList<>());
                }
                data.setPublicosObjetivo(new ArrayList<>());
                data.getPublicosObjetivo().addAll(tipPubObjEntSeleccionadas);
            }
        }
    }

    public void nuevoPubObjEnt() {
        abrirDialogPubObjEnt(TypeModoAcceso.ALTA);
    }

    public void consultarPubObjEnt() {
        if (tipoPubObjEntGridSeleccionado == null) {
            UtilJSF.addMessageContext(TypeNivelGravedad.INFO, getLiteral("msg.seleccioneElemento"));
        } else {
            abrirDialogPubObjEnt(TypeModoAcceso.CONSULTA);
        }
    }

    public void borrarPubObjEnt() {
        if (tipoPubObjEntGridSeleccionado == null) {
            UtilJSF.addMessageContext(TypeNivelGravedad.INFO, getLiteral("msg.seleccioneElemento"));
        } else {
            data.getPublicosObjetivo().remove(tipoPubObjEntGridSeleccionado);
            tipoPubObjEntGridSeleccionado = null;
            addGlobalMessage(getLiteral("msg.eliminaciocorrecta"));
        }
    }

    public void abrirDialogPubObjEnt(TypeModoAcceso modoAcceso) {

        if (TypeModoAcceso.CONSULTA.equals(modoAcceso)) {
            final Map<String, String> params = new HashMap<>();
            params.put("ID", tipoPubObjEntGridSeleccionado.getCodigo().toString());
            UtilJSF.openDialog("dialogTipoPublicoObjetivoEntidad", modoAcceso, params, true, 700, 300);
        } else if (TypeModoAcceso.ALTA.equals(modoAcceso)) {
            UtilJSF.anyadirMochila("tipoPubObjEntSeleccionadas", data.getPublicosObjetivo());
            final Map<String, String> params = new HashMap<>();
            params.put("tipoElemento", "servicio");
            UtilJSF.openDialog("dialogSeleccionTipoPublicoObjetivoEntidad", modoAcceso, params, true, 1040, 460);
        }
    }

    //NORMATIVA
    public void returnDialogNormativa(final SelectEvent event) {
        final DialogResult respuesta = (DialogResult) event.getObject();
        if (!respuesta.isCanceled()) {
            List<NormativaGridDTO> normativaG = (List<NormativaGridDTO>) respuesta.getResult();

            if (normativaG == null) {
                data.setNormativas(new ArrayList<>());
            } else {
                if (data.getNormativas() == null) {
                    data.setNormativas(new ArrayList<>());
                }
                data.setNormativas(new ArrayList<>());
                data.getNormativas().addAll(normativaG);
            }
        }
    }


    public void abrirDialogNormativa(TypeModoAcceso modoAcceso) {
        if (estadoModoConsulta.isEscrituraRestringida()) {
            if (modoAcceso == TypeModoAcceso.ALTA) {
                impedirEscrituraPorModoConsulta();
                return;
            }

            modoAcceso = TypeModoAcceso.CONSULTA;
        }
        if (TypeModoAcceso.CONSULTA.equals(modoAcceso)) {
            final Map<String, String> params = new HashMap<>();
            params.put("ID", normativaGridSeleccionada.getCodigo().toString());
            UtilJSF.openDialog("dialogNormativa", modoAcceso, params, true, (Integer.parseInt(sessionBean.getScreenWidth()) - 200), (Integer.parseInt(sessionBean.getScreenHeight()) - 150));
        } else if (TypeModoAcceso.ALTA.equals(modoAcceso)) {
            UtilJSF.anyadirMochila("normativasSeleccionadas", data.getNormativas());
            final Map<String, String> params = new HashMap<>();
            UtilJSF.openDialog("tipo/dialogSeleccionNormativa", modoAcceso, params, true, 1200, 750);
        }

    }

    public void nuevaNormativa() {
        abrirDialogNormativa(TypeModoAcceso.ALTA);
    }

    public void consultarNormativa() {
        if (normativaGridSeleccionada == null) {
            UtilJSF.addMessageContext(TypeNivelGravedad.INFO, getLiteral("msg.seleccioneElemento"));
        } else {
            abrirDialogNormativa(TypeModoAcceso.CONSULTA);
        }
    }

    public void borrarNormativa() {
        if (normativaGridSeleccionada == null) {
            UtilJSF.addMessageContext(TypeNivelGravedad.INFO, getLiteral("msg.seleccioneElemento"));
        } else {
            data.getNormativas().remove(normativaGridSeleccionada);
            normativaGridSeleccionada = null;
            addGlobalMessage(getLiteral("msg.eliminaciocorrecta"));
        }
    }

    public void bajarNormativa() {
        if (normativaGridSeleccionada == null) {
            UtilJSF.addMessageContext(TypeNivelGravedad.INFO, getLiteral("msg.seleccioneElemento"));
        } else {
            int posicion = this.data.getNormativas().indexOf(normativaGridSeleccionada);
            if (posicion == -1) {
                return;
            }

            if (posicion < this.data.getNormativas().size() - 1) {
                //Mientras no sea el ultimo elemento, se puede bajar
                this.data.getNormativas().remove(posicion);
                this.data.getNormativas().add(posicion + 1, normativaGridSeleccionada);
            }
        }
    }

    public void subirNormativa() {
        if (normativaGridSeleccionada == null) {
            UtilJSF.addMessageContext(TypeNivelGravedad.INFO, getLiteral("msg.seleccioneElemento"));
        } else {
            int posicion = this.data.getNormativas().indexOf(normativaGridSeleccionada);
            if (posicion == -1) {
                return;
            }

            if (posicion != 0) {
                //Mientras no sea el primer elemento, se puede subir
                this.data.getNormativas().remove(posicion);
                this.data.getNormativas().add(posicion - 1, normativaGridSeleccionada);
            }
        }
    }

    //DOCUMENTO
    public void returnDialogDocumento(final SelectEvent event) {
        final DialogResult respuesta = (DialogResult) event.getObject();
        if (!respuesta.isCanceled()) {
            // Verificamos si se ha modificado
            ProcedimientoDocumentoDTO doc = (ProcedimientoDocumentoDTO) respuesta.getResult();
            if (doc != null) {
                if (data.getDocumentos() == null) {
                    data.setDocumentos(new ArrayList<>());
                }
                data.agregarDocumento(doc);
            }
        }
    }


    public void abrirDialogDocumento(TypeModoAcceso modoAcceso) {
        if (estadoModoConsulta.isEscrituraRestringida()) {
            if (modoAcceso == TypeModoAcceso.ALTA) {
                impedirEscrituraPorModoConsulta();
                return;
            }

            modoAcceso = TypeModoAcceso.CONSULTA;
        }
        final Map<String, String> params = new HashMap<>();
        params.put(TypeParametroVentana.ID.toString(), data.getCodigo() == null ? "" : data.getCodigoWF().toString());
        if (modoAcceso == TypeModoAcceso.CONSULTA || modoAcceso == TypeModoAcceso.EDICION) {
            UtilJSF.anyadirMochila("documento", this.documentoSeleccionado.clone());
        }
        params.put(TypeParametroVentana.TIPO.toString(), "SERV_DOC");

        UtilJSF.openDialog("dialogDocumentoProcedimiento", modoAcceso, params, true, 800, 380);
    }

    public void nuevoDocumento() {
        abrirDialogDocumento(TypeModoAcceso.ALTA);
    }

    public void editarDocumento() {
        if (documentoSeleccionado == null) {
            UtilJSF.addMessageContext(TypeNivelGravedad.INFO, getLiteral("msg.seleccioneElemento"));
        } else {
            abrirDialogDocumento(TypeModoAcceso.EDICION);
        }
    }

    public void consultarDocumento() {
        if (documentoSeleccionado == null) {
            UtilJSF.addMessageContext(TypeNivelGravedad.INFO, getLiteral("msg.seleccioneElemento"));
        } else {
            abrirDialogDocumento(TypeModoAcceso.CONSULTA);
        }
    }

    public void borrarDocumento() {
        if (documentoSeleccionado == null) {
            UtilJSF.addMessageContext(TypeNivelGravedad.INFO, getLiteral("msg.seleccioneElemento"));
        } else {
            data.getDocumentos().remove(documentoSeleccionado);
            documentoSeleccionado = null;
            addGlobalMessage(getLiteral("msg.eliminaciocorrecta"));
        }
    }

    public void bajarDocumento() {
        if (documentoSeleccionado == null) {
            UtilJSF.addMessageContext(TypeNivelGravedad.INFO, getLiteral("msg.seleccioneElemento"));
        } else {
            int posicion = this.data.getDocumentos().indexOf(documentoSeleccionado);
            if (posicion == -1) {
                return;
            }

            if (posicion < this.data.getDocumentos().size() - 1) {
                //Mientras no sea el ultimo elemento, se puede bajar
                this.data.getDocumentos().remove(posicion);
                this.data.getDocumentos().add(posicion + 1, documentoSeleccionado);
            }
        }
    }

    public void subirDocumento() {
        if (documentoSeleccionado == null) {
            UtilJSF.addMessageContext(TypeNivelGravedad.INFO, getLiteral("msg.seleccioneElemento"));
        } else {
            int posicion = this.data.getDocumentos().indexOf(documentoSeleccionado);
            if (posicion == -1) {
                return;
            }

            if (posicion != 0) {
                //Mientras no sea el primer elemento, se puede subir
                this.data.getDocumentos().remove(posicion);
                this.data.getDocumentos().add(posicion - 1, documentoSeleccionado);
            }
        }
    }

    // TASA DEL SERVICIO
    public void returnDialogTasaServicio(final SelectEvent event) {
        final DialogResult respuesta = (DialogResult) event.getObject();
        if (!respuesta.isCanceled()) {
            TasaServicioDTO tasa = (TasaServicioDTO) respuesta.getResult();
            if (tasa != null) {
                data.setTasaServicio(tasa);
                tasaServicioSeleccionada = tasa;
            }
        }
    }

    public void abrirDialogTasaServicio(TypeModoAcceso modoAcceso) {
        if (estadoModoConsulta.isEscrituraRestringida()) {
            if (modoAcceso == TypeModoAcceso.ALTA) {
                impedirEscrituraPorModoConsulta();
                return;
            }

            modoAcceso = TypeModoAcceso.CONSULTA;
        }
        final Map<String, String> params = new HashMap<>();
        params.put(TypeParametroVentana.ID.toString(), data.getCodigo() == null ? "" : data.getCodigo().toString());
        if (modoAcceso == TypeModoAcceso.CONSULTA || modoAcceso == TypeModoAcceso.EDICION) {
            UtilJSF.anyadirMochila("tasaServicio", this.tasaServicioSeleccionada);
        }
        UtilJSF.openDialog("dialogTasaServicio", modoAcceso, params, true, 800, 500);
    }

    public void nuevaTasaServicio() {
        if (data.getTasaServicio() != null) {
            UtilJSF.addMessageContext(TypeNivelGravedad.WARNING, getLiteral("dialogServicio.error.tasa.soloUna"));
            return;
        }
        abrirDialogTasaServicio(TypeModoAcceso.ALTA);
    }

    public void editarTasaServicio() {
        if (tasaServicioSeleccionada == null) {
            UtilJSF.addMessageContext(TypeNivelGravedad.INFO, getLiteral("msg.seleccioneElemento"));
        } else {
            abrirDialogTasaServicio(TypeModoAcceso.EDICION);
        }
    }

    public void consultarTasaServicio() {
        if (tasaServicioSeleccionada == null) {
            UtilJSF.addMessageContext(TypeNivelGravedad.INFO, getLiteral("msg.seleccioneElemento"));
        } else {
            abrirDialogTasaServicio(TypeModoAcceso.CONSULTA);
        }
    }

    public void borrarTasaServicio() {
        data.setTasaServicio(null);
        tasaServicioSeleccionada = null;
        addGlobalMessage(getLiteral("msg.eliminaciocorrecta"));
    }

    //DOCUMENTO LOPD
    public void returnDialogDocumentoLOPD(final SelectEvent event) {
        final DialogResult respuesta = (DialogResult) event.getObject();
        if (!respuesta.isCanceled()) {
            // Verificamos si se ha modificado
            ProcedimientoDocumentoDTO doc = (ProcedimientoDocumentoDTO) respuesta.getResult();
            if (doc != null) {
                if (data.getDocumentos() == null) {
                    data.setDocumentos(new ArrayList<>());
                }
                data.agregarDocumentoLOPD(doc);
            }
        }
    }

    public void abrirDialogDocumentoLOPD(TypeModoAcceso modoAcceso) {
        if (estadoModoConsulta.isEscrituraRestringida()) {
            if (modoAcceso == TypeModoAcceso.ALTA) {
                impedirEscrituraPorModoConsulta();
                return;
            }

            modoAcceso = TypeModoAcceso.CONSULTA;
        }
        final Map<String, String> params = new HashMap<>();
        params.put("ID", data.getCodigo() == null ? "" : data.getCodigo().toString());
        if (modoAcceso == TypeModoAcceso.CONSULTA || modoAcceso == TypeModoAcceso.EDICION) {
            UtilJSF.anyadirMochila("documento", this.documentoLOPDSeleccionado.clone());
        }
        params.put(TypeParametroVentana.TIPO.toString(), "SERV_DOC");
        UtilJSF.openDialog("dialogDocumentoProcedimientoLOPD", modoAcceso, params, true, 800, 350);
    }

    public void nuevoDocumentoLOPD() {
        abrirDialogDocumentoLOPD(TypeModoAcceso.ALTA);
    }

    public void editarDocumentoLOPD() {
        if (documentoLOPDSeleccionado == null) {
            UtilJSF.addMessageContext(TypeNivelGravedad.INFO, getLiteral("msg.seleccioneElemento"));
        } else {
            abrirDialogDocumentoLOPD(TypeModoAcceso.EDICION);
        }
    }

    public void consultarDocumentoLOPD() {
        if (documentoLOPDSeleccionado == null) {
            UtilJSF.addMessageContext(TypeNivelGravedad.INFO, getLiteral("msg.seleccioneElemento"));
        } else {
            abrirDialogDocumentoLOPD(TypeModoAcceso.CONSULTA);
        }
    }

    public void borrarDocumentoLOPD() {
        if (documentoLOPDSeleccionado == null) {
            UtilJSF.addMessageContext(TypeNivelGravedad.INFO, getLiteral("msg.seleccioneElemento"));
        } else {
            data.getDocumentosLOPD().remove(documentoLOPDSeleccionado);
            documentoLOPDSeleccionado = null;
            addGlobalMessage(getLiteral("msg.eliminaciocorrecta"));
        }
    }


    /********************************************************************************************************************************
     * Funciones relativas a las asignaciones temáticas
     *********************************************************************************************************************************/


    public void abrirSeleccionTematica(TemaGridDTO temaPadre, TypeModoAcceso modoAcceso) {
        final Map<String, String> params = new HashMap<>();
        UtilJSF.anyadirMochila("temaPadre", temaPadre);
        UtilJSF.anyadirMochila("temasRelacionados", new ArrayList<>(data.getTemas()));
        UtilJSF.openDialog("/comun/dialogSeleccionarTemaMultiple", modoAcceso, params, true, 740, 500);

    }

    public void altaTematicas(TemaGridDTO temaPadre) {
        this.abrirSeleccionTematica(temaPadre, TypeModoAcceso.ALTA);
    }

    /**
     * Método para consultar el detalle de un tema en una UA
     */
    public void consultarTema(Integer index) {
        if (temasTabla == null || temasTabla.get(index) == null) {
            UtilJSF.addMessageContext(TypeNivelGravedad.INFO, getLiteral("msg.seleccioneElemento"));
        } else {
            final Map<String, String> params = new HashMap<>();
            TemaGridDTO tema = (TemaGridDTO) temasTabla.get(index).getData();
            params.put("ID", tema.getCodigo().toString());
            UtilJSF.openDialog("/entidades/dialogTema", TypeModoAcceso.CONSULTA, params, true, 700, 300);
        }
    }

    /**
     * Método para borrar un tema en una UA
     */
    public void borrarTema() {
        if (temaSeleccionado == null) {
            UtilJSF.addMessageContext(TypeNivelGravedad.INFO, getLiteral("msg.seleccioneElemento"));
        } else {
            data.getTemas().remove(temaSeleccionado);
            temaSeleccionado = null;
            construirArbol();
            addGlobalMessage(getLiteral("msg.eliminaciocorrecta"));
        }
    }

    public void returnDialogTemas(final SelectEvent event) {
        DialogResult resultado = (DialogResult) event.getObject();
        if (!resultado.isCanceled()) {
            List<TemaGridDTO> temasSeleccionados = (List<TemaGridDTO>) resultado.getResult();
            TemaGridDTO temaPadre = (TemaGridDTO) UtilJSF.getValorMochilaByKey("temaPadre");
            UtilJSF.vaciarMochila();

            for (TemaGridDTO tema : temasSeleccionados) {
                if (!data.getTemas().contains(tema)) {
                    data.getTemas().add(tema);
                }
            }
            List<TemaGridDTO> temasBorrado = new ArrayList<>();
            for (TemaGridDTO tema : data.getTemas()) {
                if (Arrays.asList(tema.getMathPath().split(";")).contains(temaPadre.getCodigo().toString()) && !temasSeleccionados.contains(tema)) {
                    temasBorrado.add(tema);
                }
            }
            data.getTemas().removeAll(temasBorrado);
            temasPadreAnyadidos.clear();
            construirArbol();
        }

    }

    private void construirArbol() {
        roots = new ArrayList<>();
        UtilsArbolTemas.construirArbol(roots, temasPadre, temasPadreAnyadidos, data.getTemas(), temaServiceFacade);
    }

    /**
     * Se muestra el boton si:
     * <ul>
     *     <li>Es adm. contenido</li>
     *     <li>Si es gestor, solo puede editar si está en modificación</li>
     * </ul>
     *
     * @return
     */
    public boolean mostrarBotonGuardar() {
        if (isModoConsulta()) {
            return false;
        }

        if (this.isGestor()) {
            return this.data.getEstado() == TypeProcedimientoEstado.MODIFICACION;
        } else {
            return true;
        }
    }

    public List<TipoProcedimientoDTO> getListTipoProcedimiento() {
        return listTipoProcedimiento;
    }

    public void setListTipoProcedimiento(List<TipoProcedimientoDTO> listTipoProcedimiento) {
        this.listTipoProcedimiento = listTipoProcedimiento;
    }

    public NormativaGridDTO getNormativaGridSeleccionada() {
        return normativaGridSeleccionada;
    }

    public void setNormativaGridSeleccionada(NormativaGridDTO normativaGridSeleccionada) {
        this.normativaGridSeleccionada = normativaGridSeleccionada;
    }


    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public TipoMateriaSIAGridDTO getMateriaSIAGridSeleccionada() {
        return materiaSIAGridSeleccionada;
    }

    public void setMateriaSIAGridSeleccionada(TipoMateriaSIAGridDTO materiaSIAGridSeleccionada) {
        this.materiaSIAGridSeleccionada = materiaSIAGridSeleccionada;
    }

    public String getTextoValor() {
        return textoValor;
    }

    public void setTextoValor(String textoValor) {
        this.textoValor = textoValor;
    }

    public ServicioDTO getData() {
        return data;
    }

    public void setData(ServicioDTO data) {
        this.data = data;
    }

    public String getObjeto() {
        return objeto;
    }

    public void setObjeto(String objeto) {
        this.objeto = objeto;
    }

    public String getDestinatarios() {
        return destinatarios;
    }

    public void setDestinatarios(String destinatarios) {
        this.destinatarios = destinatarios;
    }

    public String getTermino() {
        return termino;
    }

    public void setTermino(String termino) {
        this.termino = termino;
    }

    public String getLegitimacion() {
        return legitimacion;
    }

    public void setLegitimacion(String legitimacion) {
        this.legitimacion = legitimacion;
    }

    public String getValidacion() {
        return validacion;
    }

    public void setValidacion(String validacion) {
        this.validacion = validacion;
    }

    public String getTipoProcedimientoSeleccionado() {
        return tipoProcedimientoSeleccionado;
    }

    public void setTipoProcedimientoSeleccionado(String tipoProcedimientoSeleccionado) {
        this.tipoProcedimientoSeleccionado = tipoProcedimientoSeleccionado;
    }

    public NormativaDTO getNormativaSeleccionada() {
        return normativaSeleccionada;
    }

    public void setNormativaSeleccionada(NormativaDTO normativaSeleccionada) {
        this.normativaSeleccionada = normativaSeleccionada;
    }

    public ProcedimientoDocumentoDTO getDocumentoSeleccionado() {
        return documentoSeleccionado;
    }

    public void setDocumentoSeleccionado(ProcedimientoDocumentoDTO documentoSeleccionado) {
        this.documentoSeleccionado = documentoSeleccionado;
    }

    public ProcedimientoTramiteDTO getTramiteSeleccionado() {
        return tramiteSeleccionado;
    }

    public void setTramiteSeleccionado(ProcedimientoTramiteDTO tramiteSeleccionado) {
        this.tramiteSeleccionado = tramiteSeleccionado;
    }


    public List<TipoFormaInicioDTO> getListTipoFormaInicio() {
        return listTipoFormaInicio;
    }

    public void setListTipoFormaInicio(List<TipoFormaInicioDTO> listTipoFormaInicio) {
        this.listTipoFormaInicio = listTipoFormaInicio;
    }

    public List<TipoSilencioAdministrativoDTO> getListTipoSilencio() {
        return listTipoSilencio;
    }

    public void setListTipoSilencio(List<TipoSilencioAdministrativoDTO> listTipoSilencio) {
        this.listTipoSilencio = listTipoSilencio;
    }

    public List<TipoLegitimacionDTO> getListTipoLegitimacion() {
        return listTipoLegitimacion;
    }

    public void setListTipoLegitimacion(List<TipoLegitimacionDTO> listTipoLegitimacion) {
        this.listTipoLegitimacion = listTipoLegitimacion;
    }

    public TipoPublicoObjetivoEntidadGridDTO getTipoPubObjEntGridSeleccionado() {
        return tipoPubObjEntGridSeleccionado;
    }

    public void setTipoPubObjEntGridSeleccionado(TipoPublicoObjetivoEntidadGridDTO tipoPubObjEntGridSeleccionado) {
        this.tipoPubObjEntGridSeleccionado = tipoPubObjEntGridSeleccionado;
    }

    public ProcedimientoDocumentoDTO getDocumentoLOPDSeleccionado() {
        return documentoLOPDSeleccionado;
    }

    public void setDocumentoLOPDSeleccionado(ProcedimientoDocumentoDTO documentoLOPDSeleccionado) {
        this.documentoLOPDSeleccionado = documentoLOPDSeleccionado;
    }

    public List<TipoViaDTO> getListTipoVia() {
        return listTipoVia;
    }

    public void setListTipoVia(List<TipoViaDTO> listTipoVia) {
        this.listTipoVia = listTipoVia;
    }

    public List<PlatTramitElectronicaDTO> getPlatTramitElectronica() {
        return platTramitElectronica;
    }

    public void setPlatTramitElectronica(List<PlatTramitElectronicaDTO> platTramitElectronica) {
        this.platTramitElectronica = platTramitElectronica;
    }


    public List<String> getCanalesSeleccionados() {
        return canalesSeleccionados;
    }

    public void setCanalesSeleccionados(List<String> canalesSeleccionados) {
        this.canalesSeleccionados = canalesSeleccionados;
    }

    public void cambiaTipo() {
        String cambia = "";
    }

    public List<TemaGridDTO> getTemasPadre() {
        return temasPadre;
    }

    public void setTemasPadre(List<TemaGridDTO> temasPadre) {
        this.temasPadre = temasPadre;
    }

    public TreeNode getTemaSeleccionado() {
        return temaSeleccionado;
    }

    public void setTemaSeleccionado(TreeNode temaSeleccionado) {
        this.temaSeleccionado = temaSeleccionado;
    }

    public List<TreeNode> getRoots() {
        return roots;
    }

    public void setRoots(List<TreeNode> roots) {
        this.roots = roots;
    }

    public List<TreeNode> getTemasTabla() {
        return temasTabla;
    }

    public void setTemasTabla(List<TreeNode> temasTabla) {
        this.temasTabla = temasTabla;
    }

    public Literal getComunUA() {
        return comunUA;
    }

    public void setComunUA(Literal comunUA) {
        this.comunUA = comunUA;
    }

    public String getUaRaiz() {
        return uaRaiz;
    }

    public void setUaRaiz(String uaRaiz) {
        this.uaRaiz = uaRaiz;
    }

    public Literal getLopdDerechos() {
        return lopdDerechos;
    }

    public void setLopdDerechos(Literal lopdDerechos) {
        this.lopdDerechos = lopdDerechos;
    }

    public Literal getLopdInfoAdicional() {
        return lopdInfoAdicional;
    }

    public void setLopdInfoAdicional(Literal lopdInfoAdicional) {
        this.lopdInfoAdicional = lopdInfoAdicional;
    }


    public Integer getOpcionTelematica() {
        return opcionTelematica;
    }

    public void setOpcionTelematica(Integer opcionTelematica) {
        this.opcionTelematica = opcionTelematica;
    }

    public boolean isMostrarRefreshSIA() {
        return mostrarRefreshSIA;
    }

    public void setMostrarRefreshSIA(boolean mostrarRefreshSIA) {
        this.mostrarRefreshSIA = mostrarRefreshSIA;
    }

    public Literal getResponsableUA() {
        return responsableUA;
    }

    public void setResponsableUA(Literal responsableUA) {
        this.responsableUA = responsableUA;
    }

    public Literal getLopdResponsable() {
        return lopdResponsable;
    }

    public void setLopdResponsable(Literal lopdResponsable) {
        this.lopdResponsable = lopdResponsable;
    }

    public String getIcono(TemaGridDTO valor) {
        if (valor.getTipoMateriaSIA() == null) {
            return "";
        } else {
            return Constantes.INDEXAR_SIA_ICONO;
        }
    }

    public String getTooltip(TemaGridDTO valor) {
        if (valor.getTipoMateriaSIA() == null) {
            return "";
        } else {
            return "SIA: " + valor.getTipoMateriaSIA().getDescripcion().getTraduccion(this.getIdioma()) + " - " + valor.getTipoMateriaSIA().getCodigoSIA();
        }
    }

    public String getIconoSIA() {
        return Constantes.INDEXAR_SIA_ICONO;
    }

    public String getEstadoProcedimiento() {
        return estadoProcedimiento;
    }

    public void setEstadoProcedimiento(String estadoProcedimiento) {
        this.estadoProcedimiento = estadoProcedimiento;
    }

    public boolean isMostrarBtnFlujo() {
        if (this.data.getEstado() == TypeProcedimientoEstado.PUBLICADO && TypeProcedimientoEstado.PUBLICADO_PENDIENTE_PUBLICAR.toString().equals(this.estadoProcedimiento)) {
            //Si el estado es PUBLICADO y esta el procedimiento en PUBLICADO y PENDINETE PUBLICAR, es decir, no se puede mover el publicado
            return false;
        }

        if (this.isGestor()) {
            if (this.data.getComun() == 1) {
                // Si es común, no mostrar botón
                return false;
            }
            if (this.data.getEstado() == TypeProcedimientoEstado.PENDIENTE_CERRAR ||
                    this.data.getEstado() == TypeProcedimientoEstado.PENDIENTE_PUBLICAR) {
                // En caso de estar pendiente de cerrar o publicar, no mostrar botón
                return false;
            }
            return true;
        }
        if (this.isInformador()) {
            return false;
        }
        if (this.isAdministradorContenidos()) {
            return true;
        }
        return false;
    }

    public boolean isTotalHabilitadoComunes() {
        if (this.isGestor()) {
            return true;
        } else if (this.isInformador()) {
            return false;
        } else if (this.isAdministradorContenidos()) {
            return true;
        } else {
            return false;
        }
    }

    public boolean isMostrarBtnMensajes() {
        if (this.data == null || this.data.getCodigo() == null) {
            return false;
        }

        if (this.isGestor() || this.isAdministradorContenidos()) {
            return true;
        } else {
            return false;
        }
    }

    public Literal getComunLOPD() {
        return comunLOPD;
    }

    public void setComunLOPD(Literal comunLOPD) {
        this.comunLOPD = comunLOPD;
    }

    public boolean mostrarBtnSIA() {
        return puedeEnviarSIA() && !mostrarRefreshSIA && !isInformador();
    }

    private boolean puedeEnviarSIA() {
        return data != null && data.getCodigo() != null && data.getCodigoSIA() == null && estadosProcedimiento != null
                && ((!estadosProcedimiento.contains(TypeProcedimientoEstado.PUBLICADO_MODIFICACION.toString()) && !estadosProcedimiento.contains(TypeProcedimientoEstado.PUBLICADO_PENDIENTE_PUBLICAR.toString()) && !estadosProcedimiento.contains(TypeProcedimientoEstado.CERRADO.toString()))
                && (data.getEstado() == TypeProcedimientoEstado.PENDIENTE_PUBLICAR || data.getEstado() == TypeProcedimientoEstado.MODIFICACION));
    }

    public TasaServicioDTO getTasaServicioSeleccionada() {
        return tasaServicioSeleccionada;
    }

    public void setTasaServicioSeleccionada(TasaServicioDTO tasaServicioSeleccionada) {
        this.tasaServicioSeleccionada = tasaServicioSeleccionada;
    }

    public List<SeccionResponsableDTO> completeSeccionResponsable(String texto) {
        if (isSeccionResponsableBloqueada()) {
            return new ArrayList<>();
        }

        SeccionResponsableFiltro filtro = new SeccionResponsableFiltro();
        filtro.setIdioma(getIdioma());
        filtro.setTexto(texto);
        filtro.setEstado(TypeEstadoSeccionResp.ACEPTADA);
        filtro.setSoloVigentes(true);
        filtro.setPaginaFirst(0);
        filtro.setPaginaTamanyo(20);
        filtro.setOrderBy("descripcion");
        filtro.setAscendente(true);

        List<SeccionResponsableDTO> resultados = new ArrayList<>();

        for (SeccionResponsableGridDTO fila :
                seccionResponsableService.findByFiltroSinError(filtro).getItems()) {
            SeccionResponsableDTO seccion = new SeccionResponsableDTO();
            seccion.setCodigo(fila.getCodigo());
            seccion.setDescripcion(fila.getDescripcion());
            seccion.setEstado(fila.getEstado());
            seccion.setFechaCreacion(fila.getFechaCreacion());
            seccion.setFechaCaducidad(fila.getFechaCaducidad());
            resultados.add(seccion);
        }

        return resultados;
    }

    public void abrirPropuestaSeccionResponsable() {
        if (isModoConsulta() || isSeccionResponsableBloqueada()) {
            return;
        }

        Map<String, String> params = new HashMap<>();

        UtilJSF.openDialog(
                "/maestras/dialogPropuestaSeccionResponsable",
                TypeModoAcceso.ALTA,
                params,
                true,
                950,
                650);
    }

    public void returnPropuestaSeccionResponsable(SelectEvent event) {
        if (isModoConsulta() || isSeccionResponsableBloqueada()) {
            return;
        }

        if (event == null || event.getObject() == null) {
            return;
        }

        DialogResult resultado = (DialogResult) event.getObject();

        if (resultado.isCanceled()) {
            return;
        }

        if (!(resultado.getResult() instanceof SeccionResponsableDTO)) {
            LOG.error("El diálogo de propuesta no devolvió una sección responsable");
            UtilJSF.addMessageContext(
                    TypeNivelGravedad.ERROR,
                    getLiteral("error.intern"));
            return;
        }

        SeccionResponsableDTO propuesta =
                (SeccionResponsableDTO) resultado.getResult();

        if (propuesta.getCodigo() == null || propuesta.getEstado() != TypeEstadoSeccionResp.PENDIENTE) {
            LOG.error("El diálogo no devolvió una propuesta guardada y pendiente");
            UtilJSF.addMessageContext(TypeNivelGravedad.ERROR, getLiteral("error.intern"));
            return;
        }

        // La sección ya existe; queda pendiente guardar únicamente su asociación.
        data.setPropuestaSeccionResponsable(propuesta);
    }

    public boolean isPropuestaSeccionSinGuardar() {
        return data != null && data.getPropuestaSeccionResponsable() != null;
    }

    public void quitarPropuestaSeccionResponsable() {
        if (!isModoConsulta() && isPropuestaSeccionSinGuardar()) {
            data.setPropuestaSeccionResponsable(null);
        }
    }

    public boolean isSeccionResponsableBloqueada() {
        return isPropuestaSeccionSinGuardar() || isSeccionResponsablePendiente();
    }


    public boolean isSeccionResponsableCaducada() {
        return data != null && data.getSeccionResponsable() != null
                && data.getSeccionResponsable().getFechaCaducidad() != null
                && data.getSeccionResponsable().getFechaCaducidad().before(new Date());
    }

    private boolean comprobarCaducidadSeccionParaFlujo() {
        if (data != null && data.getEstado() == TypeProcedimientoEstado.MODIFICACION
                && isSeccionResponsableCaducada()) {
            UtilJSF.addMessageContext(TypeNivelGravedad.WARNING,
                    getLiteral("seccionResponsable.cambiarCaducada"));
            return false;
        }
        return true;
    }

    public boolean isSeccionResponsablePendiente() {
        return data != null
                && data.getSeccionResponsable() != null
                && data.getSeccionResponsable().getEstado()
                == TypeEstadoSeccionResp.PENDIENTE;
    }

}

