package es.caib.rolsac2.persistence.repository;

import es.caib.rolsac2.commons.plugins.indexacion.api.model.ResultadoAccion;
import es.caib.rolsac2.commons.plugins.sia.api.model.ResultadoSIA;
import es.caib.rolsac2.persistence.converter.*;
import es.caib.rolsac2.persistence.model.*;
import es.caib.rolsac2.persistence.model.pk.JProcedimientoCategoriaPDUPK;
import es.caib.rolsac2.persistence.model.pk.JProcedimientoNormativaPK;
import es.caib.rolsac2.persistence.model.pk.JProcedimientoPublicoObjectivoPK;
import es.caib.rolsac2.persistence.model.traduccion.*;
import es.caib.rolsac2.service.model.*;
import es.caib.rolsac2.service.model.auditoria.AuditoriaCambio;
import es.caib.rolsac2.service.model.auditoria.AuditoriaValorCampo;
import es.caib.rolsac2.service.model.filtro.ProcedimientoFiltro;
import es.caib.rolsac2.service.model.filtro.ProcesoSolrFiltro;
import es.caib.rolsac2.service.model.types.*;
import es.caib.rolsac2.service.utils.UtilJSON;
import org.apache.commons.lang3.BooleanUtils;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.ejb.Local;
import javax.ejb.Stateless;
import javax.ejb.TransactionAttribute;
import javax.ejb.TransactionAttributeType;
import javax.inject.Inject;
import javax.persistence.Query;
import javax.persistence.TypedQuery;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.text.DateFormat;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.atomic.AtomicLong;

/**
 * ImplementaciÃ³n del repositorio de Personal.
 *
 * @author Indra
 */
@Stateless
@Local(ProcedimientoRepository.class)
@TransactionAttribute(TransactionAttributeType.MANDATORY)
public class ProcedimientoRepositoryBean extends AbstractCrudRepository<JProcedimiento, Long> implements ProcedimientoRepository {

    private static final Logger LOG = LoggerFactory.getLogger(ProcedimientoRepositoryBean.class);
    private static final AtomicLong convertDtoCalls = new AtomicLong(0);
    private static final AtomicLong convertDtoTotalTime = new AtomicLong(0);

    @Inject
    FicheroExternoRepository ficheroExternoRepository;

    @Inject
    ConfiguracionGlobalRepository confGlobalRepository;

    @Inject
    ProcedimientoConverter converter;

    @Inject
    TipoMateriaSIAConverter converterSIA;

    @Inject
    CategoriaPduConverter converterCategoriaPdu;

    @Inject
    TipoPublicoObjetivoEntidadConverter publicoObjetivoConverter;

    @Inject
    NormativaConverter normativaConverter;

    @Inject
    CategoriaPduConverter categoriaPDUConverter;

    @Inject
    PlatTramitElectronicaConverter platTramitElectronicaConverter;

    @Inject
    TipoFormaInicioConverter tipoFormaInicioConverter;

    @Inject
    TipoSilencioAdministrativoConverter tipoSilencioAdministrativoConverter;

    @Inject
    TipoProcedimientoConverter tipoProcedimientoConverter;

    @Inject
    TipoViaConverter tipoViaConverter;

    @Inject
    TipoTramitacionConverter tipoTramitacionConverter;

    @Inject
    TipoLegitimacionConverter tipoLegitimacionConverter;

    @Inject
    ProcedimientoTramiteConverter procedimientoTramiteConverter;

    @Inject
    SeccionResponsableConverter seccionResponsableConverter;

    protected ProcedimientoRepositoryBean() {
        super(JProcedimiento.class);
    }

    /**
     * Dependiendo de si es debug o no, activa o desactiva el log de debug
     */
    private boolean debugActivo = false;

    private void checkDebug() {
        try {
            ConfiguracionGlobalGridDTO x = confGlobalRepository.findByPropiedad(TypePropiedadConfiguracion.DEBUG_ACTIVO.toString());
            if (x != null) {
                String debug_activo = x.getValor();

                if (debug_activo != null && debug_activo.equalsIgnoreCase("S")) {
                    debugActivo = true;
                }
            }
        } catch (Exception e) {
            debugActivo = false;
        }
    }

    @Override
    public List<ServicioGridDTO> findServiciosPagedByFiltro(ProcedimientoFiltro filtro) {
        Query query = getQuery(false, filtro);
        query.setFirstResult(filtro.getPaginaFirst());
        query.setMaxResults(filtro.getPaginaTamanyo());

        List<Object[]> jprocs = query.getResultList();
        List<ServicioGridDTO> procs = new ArrayList<>();
        if (jprocs != null) {
            for (Object[] jproc : jprocs) {
                ServicioGridDTO procedimientoGridDTO = new ServicioGridDTO();
                procedimientoGridDTO.setCodigo((Long) jproc[0]);
                procedimientoGridDTO.setCodigoWFPub((Long) jproc[1]);
                procedimientoGridDTO.setCodigoWFMod((Long) jproc[2]);
                procedimientoGridDTO.setEstado((String) jproc[3]);
                procedimientoGridDTO.setTipo((String) jproc[4]);
                procedimientoGridDTO.setCodigoSIA((Integer) jproc[5]);
                procedimientoGridDTO.setEstadoSIA((String) jproc[6]);
                procedimientoGridDTO.setSiaFecha((Date) jproc[7]);
                String t1 = (String) jproc[8]; //Nombre wf publicado
                String t2 = (String) jproc[9]; //Nombre wf en edicion
                String nombre;
                if (t1 != null && !t1.isEmpty()) {
                    nombre = t1;
                } else {
                    nombre = t2;
                }
                procedimientoGridDTO.setNombre(nombre);
                procedimientoGridDTO.setFechaActualizacion((Date) jproc[12]);
                Integer comun1 = (Integer) jproc[13];
                Integer comun2 = (Integer) jproc[14];
                Boolean comun = null;
                if (comun1 != null) {
                    comun = (comun1 == 1);
                } else if (comun2 != null) {
                    comun = (comun2 == 1);
                }
                procedimientoGridDTO.setComun(comun);

                procedimientoGridDTO.setFechaPublicacion((Date) jproc[16]);
                procedimientoGridDTO.setFechaDespublicacion((Date) jproc[17]);
                procedimientoGridDTO.setMensajesPendienteGestor((Boolean) jproc[18]);
                procedimientoGridDTO.setMensajesPendienteSupervisor((Boolean) jproc[19]);
                String uaInstructorPub = (String) jproc[20];
                String uaInstructorMod = (String) jproc[21];
                String uaInstructor;
                if (uaInstructorPub != null && !uaInstructorPub.isEmpty()) {
                    uaInstructor = uaInstructorPub;
                } else {
                    uaInstructor = uaInstructorMod;
                }
                procedimientoGridDTO.setUaInstructor(uaInstructor);


                procs.add(procedimientoGridDTO);
            }
        }
        return procs;
    }

    @Override
    public List<ProcedimientoGridDTO> findProcedimientosPagedByFiltro(ProcedimientoFiltro filtro) {
        Query query = getQuery(false, filtro);
        query.setFirstResult(filtro.getPaginaFirst());
        query.setMaxResults(filtro.getPaginaTamanyo());

        List<Object[]> jprocs = query.getResultList();
        List<ProcedimientoGridDTO> procs = new ArrayList<>();
        if (jprocs != null) {
            for (Object[] jproc : jprocs) {
                ProcedimientoGridDTO procedimientoGridDTO = new ProcedimientoGridDTO();
                procedimientoGridDTO.setCodigo((Long) jproc[0]);
                procedimientoGridDTO.setCodigoWFPub((Long) jproc[1]);
                procedimientoGridDTO.setCodigoWFMod((Long) jproc[2]);
                procedimientoGridDTO.setEstado((String) jproc[3]);
                procedimientoGridDTO.setTipo((String) jproc[4]);
                procedimientoGridDTO.setCodigoSIA((Integer) jproc[5]);
                procedimientoGridDTO.setEstadoSIA((String) jproc[6]);
                procedimientoGridDTO.setSiaFecha((Date) jproc[7]);
                String t1 = (String) jproc[8]; //Nombre wf publicado
                String t2 = (String) jproc[9]; //Nombre wf en edicion
                String nombre;
                if (t1 != null && !t1.isEmpty()) {
                    nombre = t1;
                } else {
                    nombre = t2;
                }
                procedimientoGridDTO.setNombre(nombre);
                String tipo1 = (String) jproc[10]; //Nombre wf publicado
                String tipo2 = (String) jproc[11]; //Nombre wf en edicion
                String tipoProcedimiento;
                if (tipo1 != null && !tipo1.isEmpty()) {
                    tipoProcedimiento = tipo1;
                } else {
                    tipoProcedimiento = tipo2;
                }
                procedimientoGridDTO.setTipoProcedimiento(tipoProcedimiento);
                procedimientoGridDTO.setFechaActualizacion((Date) jproc[12]);
                Integer comun1 = (Integer) jproc[13];
                Integer comun2 = (Integer) jproc[14];
                Boolean comun = null;
                if (comun1 != null) {
                    comun = (comun1 == 1);
                } else if (comun2 != null) {
                    comun = (comun2 == 1);
                }
                procedimientoGridDTO.setComun(comun);
                if (jproc[15] != null) {
                    String[] valores = ((String) jproc[15]).split("#");
                    if (valores.length == 3 || valores.length == 2) {
                        if (valores[0] != null) {
                            procedimientoGridDTO.setTramiteInicioCodigo(Long.valueOf(valores[0]));
                        }
                        final SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy HH:mm");
                        if (StringUtils.isNotBlank(valores[1])) {
                            try {
                                Date fecha = sdf.parse((String) valores[1]);
                                procedimientoGridDTO.setTramiteInicioFechaPublicacion(fecha);
                            } catch (ParseException e) {
                                LOG.error("Error parseando en el codigo " + procedimientoGridDTO.getCodigo() + " la fecha Pub Tram :" + valores[1], e);
                            }

                        }
                        if (valores.length == 3 && StringUtils.isNotBlank(valores[2])) {
                            try {
                                Date fecha = sdf.parse(valores[2]);
                                procedimientoGridDTO.setTramiteIniciofechaCierre(fecha);
                            } catch (ParseException e) {
                                LOG.error("Error parseando en el codigo " + procedimientoGridDTO.getCodigo() + " la fecha Cierre Tram :" + valores[1], e);
                            }
                        }
                    }
                }

                procedimientoGridDTO.setFechaPublicacion((Date) jproc[16]);
                procedimientoGridDTO.setFechaDespublicacion((Date) jproc[17]);
                procedimientoGridDTO.setMensajesPendienteGestor((Boolean) jproc[18]);
                procedimientoGridDTO.setMensajesPendienteSupervisor((Boolean) jproc[19]);
                String uaInstructorPub = (String) jproc[20];
                String uaInstructorMod = (String) jproc[21];
                String uaInstructor;
                if (uaInstructorPub != null && !uaInstructorPub.isEmpty()) {
                    uaInstructor = uaInstructorPub;
                } else {
                    uaInstructor = uaInstructorMod;
                }
                procedimientoGridDTO.setUaInstructor(uaInstructor);

                procs.add(procedimientoGridDTO);
            }
        }
        return procs;
    }

    /**
     * Recupera las dos versiones de cada procedimiento seleccionado para exportar.
     * La consulta de filtro determina QUE procedimientos se exportan; esta segunda
     * consulta recupera los workflows reales de esos procedimientos, sin depender
     * de que los LEFT JOIN de la consulta de listado traigan ambas versiones.
     */
    @Override
    public List<ProcedimientoCompletoDTO> findProcedimientosPagedByFiltroExport(ProcedimientoFiltro filtro) {
        Query query = getQuery(false, filtro, true);
        query.setFirstResult(filtro.getPaginaFirst());
        query.setMaxResults(filtro.getPaginaTamanyo());

        // Preservar el orden y la paginacion de los procedimientos filtrados.
        Map<Long, ProcedimientoCompletoDTO> porCodigo = new LinkedHashMap<>();
        List<?> resultados = query.getResultList();
        for (Object resultado : resultados) {
            Long codigo = null;
            if (resultado instanceof Object[]) {
                Object[] columnas = (Object[]) resultado;
                if (columnas.length > 0 && columnas[0] instanceof JProcedimiento) {
                    codigo = ((JProcedimiento) columnas[0]).getCodigo();
                }
            } else if (resultado instanceof JProcedimientoWorkflow) {
                codigo = ((JProcedimientoWorkflow) resultado).getProcedimiento().getCodigo();
            }
            if (codigo != null && !porCodigo.containsKey(codigo)) {
                ProcedimientoCompletoDTO dto = new ProcedimientoCompletoDTO();
                dto.setCodigo(codigo);
                dto.setProcedimientoPub(new ProcedimientoBaseDTO());
                dto.setProcedimientoMod(new ProcedimientoBaseDTO());
                porCodigo.put(codigo, dto);
            }
        }
        if (porCodigo.isEmpty()) {
            return new ArrayList<>();
        }

        // Oracle limita el numero de elementos de IN; no superar 500 por lote.
        List<Long> codigos = new ArrayList<>(porCodigo.keySet());
        String estadoWF = filtro.getEstadoWF();
        boolean incluirPublicado = !"M".equals(estadoWF);
        boolean incluirModificado = !"D".equals(estadoWF);
        int dosVersiones = 0;
        for (int inicio = 0; inicio < codigos.size(); inicio += 500) {
            int fin = Math.min(inicio + 500, codigos.size());
            List<JProcedimientoWorkflow> workflows = entityManager.createQuery(
                            "SELECT wf FROM JProcedimientoWorkflow wf WHERE wf.procedimiento.codigo IN :codigos",
                            JProcedimientoWorkflow.class)
                    .setParameter("codigos", codigos.subList(inicio, fin))
                    .getResultList();
            for (JProcedimientoWorkflow wf : workflows) {
                if (wf.getWorkflow() == null || wf.getProcedimiento() == null) {
                    continue;
                }
                ProcedimientoCompletoDTO dto = porCodigo.get(wf.getProcedimiento().getCodigo());
                if (dto == null) {
                    continue;
                }
                // false = definitivo/publicado; true = modificacion.
                if (!wf.getWorkflow() && incluirPublicado) {
                    dto.setProcedimientoPub(convertDTO(wf, false));
                } else if (wf.getWorkflow() && incluirModificado) {
                    dto.setProcedimientoMod(convertDTO(wf, false));
                }
            }
        }
        List<ProcedimientoCompletoDTO> retorno = new ArrayList<>();
        for (ProcedimientoCompletoDTO dto : porCodigo.values()) {
            boolean publicado = dto.getProcedimientoBaseDTOPub().getCodigo() != null;
            boolean modificado = dto.getProcedimientoBaseDTOMod().getCodigo() != null;
            if (publicado && modificado) {
                dosVersiones++;
            }
            if (publicado || modificado) {
                retorno.add(dto);
            } else {
                LOG.warn("Procedimiento {} seleccionado para exportar sin workflow recuperable", dto.getCodigo());
            }
        }
        LOG.info("Exportacion procedimientos: seleccionados={}, recuperados={}, con ambos workflows={}",
                porCodigo.size(), retorno.size(), dosVersiones);
        return retorno;
    }

    /**
     * Devuelve el usuario del ultimo evento de auditoria de cada procedimiento
     * o servicio. RS2_PRAUDIT esta vinculada al procedimiento, no al workflow.
     * No se ejecuta una consulta por registro: se agrupan los codigos en lotes.
     * <p>
     * Si hay dos auditorias con la misma fecha, se toma la de codigo mayor.
     * Los registros sin auditoria no se incluyen en el mapa.
     */
    @Override
    public Map<Long, String> findUltimosUsuariosAuditoria(Collection<Long> codigos) {
        Map<Long, String> usuarios = new HashMap<>();
        if (codigos == null || codigos.isEmpty()) {
            return usuarios;
        }
        List<Long> listaCodigos = new ArrayList<>(new LinkedHashSet<>(codigos));
        // Oracle limita IN a 1000 elementos: se usan lotes de 500.
        for (int inicio = 0; inicio < listaCodigos.size(); inicio += 500) {
            int fin = Math.min(inicio + 500, listaCodigos.size());
            List<Object[]> resultados = entityManager.createQuery(
                            "SELECT a.procedimiento.codigo, a.usuarioModificacion " +
                                    "FROM JProcedimientoAuditoria a " +
                                    "WHERE a.procedimiento.codigo IN :codigos " +
                                    "AND a.fechaModificacion = (" +
                                    "SELECT MAX(otra.fechaModificacion) FROM JProcedimientoAuditoria otra " +
                                    "WHERE otra.procedimiento.codigo = a.procedimiento.codigo) " +
                                    "ORDER BY a.procedimiento.codigo, a.codigo DESC",
                            Object[].class)
                    .setParameter("codigos", listaCodigos.subList(inicio, fin))
                    .getResultList();
            for (Object[] fila : resultados) {
                Long codigo = (Long) fila[0];
                String usuario = (String) fila[1];
                if (codigo != null && usuario != null && !usuarios.containsKey(codigo)) {
                    usuarios.put(codigo, usuario);
                }
            }
        }
        return usuarios;
    }

    private ExportConversionContext buildExportConversionContext(List<JProcedimientoWorkflow> workflows) {
        ExportConversionContext contexto = new ExportConversionContext();
        if (workflows == null || workflows.isEmpty()) {
            return contexto;
        }

        Set<Long> workflowIds = new LinkedHashSet<>();
        Set<Long> uaIds = new LinkedHashSet<>();
        Set<Long> entidadIds = new LinkedHashSet<>();
        Set<Long> listaDocumentosIds = new LinkedHashSet<>();

        for (JProcedimientoWorkflow workflow : workflows) {
            if (workflow == null || workflow.getCodigo() == null) {
                continue;
            }
            workflowIds.add(workflow.getCodigo());
        }

        preloadWorkflowReferences(workflowIds);

        for (JProcedimientoWorkflow workflow : workflows) {
            if (workflow == null || workflow.getCodigo() == null) {
                continue;
            }

            if (workflow.getUaInstructor() != null && workflow.getUaInstructor().getCodigo() != null) {
                uaIds.add(workflow.getUaInstructor().getCodigo());
                if (workflow.getUaInstructor().getEntidad() != null && workflow.getUaInstructor().getEntidad().getCodigo() != null) {
                    entidadIds.add(workflow.getUaInstructor().getEntidad().getCodigo());
                }
            }
            if (workflow.getUaCompetente() != null && workflow.getUaCompetente().getCodigo() != null) {
                uaIds.add(workflow.getUaCompetente().getCodigo());
            }
            if (workflow.getListaDocumentos() != null && workflow.getListaDocumentos().getCodigo() != null) {
                listaDocumentosIds.add(workflow.getListaDocumentos().getCodigo());
            }
            if (workflow.getListaDocumentosLOPD() != null && workflow.getListaDocumentosLOPD().getCodigo() != null) {
                listaDocumentosIds.add(workflow.getListaDocumentosLOPD().getCodigo());
            }
        }

        preloadUnidadesAdministrativas(uaIds);
        preloadEntidades(entidadIds);

        contexto.publicosObjetivo = getTipoPubObjEntByWFs(workflowIds);
        contexto.normativas = getNormativasByWFs(workflowIds);
        contexto.categoriasPDU = getCategoriasPDUByWFs(workflowIds);
        contexto.temas = getTemasByWFs(workflowIds);

        List<JProcedimientoTramite> tramites = getTramitesByWFs(workflowIds);
        Set<Long> tramiteIds = new LinkedHashSet<>();
        if (tramites != null) {
            for (JProcedimientoTramite tramite : tramites) {
                if (tramite == null) {
                    continue;
                }
                if (tramite.getCodigo() != null) {
                    tramiteIds.add(tramite.getCodigo());
                }
                if (tramite.getListaDocumentos() != null && tramite.getListaDocumentos().getCodigo() != null) {
                    listaDocumentosIds.add(tramite.getListaDocumentos().getCodigo());
                }
                if (tramite.getListaModelos() != null && tramite.getListaModelos().getCodigo() != null) {
                    listaDocumentosIds.add(tramite.getListaModelos().getCodigo());
                }
            }
        }

        contexto.documentos = getDocumentosByListaDocumentosIds(listaDocumentosIds);
        contexto.tasasServicio = getTasasByPadres(workflowIds);
        contexto.tasasTramite = getTasasByPadres(tramiteIds);
        contexto.tramites = buildTramitesExport(tramites, contexto.documentos, contexto.tasasTramite);

        return contexto;
    }

    private ProcedimientoBaseDTO convertDTOExport(JProcedimientoWorkflow jprocWF, ExportConversionContext contexto) {
        long startTotal = System.currentTimeMillis();
        String startMsg = String.format("convertDTO start: codigoWF=%s simplificado=%s", jprocWF != null ? jprocWF.getCodigo() : null, false);
        LOG.info(startMsg);
        writeExportLog(startMsg);
        JProcedimiento jproc = jprocWF.getProcedimiento();
        ProcedimientoBaseDTO proc = createDTO(jproc);

        proc.setCodigoWF(jprocWF.getCodigo());
        proc.setFechaPublicacion(jprocWF.getFechaPublicacion());
        proc.setFechaCaducidad(jprocWF.getFechaCaducidad());
        proc.setFechaActualizacion(jproc.getFechaActualizacion());
        proc.setResponsableEmail(jprocWF.getResponsableEmail());
        proc.setIncidenciasEmail(jprocWF.getIncidenciasEmail());
        proc.setResponsableTelefono(jprocWF.getResponsableTelefono());
        proc.setWorkflow(TypeProcedimientoWorkflow.fromBoolean(jprocWF.getWorkflow()));
        proc.setEstado(TypeProcedimientoEstado.fromString(jprocWF.getEstado()));
        proc.setMensajes(jproc.getMensajes());
        proc.setResponsable(jprocWF.getResponsableNombre());
        proc.setLopdResponsable(jprocWF.getLopdResponsable());
        proc.setComun(jprocWF.getComun());
        if (jprocWF.getTramitElectronica() != null) {
            proc.setTramitElectronica(jprocWF.getTramitElectronica());
        }
        if (jprocWF.getTramitPresencial() != null) {
            proc.setTramitPresencial(jprocWF.getTramitPresencial());
        }
        if (jprocWF.getTramitTelefonica() != null) {
            proc.setTramitTelefonica(jprocWF.getTramitTelefonica());
        }
        if (jprocWF.getUaInstructor() != null) {
            proc.setUaInstructor(jprocWF.getUaInstructor().toDTO());

            if (jprocWF.getUaInstructor().getEntidad() != null && jprocWF.getUaInstructor().getEntidad().getDescripcion() != null) {
                Literal lopdInfoAdicional = new Literal();
                Literal lopdDerechos = new Literal();
                Literal lopdCabecera = new Literal();
                Literal lopdComun = new Literal();

                for (JEntidadTraduccion jtrad : jprocWF.getUaInstructor().getEntidad().getDescripcion()) {
                    lopdInfoAdicional.add(new Traduccion(jtrad.getIdioma(), jtrad.getLopdDestinatario()));
                    lopdDerechos.add(new Traduccion(jtrad.getIdioma(), jtrad.getLopdDerechos()));
                    lopdCabecera.add(new Traduccion(jtrad.getIdioma(), jtrad.getLopdCabecera()));
                    lopdComun.add(new Traduccion(jtrad.getIdioma(), jtrad.getLopdComun()));
                }

                proc.setLopdInfoAdicional(lopdInfoAdicional);
                proc.setLopdDerechos(lopdDerechos);
                proc.setLopdCabecera(lopdCabecera);
                proc.setLopdComun(lopdComun);
            }
        }
        if (jprocWF.getUaCompetente() != null) {
            proc.setUaCompetente(jprocWF.getUaCompetente().toDTO());
        }
        if (jprocWF.getFormaInicio() != null) {
            proc.setIniciacion(tipoFormaInicioConverter.createDTO(jprocWF.getFormaInicio()));
        }
        if (jprocWF.getSilencioAdministrativo() != null) {
            proc.setSilencio(tipoSilencioAdministrativoConverter.createDTO(jprocWF.getSilencioAdministrativo()));
        }
        if (jprocWF.getTipoProcedimiento() != null) {
            proc.setTipoProcedimiento(tipoProcedimientoConverter.createDTO(jprocWF.getTipoProcedimiento()));
        }
        if (jprocWF.getTipoVia() != null) {
            proc.setTipoVia(tipoViaConverter.createDTO(jprocWF.getTipoVia()));
        }
        if (jprocWF.getDatosPersonalesLegitimacion() != null) {
            proc.setDatosPersonalesLegitimacion(tipoLegitimacionConverter.createDTO(jprocWF.getDatosPersonalesLegitimacion()));
        }

        Literal nombreProcedimientoWorkFlow = new Literal();
        Literal requisitos = new Literal();
        Literal objeto = new Literal();
        Literal destinatarios = new Literal();
        Literal terminoResolucion = new Literal();
        Literal observaciones = new Literal();
        Literal keywords = new Literal();
        Literal lopdFinalidad = new Literal();
        Literal lopdDestinatario = new Literal();
        Literal urlPdu = new Literal();
        if (jprocWF.getSeccionResponsable() != null) {
            proc.setSeccionResponsable(seccionResponsableConverter.createDTO(jprocWF.getSeccionResponsable()));
        }
        Literal uaResponsableLiteral = jprocWF.obtenerSeccionResponsableLiteral();

        if (jprocWF.getTraducciones() != null) {
            for (JProcedimientoWorkflowTraduccion trad : jprocWF.getTraducciones()) {
                nombreProcedimientoWorkFlow.add(new Traduccion(trad.getIdioma(), trad.getNombre()));
                requisitos.add(new Traduccion(trad.getIdioma(), trad.getRequisitos()));
                objeto.add(new Traduccion(trad.getIdioma(), trad.getObjeto()));
                destinatarios.add(new Traduccion(trad.getIdioma(), trad.getDestinatarios()));
                terminoResolucion.add(new Traduccion(trad.getIdioma(), trad.getTerminoResolucion()));
                observaciones.add(new Traduccion(trad.getIdioma(), trad.getObservaciones()));
                keywords.add(new Traduccion(trad.getIdioma(), trad.getKeywords()));
                lopdFinalidad.add(new Traduccion(trad.getIdioma(), trad.getLopdFinalidad()));
                lopdDestinatario.add(new Traduccion(trad.getIdioma(), trad.getLopdDestinatario()));
                urlPdu.add(new Traduccion(trad.getIdioma(), trad.getUrlPdu()));
            }
        }
        proc.setNombreProcedimientoWorkFlow(nombreProcedimientoWorkFlow);
        proc.setRequisitos(requisitos);
        proc.setObjeto(objeto);
        proc.setDestinatarios(destinatarios);
        proc.setTerminoResolucion(terminoResolucion);
        proc.setObservaciones(observaciones);
        proc.setKeywords(keywords);
        proc.setLopdFinalidad(lopdFinalidad);
        proc.setLopdDestinatario(lopdDestinatario);
        proc.setUrlPdu(urlPdu);
        proc.setUaResponsableLiteral(uaResponsableLiteral);

        proc.setPublicosObjetivo(contexto.getPublicosObjetivo(jprocWF.getCodigo()));
        proc.setNormativas(contexto.getNormativas(jprocWF.getCodigo()));
        proc.setDocumentos(contexto.getDocumentos(getCodigoListaDocumentos(jprocWF.getListaDocumentos())));
        proc.setDocumentosLOPD(contexto.getDocumentos(getCodigoListaDocumentos(jprocWF.getListaDocumentosLOPD())));
        proc.setCategoriasPDU(contexto.getCategoriasPDU(jprocWF.getCodigo()));

        Collections.sort(proc.getNormativas());
        Collections.sort(proc.getDocumentos());
        Collections.sort(proc.getCategoriasPDU());

        if (jprocWF.getTemas() != null) {
            proc.setTemas(contexto.getTemas(jprocWF.getCodigo()));
        }

        if (proc instanceof ProcedimientoDTO) {
            ((ProcedimientoDTO) proc).setTramites(contexto.getTramites(jprocWF.getCodigo()));

            Collections.sort(((ProcedimientoDTO) proc).getTramites());
            if (((ProcedimientoDTO) proc).getTramites() != null && !((ProcedimientoDTO) proc).getTramites().isEmpty()) {
                for (ProcedimientoTramiteDTO tram : ((ProcedimientoDTO) proc).getTramites()) {
                    if (tram.getListaModelos() != null && !tram.getListaModelos().isEmpty()) {
                        Collections.sort(tram.getListaModelos());
                    }
                    if (tram.getListaDocumentos() != null && !tram.getListaDocumentos().isEmpty()) {
                        Collections.sort(tram.getListaDocumentos());
                    }
                }
            }
            ((ProcedimientoDTO) proc).setHabilitadoApoderado(jprocWF.isHabilitadoApoderado());
            ((ProcedimientoDTO) proc).setHabilitadoFuncionario(jprocWF.getHabilitadoFuncionario());
        }

        ((ProcedimientoBaseDTO) proc).setHabilitadoApoderado(jprocWF.isHabilitadoApoderado());
        ((ProcedimientoBaseDTO) proc).setHabilitadoFuncionario(jprocWF.getHabilitadoFuncionario());

        if (proc instanceof ServicioDTO) {
            ((ServicioDTO) proc).setTramitElectronica(jprocWF.isTramitElectronica());
            ((ServicioDTO) proc).setTramitPresencial(jprocWF.isTramitPresencial());
            ((ServicioDTO) proc).setTramitTelefonica(jprocWF.isTramitTelefonica());
            ((ServicioDTO) proc).setActivoLOPD(jprocWF.getActivoLOPD());

            if (jprocWF.getTramiteElectronico() != null) {
                TipoTramitacionDTO tipo = tipoTramitacionConverter.createDTO(jprocWF.getTramiteElectronico());
                ((ServicioDTO) proc).setTipoTramitacion(tipo);

            } else if (jprocWF.getTramiteElectronicoPlantilla() != null) {
                TipoTramitacionDTO tipo = tipoTramitacionConverter.createDTO(jprocWF.getTramiteElectronicoPlantilla());
                ((ServicioDTO) proc).setPlantillaSel(tipo);
            }

            List<TasaProcedimientoDTO> tasasServicio = contexto.getTasasServicio(jprocWF.getCodigo());
            if (tasasServicio != null && !tasasServicio.isEmpty()) {
                TasaProcedimientoDTO tasaOrigen = tasasServicio.get(0);
                TasaServicioDTO tasaDTO = new TasaServicioDTO();
                tasaDTO.setCodigo(tasaOrigen.getCodigo());
                tasaDTO.setCodigoString(tasaOrigen.getCodigoString());
                tasaDTO.setIdentificador(tasaOrigen.getIdentificador());
                tasaDTO.setDescripcion(tasaOrigen.getDescripcion());
                tasaDTO.setFormaPago(tasaOrigen.getFormaPago());
                tasaDTO.setUrl(tasaOrigen.getUrl());
                ((ServicioDTO) proc).setTasaServicio(tasaDTO);
            }

        }

        proc.setIntegrarPdu(jprocWF.isIntegrarPdu());
        long duration = System.currentTimeMillis() - startTotal;
        String endMsg = String.format("convertDTO total time: %d ms", duration);
        LOG.info(endMsg);
        writeExportLog(endMsg);

        long calls = convertDtoCalls.incrementAndGet();
        long total = convertDtoTotalTime.addAndGet(duration);
        long avg = total / calls;
        String avgMsg = String.format("convertDTO media: %d ms en %d llamadas", avg, calls);
        LOG.info(avgMsg);
        writeExportLog(avgMsg);
        return proc;
    }

    private void preloadWorkflowReferences(Collection<Long> workflowIds) {
        if (workflowIds == null || workflowIds.isEmpty()) {
            return;
        }

        StringBuilder sql = new StringBuilder(
                "SELECT DISTINCT wf FROM JProcedimientoWorkflow wf " +
                        "LEFT JOIN FETCH wf.procedimiento " +
                        "LEFT JOIN FETCH wf.uaInstructor ui " +
                        "LEFT JOIN FETCH ui.entidad " +
                        "LEFT JOIN FETCH wf.uaCompetente uc " +
                        "LEFT JOIN FETCH uc.entidad " +
                        "LEFT JOIN FETCH wf.formaInicio " +
                        "LEFT JOIN FETCH wf.silencioAdministrativo " +
                        "LEFT JOIN FETCH wf.tipoProcedimiento " +
                        "LEFT JOIN FETCH wf.tipoVia " +
                        "LEFT JOIN FETCH wf.datosPersonalesLegitimacion " +
                        "LEFT JOIN FETCH wf.listaDocumentos " +
                        "LEFT JOIN FETCH wf.listaDocumentosLOPD " +
                        "LEFT JOIN FETCH wf.tramiteElectronico " +
                        "LEFT JOIN FETCH wf.tramiteElectronicoPlantilla " +
                        "LEFT JOIN FETCH wf.traducciones " +
                        "WHERE wf.codigo IN (:workflowIds)"
        );
        Query query = entityManager.createQuery(sql.toString());
        query.setParameter("workflowIds", workflowIds);
        query.getResultList();
    }

    private void preloadUnidadesAdministrativas(Collection<Long> uaIds) {
        if (uaIds == null || uaIds.isEmpty()) {
            return;
        }

        String sql = "SELECT DISTINCT ua FROM JUnidadAdministrativa ua LEFT JOIN FETCH ua.entidad LEFT JOIN FETCH ua.traducciones WHERE ua.codigo IN (:uaIds)";
        Query query = entityManager.createQuery(sql);
        query.setParameter("uaIds", uaIds);
        query.getResultList();

        Query queryPadresIds = entityManager.createQuery("SELECT DISTINCT ua.padre.codigo FROM JUnidadAdministrativa ua WHERE ua.codigo IN (:uaIds) AND ua.padre IS NOT NULL");
        queryPadresIds.setParameter("uaIds", uaIds);
        List<Long> parentIds = queryPadresIds.getResultList();

        if (!parentIds.isEmpty()) {
            Query queryPadres = entityManager.createQuery(sql);
            queryPadres.setParameter("uaIds", parentIds);
            queryPadres.getResultList();
        }
    }

    private void preloadEntidades(Collection<Long> entidadIds) {
        if (entidadIds == null || entidadIds.isEmpty()) {
            return;
        }

        String sql = "SELECT DISTINCT e FROM JEntidad e LEFT JOIN FETCH e.descripcion WHERE e.codigo IN (:entidadIds)";
        Query query = entityManager.createQuery(sql);
        query.setParameter("entidadIds", entidadIds);
        query.getResultList();
    }

    private Map<Long, List<TipoPublicoObjetivoEntidadGridDTO>> getTipoPubObjEntByWFs(Collection<Long> codigosWF) {
        Map<Long, List<TipoPublicoObjetivoEntidadGridDTO>> resultado = new LinkedHashMap<>();
        if (codigosWF == null || codigosWF.isEmpty()) {
            return resultado;
        }

        Query query = entityManager.createQuery(
                "SELECT DISTINCT j FROM JProcedimientoPublicoObjectivo j " +
                        "LEFT JOIN FETCH j.procedimiento " +
                        "LEFT JOIN FETCH j.tipoPublicoObjetivo tipo " +
                        "LEFT JOIN FETCH tipo.tipo " +
                        "LEFT JOIN FETCH tipo.traducciones " +
                        "WHERE j.procedimiento.codigo IN (:codigosWF)"
        );
        query.setParameter("codigosWF", codigosWF);
        List<JProcedimientoPublicoObjectivo> jlista = query.getResultList();
        if (jlista != null) {
            for (JProcedimientoPublicoObjectivo elemento : jlista) {
                addGroupedValue(resultado, elemento.getProcedimiento().getCodigo(), elemento.toModel());
            }
        }
        return resultado;
    }

    private Map<Long, List<NormativaGridDTO>> getNormativasByWFs(Collection<Long> codigosWF) {
        Map<Long, List<NormativaGridDTO>> resultado = new LinkedHashMap<>();
        if (codigosWF == null || codigosWF.isEmpty()) {
            return resultado;
        }

        Query query = entityManager.createQuery(
                "SELECT DISTINCT j FROM JProcedimientoNormativa j " +
                        "LEFT JOIN FETCH j.procedimiento " +
                        "LEFT JOIN FETCH j.normativa normativa " +
                        "LEFT JOIN FETCH normativa.descripcion " +
                        "WHERE j.procedimiento.codigo IN (:codigosWF)"
        );
        query.setParameter("codigosWF", codigosWF);
        List<JProcedimientoNormativa> jlista = query.getResultList();
        if (jlista != null) {
            for (JProcedimientoNormativa elemento : jlista) {
                addGroupedValue(resultado, elemento.getProcedimiento().getCodigo(), elemento.toModelGrid());
            }
        }
        return resultado;
    }

    private Map<Long, List<CategoriaPDUGridDTO>> getCategoriasPDUByWFs(Collection<Long> codigosWF) {
        Map<Long, List<CategoriaPDUGridDTO>> resultado = new LinkedHashMap<>();
        if (codigosWF == null || codigosWF.isEmpty()) {
            return resultado;
        }

        Query query = entityManager.createQuery(
                "SELECT DISTINCT j FROM JProcedimientoCategoriaPDU j " +
                        "LEFT JOIN FETCH j.procedimiento " +
                        "LEFT JOIN FETCH j.categoriaPDU categoriaPDU " +
                        "LEFT JOIN FETCH categoriaPDU.descripcion " +
                        "WHERE j.procedimiento.codigo IN (:codigosWF)"
        );
        query.setParameter("codigosWF", codigosWF);
        List<JProcedimientoCategoriaPDU> jlista = query.getResultList();
        if (jlista != null) {
            for (JProcedimientoCategoriaPDU elemento : jlista) {
                addGroupedValue(resultado, elemento.getProcedimiento().getCodigo(), elemento.toModelGrid());
            }
        }
        return resultado;
    }

    private Map<Long, List<TemaGridDTO>> getTemasByWFs(Collection<Long> codigosWF) {
        Map<Long, List<TemaGridDTO>> resultado = new LinkedHashMap<>();
        if (codigosWF == null || codigosWF.isEmpty()) {
            return resultado;
        }

        Query query = entityManager.createQuery(
                "SELECT DISTINCT j FROM JProcedimientoTema j " +
                        "LEFT JOIN FETCH j.procedimiento " +
                        "LEFT JOIN FETCH j.tema tema " +
                        "LEFT JOIN FETCH tema.entidad " +
                        "LEFT JOIN FETCH tema.tipoMateriaSIA " +
                        "LEFT JOIN FETCH tema.temaPadre " +
                        "LEFT JOIN FETCH tema.descripcion " +
                        "WHERE j.procedimiento.codigo IN (:codigosWF)"
        );
        query.setParameter("codigosWF", codigosWF);
        List<JProcedimientoTema> jlista = query.getResultList();
        if (jlista != null) {
            for (JProcedimientoTema elemento : jlista) {
                JTema tema = elemento.getTema();
                TemaGridDTO temaGridDTO = new TemaGridDTO();
                temaGridDTO.setCodigo(tema.getCodigo());
                temaGridDTO.setIdentificador(tema.getIdentificador());
                temaGridDTO.setEntidad(tema.getEntidad() != null ? tema.getEntidad().getCodigo() : null);
                temaGridDTO.setMathPath(tema.getMathPath());
                if (tema.getTipoMateriaSIA() != null) {
                    temaGridDTO.setTipoMateriaSIA(converterSIA.createDTO(tema.getTipoMateriaSIA()));
                }
                if (tema.getTemaPadre() != null) {
                    temaGridDTO.setTemaPadre(tema.getTemaPadre().getIdentificador());
                }
                List<Traduccion> traducciones = new ArrayList<>();
                if (tema.getDescripcion() != null) {
                    for (JTemaTraduccion temaTraduccion : tema.getDescripcion()) {
                        traducciones.add(new Traduccion(temaTraduccion.getIdioma(), temaTraduccion.getDescripcion()));
                    }
                }
                Literal descripcion = new Literal();
                descripcion.setTraducciones(traducciones);
                temaGridDTO.setDescripcion(descripcion);
                addGroupedValue(resultado, elemento.getProcedimiento().getCodigo(), temaGridDTO);
            }
        }
        return resultado;
    }

    private Map<Long, List<ProcedimientoDocumentoDTO>> getDocumentosByListaDocumentosIds(Collection<Long> listaDocumentosIds) {
        Map<Long, List<ProcedimientoDocumentoDTO>> resultado = new LinkedHashMap<>();
        if (listaDocumentosIds == null || listaDocumentosIds.isEmpty()) {
            return resultado;
        }

        Query query = entityManager.createQuery(
                "SELECT DISTINCT j FROM JProcedimientoDocumento j " +
                        "LEFT JOIN FETCH j.traducciones " +
                        "WHERE j.listaDocumentos IN (:listaDocumentosIds)"
        );
        query.setParameter("listaDocumentosIds", listaDocumentosIds);
        List<JProcedimientoDocumento> jlista = query.getResultList();
        if (jlista != null) {
            for (JProcedimientoDocumento elemento : jlista) {
                addGroupedValue(resultado, elemento.getListaDocumentos(), elemento.toModel());
            }
        }
        return resultado;
    }

    private Map<Long, List<TasaProcedimientoDTO>> getTasasByPadres(Collection<Long> idsPadre) {
        Map<Long, List<TasaProcedimientoDTO>> resultado = new LinkedHashMap<>();
        if (idsPadre == null || idsPadre.isEmpty()) {
            return resultado;
        }

        Query query = entityManager.createQuery(
                "SELECT DISTINCT j FROM JProcedimientoTasa j " +
                        "LEFT JOIN FETCH j.traducciones " +
                        "WHERE j.idPadre IN (:idsPadre)"
        );
        query.setParameter("idsPadre", idsPadre);
        List<JProcedimientoTasa> jlista = query.getResultList();
        if (jlista != null) {
            for (JProcedimientoTasa jtasa : jlista) {
                TasaProcedimientoDTO dto = new TasaProcedimientoDTO();
                dto.setCodigo(jtasa.getCodigo());
                dto.setCodigoString(String.valueOf(jtasa.getCodigo()));
                dto.setIdentificador(Literal.createInstance());
                dto.setDescripcion(Literal.createInstance());
                dto.setFormaPago(Literal.createInstance());
                dto.setUrl(Literal.createInstance());
                if (jtasa.getTraducciones() != null) {
                    for (JProcedimientoTasaTraduccion trad : jtasa.getTraducciones()) {
                        dto.getIdentificador().add(new Traduccion(trad.getIdioma(), trad.getIdentificador()));
                        dto.getDescripcion().add(new Traduccion(trad.getIdioma(), trad.getDescripcion()));
                        dto.getFormaPago().add(new Traduccion(trad.getIdioma(), trad.getFormaPago()));
                        dto.getUrl().add(new Traduccion(trad.getIdioma(), trad.getUrl()));
                    }
                }
                addGroupedValue(resultado, jtasa.getIdPadre(), dto);
            }
        }
        return resultado;
    }

    private List<JProcedimientoTramite> getTramitesByWFs(Collection<Long> codigosWF) {
        if (codigosWF == null || codigosWF.isEmpty()) {
            return Collections.emptyList();
        }

        Query query = entityManager.createQuery(
                "SELECT DISTINCT j FROM JProcedimientoTramite j " +
                        "LEFT JOIN FETCH j.procedimiento " +
                        "LEFT JOIN FETCH j.unidadAdministrativa " +
                        "LEFT JOIN FETCH j.tipoTramitacion " +
                        "LEFT JOIN FETCH j.tipoTramitacionPlantilla " +
                        "LEFT JOIN FETCH j.listaDocumentos " +
                        "LEFT JOIN FETCH j.listaModelos " +
                        "WHERE j.procedimiento.codigo IN (:codigosWF)"
        );
        query.setParameter("codigosWF", codigosWF);
        return query.getResultList();
    }

    private Map<Long, List<ProcedimientoTramiteDTO>> buildTramitesExport(List<JProcedimientoTramite> tramites,
                                                                         Map<Long, List<ProcedimientoDocumentoDTO>> documentos,
                                                                         Map<Long, List<TasaProcedimientoDTO>> tasasTramite) {
        Map<Long, List<ProcedimientoTramiteDTO>> resultado = new LinkedHashMap<>();
        if (tramites == null || tramites.isEmpty()) {
            return resultado;
        }

        for (JProcedimientoTramite jtramite : tramites) {
            if (jtramite == null || jtramite.getProcedimiento() == null || jtramite.getProcedimiento().getCodigo() == null) {
                continue;
            }

            ProcedimientoTramiteDTO tramite = procedimientoTramiteConverter.createDTO(jtramite);
            if (jtramite.getListaDocumentos() != null) {
                tramite.setListaDocumentos(getListadoDocumentos(documentos, jtramite.getListaDocumentos().getCodigo()));
            }
            if (jtramite.getListaModelos() != null) {
                tramite.setListaModelos(getListadoDocumentos(documentos, jtramite.getListaModelos().getCodigo()));
            }
            if (jtramite.getCodigo() != null) {
                tramite.setListaTasas(getListadoTasas(tasasTramite, jtramite.getCodigo()));
            }

            addGroupedValue(resultado, jtramite.getProcedimiento().getCodigo(), tramite);
        }
        return resultado;
    }

    private <T> List<T> getListadoDocumentos(Map<Long, List<T>> documentos, Long codigo) {
        if (documentos == null || codigo == null) {
            return Collections.emptyList();
        }
        List<T> resultado = documentos.get(codigo);
        return resultado != null ? resultado : Collections.emptyList();
    }

    private List<TasaProcedimientoDTO> getListadoTasas(Map<Long, List<TasaProcedimientoDTO>> tasas, Long codigo) {
        if (tasas == null || codigo == null) {
            return Collections.emptyList();
        }
        List<TasaProcedimientoDTO> resultado = tasas.get(codigo);
        return resultado != null ? resultado : Collections.emptyList();
    }

    private Long getCodigoListaDocumentos(JListaDocumentos listaDocumentos) {
        return listaDocumentos != null ? listaDocumentos.getCodigo() : null;
    }

    private <T> void addGroupedValue(Map<Long, List<T>> groupedValues, Long key, T value) {
        if (groupedValues == null || key == null || value == null) {
            return;
        }
        List<T> values = groupedValues.get(key);
        if (values == null) {
            values = new ArrayList<>();
            groupedValues.put(key, values);
        }
        values.add(value);
    }

    private static class ExportConversionContext {
        private Map<Long, List<TipoPublicoObjetivoEntidadGridDTO>> publicosObjetivo = Collections.emptyMap();
        private Map<Long, List<NormativaGridDTO>> normativas = Collections.emptyMap();
        private Map<Long, List<ProcedimientoDocumentoDTO>> documentos = Collections.emptyMap();
        private Map<Long, List<CategoriaPDUGridDTO>> categoriasPDU = Collections.emptyMap();
        private Map<Long, List<TemaGridDTO>> temas = Collections.emptyMap();
        private Map<Long, List<ProcedimientoTramiteDTO>> tramites = Collections.emptyMap();
        private Map<Long, List<TasaProcedimientoDTO>> tasasServicio = Collections.emptyMap();
        private Map<Long, List<TasaProcedimientoDTO>> tasasTramite = Collections.emptyMap();

        private List<TipoPublicoObjetivoEntidadGridDTO> getPublicosObjetivo(Long codigoWF) {
            return getValues(publicosObjetivo, codigoWF);
        }

        private List<NormativaGridDTO> getNormativas(Long codigoWF) {
            return getValues(normativas, codigoWF);
        }

        private List<ProcedimientoDocumentoDTO> getDocumentos(Long codigoListaDocumentos) {
            return getValues(documentos, codigoListaDocumentos);
        }

        private List<CategoriaPDUGridDTO> getCategoriasPDU(Long codigoWF) {
            return getValues(categoriasPDU, codigoWF);
        }

        private List<TemaGridDTO> getTemas(Long codigoWF) {
            return getValues(temas, codigoWF);
        }

        private List<ProcedimientoTramiteDTO> getTramites(Long codigoWF) {
            return getValues(tramites, codigoWF);
        }

        private List<TasaProcedimientoDTO> getTasasServicio(Long codigoWF) {
            return getValues(tasasServicio, codigoWF);
        }

        private List<TasaProcedimientoDTO> getTasasTramite(Long codigoTramite) {
            return getValues(tasasTramite, codigoTramite);
        }

        private <T> List<T> getValues(Map<Long, List<T>> values, Long key) {
            if (values == null || key == null) {
                return Collections.emptyList();
            }
            List<T> resultado = values.get(key);
            return resultado != null ? resultado : Collections.emptyList();
        }
    }

    private void writeExportLog(String message) {
        LOG.info("EXPORT: {}", message);
    }

    @SuppressWarnings("unchecked")
    private <T> List<T> execQueryList(Query query, String label) {
        try {
            writeExportLog("CALL -> " + label + " - " + new Date());
            writeExportLog("QUERY -> " + query.unwrap(org.hibernate.query.Query.class).getQueryString() + "\n");
            List<T> result = query.getResultList();
            writeExportLog("RETURN <- " + label + " - " + new Date() + " - total=" + (result == null ? 0 : result.size()) + "\n");
            return result;
        } catch (Exception e) {
            writeExportLog("ERROR <- " + label + " - " + new Date() + " - " + e.getMessage() + "\n");
            LOG.error("Error executing query {}", label, e);
            throw e;
        }
    }

    @Override
    public List<ProcedimientoBaseDTO> findProcedimientosPagedByFiltroRest(ProcedimientoFiltro filtro, boolean ignorarDocumentos) {
        Query query = getQuery(false, filtro, true);
        query.setFirstResult(filtro.getPaginaFirst());
        query.setMaxResults(filtro.getPaginaTamanyo());
        List<ProcedimientoBaseDTO> procs = new ArrayList<>();

        JProcedimientoWorkflow seleccionado;

        if (filtro.getEstadoWF() != null) {
            switch (filtro.getEstadoWF()) {
                case "D":
                case "M":
                    List<JProcedimientoWorkflow> jprocsL = query.getResultList();
                    List<Long> idProcs = getIdsProcedimientos(jprocsL);
                    List<JProcedimientoDocumento> documentos = getDocumentosLopd(idProcs);
                    for (Object proc : jprocsL) {
                        if (proc != null) {
                            seleccionado = (JProcedimientoWorkflow) proc;
                            if (seleccionado != null) {
                                ProcedimientoBaseDTO procDTO = convertDTO(seleccionado, true);
                                procDTO.setLopdResponsable(getLopdReponsable(getWFPublicado(seleccionado.getProcedimiento()), filtro.getIdioma()));
                                if (!ignorarDocumentos) {
                                    procDTO.setDocumentosLOPD(getDocumentosLOPD(seleccionado, documentos, filtro.getIdioma()));
                                }
                                procs.add(procDTO);
                            }
                        }
                    }
                    break;
                case "A":
                    List<JProcedimientoWorkflow> jprocsA = query.getResultList();
                    if (jprocsA != null && !jprocsA.isEmpty()) {
                        List<Long> idProcsA = getIdsProcedimientos(jprocsA);
                        List<JProcedimientoDocumento> documentosA = getDocumentosLopd(idProcsA);
                        for (Object proc : jprocsA) {
                            if (proc != null) {
                                JProcedimientoWorkflow seleccionadoA = (JProcedimientoWorkflow) proc;
                                ProcedimientoBaseDTO procDTO = convertDTO(seleccionadoA, true);
                                procDTO.setLopdResponsable(getLopdReponsable(getWFPublicado(seleccionadoA.getProcedimiento()), filtro.getIdioma()));
                                if (!ignorarDocumentos) {
                                    procDTO.setDocumentosLOPD(getDocumentosLOPD(seleccionadoA, documentosA, filtro.getIdioma()));
                                }
                                procs.add(procDTO);
                            }
                        }
                    }
                    break;
                case "T":
                default:
                    List<Object[]> jprocsT = query.getResultList();
                    if (jprocsT != null && !jprocsT.isEmpty()) {
                        List<Long> idProcsT = new ArrayList<>();
                        for (Object[] fila : jprocsT) {
                            if (fila[1] != null) idProcsT.add(((JProcedimientoWorkflow) fila[1]).getCodigo());
                            if (fila[2] != null) idProcsT.add(((JProcedimientoWorkflow) fila[2]).getCodigo());
                        }
                        List<JProcedimientoDocumento> documentosT = getDocumentosLopd(idProcsT);
                        for (Object[] fila : jprocsT) {
                            JProcedimiento j = (JProcedimiento) fila[0];
                            JProcedimientoWorkflow wf = (JProcedimientoWorkflow) fila[1];
                            JProcedimientoWorkflow wf2 = (JProcedimientoWorkflow) fila[2];

                            JProcedimientoWorkflow seleccionadoT = null;
                            if (wf != null) {
                                seleccionadoT = wf;
                            } else if (wf2 != null) {
                                seleccionadoT = wf2;
                            }

                            if (seleccionadoT != null) {
                                ProcedimientoBaseDTO procDTO = convertDTO(seleccionadoT, true);
                                procDTO.setLopdResponsable(getLopdReponsable(getWFPublicado(seleccionadoT.getProcedimiento()), filtro.getIdioma()));
                                if (!ignorarDocumentos) {
                                    procDTO.setDocumentosLOPD(getDocumentosLOPD(seleccionadoT, documentosT, filtro.getIdioma()));
                                }
                                procs.add(procDTO);
                            }
                        }
                    }
                    break;
            }
        } else {
            List<Object[]> jprocsNull = query.getResultList();
            if (jprocsNull != null && !jprocsNull.isEmpty()) {
                List<Long> idProcsNull = new ArrayList<>();
                for (Object[] fila : jprocsNull) {
                    if (fila[1] != null) idProcsNull.add(((JProcedimientoWorkflow) fila[1]).getCodigo());
                    if (fila[2] != null) idProcsNull.add(((JProcedimientoWorkflow) fila[2]).getCodigo());
                }
                List<JProcedimientoDocumento> documentosNull = getDocumentosLopd(idProcsNull);
                for (Object[] fila : jprocsNull) {
                    JProcedimiento j = (JProcedimiento) fila[0];
                    JProcedimientoWorkflow wf = (JProcedimientoWorkflow) fila[1];
                    JProcedimientoWorkflow wf2 = (JProcedimientoWorkflow) fila[2];

                    JProcedimientoWorkflow seleccionadoNull = null;
                    if (wf != null) {
                        seleccionadoNull = wf;
                    } else if (wf2 != null) {
                        seleccionadoNull = wf2;
                    }

                    if (seleccionadoNull != null) {
                        ProcedimientoBaseDTO procDTO = convertDTO(seleccionadoNull, true);
                        procDTO.setLopdResponsable(getLopdReponsable(getWFPublicado(seleccionadoNull.getProcedimiento()), filtro.getIdioma()));
                        if (!ignorarDocumentos) {
                            procDTO.setDocumentosLOPD(getDocumentosLOPD(seleccionadoNull, documentosNull, filtro.getIdioma()));
                        }
                        procs.add(procDTO);
                    } else {
                        // Caso null: procedimiento sin versiones
                        ProcedimientoBaseDTO procDTO = createDTO(j);
                        procs.add(procDTO);
                    }
                }
            }
        }

        return procs;
    }

    private List<ProcedimientoDocumentoDTO> getDocumentosLOPD(JProcedimientoWorkflow procWF, List<JProcedimientoDocumento> documentos, String idioma) {
        if (procWF.getListaDocumentosLOPD() == null || procWF.getListaDocumentosLOPD().getCodigo() == null) {
            return null;
        }

        List<ProcedimientoDocumentoDTO> docs = new ArrayList<>();
        for (JProcedimientoDocumento doc : documentos) {
            if (doc.getListaDocumentos().compareTo(procWF.getListaDocumentosLOPD().getCodigo()) == 0) {
                docs.add(doc.toModel());
            }
        }
        return docs;
    }

    private List<Long> getIdsProcedimientos(List<JProcedimientoWorkflow> jprocsL) {
        List<Long> ids = new ArrayList<>();
        for (JProcedimientoWorkflow jproc : jprocsL) {
            ids.add(jproc.getCodigo());
        }
        return ids;
    }

    private String getLopdReponsable(JProcedimientoWorkflow wfPublicado, String idioma) {

        if (wfPublicado.getComun() == 1) {
            return (getEntidadTraduccion(wfPublicado.getUaInstructor().getEntidad(), idioma)).getUaComun();
        } else {
            return getUATraduccion(wfPublicado.getUaInstructor(), idioma).getNombre();
        }
    }

    private JUnidadAdministrativaTraduccion getUATraduccion(JUnidadAdministrativa ua, String idioma) {
        for (JUnidadAdministrativaTraduccion entTrad : ua.getTraducciones()) {
            if (entTrad.getIdioma().equals(idioma)) {
                return entTrad;
            }
        }
        return ua.getTraducciones().get(0);
    }

    private JEntidadTraduccion getEntidadTraduccion(JEntidad entidad, String idioma) {
        for (JEntidadTraduccion entTrad : entidad.getDescripcion()) {
            if (entTrad.getIdioma().equals(idioma)) {
                return entTrad;
            }
        }
        return entidad.getDescripcion().get(0);
    }

    private JProcedimientoWorkflow getWFPublicado(JProcedimiento procedimiento) {
        if (procedimiento.getProcedimientoWF().size() == 1) {
            return procedimiento.getProcedimientoWF().get(0);
        }

        for (JProcedimientoWorkflow jprocwf : procedimiento.getProcedimientoWF()) {
            if (jprocwf.getWorkflow() == TypeProcedimientoWorkflow.DEFINITIVO.getValor()) {
                return jprocwf;
            }
        }

        return procedimiento.getProcedimientoWF().get(0);
    }

    @Override
    public long countByFiltro(ProcedimientoFiltro filtro) {
        return (long) getQuery(true, filtro).getSingleResult();
    }

    @Override
    public Long countByEntidad(Long entidadId) {
        String sql = "SELECT count(a) FROM JProcedimiento a LEFT OUTER JOIN a.procedimientoWF b LEFT OUTER JOIN b.uaInstructor c LEFT OUTER JOIN c.entidad d WHERE d.codigo= :entidadId  and a.tipo='P' ";
        TypedQuery<Long> query = entityManager.createQuery(sql, Long.class);
        query.setParameter("entidadId", entidadId);
        return query.getSingleResult();
    }

    @Override
    public Long countByUa(Long uaId) {
        String sql = "SELECT count(a) FROM JProcedimiento a LEFT OUTER JOIN a.procedimientoWF b LEFT OUTER JOIN b.uaInstructor c WHERE c.codigo= :uaId and a.tipo='P' ";
        TypedQuery<Long> query = entityManager.createQuery(sql, Long.class);
        query.setParameter("uaId", uaId);
        return query.getSingleResult();
    }

    @Override
    public Long countAll() {
        String sql = "SELECT count(a) FROM JProcedimiento a LEFT OUTER JOIN a.procedimientoWF b LEFT OUTER JOIN b.uaInstructor c WHERE a.tipo='P' ";
        TypedQuery<Long> query = entityManager.createQuery(sql, Long.class);
        return query.getSingleResult();
    }

    @Override
    public Long countServicioByEntidad(Long entidadId) {
        String sql = "SELECT count(a) FROM JProcedimiento a LEFT OUTER JOIN a.procedimientoWF b LEFT OUTER JOIN b.uaInstructor c LEFT OUTER JOIN c.entidad d WHERE d.codigo= :entidadId and a.tipo='S' ";
        TypedQuery<Long> query = entityManager.createQuery(sql, Long.class);
        query.setParameter("entidadId", entidadId);
        return query.getSingleResult();
    }

    @Override
    public Long countServicioByUa(Long uaId) {
        String sql = "SELECT count(a) FROM JProcedimiento a LEFT OUTER JOIN a.procedimientoWF b LEFT OUTER JOIN b.uaInstructor c WHERE c.codigo= :uaId and a.tipo='S' ";
        TypedQuery<Long> query = entityManager.createQuery(sql, Long.class);
        query.setParameter("uaId", uaId);
        return query.getSingleResult();
    }

    @Override
    public Long countAllServicio() {
        String sql = "SELECT count(a) FROM JProcedimiento a LEFT OUTER JOIN a.procedimientoWF b LEFT OUTER JOIN b.uaInstructor c WHERE a.tipo='S' ";
        TypedQuery<Long> query = entityManager.createQuery(sql, Long.class);
        return query.getSingleResult();
    }

    @Override
    public Long countProcEstadoByUa(Long uaId, String estado) {
        switch (estado) {
            case "1": {
                String sql = "SELECT count(a) FROM JProcedimiento a LEFT OUTER JOIN a.procedimientoWF b LEFT OUTER JOIN b.uaInstructor c WHERE c.codigo= :uaId and a.tipo='P' and b.estado = 'P' ";
                TypedQuery<Long> query = entityManager.createQuery(sql, Long.class);
                query.setParameter("uaId", uaId);
                return query.getSingleResult();
            }
            case "2": {
                String sql = "SELECT count(a) FROM JProcedimiento a LEFT OUTER JOIN a.procedimientoWF b LEFT OUTER JOIN b.uaInstructor c WHERE c.codigo= :uaId and a.tipo='P' and b.estado not like 'P' ";
                TypedQuery<Long> query = entityManager.createQuery(sql, Long.class);
                query.setParameter("uaId", uaId);
                return query.getSingleResult();
            }
            case "3": {
                String sql = "SELECT count(a) FROM JProcedimiento a LEFT OUTER JOIN a.procedimientoWF b WHERE a.tipo='P' and b.estado='P' ";
                TypedQuery<Long> query = entityManager.createQuery(sql, Long.class);
                return query.getSingleResult();
            }
            default: {
                String sql = "SELECT count(a) FROM JProcedimiento a LEFT OUTER JOIN a.procedimientoWF b WHERE a.tipo='P' and b.estado not like 'P' ";
                TypedQuery<Long> query = entityManager.createQuery(sql, Long.class);
                return query.getSingleResult();
            }
        }
    }

    @Override
    public Long countServEstadoByUa(Long uaId, String estado) {
        switch (estado) {
            case "1": {
                String sql = "SELECT count(a) FROM JProcedimiento a LEFT OUTER JOIN a.procedimientoWF b LEFT OUTER JOIN b.uaInstructor c WHERE c.codigo= :uaId and a.tipo='S' and b.estado='P' ";
                TypedQuery<Long> query = entityManager.createQuery(sql, Long.class);
                query.setParameter("uaId", uaId);
                return query.getSingleResult();
            }
            case "2": {
                String sql = "SELECT count(a) FROM JProcedimiento a LEFT OUTER JOIN a.procedimientoWF b LEFT OUTER JOIN b.uaInstructor c WHERE c.codigo= :uaId and a.tipo='S' and b.estado not like 'P' ";
                TypedQuery<Long> query = entityManager.createQuery(sql, Long.class);
                query.setParameter("uaId", uaId);
                return query.getSingleResult();
            }
            case "3": {
                String sql = "SELECT count(a) FROM JProcedimiento a LEFT OUTER JOIN a.procedimientoWF b WHERE a.tipo='S' and b.estado='P' ";
                TypedQuery<Long> query = entityManager.createQuery(sql, Long.class);
                return query.getSingleResult();
            }
            default: {
                String sql = "SELECT count(a) FROM JProcedimiento a LEFT OUTER JOIN a.procedimientoWF b WHERE a.tipo='S' and b.estado not like 'P' ";
                TypedQuery<Long> query = entityManager.createQuery(sql, Long.class);
                return query.getSingleResult();
            }
        }
    }

    public Boolean checkExisteProcedimiento(Long idProc) {
        String sql = "SELECT COUNT (j) FROM JProcedimiento j WHERE j.codigo = :codigo";
        Query query = entityManager.createQuery(sql, Long.class);
        query.setParameter("codigo", idProc);
        return (Long) query.getSingleResult() > 0;
    }

    @Override
    public Long getCodigoByWF(Long id, boolean procedimientoEnmodificacion) {
        StringBuilder sql = new StringBuilder("SELECT j.codigo FROM JProcedimientoWorkflow j where j.workflow = :workflow AND j.procedimiento.codigo = :codigoProc ");
        Query query = entityManager.createQuery(sql.toString());
        query.setParameter("workflow", procedimientoEnmodificacion);
        query.setParameter("codigoProc", id);
        Long jproc = null;

        List<Long> jprocs = query.getResultList();
        if (jprocs != null && !jprocs.isEmpty()) {
            jproc = jprocs.get(0);
        }
        return jproc;
    }

    @Override
    public JProcedimientoWorkflow getWFByCodigoWF(Long codigoWF) {
        StringBuilder sql = new StringBuilder("SELECT j FROM JProcedimientoWorkflow j where j.codigo = :codigoWF ");
        Query query = entityManager.createQuery(sql.toString());
        query.setParameter("codigoWF", codigoWF);
        JProcedimientoWorkflow jproc = null;

        List<JProcedimientoWorkflow> jprocs = query.getResultList();
        if (jprocs != null && !jprocs.isEmpty()) {
            jproc = jprocs.get(0);
        }
        return jproc;
    }

    @Override
    public String getNombreProcedimientoServicio(Long codigoWF) {
        StringBuilder sql = new StringBuilder("SELECT j FROM JProcedimiento j where j.codigo = :codigoWF ");
        Query query = entityManager.createQuery(sql.toString());
        query.setParameter("codigoWF", codigoWF);
        JProcedimientoWorkflow jproc = null;

        List<JProcedimiento> jprocs = query.getResultList();
        if (jprocs != null && !jprocs.isEmpty()) {
            jproc = jprocs.get(0).getProcedimientoWF().get(0);
        }

        if (jproc != null) {
            List<JProcedimientoWorkflowTraduccion> traducciones = jproc.getTraducciones();
            if (traducciones != null && !traducciones.isEmpty()) {
                return traducciones.get(0).getNombre();
            }
        }
        return null;
    }

    @Override
    public Long obtenerCountPendientesIndexar(boolean pendientesIndexar, String tipo, ProcesoSolrFiltro filtro) {
        StringBuilder sql;
        Query query = getQuerySolr(true, pendientesIndexar, tipo, filtro);
        return (Long) query.getSingleResult();
    }


    private Query getQuerySolr(boolean total, boolean pendientesIndexar, String tipo, ProcesoSolrFiltro filtro) {
        StringBuilder sql;
        if (total) {
            sql = new StringBuilder("SELECT count(*) ");
        } else {
            sql = new StringBuilder("SELECT j.codigo, j.fechaInicioIndexacion, j.fechaIndexacion, j.mensajeIndexacion, j.tipo ");
        }
        sql.append("  FROM JProcedimiento j where 1 = 1  ");
        if (tipo != null) {
            sql.append(" AND j.tipo = :tipo ");
        }
        if (pendientesIndexar) {
            sql.append(" AND j.pendienteIndexar = true ");
        }

        Query query = entityManager.createQuery(sql.toString());
        if (tipo != null) {
            query.setParameter("tipo", tipo);
        }
        if (!total && filtro != null && filtro.isPaginacionActiva()) {
            query.setMaxResults(filtro.getPaginaTamanyo());
            query.setFirstResult(filtro.getPaginaFirst());
        }
        return query;

    }

    @Override
    public void actualizarSolr(IndexacionDTO dato, ResultadoAccion resultadoAccion) {
        JProcedimiento jproc = entityManager.find(JProcedimiento.class, dato.getCodElemento());
        if (jproc != null) {
            jproc.setFechaIndexacion(new Date());
            jproc.setMensajeIndexacion(resultadoAccion.getMensaje());
            entityManager.merge(jproc);
        }
    }

    @Override
    public void actualizarSIA(IndexacionSIADTO dato, ResultadoSIA resultadoAccion) {
        JProcedimiento jproc = entityManager.find(JProcedimiento.class, dato.getCodElemento());
        if (resultadoAccion == null) {
            return;
        }
        if (jproc == null) {
            return;
        }

        if (resultadoAccion.isCorrecto() || (resultadoAccion.getMensaje() != null && resultadoAccion.getMensaje().startsWith("0167"))) {
            jproc.setSiaFecha(new Date());
            if (resultadoAccion.getCodSIA() != null && resultadoAccion.getEstadoSIA() != null) {
                //Si es una baja, ya no se pasa
                jproc.setCodigoSIA(Integer.parseInt(resultadoAccion.getCodSIA()));
                jproc.setEstadoSIA(resultadoAccion.getEstadoSIA());
            }
            jproc.setMensajeIndexacionSIA("");
            entityManager.merge(jproc);
        } else {
            jproc.setMensajeIndexacionSIA(resultadoAccion.getMensaje());
            entityManager.merge(jproc);
        }

    }

    @Override
    public void actualizarPDU(IndexacionPDUDto dato, ResultadoSIA resultadoAccion) {
        if (resultadoAccion == null) {
            return;
        }

        JProcedimiento jproc = entityManager.find(JProcedimiento.class, dato.getCodElemento());
        if (jproc == null) {
            return;
        }

        if (resultadoAccion.isCorrecto() || (resultadoAccion.getMensaje() != null && resultadoAccion.getMensaje().startsWith("0167"))) { // TODO
            jproc.setSiaFecha(new Date());
            if (resultadoAccion.getCodSIA() != null) {
                //Si es una baja, ya no se pasa
                jproc.setCodigoSIA(Integer.parseInt(resultadoAccion.getCodSIA()));
            }

        }
        entityManager.merge(jproc);
    }


    @Override
    public Long getUAbyCodProcedimiento(Long codProcedimiento) {
        JProcedimientoWorkflow jprocWF = getWF(codProcedimiento, Constantes.PROCEDIMIENTO_DEFINITIVO);
        if (jprocWF == null) {
            jprocWF = getWF(codProcedimiento, Constantes.PROCEDIMIENTO_ENMODIFICACION);
        }
        if (jprocWF == null) {
            return null;
        }
        return jprocWF.getUaInstructor().getCodigo();
    }


    @Override
    public void actualizarFechaActualizacion(Long codigo) {

        entityManager.flush();
        Query query = entityManager.createQuery("update JProcedimiento set fechaActualizacion = :fecha where codigo = :codigo");
        query.setParameter("codigo", codigo);
        query.setParameter("fecha", new Date());
        query.executeUpdate();
    }

    @Override
    public String getMensajesByCodigo(Long codigo) {
        JProcedimiento jproc = entityManager.find(JProcedimiento.class, codigo);
        return jproc.getMensajes();
    }

    @Override
    public Pagina<IndexacionDTO> getProcedimientosParaIndexacion(boolean isTipoProcedimiento, Long idEntidad) {
        StringBuilder sql = new StringBuilder("SELECT j.codigo ");

        sql.append("  FROM JProcedimiento j LEFT OUTER JOIN j.procedimientoWF WF ON wf.workflow = ").append(TypeProcedimientoWorkflow.DEFINITIVO.getValor()).append(" WHERE WF.estado = '").append(TypeProcedimientoEstado.PUBLICADO.toString()).append("' AND WF.uaInstructor.entidad.codigo = :entidad ");
        if (isTipoProcedimiento) {
            sql.append(" AND j.tipo = '" + Constantes.PROCEDIMIENTO + "'");
        } else {
            sql.append(" AND j.tipo = '" + Constantes.SERVICIO + "'");
        }
        Query query = entityManager.createQuery(sql.toString());
        query.setParameter("entidad", idEntidad);
        List<Long> datos = query.getResultList();
        Pagina<IndexacionDTO> resultado = null;
        if (datos == null || datos.isEmpty()) {
            resultado = new Pagina<>(new ArrayList<>(), 0);
        } else {
            List<IndexacionDTO> indexacionDTOS = new ArrayList<>();
            for (Long dato : datos) {
                IndexacionDTO indexacionDTO = new IndexacionDTO();
                if (isTipoProcedimiento) {
                    indexacionDTO.setTipo(TypeIndexacion.PROCEDIMIENTO.toString());
                } else {
                    indexacionDTO.setTipo(TypeIndexacion.SERVICIO.toString());
                }
                indexacionDTO.setCodElemento(dato);
                indexacionDTO.setFechaCreacion(new Date());
                indexacionDTO.setAccion(1); //Indexar
                indexacionDTOS.add(indexacionDTO);
            }
            resultado = new Pagina<>(indexacionDTOS, indexacionDTOS.size());
        }
        return resultado;
    }

    @Override
    public Pagina<IndexacionSIADTO> getProcedimientosParaIndexacionSIA(Long idEntidad) {
        StringBuilder sql = new StringBuilder("SELECT j.codigo, j.tipo ");

        sql.append("  FROM JProcedimiento j LEFT OUTER JOIN j.procedimientoWF WF ON wf.workflow = " + TypeProcedimientoWorkflow.DEFINITIVO.getValor() + " WHERE WF.uaInstructor.entidad.codigo = :entidad ");

        Query query = entityManager.createQuery(sql.toString());
        query.setParameter("entidad", idEntidad);
        List<Object[]> datos = query.getResultList();
        Pagina<IndexacionSIADTO> resultado = null;
        if (datos == null || datos.isEmpty()) {
            resultado = new Pagina<>(new ArrayList<>(), 0);
        } else {
            List<IndexacionSIADTO> indexacionDTOS = new ArrayList<>();
            for (Object[] dato : datos) {
                IndexacionSIADTO indexacionDTO = new IndexacionSIADTO();
                indexacionDTO.setCodElemento((Long) dato[0]);
                String tipo = (String) dato[1];
                if (tipo.equals(Constantes.PROCEDIMIENTO)) {
                    indexacionDTO.setTipo(TypeIndexacion.PROCEDIMIENTO.toString());
                } else {
                    indexacionDTO.setTipo(TypeIndexacion.SERVICIO.toString());
                }
                indexacionDTO.setFechaCreacion(new Date());
                indexacionDTO.setExiste(1);
                indexacionDTOS.add(indexacionDTO);
            }
            resultado = new Pagina<>(indexacionDTOS, indexacionDTOS.size());
        }
        return resultado;
    }

    @Override
    public Pagina<IndexacionPDUDto> getIndexacionProcedimientosIntegradosPdu(Long idEntidad) {
        StringBuilder sql = new StringBuilder("SELECT j.codigo, j.tipo, j.estadoPdu, WF.integrarPdu ");

        sql.append("  FROM JProcedimiento j LEFT OUTER JOIN j.procedimientoWF WF ON wf.workflow = 0  WHERE WF.uaInstructor.entidad.codigo = :entidad " +
                "AND J.estadoPdu = 1 AND WF.estado = :estado");

        Query query = entityManager.createQuery(sql.toString());
        query.setParameter("entidad", idEntidad);
        query.setParameter("estado", TypeProcedimientoEstado.PUBLICADO.toString());
        List<Object[]> datos = query.getResultList();
        Pagina<IndexacionPDUDto> resultado = null;
        if (datos == null || datos.isEmpty()) {
            resultado = new Pagina<>(new ArrayList<>(), 0);
        } else {
            List<IndexacionPDUDto> indexacionDTOS = new ArrayList<>();
            for (Object[] dato : datos) {
                IndexacionPDUDto indexacionDTO = new IndexacionPDUDto();
                indexacionDTO.setCodElemento((Long) dato[0]);
                String tipo = (String) dato[1];
                if (tipo.equals(Constantes.PROCEDIMIENTO)) {
                    indexacionDTO.setTipo(TypeIndexacion.PROCEDIMIENTO.toString());
                } else {
                    indexacionDTO.setTipo(TypeIndexacion.SERVICIO.toString());
                }
                indexacionDTO.setFechaCreacion(new Date());

                Integer estadoPdu = (Integer) dato[2];
                Boolean integrarPdu = (Boolean) dato[3];

                indexacionDTO.setAccion((estadoPdu == 1 && BooleanUtils.isFalse(integrarPdu)) ? 2 : 1); // 2 desintegra ; 1 - desindexar

                indexacionDTOS.add(indexacionDTO);
            }
            resultado = new Pagina<>(indexacionDTOS, indexacionDTOS.size());
        }
        return resultado;
    }

    @Override
    public JProcedimientoWorkflow getWF(Long id, boolean procedimientoEnmodificacion) {
        StringBuilder sql = new StringBuilder("SELECT j FROM JProcedimientoWorkflow j where j.workflow = :workflow AND j.procedimiento.codigo = :codigoProc ");
        Query query = entityManager.createQuery(sql.toString());
        query.setParameter("workflow", procedimientoEnmodificacion);
        query.setParameter("codigoProc", id);
        JProcedimientoWorkflow jproc = null;

        List<JProcedimientoWorkflow> jprocs = query.getResultList();
        if (jprocs != null && !jprocs.isEmpty()) {
            jproc = jprocs.get(0);
        }
        return jproc;
    }

    @Override
    public Long createWF(JProcedimientoWorkflow jProcWF) {
        entityManager.persist(jProcWF);
        entityManager.flush();
        return jProcWF.getCodigo();
    }

    @Override
    public boolean existeProcedimientoConMateria(Long materiaSIA) {
        List<TipoMateriaSIAGridDTO> lista = new ArrayList<>();
        StringBuilder sql = new StringBuilder("SELECT count(t) FROM JTema t where t.tipoMateriaSIA.codigo = :materiaSIA ");
        Query query = entityManager.createQuery(sql.toString());
        query.setParameter("materiaSIA", materiaSIA);
        Long resultado = (Long) query.getSingleResult();
        return resultado > 0l;
    }

    @Override
    public boolean existeProcedimientoConPublicoObjetivo(Long codigoPub) {
        List<TipoPublicoObjetivoEntidadGridDTO> lista = new ArrayList<>();
        StringBuilder sql = new StringBuilder("SELECT count(j) FROM JProcedimientoPublicoObjectivo j where j.tipoPublicoObjetivo.codigo = :codigoPub ");
        Query query = entityManager.createQuery(sql.toString());
        query.setParameter("codigoPub", codigoPub);
        Long resultado = (Long) query.getSingleResult();
        return resultado > 0l;
    }

    @Override
    public List<TipoPublicoObjetivoEntidadGridDTO> getTipoPubObjEntByWF(Long codigoWF) {
        List<TipoPublicoObjetivoEntidadGridDTO> lista = new ArrayList<>();
        StringBuilder sql = new StringBuilder("SELECT j FROM JProcedimientoPublicoObjectivo j where j.procedimiento.codigo = :codigoProcWF ");
        Query query = entityManager.createQuery(sql.toString());
        query.setParameter("codigoProcWF", codigoWF);
        List<JProcedimientoPublicoObjectivo> jlista = query.getResultList();
        if (jlista != null && !jlista.isEmpty()) {
            for (JProcedimientoPublicoObjectivo elemento : jlista) {
                lista.add(elemento.toModel());
            }
        }
        return lista;
    }

    @Override
    public List<TipoPublicoObjetivoEntidadDTO> getTipoPubObjEntByWFRest(Long codigoWF) {
        List<TipoPublicoObjetivoEntidadDTO> lista = new ArrayList<>();
        StringBuilder sql = new StringBuilder("SELECT j FROM JProcedimientoPublicoObjectivo j where j.procedimiento.codigo = :codigoWF ");
        Query query = entityManager.createQuery(sql.toString());
        query.setParameter("codigoWF", codigoWF);
        List<JProcedimientoPublicoObjectivo> jlista = query.getResultList();
        if (jlista != null && !jlista.isEmpty()) {
            for (JProcedimientoPublicoObjectivo elemento : jlista) {
                if (elemento.getTipoPublicoObjetivo() != null) {
                    lista.add(publicoObjetivoConverter.createDTO(elemento.getTipoPublicoObjetivo()));
                }
            }
        }
        return lista;
    }

    @Override
    public List<NormativaDTO> getNormativasByWFRest(Long codigoWF) {
        List<NormativaDTO> lista = new ArrayList<>();
        Query query = entityManager.createQuery("SELECT j FROM JProcedimientoNormativa j where j.procedimiento.codigo = :codigoProcWF ");
        query.setParameter("codigoProcWF", codigoWF);
        List<JProcedimientoNormativa> jlista = query.getResultList();
        if (jlista != null && !jlista.isEmpty()) {
            for (JProcedimientoNormativa elemento : jlista) {
                if (elemento.getNormativa() != null) {
                    lista.add(normativaConverter.createDTO(elemento.getNormativa()));
                }
            }
        }
        return lista;
    }

    @Override
    public List<CategoriaPDUDTO> getCategoriasPDUByWFRest(Long codigoWF) {
        List<CategoriaPDUDTO> lista = new ArrayList<>();
        Query query = entityManager.createQuery("SELECT j FROM JProcedimientoCategoriaPDU j where j.procedimiento.codigo = :codigoProcWF ");
        query.setParameter("codigoProcWF", codigoWF);
        List<JProcedimientoCategoriaPDU> jlista = query.getResultList();
        if (jlista != null && !jlista.isEmpty()) {
            for (JProcedimientoCategoriaPDU elemento : jlista) {
                if (elemento.getCategoriaPDU() != null) {
                    lista.add(categoriaPDUConverter.createDTO(elemento.getCategoriaPDU()));
                }
            }
        }
        return lista;
    }

    @Override
    public void clonarNormativas(Long codigoWF, Long codigoWFNuevo) {
        List<NormativaDTO> lista = new ArrayList<>();
        StringBuilder sql = new StringBuilder("SELECT distinct j.normativa FROM JProcedimientoNormativa j where j.procedimiento.codigo = :codigoProcWF ");
        Query query = entityManager.createQuery(sql.toString());
        query.setParameter("codigoProcWF", codigoWF);
        List<JNormativa> jNormativas = query.getResultList();
        JProcedimientoWorkflow jProcedimiento = entityManager.find(JProcedimientoWorkflow.class, codigoWFNuevo);
        if (jNormativas != null && !jNormativas.isEmpty()) {
            for (JNormativa elemento : jNormativas) {
                JProcedimientoNormativa jProcedimientoNormativa = new JProcedimientoNormativa();
                jProcedimientoNormativa.setNormativa(elemento);
                jProcedimientoNormativa.setProcedimiento(jProcedimiento);
                JProcedimientoNormativaPK codigo = new JProcedimientoNormativaPK();
                codigo.setNormativa(elemento.getCodigo());
                codigo.setProcedimiento(codigoWFNuevo);
                jProcedimientoNormativa.setCodigo(codigo);
                entityManager.persist(jProcedimientoNormativa);
            }
        }
    }

    @Override
    public void clonarCategoriasPDU(Long codigoWF, Long codigoWFNuevo) {
        List<NormativaDTO> lista = new ArrayList<>();
        Query query = entityManager.createQuery("SELECT distinct j.categoriaPDU FROM JProcedimientoCategoriaPDU j where j.procedimiento.codigo = :codigoProcWF ");
        query.setParameter("codigoProcWF", codigoWF);
        List<JCategoriaPDU> jcategorias = query.getResultList();
        JProcedimientoWorkflow jProcedimiento = entityManager.find(JProcedimientoWorkflow.class, codigoWFNuevo);
        if (jcategorias != null && !jcategorias.isEmpty()) {
            for (JCategoriaPDU elemento : jcategorias) {
                JProcedimientoCategoriaPDU jProcedimientoCategoriaPDU = new JProcedimientoCategoriaPDU();
                jProcedimientoCategoriaPDU.setCategoriaPDU(elemento);
                jProcedimientoCategoriaPDU.setProcedimiento(jProcedimiento);
                JProcedimientoCategoriaPDUPK codigo = new JProcedimientoCategoriaPDUPK();
                codigo.setCategoriaPDU(elemento.getCodigo());
                codigo.setProcedimiento(codigoWFNuevo);
                jProcedimientoCategoriaPDU.setCodigo(codigo);
                entityManager.persist(jProcedimientoCategoriaPDU);
            }
        }
    }

    @Override
    public void clonarTasaServicio(Long codigoWF, Long codigoWFNuevo) {
        List<JProcedimientoTasa> tasasOriginales;
        try {
            Query query = entityManager.createQuery("SELECT j FROM JProcedimientoTasa j WHERE j.servicio.codigo = :codigoWF");
            query.setParameter("codigoWF", codigoWF);
            tasasOriginales = query.getResultList();
        } catch (RuntimeException ex) {
            LOG.debug("No se pudieron clonar tasas para servicio {}: {}", codigoWF, ex.getMessage());
            return;
        }
        if (tasasOriginales == null || tasasOriginales.isEmpty()) {
            return;
        }
        for (JProcedimientoTasa tasaOrigen : tasasOriginales) {
            JProcedimientoTasa tasaNueva = new JProcedimientoTasa();
            tasaNueva.setIdPadre(codigoWFNuevo);
            entityManager.persist(tasaNueva);
            List<JProcedimientoTasaTraduccion> traducs = new ArrayList<>();
            if (tasaOrigen.getTraducciones() != null) {
                for (JProcedimientoTasaTraduccion tradOrigen : tasaOrigen.getTraducciones()) {
                    JProcedimientoTasaTraduccion tradNueva = new JProcedimientoTasaTraduccion();
                    tradNueva.setTasa(tasaNueva);
                    tradNueva.setIdioma(tradOrigen.getIdioma());
                    tradNueva.setIdentificador(tradOrigen.getIdentificador());
                    tradNueva.setDescripcion(tradOrigen.getDescripcion());
                    tradNueva.setFormaPago(tradOrigen.getFormaPago());
                    tradNueva.setUrl(tradOrigen.getUrl());
                    entityManager.persist(tradNueva);
                    traducs.add(tradNueva);
                }
            }
            tasaNueva.setTraducciones(traducs);
        }
    }

    @Override
    public boolean existeProcedimientoConFormaInicio(Long codigoForIni) {
        StringBuilder sql = new StringBuilder("SELECT count(j) FROM JProcedimientoWorkflow j where j.formaInicio.codigo = :codigoForIni ");
        Query query = entityManager.createQuery(sql.toString());
        query.setParameter("codigoForIni", codigoForIni);
        Long resultado = (Long) query.getSingleResult();
        return resultado > 0;
    }

    @Override
    public boolean existeProcedimientoConSilencio(Long codigoSilen) {
        StringBuilder sql = new StringBuilder("SELECT count(j) FROM JProcedimientoWorkflow j where j.silencioAdministrativo.codigo = :codigoSilen ");
        Query query = entityManager.createQuery(sql.toString());
        query.setParameter("codigoSilen", codigoSilen);
        Long resultado = (Long) query.getSingleResult();
        return resultado > 0;
    }

    @Override
    public boolean existeProcedimientoConLegitimacion(Long codigoLegi) {
        StringBuilder sql = new StringBuilder("SELECT count(j) FROM JProcedimientoWorkflow j where j.datosPersonalesLegitimacion.codigo = :codigoLegi ");
        Query query = entityManager.createQuery(sql.toString());
        query.setParameter("codigoLegi", codigoLegi);
        Long resultado = (Long) query.getSingleResult();
        return resultado > 0;
    }


    @Override
    public boolean existeProcedimientosConNormativas(Long codigoNor) {
        List<NormativaGridDTO> lista = new ArrayList<>();
        StringBuilder sql = new StringBuilder("SELECT count(j) FROM JProcedimientoNormativa j where j.normativa.codigo = :codigoNor ");
        Query query = entityManager.createQuery(sql.toString());
        query.setParameter("codigoNor", codigoNor);
        Long resultado = (Long) query.getSingleResult();
        return resultado > 0;
    }

    @Override
    public boolean existeTramitesConTipoTramitacionPlantilla(Long codigoTipoTramitacion) {
        List<NormativaGridDTO> lista = new ArrayList<>();
        StringBuilder sql = new StringBuilder("SELECT count(j) FROM JProcedimientoTramite j where j.tipoTramitacion.codigo = :codigoTipoTramitacion ");
        Query query = entityManager.createQuery(sql.toString());
        query.setParameter("codigoTipoTramitacion", codigoTipoTramitacion);
        Long resultado = (Long) query.getSingleResult();
        return resultado > 0l;
    }

    @Override
    public List<NormativaGridDTO> getNormativasByWF(Long codigoWF) {
        List<NormativaGridDTO> lista = new ArrayList<>();
        StringBuilder sql = new StringBuilder("SELECT j FROM JProcedimientoNormativa j where j.procedimiento.codigo = :codigoProcWF ");
        Query query = entityManager.createQuery(sql.toString());
        query.setParameter("codigoProcWF", codigoWF);
        List<JProcedimientoNormativa> jlista = query.getResultList();
        if (jlista != null && !jlista.isEmpty()) {
            for (JProcedimientoNormativa elemento : jlista) {
                lista.add(elemento.toModelGrid());
            }
        }
        return lista;
    }

    @Override
    public List<CategoriaPDUGridDTO> getCategoriasPDUByWF(Long codigoWF) {
        List<CategoriaPDUGridDTO> lista = new ArrayList<>();
        StringBuilder sql = new StringBuilder("SELECT j FROM JProcedimientoCategoriaPDU j where j.procedimiento.codigo = :codigoProcWF ");
        Query query = entityManager.createQuery(sql.toString());
        query.setParameter("codigoProcWF", codigoWF);
        List<JProcedimientoCategoriaPDU> jlista = query.getResultList();
        if (jlista != null && !jlista.isEmpty()) {
            for (JProcedimientoCategoriaPDU elemento : jlista) {
                lista.add(elemento.toModelGrid());
            }
        }
        return lista;
    }

    @Override
    public List<ProcedimientoNormativaDTO> getProcedimientosByNormativa(Long idNormativa) {
        List<ProcedimientoNormativaDTO> lista = new ArrayList<>();
        StringBuilder sql = new StringBuilder("SELECT j FROM JProcedimientoNormativa j where j.normativa.codigo = :idNormativa and j.procedimiento.procedimiento.tipo='P'");
        Query query = entityManager.createQuery(sql.toString());
        query.setParameter("idNormativa", idNormativa);
        List<JProcedimientoNormativa> jLista = query.getResultList();
        if (jLista != null && !jLista.isEmpty()) {
            for (JProcedimientoNormativa elemento : jLista) {
                lista.add(elemento.toModelProc());
            }
        }
        return lista;

    }

    @Override
    public List<ProcedimientoNormativaDTO> getServiciosByNormativa(Long idNormativa) {
        List<ProcedimientoNormativaDTO> lista = new ArrayList<>();
        StringBuilder sql = new StringBuilder("SELECT j FROM JProcedimientoNormativa j where j.normativa.codigo = :idNormativa and j.procedimiento.procedimiento.tipo='S'");
        Query query = entityManager.createQuery(sql.toString());
        query.setParameter("idNormativa", idNormativa);
        List<JProcedimientoNormativa> jLista = query.getResultList();
        if (jLista != null && !jLista.isEmpty()) {
            for (JProcedimientoNormativa elemento : jLista) {
                lista.add(elemento.toModelProc());
            }
        }
        return lista;

    }

    @Override
    public void mergeDocumentos(Long codigoWF, Long idListaDocumentos, boolean isLopd, List<ProcedimientoDocumentoDTO> docs, String ruta) {
        entityManager.flush();
        JListaDocumentos jListaDocumentos;

        if (idListaDocumentos == null && (docs == null || docs.isEmpty())) {
            //Caso base, si no hay documentos ni jlistacreado, no se hace nada
            return;
        }

        Long idLDosc;
        ///Creamos lista de documentos si no existe. Si existe, la recuperamos
        if (idListaDocumentos == null) {
            JProcedimientoWorkflow jprocWF = entityManager.find(JProcedimientoWorkflow.class, codigoWF);
            jListaDocumentos = new JListaDocumentos();
            entityManager.persist(jListaDocumentos);
            idLDosc = jListaDocumentos.getCodigo();
            if (isLopd) {
                jprocWF.setListaDocumentosLOPD(jListaDocumentos);
            } else {
                jprocWF.setListaDocumentos(jListaDocumentos);
            }
            entityManager.merge(jprocWF);
        } else {
            idLDosc = idListaDocumentos;
        }

        mergearDocumentos(codigoWF, null, idLDosc, docs, ruta);
    }

    @Override
    public List<ProcedimientoDocumentoDTO> getDocumentosByListaDocumentos(JListaDocumentos listaDocumentos) {
        List<ProcedimientoDocumentoDTO> docs = new ArrayList<>();
        if (listaDocumentos != null) {
            List<JProcedimientoDocumento> jdocs = listaDocumentos.getDocumentos();
            if (jdocs != null) {
                for (JProcedimientoDocumento jdoc : jdocs) {
                    ProcedimientoDocumentoDTO doc = jdoc.toModel();
                    docs.add(doc);
                }
            }
        }
        return docs;
    }

    @Override
    public List<ProcedimientoTramiteDTO> getTramitesByWF(Long codigoWF) {
        List<ProcedimientoTramiteDTO> tramites = new ArrayList<>();
        StringBuilder sql = new StringBuilder("SELECT j FROM JProcedimientoTramite j where j.procedimiento.codigo = :codigoProcWF ");
        Query query = entityManager.createQuery(sql.toString());
        query.setParameter("codigoProcWF", codigoWF);
        List<JProcedimientoTramite> jlista = query.getResultList();

        if (jlista != null) {
            for (JProcedimientoTramite jtramite : jlista) {
                ProcedimientoTramiteDTO tramite = procedimientoTramiteConverter.createDTO(jtramite);
                if (jtramite.getUnidadAdministrativa() != null) {
                    tramite.setUnidadAdministrativa(converterSencillo(jtramite.getUnidadAdministrativa(), true));
                }
                tramite.setProcedimiento(converterSencillo(jtramite.getProcedimiento()));
                tramite.setTramitElectronica(jtramite.isTramitElectronica());
                tramite.setTramitPresencial(jtramite.isTramitPresencial());
                tramite.setTramitTelefonica(jtramite.isTramitTelefonica());

                if (jtramite.getTipoTramitacion() != null) {
                    tramite.setPlantillaSel(null);
                } else if (jtramite.getTipoTramitacionPlantilla() != null) {
                    tramite.setPlantillaSel(tipoTramitacionConverter.createDTO(jtramite.getTipoTramitacionPlantilla()));
                    tramite.setTipoTramitacion(null);
                }


                if (jtramite.getListaDocumentos() != null) {
                    tramite.setListaDocumentos(this.getDocumentosByListaDocumentos(jtramite.getListaDocumentos()));
                }

                if (jtramite.getListaModelos() != null) {
                    tramite.setListaModelos(this.getDocumentosByListaDocumentos(jtramite.getListaModelos()));
                }

                if (jtramite.getListaTasas() != null) {
                    tramite.setListaTasas(this.convertTasasFromEntity(jtramite.getListaTasas()));
                }

                tramites.add(tramite);
            }
        }
        return tramites;
    }

    /**
     * Convierte los trÃ¡mites directamente desde la relaciÃ³n de la entidad JProcedimientoWorkflow,
     * evitando una query adicional. El resultado es idÃ©ntico a getTramitesByWF.
     */
    private List<ProcedimientoTramiteDTO> convertTramitesFromEntity(JProcedimientoWorkflow jprocWF) {
        List<ProcedimientoTramiteDTO> tramites = new ArrayList<>();
        List<JProcedimientoTramite> jlista = jprocWF.getTramites();

        if (jlista != null) {
            for (JProcedimientoTramite jtramite : jlista) {
                ProcedimientoTramiteDTO tramite = procedimientoTramiteConverter.createDTO(jtramite);
                if (jtramite.getUnidadAdministrativa() != null) {
                    tramite.setUnidadAdministrativa(converterSencillo(jtramite.getUnidadAdministrativa(), true));
                }
                tramite.setProcedimiento(converterSencillo(jtramite.getProcedimiento()));
                tramite.setTramitElectronica(jtramite.isTramitElectronica());
                tramite.setTramitPresencial(jtramite.isTramitPresencial());
                tramite.setTramitTelefonica(jtramite.isTramitTelefonica());

                if (jtramite.getTipoTramitacion() != null) {
                    tramite.setPlantillaSel(null);
                } else if (jtramite.getTipoTramitacionPlantilla() != null) {
                    tramite.setPlantillaSel(tipoTramitacionConverter.createDTO(jtramite.getTipoTramitacionPlantilla()));
                    tramite.setTipoTramitacion(null);
                }

                if (jtramite.getListaDocumentos() != null) {
                    tramite.setListaDocumentos(this.getDocumentosByListaDocumentos(jtramite.getListaDocumentos()));
                }

                if (jtramite.getListaModelos() != null) {
                    tramite.setListaModelos(this.getDocumentosByListaDocumentos(jtramite.getListaModelos()));
                }

                if (jtramite.getListaTasas() != null) {
                    tramite.setListaTasas(this.convertTasasFromEntity(jtramite.getListaTasas()));
                }

                tramites.add(tramite);
            }
        }
        return tramites;
    }

    /**
     * Convierte una junidad administrativa a un DTO sencillo
     *
     * @param junidad
     * @param incluirPadre
     * @return
     */
    private UnidadAdministrativaDTO converterSencillo(JUnidadAdministrativa junidad, boolean incluirPadre) {

        if (junidad == null) {
            return null;
        }
        UnidadAdministrativaDTO unidadAdministrativaDTO = new UnidadAdministrativaDTO();
        unidadAdministrativaDTO.setCodigo(junidad.getCodigo());
        unidadAdministrativaDTO.setCodigoDIR3(junidad.getCodigoDIR3());
        unidadAdministrativaDTO.setIdentificador(junidad.getIdentificador());
        Literal nombre = new Literal();
        for (JUnidadAdministrativaTraduccion trad : junidad.getTraducciones()) {
            nombre.add(new Traduccion(trad.getIdioma(), trad.getNombre()));
        }
        unidadAdministrativaDTO.setNombre(nombre);
        unidadAdministrativaDTO.setOrden(junidad.getOrden());
        if (incluirPadre && junidad.getPadre() != null) {
            unidadAdministrativaDTO.setPadre(converterSencillo(junidad.getPadre(), false));
        }
        unidadAdministrativaDTO.setEntidad(converterSencillo(junidad.getEntidad()));
        return unidadAdministrativaDTO;
    }

    private EntidadDTO converterSencillo(JEntidad jentidad) {
        if (jentidad == null) {
            return null;
        }
        EntidadDTO entidadDTO = new EntidadDTO();
        entidadDTO.setCodigo(jentidad.getCodigo());
        entidadDTO.setIdiomasPermitidos(jentidad.getIdiomasPermitidos());
        entidadDTO.setIdentificador(jentidad.getIdentificador());
        Literal nombre = new Literal();
        for (JEntidadTraduccion trad : jentidad.getDescripcion()) {
            nombre.add(new Traduccion(trad.getIdioma(), trad.getDescripcion()));
        }
        entidadDTO.setDescripcion(nombre);
        return entidadDTO;
    }

    /**
     * Convierte una junidad administrativa a un DTO sencillo
     *
     * @param jprocWF jprocWF a convertir
     * @return DTO sencillo
     */
    private ProcedimientoWorkflowDTO converterSencillo(JProcedimientoWorkflow jprocWF) {

        if (jprocWF == null) {
            return null;
        }
        ProcedimientoWorkflowDTO procWFDTO = new ProcedimientoWorkflowDTO();
        procWFDTO.setCodigo(jprocWF.getCodigo());
        procWFDTO.setWorkflow(jprocWF.getWorkflow());
        procWFDTO.setEstado(jprocWF.getEstado());
        Literal nombre = new Literal();
        Literal observaciones = new Literal();

        for (JProcedimientoWorkflowTraduccion trad : jprocWF.getTraducciones()) {
            nombre.add(new Traduccion(trad.getIdioma(), trad.getNombre()));
            observaciones.add(new Traduccion(trad.getIdioma(), trad.getObservaciones()));
        }
        procWFDTO.setNombre(nombre);
        procWFDTO.setObservaciones(observaciones);
        return procWFDTO;
    }


    /**
     * Devuelve los docs que hay en la lista que tiene el codigo pasado
     *
     * @param docs
     * @param codigo
     * @return
     */
    private List<ProcedimientoDocumentoDTO> obtenerDocs(List<JProcedimientoDocumento> docs, Long codigo) {
        List<ProcedimientoDocumentoDTO> resultado = new ArrayList<>();
        for (JProcedimientoDocumento doc : docs) {
            if (doc.getListaDocumentos().compareTo(codigo) == 0) {
                resultado.add(doc.toModel());
            }
        }
        return resultado;
    }

    private List<JProcedimientoDocumento> getDocumentosByJTramites(List<JProcedimientoTramite> jlista) {
        StringBuilder sql = new StringBuilder("SELECT j FROM JProcedimientoDocumento j where j.listaDocumentos IN (:codigoListaDocumentos) ");
        Query query = entityManager.createQuery(sql.toString());
        List<Long> codigos = new ArrayList<>();
        for (JProcedimientoTramite jtramite : jlista) {
            if (jtramite.getListaDocumentos() != null) {
                codigos.add(jtramite.getListaDocumentos().getCodigo());
            }
            if (jtramite.getListaModelos() != null) {
                codigos.add(jtramite.getListaModelos().getCodigo());
            }
        }
        query.setParameter("codigoListaDocumentos", codigos);
        return query.getResultList();
    }

    @Override
    public void actualizarMensajes(Long codigo, String mensajes, boolean pendienteMensajeSupervisor, boolean pendienteMensajesGestor) {
        entityManager.flush();

        Query query = entityManager.createQuery(
                "UPDATE JProcedimiento p " +
                        "SET p.mensajes = :mensajes, " +
                        "    p.mensajesPendienteGestor = :pendienteGestor, " +
                        "    p.mensajesPendienteSupervisor = :pendienteSupervisor " +
                        "WHERE p.codigo = :codigo"
        );

        query.setParameter("mensajes", mensajes); // <-- aquÃ­ pasa el CLOB correctamente
        query.setParameter("pendienteGestor", pendienteMensajesGestor);
        query.setParameter("pendienteSupervisor", pendienteMensajeSupervisor);
        query.setParameter("codigo", codigo);

        query.executeUpdate();
    }

    @Override
    public void mergeDocumentosTramite(Long codigoWF, Long codigoTramite, Long idListaDocumentos, boolean isModelo, List<ProcedimientoDocumentoDTO> docs, String ruta) {
        entityManager.flush();
        JListaDocumentos jListaDocumentos;
        if (idListaDocumentos == null && (docs == null || docs.isEmpty())) {
            //Caso base, si no hay documentos ni jlistacreado, no se hace nada
            return;
        }


        Long idLDocs;
        ///Creamos lista de documentos si no existe. Si existe, la recuperamos
        if (idListaDocumentos == null) {
            JProcedimientoTramite jtramite = entityManager.find(JProcedimientoTramite.class, codigoTramite);
            jListaDocumentos = new JListaDocumentos();
            entityManager.persist(jListaDocumentos);
            idLDocs = jListaDocumentos.getCodigo();
            if (isModelo) {
                jtramite.setListaModelos(jListaDocumentos);
            } else {
                jtramite.setListaDocumentos(jListaDocumentos);
            }
            entityManager.merge(jtramite);

        } else {
            //jListaDocumentos = entityManager.find(JListaDocumentos.class, idListaDocumentos);
            idLDocs = idListaDocumentos;
        }
        mergearDocumentos(codigoWF, codigoTramite, idLDocs, docs, ruta);
    }

    private void mergearDocumentos(Long codigoWF, Long codigoTramite, Long idListaDocumentos, List<ProcedimientoDocumentoDTO> docs, String ruta) {
        //Mantenimiento de ficheros
        //Se recuperan los que habÃ­an y se comparan con los que se pasan.

        ///////////// COMPARACION CON LOS QUE HABÃAN EN BBDD RESPECTO A LOS QUE SE PASAN
        ////// Los que ya habÃ­an en BBDD y ya no estÃ¡n en los que se pasan, se marcan para borrar.
        ////// Los que ya habÃ­an en BBDD Y ya estÃ¡n pero cambian fichero, se actualizan y se marcan el fichero como para borrar.

        ///////////// COMPARACION CON LOS QUE SE PASAN RESPECTO A LOS QUE HABÃAN EN BBDD
        ///// Con los que se pasan, si no existen, se crean.
        entityManager.flush();
        List<JProcedimientoDocumento> jlista = getDocumentos(idListaDocumentos);

        List<JProcedimientoDocumento> borrar = new ArrayList<>();
        if (jlista != null && !jlista.isEmpty()) {
            for (JProcedimientoDocumento jelemento : jlista) {
                boolean encontrado = false;
                if (docs != null) {
                    for (ProcedimientoDocumentoDTO elemento : docs) {
                        if (elemento.getCodigo() != null && elemento.getCodigo().compareTo(jelemento.getCodigo()) == 0) {
                            encontrado = true;
                            for (JProcedimientoDocumentoTraduccion traduccion : jelemento.getTraducciones()) {
                                compararFicheros(traduccion, elemento.getDocumentos().getTraduccion(traduccion.getIdioma()), codigoWF, codigoTramite, ruta);
                            }
                            break;
                        }
                    }
                }

                if (!encontrado) {
                    if (jelemento.getTraducciones() != null) {
                        for (JProcedimientoDocumentoTraduccion traduccion : jelemento.getTraducciones()) {
                            if (traduccion.getFichero() != null) {
                                ficheroExternoRepository.deleteFicheroExterno(traduccion.getFichero());
                            }
                        }
                    }
                    borrar.add(jelemento);
                }
            }
        }

        if (!borrar.isEmpty()) {
            for (JProcedimientoDocumento jelemento : borrar) {
                entityManager.remove(jelemento);
            }
            jlista.removeAll(borrar);
        }


        if (docs != null && !docs.isEmpty()) {
            JProcedimientoWorkflow jprocWF = entityManager.find(JProcedimientoWorkflow.class, codigoWF);
            for (ProcedimientoDocumentoDTO elemento : docs) {
                boolean encontrado = false;
                if (!jlista.isEmpty()) {
                    for (JProcedimientoDocumento jelemento : jlista) {
                        if (elemento.getCodigo() != null && elemento.getCodigo().compareTo(jelemento.getCodigo()) == 0) {
                            encontrado = true;
                            jelemento.setOrden(elemento.getOrden());
                            entityManager.merge(jelemento);
                            actualizarTraduccionDocumento(jelemento, elemento, codigoWF, ruta);
                            break;
                        }
                    }
                }

                if (!encontrado) {
                    JProcedimientoDocumento nuevo = new JProcedimientoDocumento();
                    nuevo.setTraducciones(new ArrayList<>());
                    nuevo.setListaDocumentos(idListaDocumentos);
                    nuevo.setOrden(elemento.getOrden());
                    entityManager.persist(nuevo);
                    actualizarTraduccionDocumento(nuevo, elemento, codigoWF, ruta);


                }
            }
        }
        entityManager.flush();

    }

    /**
     * MÃ©todo que actualiza todo respecto a la traduccion.
     */
    private void actualizarTraduccionDocumento(JProcedimientoDocumento jprocDoc, ProcedimientoDocumentoDTO elemento, Long idProcWF, String ruta) {

        //Primero actualizamos los que estÃ©n
        List<String> idiomas = new ArrayList<>();
        for (JProcedimientoDocumentoTraduccion traduccion : jprocDoc.getTraducciones()) {
            idiomas.add(traduccion.getIdioma());
            traduccion.setDocumento(jprocDoc);
            Long fichero = elemento.getDocumentos().getTraduccion(traduccion.getIdioma()) == null ? null : elemento.getDocumentos().getTraduccion(traduccion.getIdioma()).getCodigo();
            //CASO 1. Si antes habÃ­a y ahora no, se ha borrado (hay que marcar para borrar)
            if (fichero == null && traduccion.getFichero() != null) {
                ficheroExternoRepository.deleteFicheroExterno(traduccion.getFichero());
            }
            //CASO 2. Se ha aÃ±adido un fichero, hay que persistirlo
            if (fichero != null && traduccion.getFichero() == null) {
                ficheroExternoRepository.persistFicheroExterno(fichero, idProcWF, ruta);
            }
            //CASO 3. Se ha cambiado el fichero antiguo por uno nuevo, entonces uno se marca para borrar y otro para aÃ±adir.
            if (fichero != null && traduccion.getFichero() != null && fichero.compareTo(traduccion.getFichero()) != 0) {
                ficheroExternoRepository.deleteFicheroExterno(traduccion.getFichero());
                ficheroExternoRepository.persistFicheroExterno(fichero, idProcWF, ruta);
            }

            traduccion.setFichero(fichero);
            traduccion.setDescripcion(elemento.getDescripcion().getTraduccion(traduccion.getIdioma()));
            traduccion.setTitulo(elemento.getTitulo().getTraduccion(traduccion.getIdioma()));
        }

        //Ahora creamos los que falten
        List<String> idiomasNuevos = elemento.getTraduccionesSobrantes(idiomas);
        for (String idioma : idiomasNuevos) {
            JProcedimientoDocumentoTraduccion traduccion = new JProcedimientoDocumentoTraduccion();
            traduccion.setIdioma(idioma);
            traduccion.setDocumento(jprocDoc);
            Long fichero = elemento.getDocumentos().getTraduccion(traduccion.getIdioma()) == null ? null : elemento.getDocumentos().getTraduccion(traduccion.getIdioma()).getCodigo();
            if (fichero != null) {
                ficheroExternoRepository.persistFicheroExterno(fichero, idProcWF, ruta);
            }
            traduccion.setFichero(fichero);
            traduccion.setDescripcion(elemento.getDescripcion() == null ? null : elemento.getDescripcion().getTraduccion(traduccion.getIdioma()));
            traduccion.setTitulo(elemento.getTitulo() == null ? null : elemento.getTitulo().getTraduccion(traduccion.getIdioma()));
            jprocDoc.getTraducciones().add(traduccion);
        }

        if (!idiomasNuevos.isEmpty()) {
            entityManager.merge(jprocDoc);
        }
    }

    /**
     * MÃ©todo complejo ya que hay que comprobar multiples casos:
     * Traduccion tiene fichero:
     * <ul>
     *     <li>Traduccion tiene fichero</li>
     *
     *     <li>Traduccion no tiene fichero. Directamente se persiste ficheroDTO.</li>
     *
     * </ul>
     *
     * @param traduccion
     * @param ficheroDTO
     */
    private void compararFicheros(JProcedimientoDocumentoTraduccion traduccion, FicheroDTO ficheroDTO, Long idProcWF, Long idTramite, String ruta) {
        if (ficheroDTO != null && ficheroDTO.getCodigo() != null) {
            ficheroExternoRepository.persistFicheroExterno(ficheroDTO.getCodigo(), idProcWF, ruta);
        }

        //Los Ãºnicos casos raros es si ya existÃ­a un jfichero
        if (traduccion.getFichero() != null) {
            if (ficheroDTO == null) {
                //Caso 1. ExistÃ­a fichero pero ahora no existe, entonces hay que borrar
                ficheroExternoRepository.deleteFicheroExterno(traduccion.getFichero());
            }

            if (ficheroDTO != null && ficheroDTO.getCodigo().compareTo(traduccion.getFichero()) != 0) {
                //Caso 2. Ha cambiado el fichero, hay que borrar el que habÃ­a
                ficheroExternoRepository.deleteFicheroExterno(traduccion.getFichero());

                //Como ha cambiado el fichero, hay que cambiarlo en la traducciÃ³n
                traduccion.setFichero(ficheroDTO.getCodigo());
                entityManager.merge(traduccion);
            }
        }
    }

    private List<JProcedimientoDocumento> getDocumentos(Long codigoListaDocumentos) {
        StringBuilder sql = new StringBuilder("SELECT j FROM JProcedimientoDocumento j where j.listaDocumentos = :codigoListaDocumentos ");
        Query query = entityManager.createQuery(sql.toString());
        query.setParameter("codigoListaDocumentos", codigoListaDocumentos);
        return query.getResultList();
    }

    private List<JProcedimientoTasa> getTasas(Long codigoTramite) {
        StringBuilder sql = new StringBuilder("SELECT j FROM JProcedimientoTasa j where j.tramite.codigo = :codigoTramite ");
        Query query = entityManager.createQuery(sql.toString());
        query.setParameter("codigoTramite", codigoTramite);
        return query.getResultList();
    }

    /**
     * Convierte una lista de JProcedimientoTasa directamente a DTOs sin hacer query adicional.
     * Resultado idÃ©ntico a getTasasByListaTasas.
     */
    private List<TasaProcedimientoDTO> convertTasasFromEntity(List<JProcedimientoTasa> jlista) {
        List<TasaProcedimientoDTO> tasas = new ArrayList<>();
        if (jlista != null) {
            for (JProcedimientoTasa jtasa : jlista) {
                TasaProcedimientoDTO dto = new TasaProcedimientoDTO();
                dto.setCodigo(jtasa.getCodigo());
                dto.setCodigoString(String.valueOf(jtasa.getCodigo()));
                dto.setIdentificador(Literal.createInstance());
                dto.setDescripcion(Literal.createInstance());
                dto.setFormaPago(Literal.createInstance());
                dto.setUrl(Literal.createInstance());
                if (jtasa.getTraducciones() != null) {
                    for (JProcedimientoTasaTraduccion trad : jtasa.getTraducciones()) {
                        dto.getIdentificador().add(new Traduccion(trad.getIdioma(), trad.getIdentificador()));
                        dto.getDescripcion().add(new Traduccion(trad.getIdioma(), trad.getDescripcion()));
                        dto.getFormaPago().add(new Traduccion(trad.getIdioma(), trad.getFormaPago()));
                        dto.getUrl().add(new Traduccion(trad.getIdioma(), trad.getUrl()));
                    }
                }
                tasas.add(dto);
            }
        }
        return tasas;
    }

    public List<TasaProcedimientoDTO> getTasasByListaTasas(Long codigoTramite) {
        List<TasaProcedimientoDTO> tasas = new ArrayList<>();
        List<JProcedimientoTasa> jlista = getTasas(codigoTramite);
        if (jlista != null) {
            for (JProcedimientoTasa jtasa : jlista) {
                TasaProcedimientoDTO dto = new TasaProcedimientoDTO();
                dto.setCodigo(jtasa.getCodigo());
                dto.setCodigoString(String.valueOf(jtasa.getCodigo()));
                dto.setIdentificador(Literal.createInstance());
                dto.setDescripcion(Literal.createInstance());
                dto.setFormaPago(Literal.createInstance());
                dto.setUrl(Literal.createInstance());
                if (jtasa.getTraducciones() != null) {
                    for (JProcedimientoTasaTraduccion trad : jtasa.getTraducciones()) {
                        dto.getIdentificador().add(new Traduccion(trad.getIdioma(), trad.getIdentificador()));
                        dto.getDescripcion().add(new Traduccion(trad.getIdioma(), trad.getDescripcion()));
                        dto.getFormaPago().add(new Traduccion(trad.getIdioma(), trad.getFormaPago()));
                        dto.getUrl().add(new Traduccion(trad.getIdioma(), trad.getUrl()));
                    }
                }
                tasas.add(dto);
            }
        }
        return tasas;
    }

    @Override
    public void mergeTasasTramite(Long codigoWF, Long codigoTramite, List<TasaProcedimientoDTO> tasas) {
        entityManager.flush();
        List<JProcedimientoTasa> jlista = getTasas(codigoTramite);
        JProcedimientoTramite jtramite = entityManager.find(JProcedimientoTramite.class, codigoTramite);

        // Borrar las que ya no estÃ¡n
        List<JProcedimientoTasa> borrar = new ArrayList<>();
        if (jlista != null && !jlista.isEmpty()) {
            for (JProcedimientoTasa jelemento : jlista) {
                boolean encontrado = false;
                if (tasas != null) {
                    for (TasaProcedimientoDTO elemento : tasas) {
                        if (elemento.getCodigo() != null && elemento.getCodigo().compareTo(jelemento.getCodigo()) == 0) {
                            encontrado = true;
                            break;
                        }
                    }
                }
                if (!encontrado) {
                    borrar.add(jelemento);
                }
            }
        }

        if (!borrar.isEmpty()) {
            for (JProcedimientoTasa jelemento : borrar) {
                entityManager.remove(jelemento);
            }
            jlista.removeAll(borrar);
        }

        // Crear o actualizar
        if (tasas != null && !tasas.isEmpty()) {
            for (TasaProcedimientoDTO elemento : tasas) {
                boolean encontrado = false;
                if (jlista != null && !jlista.isEmpty()) {
                    for (JProcedimientoTasa jelemento : jlista) {
                        if (elemento.getCodigo() != null && elemento.getCodigo().compareTo(jelemento.getCodigo()) == 0) {
                            encontrado = true;
                            // Actualizar traducciones existentes y crear nuevas
                            actualizarTraduccionesTasa(jelemento, elemento, codigoWF);
                            entityManager.merge(jelemento);
                            break;
                        }
                    }
                }

                if (!encontrado) {
                    JProcedimientoTasa nuevo = new JProcedimientoTasa();
                    nuevo.setTramite(jtramite);
                    nuevo.setTraducciones(new ArrayList<>());
                    entityManager.persist(nuevo);
                    elemento.setCodigo(nuevo.getCodigo());
                    actualizarTraduccionesTasa(nuevo, elemento, codigoWF);
                }
            }
        }
        entityManager.flush();
    }

    private void actualizarTraduccionesTasa(JProcedimientoTasa jtasa, TasaProcedimientoDTO dto, Long codigoWF) {
        // Primero actualizamos los que estÃ©n
        List<String> idiomas = new ArrayList<>();
        if (jtasa.getTraducciones() != null) {
            for (JProcedimientoTasaTraduccion trad : jtasa.getTraducciones()) {
                idiomas.add(trad.getIdioma());
                String identi = dto.getIdentificador() != null ? dto.getIdentificador().getTraduccion(trad.getIdioma()) : null;
                trad.setIdentificador(identi != null ? identi : null);
                trad.setDescripcion(dto.getDescripcion() != null ? dto.getDescripcion().getTraduccion(trad.getIdioma()) : null);
                String formaPago = dto.getFormaPago() != null ? dto.getFormaPago().getTraduccion(trad.getIdioma()) : null;
                trad.setFormaPago(formaPago != null ? formaPago : null);
                trad.setUrl(dto.getUrl() != null ? dto.getUrl().getTraduccion(trad.getIdioma()) : null);
            }
        }

        // Ahora creamos los que falten
        List<String> idiomasNuevos = dto.getTraduccionesSobrantes(idiomas);
        for (String idioma : idiomasNuevos) {
            JProcedimientoTasaTraduccion trad = new JProcedimientoTasaTraduccion();
            trad.setIdioma(idioma);
            trad.setTasa(jtasa);
            String identi = dto.getIdentificador() != null ? dto.getIdentificador().getTraduccion(idioma) : null;
            trad.setIdentificador(identi != null ? identi : null);
            trad.setDescripcion(dto.getDescripcion() != null ? dto.getDescripcion().getTraduccion(idioma) : null);
            String formaPago = dto.getFormaPago() != null ? dto.getFormaPago().getTraduccion(idioma) : null;
            trad.setFormaPago(formaPago != null ? formaPago : null);
            trad.setUrl(dto.getUrl() != null ? dto.getUrl().getTraduccion(idioma) : null);
            if ((identi == null || identi.isEmpty()) && (trad.getDescripcion() == null || trad.getDescripcion().isEmpty()) && (trad.getFormaPago() == null || trad.getFormaPago().isEmpty()) && (trad.getUrl() == null || trad.getUrl().isEmpty())) {
                continue; // Si no hay datos para esta traducciÃ³n, no la aÃ±adimos
            }
            jtasa.getTraducciones().add(trad);
        }

        if (!idiomasNuevos.isEmpty()) {
            entityManager.merge(jtasa);
        }
    }

    @Override
    public void mergeTasaServicio(Long codigoWF, TasaServicioDTO tasa) {
        JProcedimientoWorkflow jprocWF = entityManager.find(JProcedimientoWorkflow.class, codigoWF);
        if (jprocWF == null) {
            return;
        }

        List<JProcedimientoTasa> jlista = jprocWF.getListaTasas();
        if (jlista == null) {
            jlista = new ArrayList<>();
            jprocWF.setListaTasas(jlista);
        }

        if (tasa == null) {
            if (!jlista.isEmpty()) {
                for (JProcedimientoTasa jelemento : jlista) {
                    entityManager.remove(jelemento);
                }
                jlista.clear();
            }
            return;
        }

        JProcedimientoTasa jtasa = null;
        if (!jlista.isEmpty()) {
            jtasa = jlista.get(0);
            if (jlista.size() > 1) {
                // Si hay mÃ¡s de una por algÃºn error previo, borramos el resto
                for (int i = 1; i < jlista.size(); i++) {
                    entityManager.remove(jlista.get(i));
                }
                jlista.subList(1, jlista.size()).clear();
            }
        }

        if (jtasa == null) {
            jtasa = new JProcedimientoTasa();
            jtasa.setServicio(jprocWF);
            jtasa.setTraducciones(new ArrayList<>());
            entityManager.persist(jtasa);
            jlista.add(jtasa);
        }

        // Convert TasaServicioDTO to TasaProcedimientoDTO wrapper to reuse the translation logic
        TasaProcedimientoDTO dto = new TasaProcedimientoDTO();
        dto.setIdentificador(tasa.getIdentificador());
        dto.setDescripcion(tasa.getDescripcion());
        dto.setFormaPago(tasa.getFormaPago());
        dto.setUrl(tasa.getUrl());

        actualizarTraduccionesTasa(jtasa, dto, codigoWF);
        entityManager.merge(jtasa);
    }

    private void borrarTasasTramite(Long codigoTramite) {
        List<JProcedimientoTasa> jlista = getTasas(codigoTramite);
        if (jlista != null) {
            for (JProcedimientoTasa jtasa : jlista) {
                entityManager.remove(jtasa);
            }
        }
    }

    private List<JProcedimientoDocumento> getDocumentosLopd(List<Long> idProcedimientos) {
        if (idProcedimientos == null || idProcedimientos.isEmpty()) {
            return null;
        }

        /*
        StringBuilder sql = new StringBuilder("select lopd.codigo from JProcedimientoWorkflow wf LEFT OUTER JOIN wf.listaDocumentosLOPD lopd where wf.codigo IN (:idProcedimientos) ");
        Query query = entityManager.createQuery(sql.toString());
        query.setParameter("idProcedimientos", idProcedimientos);
        List<Long> listaDocumentos = query.getResultList();

        if (listaDocumentos == null || listaDocumentos.isEmpty()) {
            return null;
        }

        sql = new StringBuilder("SELECT j FROM JProcedimientoDocumento j where j.listaDocumentos IN (:idListaDocumentos) ");
        query = entityManager.createQuery(sql.toString());
        query.setParameter("idListaDocumentos", listaDocumentos);
        return query.getResultList();
        */
        StringBuilder sql = new StringBuilder("SELECT j FROM JProcedimientoDocumento j where j.listaDocumentos IN (select lopd.codigo from JProcedimientoWorkflow wf LEFT OUTER JOIN wf.listaDocumentosLOPD lopd where wf.codigo IN (:idProcedimientos) ) ");
        Query query = entityManager.createQuery(sql.toString());
        query.setParameter("idProcedimientos", idProcedimientos);
        return query.getResultList();
    }

    @Override
    public void deleteWF(Long codigo, boolean wf) {
        Long codigoWF = this.getCodigoByWF(codigo, wf);
        deleteWF(codigoWF);
    }

    @Override
    public void deleteWF(Long codigoProc) {
        JProcedimientoWorkflow jprocWF = this.getWFByCodigoWF(codigoProc);
        if (jprocWF == null) {
            return;
        }

        //Borramos los temas
        Query deleteQueryTema = entityManager.createQuery(
                "DELETE FROM JProcedimientoTema j WHERE j.procedimiento.codigo = :codigoProcWF"
        );
        deleteQueryTema.setParameter("codigoProcWF", codigoProc);
        int filasAfectadasTema = deleteQueryTema.executeUpdate();
        LOG.debug("Temas eliminados: {}", filasAfectadasTema);

        //BORRAMOS todos los publico objetivo asociados
        Query deleteQueryPO = entityManager.createQuery(
                "DELETE FROM JProcedimientoPublicoObjectivo j WHERE j.procedimiento.codigo = :codigoProcWF"
        );
        deleteQueryPO.setParameter("codigoProcWF", codigoProc);
        int filasAfectadasPO = deleteQueryPO.executeUpdate();
        LOG.debug("PÃºblicos objetivo eliminados: {}", filasAfectadasPO);

        //BORRAMOS todos los categorias PDU asociadas
        Query deleteQuery = entityManager.createQuery(
                "DELETE FROM JProcedimientoCategoriaPDU j WHERE j.codigo.procedimiento = :codigoProcWF"
        );
        deleteQuery.setParameter("codigoProcWF", codigoProc);
        int filasAfectadas = deleteQuery.executeUpdate();
        LOG.debug("Filas eliminadas: {}", filasAfectadas);


        //Borramos las normativas asociadas al procedimiento
        Query deleteQueryNormativas = entityManager.createQuery(
                "DELETE FROM JProcedimientoNormativa j WHERE j.procedimiento.codigo = :codigoProcWF"
        );
        deleteQueryNormativas.setParameter("codigoProcWF", codigoProc);
        int filasAfectadasNorm = deleteQueryNormativas.executeUpdate();
        LOG.debug("Normativas eliminadas: {}", filasAfectadasNorm);

        //Borramos los documentos y documentos LOPD asociados (los ficheros se marcan para borrar)
        if (jprocWF.getListaDocumentos() != null && jprocWF.getListaDocumentos().getCodigo() != null) {
            List<JProcedimientoDocumento> jlistaDocs = getDocumentos(jprocWF.getListaDocumentos().getCodigo());
            if (jlistaDocs != null) {
                for (JProcedimientoDocumento jelementoDoc : jlistaDocs) {
                    borrarJProcedimientoDocumento(jelementoDoc);
                }
            }
        }

        if (jprocWF.getListaDocumentosLOPD() != null && jprocWF.getListaDocumentosLOPD().getCodigo() != null) {
            List<JProcedimientoDocumento> jlistaDocs = getDocumentos(jprocWF.getListaDocumentosLOPD().getCodigo());
            if (jlistaDocs != null) {
                for (JProcedimientoDocumento jelementoDoc : jlistaDocs) {
                    borrarJProcedimientoDocumento(jelementoDoc);
                }
            }
        }

        //Obtenemos los tramites y sus traducciones y borramos los documentos asociados (marcando lso ficheros para borrar)
        Query queryTramites = entityManager.createQuery("SELECT j FROM JProcedimientoTramite j where j.procedimiento.codigo = :codigoProcWF ");
        queryTramites.setParameter("codigoProcWF", jprocWF.getCodigo());
        List<JProcedimientoTramite> jlistaTramites = queryTramites.getResultList();
        if (jlistaTramites != null) {
            for (JProcedimientoTramite tramite : jlistaTramites) {
                borrarTramite(tramite);
            }
        }

        //Lo ultimo es borrar el propio WF
        JProcedimientoWorkflow ref =
                entityManager.getReference(JProcedimientoWorkflow.class, jprocWF.getCodigo());

        entityManager.remove(ref);
        entityManager.flush();

    }

    @Override
    public void mergePublicoObjetivoProcWF(Long codigoWF, List<TipoPublicoObjetivoEntidadGridDTO> listaNuevos) {
        Query query = entityManager.createQuery("SELECT j FROM JProcedimientoPublicoObjectivo j where j.procedimiento.codigo = :codigoProcWF ");
        query.setParameter("codigoProcWF", codigoWF);
        List<JProcedimientoPublicoObjectivo> jlista = query.getResultList();

        List<JProcedimientoPublicoObjectivo> borrar = new ArrayList<>();
        if (jlista != null && !jlista.isEmpty()) {
            for (JProcedimientoPublicoObjectivo jelemento : jlista) {
                boolean encontrado = false;
                if (listaNuevos != null) {
                    for (TipoPublicoObjetivoEntidadGridDTO elemento : listaNuevos) {
                        if (elemento.getCodigo() != null && elemento.getCodigo().compareTo(jelemento.getTipoPublicoObjetivo().getCodigo()) == 0) {
                            encontrado = true;
                            break;
                        }
                    }
                }

                if (!encontrado) {
                    borrar.add(jelemento);
                }
            }
        }

        if (!borrar.isEmpty()) {
            for (JProcedimientoPublicoObjectivo jelemento : borrar) {
                entityManager.remove(jelemento);
            }
            jlista.removeAll(borrar);
        }


        if (listaNuevos != null && !listaNuevos.isEmpty()) {
            JProcedimientoWorkflow jprocWF = entityManager.find(JProcedimientoWorkflow.class, codigoWF);
            for (TipoPublicoObjetivoEntidadGridDTO elemento : listaNuevos) {
                boolean encontrado = false;
                if (!jlista.isEmpty()) {
                    for (JProcedimientoPublicoObjectivo jelemento : jlista) {
                        if (elemento.getCodigo() != null && elemento.getCodigo().compareTo(jelemento.getTipoPublicoObjetivo().getCodigo()) == 0) {
                            encontrado = true;
                            break;
                        }
                    }
                }

                if (!encontrado) {
                    JProcedimientoPublicoObjectivo nuevo = new JProcedimientoPublicoObjectivo();
                    nuevo.setProcedimiento(jprocWF);
                    JTipoPublicoObjetivoEntidad jtipoPublicoObjetivo = entityManager.find(JTipoPublicoObjetivoEntidad.class, elemento.getCodigo());
                    nuevo.setTipoPublicoObjetivo(jtipoPublicoObjetivo);
                    JProcedimientoPublicoObjectivoPK id = new JProcedimientoPublicoObjectivoPK();
                    id.setTipoPublicoObjetivo(elemento.getCodigo());
                    id.setProcedimiento(codigoWF);
                    nuevo.setCodigo(id);
                    entityManager.persist(nuevo);
                }
            }
        }
    }

    @Override
    public void mergeTramitesProcWF(Long codigoWF, List<ProcedimientoTramiteDTO> listaNuevos, String ruta) {
        entityManager.flush();
        StringBuilder sql = new StringBuilder("SELECT j FROM JProcedimientoTramite j where j.procedimiento.codigo = :codigoProcWF ");
        Query query = entityManager.createQuery(sql.toString());
        query.setParameter("codigoProcWF", codigoWF);
        List<JProcedimientoTramite> jlista = query.getResultList();

        List<JProcedimientoTramite> borrar = new ArrayList<>();
        if (jlista != null && !jlista.isEmpty()) {
            for (JProcedimientoTramite jelemento : jlista) {
                boolean encontrado = false;
                if (listaNuevos != null) {
                    for (ProcedimientoTramiteDTO elemento : listaNuevos) {
                        if (elemento.getCodigo() != null && elemento.getCodigo().compareTo(jelemento.getCodigo()) == 0) {
                            encontrado = true;
                            break;
                        }
                    }
                }

                if (!encontrado) {
                    borrar.add(jelemento);
                }
            }
        }

        if (!borrar.isEmpty()) {
            for (JProcedimientoTramite jelemento : borrar) {
                borrarTramite(jelemento);
            }
            jlista.removeAll(borrar);
        }


        if (listaNuevos != null && !listaNuevos.isEmpty()) {
            JProcedimientoWorkflow jprocWF = entityManager.find(JProcedimientoWorkflow.class, codigoWF);
            for (ProcedimientoTramiteDTO elemento : listaNuevos) {
                boolean encontrado = false;
                if (!jlista.isEmpty()) {
                    for (JProcedimientoTramite jelemento : jlista) {
                        if (elemento.getCodigo() != null && elemento.getCodigo().compareTo(jelemento.getCodigo()) == 0) {
                            encontrado = true;
                            JTipoTramitacion jTipoTramitacion = null;
                            JTipoTramitacion jTipoTramitacionPlantilla = null;

                            if (elemento.getPlantillaSel() != null && elemento.getPlantillaSel().getCodigo() != null) {
                                jTipoTramitacionPlantilla = entityManager.find(JTipoTramitacion.class, elemento.getPlantillaSel().getCodigo());
                                if (elemento.getTipoTramitacion() != null && elemento.getTipoTramitacion().getCodigo() != null) {
                                    JTipoTramitacion jTipoBorrar = entityManager.find(JTipoTramitacion.class, elemento.getTipoTramitacion().getCodigo());
                                    entityManager.remove(jTipoBorrar);
                                }
                            } else if (elemento.getTipoTramitacion() != null) {// && elemento.getTipoTramitacion().getTramiteId() != null) {
                                if (elemento.getTipoTramitacion().getCodigo() == null) {
                                    jTipoTramitacion = tipoTramitacionConverter.createEntity(elemento.getTipoTramitacion());
                                    entityManager.persist(jTipoTramitacion);
                                } else {
                                    jTipoTramitacion = entityManager.find(JTipoTramitacion.class, elemento.getTipoTramitacion().getCodigo());
                                    jTipoTramitacion.merge(elemento.getTipoTramitacion());
                                    if (elemento.getTipoTramitacion().getCodPlatTramitacion() == null) {
                                        jTipoTramitacion.setCodPlatTramitacion(null);
                                    } else {
                                        JPlatTramitElectronica jplataforma = platTramitElectronicaConverter.createEntity(elemento.getTipoTramitacion().getCodPlatTramitacion());
                                        //JPlatTramitElectronica jplataforma = entityManager.find(JPlatTramitElectronica.class, elemento.getTipoTramitacion().getCodPlatTramitacion().getCodigo());
                                        jTipoTramitacion.setCodPlatTramitacion(jplataforma);
                                    }
                                    jTipoTramitacion.setPlantilla(false);
                                    entityManager.merge(jTipoTramitacion);
                                }

                            }


                            jelemento.merge(elemento, jTipoTramitacionPlantilla, jTipoTramitacion);
                            if (elemento.getUnidadAdministrativa() != null && elemento.getUnidadAdministrativa().getCodigo() != null) {
                                JUnidadAdministrativa jua = entityManager.find(JUnidadAdministrativa.class, elemento.getUnidadAdministrativa().getCodigo());
                                if (jua != null) {
                                    jelemento.setUnidadAdministrativa(jua);
                                }
                            }
                            if (elemento.getListaDocumentos() != null && jelemento.getListaDocumentos() == null) {
                                JListaDocumentos jlistaDoc = new JListaDocumentos();
                                entityManager.persist(jlistaDoc);
                                jelemento.setListaDocumentos(jlistaDoc);
                            }
                            if (elemento.getListaModelos() != null && jelemento.getListaModelos() == null) {
                                JListaDocumentos jlistaDoc = new JListaDocumentos();
                                entityManager.persist(jlistaDoc);
                                jelemento.setListaModelos(jlistaDoc);
                            }
                            entityManager.merge(jelemento);
                            entityManager.flush();
                            if (elemento.getListaDocumentos() != null) {
                                mergearDocumentos(codigoWF, jelemento.getCodigo(), jelemento.getListaDocumentos().getCodigo(), elemento.getListaDocumentos(), ruta);
                            }
                            if (elemento.getListaModelos() != null) {
                                mergearDocumentos(codigoWF, jelemento.getCodigo(), jelemento.getListaModelos().getCodigo(), elemento.getListaModelos(), ruta);
                            }
                            if (elemento.getListaTasas() != null) {
                                mergeTasasTramite(codigoWF, jelemento.getCodigo(), elemento.getListaTasas());
                            }
                            break;
                        }
                    }
                }

                if (!encontrado) {
                    JProcedimientoTramite nuevo = new JProcedimientoTramite();

                    JTipoTramitacion jTipoTramitacion = null;
                    JTipoTramitacion jTipoTramitacionPlantilla = null;
                    if (elemento.getPlantillaSel() != null && elemento.getPlantillaSel().getCodigo() != null) {
                        jTipoTramitacionPlantilla = entityManager.find(JTipoTramitacion.class, elemento.getPlantillaSel().getCodigo());
                        jTipoTramitacionPlantilla.setPlantilla(true);
                    } else if (elemento.getTipoTramitacion() != null) {
                        jTipoTramitacion = tipoTramitacionConverter.createEntity(elemento.getTipoTramitacion());
                        jTipoTramitacion.setPlantilla(false);
                        entityManager.persist(jTipoTramitacion);
                    }

                    JUnidadAdministrativa jua = null;
                    if (elemento.getUnidadAdministrativa() != null) {
                        jua = entityManager.find(JUnidadAdministrativa.class, elemento.getUnidadAdministrativa().getCodigo());
                    }
                    nuevo.setCodigoTramite(elemento.getCodigoTramite());
                    nuevo.setUnidadAdministrativa(jua);
                    nuevo.setProcedimiento(jprocWF);
                    nuevo.merge(elemento, jTipoTramitacionPlantilla, jTipoTramitacion);
                    if (elemento.getListaDocumentos() != null) {
                        JListaDocumentos jListaDocumentos = new JListaDocumentos();
                        entityManager.persist(jListaDocumentos);
                        nuevo.setListaDocumentos(jListaDocumentos);
                    }
                    if (elemento.getListaModelos() != null) {
                        JListaDocumentos jListaDocumentos = new JListaDocumentos();
                        entityManager.persist(jListaDocumentos);
                        nuevo.setListaModelos(jListaDocumentos);
                    }

                    if (nuevo.getCodigoTramite() == null) {
                        BigDecimal nextVal = (BigDecimal) entityManager.createNativeQuery("SELECT RS2_PRCTRM_SEQ.NEXTVAL FROM DUAL")
                                .getSingleResult();
                        nuevo.setCodigoTramite(nextVal.longValue());
                    }
                    entityManager.persist(nuevo);

                    elemento.setCodigo(nuevo.getCodigo());
                    elemento.setCodigoTramite(nuevo.getCodigoTramite());
                    if (elemento.getListaDocumentos() != null) {
                        mergearDocumentos(codigoWF, nuevo.getCodigo(), nuevo.getListaDocumentos().getCodigo(), elemento.getListaDocumentos(), ruta);
                    }
                    if (elemento.getListaModelos() != null) {
                        mergearDocumentos(codigoWF, nuevo.getCodigo(), nuevo.getListaModelos().getCodigo(), elemento.getListaModelos(), ruta);
                    }
                    if (elemento.getListaTasas() != null) {
                        mergeTasasTramite(codigoWF, nuevo.getCodigo(), elemento.getListaTasas());
                    }
                }
            }
        }
        entityManager.flush();
    }

    private void mergeTraduccionTipoTramitacion(JTipoTramitacion jTipoTramitacion, TipoTramitacionDTO tipoTramitacion) {
        if (tipoTramitacion.getUrl() != null) {
            for (String idioma : tipoTramitacion.getUrl().getIdiomas()) {
                JTipoTramitacionTraduccion trad = jTipoTramitacion.getTraduccion(idioma);
                if (trad == null) {
                    trad = new JTipoTramitacionTraduccion();
                    trad.setUrl(tipoTramitacion.getUrl().getTraduccion(idioma));
                    trad.setIdioma(idioma);
                    trad.setTipoTramitacion(jTipoTramitacion);
                } else {
                    trad.setUrl(tipoTramitacion.getUrl().getTraduccion(idioma));
                }
            }
        }
    }

    private void borrarTramite(JProcedimientoTramite jelemento) {

        if (jelemento.getListaDocumentos() != null && jelemento.getListaDocumentos().getCodigo() != null) {
            List<JProcedimientoDocumento> jlistaDocs = getDocumentos(jelemento.getListaDocumentos().getCodigo());
            if (jlistaDocs != null) {
                for (JProcedimientoDocumento jelementoDoc : jlistaDocs) {
                    borrarJProcedimientoDocumento(jelementoDoc);
                }
            }
        }

        if (jelemento.getListaModelos() != null && jelemento.getListaModelos().getCodigo() != null) {
            List<JProcedimientoDocumento> jlistaDocs = getDocumentos(jelemento.getListaModelos().getCodigo());
            if (jlistaDocs != null) {
                for (JProcedimientoDocumento jelementoDoc : jlistaDocs) {
                    borrarJProcedimientoDocumento(jelementoDoc);
                }
            }
        }

        if (jelemento.getListaTasas() != null && !jelemento.getListaTasas().isEmpty()) {
            List<JProcedimientoTasa> jlistaTasas = getTasas(jelemento.getCodigo());
            if (jlistaTasas != null) {
                for (JProcedimientoTasa jtasa : jlistaTasas) {
                    entityManager.remove(jtasa);
                }
            }
        }

        entityManager.remove(jelemento);

    }

    private void borrarJProcedimientoDocumento(JProcedimientoDocumento jelementoDoc) {
        if (jelementoDoc.getTraducciones() != null) {
            for (JProcedimientoDocumentoTraduccion trad : jelementoDoc.getTraducciones()) {
                if (trad.getFichero() != null) {
                    this.ficheroExternoRepository.deleteFicheroExterno(trad.getFichero());
                }
            }
        }
        entityManager.remove(jelementoDoc);
    }

    @Override
    public void mergeCategoriasPDUProcWF(Long codigoWF, List<CategoriaPDUGridDTO> categorias) {
        StringBuilder sql = new StringBuilder("SELECT j FROM JProcedimientoCategoriaPDU j where j.procedimiento.codigo = :codigoProcWF ");
        Query query = entityManager.createQuery(sql.toString());
        query.setParameter("codigoProcWF", codigoWF);
        List<JProcedimientoCategoriaPDU> jlista = query.getResultList();

        List<JProcedimientoCategoriaPDU> borrar = new ArrayList<>();
        if (jlista != null && !jlista.isEmpty()) {
            for (JProcedimientoCategoriaPDU jelemento : jlista) {
                boolean encontrado = false;
                if (categorias != null) {
                    for (CategoriaPDUGridDTO elemento : categorias) {
                        if (elemento.getCodigo() != null && elemento.getCodigo().compareTo(jelemento.getCodigo().getCategoriaPDU()) == 0) {
                            encontrado = true;
                            break;
                        }
                    }
                }

                if (!encontrado) {
                    borrar.add(jelemento);
                }
            }
        }

        if (!borrar.isEmpty()) {
            for (JProcedimientoCategoriaPDU jelemento : borrar) {
                entityManager.remove(jelemento);
            }
            jlista.removeAll(borrar);
        }


        if (categorias != null && !categorias.isEmpty()) {
            JProcedimientoWorkflow jprocWF = entityManager.find(JProcedimientoWorkflow.class, codigoWF);
            for (CategoriaPDUGridDTO elemento : categorias) {
                boolean encontrado = false;
                if (!jlista.isEmpty()) {
                    for (JProcedimientoCategoriaPDU jelemento : jlista) {
                        if (elemento.getCodigo() != null && elemento.getCodigo().compareTo(jelemento.getCategoriaPDU().getCodigo()) == 0) {
                            jelemento.setOrden(elemento.getOrden());
                            entityManager.merge(jelemento);
                            encontrado = true;
                            break;
                        }
                    }
                }

                if (!encontrado) {
                    JProcedimientoCategoriaPDU nuevo = new JProcedimientoCategoriaPDU();
                    nuevo.setProcedimiento(jprocWF);
                    JCategoriaPDU jNormativa = entityManager.find(JCategoriaPDU.class, elemento.getCodigo());
                    nuevo.setCategoriaPDU(jNormativa);
                    JProcedimientoCategoriaPDUPK id = new JProcedimientoCategoriaPDUPK();
                    id.setCategoriaPDU(elemento.getCodigo());
                    id.setProcedimiento(codigoWF);
                    nuevo.setCodigo(id);
                    nuevo.setOrden(elemento.getOrden());
                    entityManager.persist(nuevo);
                }
            }
        }
    }

    @Override
    public void mergeNormativaProcWF(Long codigoWF, List<NormativaGridDTO> listaNuevos) {
        StringBuilder sql = new StringBuilder("SELECT j FROM JProcedimientoNormativa j where j.procedimiento.codigo = :codigoProcWF ");
        Query query = entityManager.createQuery(sql.toString());
        query.setParameter("codigoProcWF", codigoWF);
        List<JProcedimientoNormativa> jlista = query.getResultList();

        List<JProcedimientoNormativa> borrar = new ArrayList<>();
        if (jlista != null && !jlista.isEmpty()) {
            for (JProcedimientoNormativa jelemento : jlista) {
                boolean encontrado = false;
                if (listaNuevos != null) {
                    for (NormativaGridDTO elemento : listaNuevos) {
                        if (elemento.getCodigo() != null && elemento.getCodigo().compareTo(jelemento.getNormativa().getCodigo()) == 0) {
                            encontrado = true;
                            break;
                        }
                    }
                }

                if (!encontrado) {
                    borrar.add(jelemento);
                }
            }
        }

        if (!borrar.isEmpty()) {
            for (JProcedimientoNormativa jelemento : borrar) {
                entityManager.remove(jelemento);
            }
            jlista.removeAll(borrar);
        }


        if (listaNuevos != null && !listaNuevos.isEmpty()) {
            JProcedimientoWorkflow jprocWF = entityManager.find(JProcedimientoWorkflow.class, codigoWF);
            for (NormativaGridDTO elemento : listaNuevos) {
                boolean encontrado = false;
                if (!jlista.isEmpty()) {
                    for (JProcedimientoNormativa jelemento : jlista) {
                        if (elemento.getCodigo() != null && elemento.getCodigo().compareTo(jelemento.getNormativa().getCodigo()) == 0) {
                            jelemento.setOrden(elemento.getOrden());
                            entityManager.merge(jelemento);
                            encontrado = true;
                            break;
                        }
                    }
                }

                if (!encontrado) {
                    JProcedimientoNormativa nuevo = new JProcedimientoNormativa();
                    nuevo.setProcedimiento(jprocWF);
                    JNormativa jNormativa = entityManager.find(JNormativa.class, elemento.getCodigo());
                    nuevo.setNormativa(jNormativa);
                    JProcedimientoNormativaPK id = new JProcedimientoNormativaPK();
                    id.setNormativa(elemento.getCodigo());
                    id.setProcedimiento(codigoWF);
                    nuevo.setCodigo(id);
                    nuevo.setOrden(elemento.getOrden());
                    entityManager.persist(nuevo);
                }
            }
        }
    }


    /**
     * Obtiene el enlace telematico de un servicio..
     *
     * @param filtro
     */
    @Override
    public String getEnlaceTelematico(ProcedimientoFiltro filtro) {
        List<ProcedimientoBaseDTO> lista = this.findProcedimientosPagedByFiltroRest(filtro, true);
        ServicioDTO serv = null;
        ProcedimientoDTO proc = null;
        String res = "";
        if (lista != null && !lista.isEmpty()) {
            if (lista.get(0) instanceof ServicioDTO) {
                serv = (ServicioDTO) lista.get(0);
            }
        }

        if (serv != null) {
            res = montarUrl(serv, filtro.getIdioma());
        }

        return res;
    }

    private String montarUrl(ProcedimientoBaseDTO base, String lang) {
        TipoTramitacionDTO servTr = null;
        ServicioDTO serv;

        if (base instanceof ServicioDTO) {
            serv = (ServicioDTO) base;

            if (serv.isTramitElectronica()) {
                TipoTramitacionDTO tramitacionPlat = serv.getTipoTramitacion();
                TipoTramitacionDTO tramPlantilla = serv.getPlantillaSel();
                if (tramPlantilla != null) {
                    final String idTramite = tramPlantilla.getTramiteId();
                    final String numVersion = tramPlantilla.getTramiteVersion() == null ? "" : tramPlantilla.getTramiteVersion().toString();
                    final String parametros = tramPlantilla.getTramiteParametros() == null ? "" : tramitacionPlat.getTramiteParametros();
                    final String idTramiteRolsac = serv.getCodigo() == null ? "" : serv.getCodigo().toString();

                    final PlatTramitElectronicaDTO plataforma = tramPlantilla.getCodPlatTramitacion();
                    if (plataforma != null) {
                        String url = plataforma.getUrlAcceso().getTraduccion(lang);
                        url = url.replace("${idTramitePlataforma}", idTramite);
                        url = url.replace("${versionTramitePlatorma}", numVersion);
                        url = url.replace("${parametros}", parametros);
                        url = url.replace("${servicio}", String.valueOf(true));
                        url = url.replace("${idTramiteRolsac}", idTramiteRolsac);

                        return url;
                    } else {
                        return tramitacionPlat.getUrl().getTraduccion(lang);
                    }

                } else if (tramitacionPlat != null) {
                    final String idTramite = tramitacionPlat.getTramiteId();
                    final String numVersion = tramitacionPlat.getTramiteVersion() == null ? "" : tramitacionPlat.getTramiteVersion().toString();
                    final String parametros = tramitacionPlat.getTramiteParametros() == null ? "" : tramitacionPlat.getTramiteParametros();
                    final String idTramiteRolsac = serv.getCodigo() == null ? "" : serv.getCodigo().toString();

                    if (tramitacionPlat.getCodPlatTramitacion() != null) {
                        final PlatTramitElectronicaDTO plataforma = tramitacionPlat.getCodPlatTramitacion();
                        String url = plataforma.getUrlAcceso().getTraduccion(lang);

                        url = url.replace("${idTramitePlataforma}", idTramite);
                        url = url.replace("${versionTramitePlatorma}", numVersion);
                        url = url.replace("${parametros}", parametros);
                        url = url.replace("${servicio}", String.valueOf(false));
                        url = url.replace("${idTramiteRolsac}", idTramiteRolsac);

                        return url;
                    } else {
                        return tramitacionPlat.getUrl().getTraduccion(lang);
                    }
                }
            }

        }

        return "";
    }

    @Override
    public void updateWF(JProcedimientoWorkflow jProcWF) {
        entityManager.merge(jProcWF);
    }

    private Query getQuery(boolean isTotal, ProcedimientoFiltro filtro) {
        return getQuery(isTotal, filtro, false);
    }

    private Query getQuery(boolean isTotal, ProcedimientoFiltro filtro, boolean isRest) {

        StringBuilder sql;
        boolean ambosWf = false;
        if (isTotal) {
            String joinWf;
            String joinWf2;
            String whereExtra = "";
            if (filtro.getEstadoWF() != null) {
                switch (filtro.getEstadoWF()) {
                    case "D":
                        joinWf = " INNER JOIN j.procedimientoWF WF WITH wf.workflow = " + TypeProcedimientoWorkflow.DEFINITIVO.getValor();
                        joinWf2 = " LEFT OUTER JOIN j.procedimientoWF WF2 ON wf2.workflow = " + TypeProcedimientoWorkflow.MODIFICACION.getValor();
                        break;
                    case "M":
                        joinWf = " LEFT OUTER JOIN j.procedimientoWF WF ON wf.workflow = " + TypeProcedimientoWorkflow.DEFINITIVO.getValor();
                        joinWf2 = " INNER JOIN j.procedimientoWF WF2 WITH wf2.workflow = " + TypeProcedimientoWorkflow.MODIFICACION.getValor();
                        break;
                    case "A":
                        joinWf = " INNER JOIN j.procedimientoWF WF WITH wf.workflow = " + TypeProcedimientoWorkflow.DEFINITIVO.getValor();
                        joinWf2 = " INNER JOIN j.procedimientoWF WF2 WITH wf2.workflow = " + TypeProcedimientoWorkflow.MODIFICACION.getValor();
                        break;
                    case "T":
                        joinWf = " LEFT OUTER JOIN j.procedimientoWF WF ON wf.workflow = " + TypeProcedimientoWorkflow.DEFINITIVO.getValor();
                        joinWf2 = " LEFT OUTER JOIN j.procedimientoWF WF2 ON wf2.workflow = " + TypeProcedimientoWorkflow.MODIFICACION.getValor();
                        break;
                    default:
                        joinWf = " LEFT OUTER JOIN j.procedimientoWF WF ON wf.workflow = " + TypeProcedimientoWorkflow.DEFINITIVO.getValor();
                        joinWf2 = " LEFT OUTER JOIN j.procedimientoWF WF2 ON wf2.workflow = " + TypeProcedimientoWorkflow.MODIFICACION.getValor();
                        break;
                }
            } else {
                joinWf = " LEFT OUTER JOIN j.procedimientoWF WF ON wf.workflow = " + TypeProcedimientoWorkflow.DEFINITIVO.getValor();
                joinWf2 = " LEFT OUTER JOIN j.procedimientoWF WF2 ON wf2.workflow = " + TypeProcedimientoWorkflow.MODIFICACION.getValor();
            }

            sql = new StringBuilder("SELECT count(j) FROM JProcedimiento j ");
            sql.append(joinWf).append(joinWf2);
            sql.append(" LEFT OUTER JOIN WF.traducciones t ON t.idioma=:idioma LEFT OUTER JOIN WF2.traducciones t2 ON t2.idioma=:idioma LEFT OUTER JOIN WF.tipoProcedimiento TIPPRO1 LEFT OUTER JOIN TIPPRO1.descripcion tipoPro1 on tipoPro1.idioma =:idioma LEFT OUTER JOIN WF2.tipoProcedimiento TIPPRO2 LEFT OUTER JOIN TIPPRO2.descripcion tipoPro2 on tipoPro2.idioma =:idioma where 1 = 1 ");
            sql.append(whereExtra);
            ambosWf = true;
        } else if (isRest) {
            if (filtro.getEstadoWF() != null) {
                switch (filtro.getEstadoWF()) {
                    case "D":
                        sql = new StringBuilder("SELECT wf FROM JProcedimiento j INNER JOIN j.procedimientoWF WF WITH wf.workflow = " + TypeProcedimientoWorkflow.DEFINITIVO.getValor() + " LEFT OUTER JOIN WF.traducciones t ON t.idioma=:idioma LEFT OUTER JOIN WF.tipoProcedimiento TIPPRO1 LEFT OUTER JOIN TIPPRO1.descripcion tipoPro1 on tipoPro1.idioma =:idioma where 1 = 1 ");
                        break;
                    case "M":
                        sql = new StringBuilder("SELECT  wf FROM JProcedimiento j INNER JOIN j.procedimientoWF WF WITH wf.workflow = " + TypeProcedimientoWorkflow.MODIFICACION.getValor() + " LEFT OUTER JOIN WF.traducciones t ON t.idioma=:idioma  LEFT OUTER JOIN WF.tipoProcedimiento TIPPRO1 LEFT OUTER JOIN TIPPRO1.descripcion tipoPro1 on tipoPro1.idioma =:idioma where 1 = 1 ");
                        break;
                    case "A":
                        sql = new StringBuilder("SELECT  wf FROM JProcedimiento j INNER JOIN j.procedimientoWF WF WITH wf.workflow = " + TypeProcedimientoWorkflow.DEFINITIVO.getValor() + " INNER JOIN j.procedimientoWF WF2 WITH wf2.workflow = " + TypeProcedimientoWorkflow.MODIFICACION.getValor() + " LEFT OUTER JOIN WF.traducciones t ON t.idioma=:idioma LEFT OUTER JOIN WF.tipoProcedimiento TIPPRO1 LEFT OUTER JOIN TIPPRO1.descripcion tipoPro1 on tipoPro1.idioma=:idioma where 1 = 1 ");
                        break;
                    case "T":
                        sql = new StringBuilder("SELECT j, wf, wf2 FROM JProcedimiento j LEFT JOIN j.procedimientoWF WF WITH wf.workflow = " + TypeProcedimientoWorkflow.DEFINITIVO.getValor() + " LEFT JOIN j.procedimientoWF WF2 WITH wf2.workflow = " + TypeProcedimientoWorkflow.MODIFICACION.getValor() + " LEFT OUTER JOIN WF.traducciones t ON t.idioma=:idioma LEFT OUTER JOIN WF2.traducciones t2 ON t2.idioma=:idioma LEFT OUTER JOIN WF.tipoProcedimiento TIPPRO1 LEFT OUTER JOIN TIPPRO1.descripcion tipoPro1 on tipoPro1.idioma=:idioma LEFT OUTER JOIN WF2.tipoProcedimiento TIPPRO2 LEFT OUTER JOIN TIPPRO2.descripcion tipoPro2 on tipoPro2.idioma =:idioma where 1 = 1 ");
                        ambosWf = true;
                        break;
                    default:
                        sql = new StringBuilder("SELECT j, wf, wf2 FROM JProcedimiento j LEFT JOIN j.procedimientoWF WF WITH wf.workflow = " + TypeProcedimientoWorkflow.DEFINITIVO.getValor() + " LEFT JOIN j.procedimientoWF WF2 WITH wf2.workflow = " + TypeProcedimientoWorkflow.MODIFICACION.getValor() + " LEFT OUTER JOIN WF.traducciones t ON t.idioma=:idioma LEFT OUTER JOIN WF2.traducciones t2 ON t2.idioma=:idioma LEFT OUTER JOIN WF.tipoProcedimiento TIPPRO1 LEFT OUTER JOIN TIPPRO1.descripcion tipoPro1 on tipoPro1.idioma=:idioma LEFT OUTER JOIN WF2.tipoProcedimiento TIPPRO2 LEFT OUTER JOIN TIPPRO2.descripcion tipoPro2 on tipoPro2.idioma =:idioma where 1 = 1 ");
                        ambosWf = true;
                        break;
                }
            } else {
                sql = new StringBuilder("SELECT j, wf, wf2 FROM JProcedimiento j LEFT JOIN j.procedimientoWF WF WITH wf.workflow = " + TypeProcedimientoWorkflow.DEFINITIVO.getValor() + " LEFT JOIN j.procedimientoWF WF2 WITH wf2.workflow = " + TypeProcedimientoWorkflow.MODIFICACION.getValor() + " LEFT OUTER JOIN WF.traducciones t ON t.idioma=:idioma LEFT OUTER JOIN WF2.traducciones t2 ON t2.idioma=:idioma LEFT OUTER JOIN WF.tipoProcedimiento TIPPRO1 LEFT OUTER JOIN TIPPRO1.descripcion tipoPro1 on tipoPro1.idioma=:idioma LEFT OUTER JOIN WF2.tipoProcedimiento TIPPRO2 LEFT OUTER JOIN TIPPRO2.descripcion tipoPro2 on tipoPro2.idioma =:idioma where 1 = 1 ");
                ambosWf = true;
            }
        } else {
            sql = new StringBuilder("SELECT j.codigo, wf.codigo, wf2.codigo, wf.estado || '' || wf2.estado, j.tipo , j.codigoSIA, j.estadoSIA , j.siaFecha, t.nombre, t2.nombre, tipoPro1.descripcion, tipoPro2.descripcion, j.fechaActualizacion, wf.comun, wf2.comun, (select tram.codigo || '#' || to_char(tram.fechaPublicacion, 'DD/MM/YYYY HH24:MI') || '#' || to_char(tram.fechaCierre, 'DD/MM/YYYY HH24:MI') FROM JProcedimientoTramite tram where wf.codigo = tram.procedimiento.codigo and tram.fase = 1 and rownum = 1), wf.fechaPublicacion, wf.fechaCaducidad, j.mensajesPendienteGestor, j.mensajesPendienteSupervisor, uaInsTrad1.nombre, uaInsTrad2.nombre FROM JProcedimiento j LEFT OUTER JOIN j.procedimientoWF WF ON wf.workflow = " + TypeProcedimientoWorkflow.DEFINITIVO.getValor() + " LEFT OUTER JOIN j.procedimientoWF WF2 ON wf2.workflow = " + TypeProcedimientoWorkflow.MODIFICACION.getValor() + " LEFT OUTER JOIN WF.traducciones t ON t.idioma=:idioma LEFT OUTER JOIN WF2.traducciones t2 ON t2.idioma=:idioma LEFT OUTER JOIN WF.tipoProcedimiento TIPPRO1 LEFT OUTER JOIN TIPPRO1.descripcion tipoPro1 on tipoPro1.idioma =:idioma LEFT OUTER JOIN WF2.tipoProcedimiento TIPPRO2 LEFT OUTER JOIN TIPPRO2.descripcion tipoPro2 on tipoPro2.idioma =:idioma LEFT OUTER JOIN WF.uaInstructor uaIns1 LEFT OUTER JOIN uaIns1.traducciones uaInsTrad1 ON uaInsTrad1.idioma =:idioma LEFT OUTER JOIN WF2.uaInstructor uaIns2 LEFT OUTER JOIN uaIns2.traducciones uaInsTrad2 ON uaInsTrad2.idioma =:idioma where 1 = 1 ");
            ambosWf = true;
        }

        // Hacemos esto para que la consulta sÃ³lo devuelva procedimientos que tengan workflow asociado
        if (filtro.getEstadoWF() != null && filtro.getEstadoWF().equals("T")) {
            sql.append(" AND (wf is not null or wf2 is not null) ");
        }


        if (filtro.isRellenoTexto() && ambosWf) {
            sql.append(" and ( LOWER(cast(j.codigo as string)) like :filtro " + " OR LOWER(t.nombre) LIKE :filtro  OR LOWER(t2.nombre) LIKE :filtro " + " OR LOWER(wf.estado) LIKE :filtro OR LOWER(wf2.estado) LIKE :filtro    " + " OR LOWER(j.tipo) LIKE :filtro  OR LOWER(cast(j.codigoSIA as string)) LIKE :filtro " + " OR LOWER(cast(j.estadoSIA as string)) LIKE :filtro  )");
        } else if (filtro.isRellenoTexto()) {
            sql.append(" and ( LOWER(cast(j.codigo as string)) like :filtro " + " OR LOWER(t.nombre) LIKE :filtro " + " OR LOWER(wf.estado) LIKE :filtro " + " OR LOWER(j.tipo) LIKE :filtro  OR LOWER(cast(j.codigoSIA as string)) LIKE :filtro " + " OR LOWER(cast(j.estadoSIA as string)) LIKE :filtro )");
        }

        if (filtro.isRellenoFormaInicio() && ambosWf) {
            sql.append(" AND ( WF.formaInicio.codigo = :formaInicio or  WF2.formaInicio.codigo = :formaInicio) ");
        } else if (filtro.isRellenoFormaInicio()) {
            sql.append(" AND ( WF.formaInicio.codigo = :formaInicio) ");
        }

        if (filtro.isRellenoEntidad() && ambosWf) {
            sql.append(" AND (WF.uaInstructor.codigo in (SELECT u FROM JUnidadAdministrativa u WHERE u.entidad.codigo = :idEntidad) OR WF2.uaInstructor.codigo in (SELECT u2 FROM JUnidadAdministrativa u2 WHERE u2.entidad.codigo = :idEntidad)) ");
        } else if (filtro.isRellenoEntidad()) {
            sql.append(" AND (WF.uaInstructor.codigo in (SELECT u FROM JUnidadAdministrativa u WHERE u.entidad.codigo = :idEntidad)) ");
        }

        if (filtro.isRellenoPublicoObjetivo() && ambosWf) {
            sql.append(" AND EXISTS ( SELECT 1 FROM JProcedimientoPublicoObjectivo procPub WHERE (procPub.codigo.procedimiento = WF.codigo OR procPub.codigo.procedimiento = WF2.codigo) AND procPub.codigo.tipoPublicoObjetivo = :tipoPublicoObjetivo ) ");
        } else if (filtro.isRellenoPublicoObjetivo()) {
            sql.append(" AND EXISTS ( SELECT 1 FROM JProcedimientoPublicoObjectivo procPub WHERE (procPub.codigo.procedimiento = WF.codigo) AND procPub.codigo.tipoPublicoObjetivo = :tipoPublicoObjetivo ) ");
        }

        if (filtro.isRellenoTipo()) {
            sql.append(" AND j.tipo = :tipo ");
        }

        if (filtro.isRellenoSiaFecha()) {
            sql.append(" AND j.siaFecha >= :siaFecha ");
            sql.append(" AND j.siaFecha < :siaFechaFin ");
        }
        if (filtro.isRellenoInicioFechaSIA()) {
            sql.append(" AND j.siaFecha >= :inicioFechaSIA ");
        }
        if (filtro.isRellenoFinFechaSIA()) {
            sql.append(" AND j.siaFecha <= :finFechaSIA ");
        }
        if (filtro.isRellenoFechaPublicacionDesde() && ambosWf) {
            sql.append(" AND (WF.fechaPublicacion >= :fechaPublicacionDesde or WF2.fechaPublicacion >= :fechaPublicacionDesde) ");
        } else if (filtro.isRellenoFechaPublicacionDesde()) {
            sql.append(" AND (WF.fechaPublicacion >= :fechaPublicacionDesde) ");
        }

        if (filtro.isRellenoFechaPublicacionHasta() && ambosWf) {
            sql.append(" AND (WF.fechaPublicacion <= :fechaPublicacionHasta or WF2.fechaPublicacion <= :fechaPublicacionHasta) ");
        } else if (filtro.isRellenoFechaPublicacionHasta()) {
            sql.append(" AND (WF.fechaPublicacion <= :fechaPublicacionHasta) ");
        }

        if (filtro.isRellenoInicioFechaCaducidad() && ambosWf) {
            sql.append(" AND (WF.fechaCaducidad >= :inicioFechaCaducidad or WF2.fechaCaducidad >= :inicioFechaCaducidad) ");
        } else if (filtro.isRellenoInicioFechaCaducidad()) {
            sql.append(" AND (WF.fechaCaducidad >= :inicioFechaCaducidad) ");
        }
        if (filtro.isRellenoFinFechaCaducidad() && ambosWf) {
            sql.append(" AND (WF.fechaCaducidad <= :finFechaCaducidad or WF2.fechaCaducidad <= :finFechaCaducidad) ");
        } else if (filtro.isRellenoFinFechaCaducidad()) {
            sql.append(" AND (WF.fechaCaducidad <= :finFechaCaducidad) ");
        }
        boolean rellenoFechaCierreDesde = filtro.isRellenoFechaCierreTramiteDesde();
        boolean rellenoFechaCierreHasta = filtro.isRellenoFechaCierreTramiteHasta();

        if (rellenoFechaCierreDesde && rellenoFechaCierreHasta) {
            if (ambosWf) {
                sql.append(" AND (EXISTS (SELECT 1 FROM JProcedimientoTramite tram WHERE tram.procedimiento.codigo = WF.codigo AND tram.fechaCierre >= :fechaCierreTramiteDesde AND tram.fechaCierre <= :fechaCierreTramiteHasta) " +
                        "OR EXISTS (SELECT 1 FROM JProcedimientoTramite tram2 WHERE tram2.procedimiento.codigo = WF2.codigo AND tram2.fechaCierre >= :fechaCierreTramiteDesde AND tram2.fechaCierre <= :fechaCierreTramiteHasta)) ");
            } else {
                sql.append(" AND (EXISTS (SELECT 1 FROM JProcedimientoTramite tram WHERE tram.procedimiento.codigo = WF.codigo  AND tram.fechaCierre >= :fechaCierreTramiteDesde AND tram.fechaCierre <= :fechaCierreTramiteHasta)) ");
            }
        } else {

            if (rellenoFechaCierreDesde) {
                if (ambosWf) {
                    sql.append(" AND (EXISTS (SELECT 1 FROM JProcedimientoTramite tram WHERE tram.procedimiento.codigo = WF.codigo AND tram.fechaCierre >= :fechaCierreTramiteDesde) " +
                            "OR EXISTS (SELECT 1 FROM JProcedimientoTramite tram2 WHERE tram2.procedimiento.codigo = WF2.codigo AND tram2.fechaCierre >= :fechaCierreTramiteDesde)) ");
                } else {
                    sql.append(" AND (EXISTS (SELECT 1 FROM JProcedimientoTramite tram WHERE tram.procedimiento.codigo = WF.codigo  AND tram.fechaCierre >= :fechaCierreTramiteDesde)) ");
                }
            }
            if (rellenoFechaCierreHasta) {
                if (ambosWf) {
                    sql.append(" AND (EXISTS (SELECT 1 FROM JProcedimientoTramite tram WHERE tram.procedimiento.codigo = WF.codigo  AND tram.fechaCierre <= :fechaCierreTramiteHasta) " +
                            "OR EXISTS (SELECT 1 FROM JProcedimientoTramite tram2 WHERE tram2.procedimiento.codigo = WF2.codigo  AND tram2.fechaCierre <= :fechaCierreTramiteHasta)) ");
                } else {
                    sql.append(" AND (EXISTS (SELECT 1 FROM JProcedimientoTramite tram WHERE tram.procedimiento.codigo = WF.codigo  AND tram.fechaCierre <= :fechaCierreTramiteHasta)) ");
                }
            }
        }

        if (filtro.isRellenoVisibleSEDE()) {
            if ("S".equalsIgnoreCase(filtro.getVisibleSEDE())) {
                String texto = " AND ( WF.estado LIKE '" + TypeProcedimientoEstado.PUBLICADO.toString() + "'  AND  (WF.fechaPublicacion < current_date OR WF.fechaPublicacion IS NULL) AND (WF.fechaCaducidad > current_date OR WF.fechaCaducidad IS NULL)   ) ";
                sql.append(texto);
            } else {
                sql.append(" AND (WF IS NULL OR WF.estado NOT LIKE '" + TypeProcedimientoEstado.PUBLICADO.toString() + "' OR (WF.fechaCaducidad IS NOT NULL AND WF.fechaCaducidad < SYSDATE ) OR (WF.fechaPublicacion IS NOT NULL AND WF.fechaPublicacion > SYSDATE )  ) ");
            }
        }

        if (filtro.isRellenoTipoProcedimiento() && ambosWf) {
            sql.append(" AND (WF.tipoProcedimiento.codigo = :tipoProcedimiento or WF2.tipoProcedimiento.codigo = :tipoProcedimiento) ");
        } else if (filtro.isRellenoTipoProcedimiento()) {
            sql.append(" AND (WF.tipoProcedimiento.codigo = :tipoProcedimiento) ");
        }

        if (filtro.isRellenoCodigoTipoProcedimiento() && ambosWf) {
            sql.append(" AND (WF.tipoProcedimiento.codigo = :codigoTipoProcedimiento OR WF2.tipoProcedimiento.codigo = :codigoTipoProcedimiento) ");
        } else if (filtro.isRellenoCodigoTipoProcedimiento()) {
            sql.append(" AND WF.tipoProcedimiento.codigo = :codigoTipoProcedimiento ");
        }

        if (filtro.isRellenoNombreTipoProcedimiento() && ambosWf) {
            sql.append(" AND (EXISTS (SELECT 1 FROM JProcedimientoWorkflow wfTipo1 JOIN wfTipo1.tipoProcedimiento tipo1 JOIN tipo1.descripcion tipoTrad1 WHERE wfTipo1.codigo = WF.codigo AND tipoTrad1.idioma = :idioma AND LOWER(TRIM(tipoTrad1.descripcion)) LIKE :nombreTipoProcedimiento) OR EXISTS (SELECT 1 FROM JProcedimientoWorkflow wfTipo2 JOIN wfTipo2.tipoProcedimiento tipo2 JOIN tipo2.descripcion tipoTrad2 WHERE wfTipo2.codigo = WF2.codigo AND tipoTrad2.idioma = :idioma AND LOWER(TRIM(tipoTrad2.descripcion)) LIKE :nombreTipoProcedimiento)) ");
        } else if (filtro.isRellenoNombreTipoProcedimiento()) {
            sql.append(" AND EXISTS (SELECT 1 FROM JProcedimientoWorkflow wfTipo JOIN wfTipo.tipoProcedimiento tipo JOIN tipo.descripcion tipoTrad WHERE wfTipo.codigo = WF.codigo AND tipoTrad.idioma = :idioma AND LOWER(TRIM(tipoTrad.descripcion)) LIKE :nombreTipoProcedimiento) ");
        }

        if (filtro.isRellenoServicioResponsable() && ambosWf) {
            sql.append(" AND (EXISTS (SELECT 1 FROM JProcedimientoWorkflow wfSec JOIN wfSec.seccionResponsable sec JOIN sec.traducciones tradSec WHERE wfSec.codigo = WF.codigo AND tradSec.idioma = :idioma AND LOWER(TRIM(tradSec.descripcion)) LIKE :servicioResponsable) OR EXISTS (SELECT 1 FROM JProcedimientoWorkflow wfSec JOIN wfSec.seccionResponsable sec JOIN sec.traducciones tradSec WHERE wfSec.codigo = WF2.codigo AND tradSec.idioma = :idioma AND LOWER(TRIM(tradSec.descripcion)) LIKE :servicioResponsable)) ");
        } else if (filtro.isRellenoServicioResponsable()) {
            sql.append(" AND (EXISTS (SELECT 1 FROM JProcedimientoWorkflow wfSec JOIN wfSec.seccionResponsable sec JOIN sec.traducciones tradSec WHERE wfSec.codigo = WF.codigo AND tradSec.idioma = :idioma AND LOWER(TRIM(tradSec.descripcion)) LIKE :servicioResponsable)) ");
        }

        if (filtro.isRellenoCodigoSeccionResponsable() && ambosWf) {
            sql.append(" AND (")
                    .append(" EXISTS (SELECT 1 FROM JProcedimientoWorkflow wfResp1 ")
                    .append(" WHERE wfResp1.codigo = WF.codigo ")
                    .append(" AND wfResp1.seccionResponsable.codigo = :codigoSeccionResponsable) ")
                    .append(" OR EXISTS (SELECT 1 FROM JProcedimientoWorkflow wfResp2 ")
                    .append(" WHERE wfResp2.codigo = WF2.codigo ")
                    .append(" AND wfResp2.seccionResponsable.codigo = :codigoSeccionResponsable)")
                    .append(" ) ");
        } else if (filtro.isRellenoCodigoSeccionResponsable()) {
            sql.append(" AND EXISTS (SELECT 1 FROM JProcedimientoWorkflow wfResp ")
                    .append(" WHERE wfResp.codigo = WF.codigo ")
                    .append(" AND wfResp.seccionResponsable.codigo = :codigoSeccionResponsable) ");
        }


        if ((filtro.isRellenoUaInstructorCodigo() || filtro.isRellenoCodigoUAInstructora()) && ambosWf) {
            sql.append(" AND (WF.uaInstructor.codigo = :uaInstructorCodigo OR WF2.uaInstructor.codigo = :uaInstructorCodigo) ");
        } else if (filtro.isRellenoUaInstructorCodigo() || filtro.isRellenoCodigoUAInstructora()) {
            sql.append(" AND WF.uaInstructor.codigo = :uaInstructorCodigo ");
        }

        if (filtro.isRellenoNombreUAInstructora() && ambosWf) {
            sql.append(" AND (EXISTS (SELECT 1 FROM JProcedimientoWorkflow wfIns1 JOIN wfIns1.uaInstructor ui1 JOIN ui1.traducciones uiTrad1 WHERE wfIns1.codigo = WF.codigo AND uiTrad1.idioma = :idioma AND LOWER(TRIM(uiTrad1.nombre)) LIKE :nombreUAInstructora) OR EXISTS (SELECT 1 FROM JProcedimientoWorkflow wfIns2 JOIN wfIns2.uaInstructor ui2 JOIN ui2.traducciones uiTrad2 WHERE wfIns2.codigo = WF2.codigo AND uiTrad2.idioma = :idioma AND LOWER(TRIM(uiTrad2.nombre)) LIKE :nombreUAInstructora)) ");
        } else if (filtro.isRellenoNombreUAInstructora()) {
            sql.append(" AND EXISTS (SELECT 1 FROM JProcedimientoWorkflow wfIns JOIN wfIns.uaInstructor ui JOIN ui.traducciones uiTrad WHERE wfIns.codigo = WF.codigo AND uiTrad.idioma = :idioma AND LOWER(TRIM(uiTrad.nombre)) LIKE :nombreUAInstructora) ");
        }

        if (filtro.isRellenoCodigoUACompetente() && ambosWf) {
            sql.append(" AND (WF.uaCompetente.codigo = :codigoUACompetente OR WF2.uaCompetente.codigo = :codigoUACompetente) ");
        } else if (filtro.isRellenoCodigoUACompetente()) {
            sql.append(" AND WF.uaCompetente.codigo = :codigoUACompetente ");
        }

        if (filtro.isRellenoNombreUACompetente() && ambosWf) {
            sql.append(" AND (EXISTS (SELECT 1 FROM JProcedimientoWorkflow wfComp1 JOIN wfComp1.uaCompetente uc1 JOIN uc1.traducciones ucTrad1 WHERE wfComp1.codigo = WF.codigo AND ucTrad1.idioma = :idioma AND LOWER(TRIM(ucTrad1.nombre)) LIKE :nombreUACompetente) OR EXISTS (SELECT 1 FROM JProcedimientoWorkflow wfComp2 JOIN wfComp2.uaCompetente uc2 JOIN uc2.traducciones ucTrad2 WHERE wfComp2.codigo = WF2.codigo AND ucTrad2.idioma = :idioma AND LOWER(TRIM(ucTrad2.nombre)) LIKE :nombreUACompetente)) ");
        } else if (filtro.isRellenoNombreUACompetente()) {
            sql.append(" AND EXISTS (SELECT 1 FROM JProcedimientoWorkflow wfComp JOIN wfComp.uaCompetente uc JOIN uc.traducciones ucTrad WHERE wfComp.codigo = WF.codigo AND ucTrad.idioma = :idioma AND LOWER(TRIM(ucTrad.nombre)) LIKE :nombreUACompetente) ");
        }

        if (filtro.isRellenoSilencioAdministrativo() && ambosWf) {
            sql.append(" AND (WF.silencioAdministrativo.codigo = :tipoSilencio or WF2.silencioAdministrativo.codigo = :tipoSilencio) ");
        } else if (filtro.isRellenoSilencioAdministrativo()) {
            sql.append(" AND (WF.silencioAdministrativo.codigo = :tipoSilencio) ");
        }


        // Procedimientos
        if (filtro.isRellenoUasInstructor()) {
            sql.append(" AND (WF.uaInstructor.codigo IN (:idUAsInstructor) OR WF2.uaInstructor.codigo IN (:idUAsInstructor)) ");
        } else if (filtro.isRellenoUaInstructorOComun()) {
            sql.append(" AND (WF.uaInstructor.codigo IN :idUAInstructorOComun OR WF2.uaInstructor.codigo IN :idUAInstructorOComun OR WF.comun = 1 OR WF2.comun = 1) ");
        } else if (filtro.isRellenoUaInstructor()) {
            sql.append(" AND (WF.uaInstructor.codigo = :idUAInstructor OR WF2.uaInstructor.codigo = :idUAInstructor)");

        }

        if (filtro.isRellenoIdUA()) {
            sql.append(" AND (WF.uaInstructor.codigo = :idUA OR WF2.uaInstructor.codigo = :idUA ) ");
        }
        if (filtro.isRellenoIdUAs()) {
            sql.append(" AND (WF.uaInstructor.codigo IN (:idUAs) OR WF2.uaInstructor.codigo IN (:idUAs) ) ");
        }

        if (filtro.isRellenoNormativas()) {
            if (ambosWf) {
                sql.append(" AND EXISTS ( SELECT 1 FROM JProcedimientoNormativa procNorm WHERE (procNorm.codigo.procedimiento = WF.codigo OR procNorm.codigo.procedimiento = WF2.codigo) AND procNorm.codigo.normativa IN (:normativas) ) ");
            } else {
                sql.append(" AND EXISTS ( SELECT 1 FROM JProcedimientoNormativa procNorm WHERE (procNorm.codigo.procedimiento = WF.codigo) AND procNorm.codigo.normativa IN (:normativas) ) ");
            }
        }
        if (filtro.isRellenoPublicoObjetivos()) {
            if (ambosWf) {
                sql.append(" AND EXISTS ( SELECT 1 FROM JProcedimientoPublicoObjectivo procPub WHERE (procPub.codigo.procedimiento = WF.codigo OR procPub.codigo.procedimiento = WF2.codigo) AND procPub.codigo.tipoPublicoObjetivo IN (:publicoObjetivos) ) ");
            } else {
                sql.append(" AND EXISTS ( SELECT 1 FROM JProcedimientoPublicoObjectivo procPub WHERE (procPub.codigo.procedimiento = WF.codigo) AND procPub.codigo.tipoPublicoObjetivo IN (:publicoObjetivos) ) ");
            }
        }
        if (filtro.isRellenoMaterias()) {
            if (ambosWf) {
                sql.append(" AND EXISTS ( SELECT 1 FROM JProcedimientoTema procTema2 WHERE (procTema2.codigo.procedimiento = WF.codigo OR procTema2.codigo.procedimiento = WF2.codigo) AND procTema2.tema.tipoMateriaSIA.codigo IN (:materias) ) ");
            } else {
                sql.append(" AND EXISTS ( SELECT 1 FROM JProcedimientoTema procTema2 WHERE (procTema2.codigo.procedimiento = WF.codigo) AND procTema2.codigo.tipoMateriaSIA.codigo IN (:materias) ) ");
            }
        }
        if (filtro.isRellenoTemas()) {
            if (ambosWf) {
                sql.append(" AND EXISTS (SELECT 1 FROM JProcedimientoTema procTema WHERE (procTema.codigo.procedimiento = WF.codigo OR procTema.codigo.procedimiento = WF2.codigo) AND procTema.codigo.tema IN (:temas)) ");
            } else {
                sql.append(" AND EXISTS (SELECT 1 FROM JProcedimientoTema procTema WHERE (procTema.codigo.procedimiento = WF.codigo) AND procTema.codigo.tema IN (:temas)) ");
            }
        }

        if (filtro.isRellenoCodigoMateria()) {
            if (ambosWf) {
                sql.append(" AND EXISTS (SELECT 1 FROM JProcedimientoTema procTema2 WHERE (procTema2.codigo.procedimiento = WF.codigo OR procTema2.codigo.procedimiento = WF2.codigo) AND procTema2.tema.tipoMateriaSIA.codigo = :codigoMateria ) ");
            } else {
                sql.append(" AND EXISTS (SELECT 1 FROM JProcedimientoTema procTema2 WHERE (procTema2.codigo.procedimiento = WF.codigo) AND procTema2.tema.tipoMateriaSIA.codigo = :codigoMateria ) ");
            }
        }


        if (filtro.isRellenoMensajesPendientes()) {
            if (filtro.getMensajesPendiente().equals("PE")) {
                sql.append(" AND (j.mensajesPendienteGestor = true or j.mensajesPendienteSupervisor = true ) ");
            } else if (filtro.getMensajesPendiente().equals("PG")) {
                sql.append(" AND j.mensajesPendienteGestor = true ");
            } else if (filtro.getMensajesPendiente().equals("PS")) {
                sql.append(" AND j.mensajesPendienteSupervisor = true ");
            } else if (filtro.getMensajesPendiente().equals("NO")) {
                sql.append(" AND j.mensajesPendienteGestor = false AND j.mensajesPendienteSupervisor = false ");
            }
        }
        if (filtro.isRellenoVolcadoSIA()) {
            switch (filtro.getVolcadoSIA()) {
                case "A":
                    sql.append(" AND j.estadoSIA='A'");
                    break;
                case "B":
                    sql.append(" AND j.estadoSIA='B'");
                    break;
                case "N":
                    sql.append(" AND j.estadoSIA is null");
                    break;
                default:
                    break;
            }
        }
        if (filtro.isRellenoCodigo()) {
            sql.append(" AND j.codigo = :codigo ");
        }
        if (filtro.isRellenoCodigoProc()) {
            sql.append(" AND j.codigo = :codigoProc ");
        } else if (filtro.isRellenoCodigoProcBusqueda()) {
            sql.append(" AND cast(j.codigo as string) LIKE :codigoProcBusqueda ");
        }
        if (filtro.isRellenoCodigosProc()) {
            sql.append(" AND j.codigo IN (:codigosProc) ");
        }
        if (filtro.isRellenoCodigoWF() && ambosWf) {
            sql.append(" AND ( WF.codigo = :codigoWF OR WF2.codigo = :codigoWF) ");
        } else if (filtro.isRellenoCodigoWF()) {
            sql.append(" AND WF.codigo = :codigoWF");
        }
        if (filtro.isRellenoCodigoTramite()) {
            if (ambosWf) {
                sql.append(" AND EXISTS (SELECT j FROM JProcedimientoTramite j where (j.procedimiento.codigo = WF.codigo OR j.procedimiento.codigo = WF2.codigo  ) AND j.codigoTramite = :codigoTramite ) ");
            } else {
                sql.append(" AND EXISTS (SELECT j FROM JProcedimientoTramite j where (j.procedimiento.codigo = WF.codigo) AND j.codigoTramite = :codigoTramite ) ");
            }
        }
        if (filtro.isRellenoCodigoTramiteWf()) {
            if (ambosWf) {
                sql.append(" AND EXISTS (SELECT j FROM JProcedimientoTramite j where (j.procedimiento.codigo = WF.codigo OR j.procedimiento.codigo = WF2.codigo  ) AND j.codigo = :codigoTramiteWf ) ");
            } else {
                sql.append(" AND EXISTS (SELECT j FROM JProcedimientoTramite j where (j.procedimiento.codigo = WF.codigo) AND j.codigo = :codigoTramiteWf ) ");
            }
        }
        if (filtro.isRellenoCodigoSIA()) {
            sql.append(" AND j.codigoSIA LIKE :codigoSIA ");
        }
        if (filtro.isRellenoEstadoSIA()) {
            if ("N".equals(filtro.getEstadoSIA())) {
                sql.append(" AND j.estadoSIA IS NULL ");
            } else {
                sql.append(" AND j.estadoSIA = :estadoSIA ");
            }
        }

        if (filtro.isRellenoCodigoUaDir3()) {
            if (ambosWf) {
                sql.append(" AND (WF.uaInstructor IN (select ua.codigo from JUnidadAdministrativa ua where ua.codigoDIR3 LIKE :codigoUaDir3) or WF2.uaInstructor IN (select ua.codigo from JUnidadAdministrativa ua where ua.codigoDIR3 LIKE :codigoUaDir3)) ");
            } else {
                sql.append(" AND (WF.uaInstructor IN (select ua.codigo from JUnidadAdministrativa ua where ua.codigoDIR3 LIKE :codigoUaDir3)) ");
            }
        }
        if (filtro.isRellenoEstado()) {
            if (ambosWf) {
                if (TypeProcedimientoEstado.PUBLICADO_MODIFICACION.toString().equals(filtro.getEstado())) {
                    sql.append(" AND (wf.estado = 'P' AND wf2.estado = 'M') ");
                } else if (TypeProcedimientoEstado.PUBLICADO_PENDIENTE_PUBLICAR.toString().equals(filtro.getEstado())) {
                    sql.append(" AND (wf.estado = 'P' AND wf2.estado = 'PV') ");
                } else {
                    sql.append(" AND (wf.estado = :estado OR wf2.estado = :estado) ");
                }
            } else {
                sql.append(" AND ( wf.estado = :estado) ");
            }
        }
        if (filtro.isRellenoEstados()) {
            if (ambosWf) {
                sql.append(" AND ( wf.estado IN (:estados) OR wf2.estado in (:estados)) ");
            } else {
                sql.append(" AND ( wf.estado IN (:estados)) ");
            }
        }
        if (filtro.isRellenoFinVia()) {
            if (ambosWf) {
                sql.append(" AND (wf.tipoVia.codigo = :finVia or wf2.tipoVia.codigo = :finVia) ");
            } else {
                sql.append(" AND (wf.tipoVia.codigo = :finVia) ");
            }
        }

        if (filtro.isRellenoTramiteVigente()) {
            //ROLSAC1
            //t.fase = 1 AND (t.dataInici > current_date OR t.dataInici IS NULL) AND (t.dataTancament < current_date OR t.dataTancament IS NULL)
            if (filtro.getEsProcedimiento()) {
                if ("S".equals(filtro.getTramiteVigente())) {
                    if (ambosWf) {
                        sql.append(" AND EXISTS (SELECT t FROM JProcedimientoTramite t where t.fase = 1 and (t.procedimiento.codigo = WF.codigo OR t.procedimiento.codigo = WF2.codigo  ) AND (t.fechaInicio < current_date OR t.fechaInicio IS NULL) AND (t.fechaCierre > current_date OR t.fechaCierre IS NULL) )");
                    } else {
                        sql.append(" AND EXISTS (SELECT t FROM JProcedimientoTramite t where t.fase = 1 and (t.procedimiento.codigo = WF.codigo) AND (t.fechaInicio < current_date OR t.fechaInicio IS NULL) AND (t.fechaCierre > current_date OR t.fechaCierre IS NULL) )");
                    }
                } else {
                    if (ambosWf) {
                        sql.append(" AND (EXISTS (SELECT t FROM JProcedimientoTramite t where (t.fase = 1 and ((t.procedimiento.codigo = WF.codigo OR t.procedimiento.codigo = WF2.codigo  ) AND (t.fechaInicio > current_date OR t.fechaCierre < current_date)))) OR WF.codigo NOT IN (SELECT t.procedimiento.codigo FROM JProcedimientoTramite t) OR WF2.codigo NOT IN (SELECT t.procedimiento.codigo FROM JProcedimientoTramite t)) ");
                    } else {
                        sql.append(" AND (EXISTS (SELECT t FROM JProcedimientoTramite t where (t.fase = 1 and ((t.procedimiento.codigo = WF.codigo) AND (t.fechaInicio > current_date OR t.fechaCierre < current_date)))) OR WF.codigo NOT IN (SELECT t.procedimiento.codigo FROM JProcedimientoTramite t)) ");
                    }
                }
            } else {
                if ("S".equals(filtro.getTramiteVigente())) {
                    if (ambosWf) {
                        sql.append(" AND ((WF.fechaPublicacion < current_date OR WF.fechaPublicacion IS NULL) OR (WF2.fechaPublicacion < current_date OR WF2.fechaPublicacion IS NULL)) AND ((WF.fechaCaducidad > current_date OR WF.fechaCaducidad IS NULL) OR (WF2.fechaCaducidad > current_date OR WF2.fechaCaducidad IS NULL)) ");
                    } else {
                        sql.append(" AND (WF.fechaPublicacion < current_date OR WF.fechaPublicacion IS NULL) AND (WF.fechaCaducidad > current_date OR WF.fechaCaducidad IS NULL) ");
                    }
                } else {
                    if (ambosWf) {
                        sql.append(" AND WF.fechaPublicacion > current_date OR WF.fechaCaducidad < current_date OR WF2.fechaPublicacion > current_date OR WF2.fechaCaducidad < current_date");
                    } else {
                        sql.append(" AND WF.fechaPublicacion > current_date OR WF.fechaCaducidad < current_date");
                    }
                }
            }
        }
        if (filtro.isRellenoTramiteTelematico()) {
            switch (filtro.getTramiteTelematico()) {
                case "P":
                    if (ambosWf) {
                        sql.append(" AND EXISTS (SELECT j FROM JProcedimientoTramite j where (j.procedimiento.codigo = WF.codigo OR j.procedimiento.codigo = WF2.codigo  ) AND (j.tramitPresencial is true OR j.tipoTramitacion.tramitPresencial is true)) ");
                    } else {
                        sql.append(" AND EXISTS (SELECT j FROM JProcedimientoTramite j where (j.procedimiento.codigo = WF.codigo) AND (j.tramitPresencial is true OR j.tipoTramitacion.tramitPresencial is true)) OR AND WF.tramitPresencial is true");
                    }
                    break;
                case "T":
                    if (ambosWf) {
                        sql.append(" AND EXISTS (SELECT j FROM JProcedimientoTramite j where (j.procedimiento.codigo = WF.codigo OR j.procedimiento.codigo = WF2.codigo  ) AND (j.tramitElectronica is true OR j.tipoTramitacion.tramitElectronica is true)) ");
                    } else {
                        sql.append(" AND EXISTS (SELECT j FROM JProcedimientoTramite j where (j.procedimiento.codigo = WF.codigo) AND (j.tramitElectronica is true OR j.tipoTramitacion.tramitElectronica is true)) ");
                    }
                    break;
                case "A":
                    if (ambosWf) {
                        sql.append(" AND EXISTS (SELECT j FROM JProcedimientoTramite j where (j.procedimiento.codigo = WF.codigo OR j.procedimiento.codigo = WF2.codigo  ) AND (j.tramitElectronica is true OR j.tipoTramitacion.tramitElectronica is true OR j.tramitPresencial is true OR j.tipoTramitacion.tramitPresencial is true)) ");
                    } else {
                        sql.append(" AND EXISTS (SELECT j FROM JProcedimientoTramite j where (j.procedimiento.codigo = WF.codigo) AND (j.tramitElectronica is true OR j.tipoTramitacion.tramitElectronica is true OR j.tramitPresencial is true OR j.tipoTramitacion.tramitPresencial is true)) ");
                    }
                    break;
                default:
                    break;
            }
        }

        if (filtro.isRellenoTelematico()) {
            if (filtro.getTelematico()) {
                if (ambosWf) {
                    sql.append(" AND EXISTS (SELECT j FROM JProcedimientoTramite j where (j.procedimiento.codigo = WF.codigo OR j.procedimiento.codigo = WF2.codigo  ) AND (j.tramitElectronica is true OR j.tipoTramitacion.tramitElectronica is true)) ");
                } else {
                    sql.append(" AND EXISTS (SELECT j FROM JProcedimientoTramite j where (j.procedimiento.codigo = WF.codigo) AND (j.tramitElectronica is true OR j.tipoTramitacion.tramitElectronica is true)) ");
                }
            } else {
                if (ambosWf) {
                    sql.append(" AND NOT EXISTS (SELECT j FROM JProcedimientoTramite j where (j.procedimiento.codigo = WF.codigo OR j.procedimiento.codigo = WF2.codigo  ) AND (j.tramitElectronica is true OR j.tipoTramitacion.tramitElectronica is true)) ");
                } else {
                    sql.append(" AND NOT EXISTS (SELECT j FROM JProcedimientoTramite j where (j.procedimiento.codigo = WF.codigo) AND (j.tramitElectronica is true OR j.tipoTramitacion.tramitElectronica is true)) ");
                }
            }
        }

        if (filtro.isRellenoCanales()) {
            boolean primerCanal = true;
            sql.append(" AND (");
            for (String canal : filtro.getCanales()) {
                if (!primerCanal) {
                    sql.append(" OR ");
                }
                switch (canal) {
                    case "P":
                        if (ambosWf) {
                            sql.append("(EXISTS (SELECT 1 FROM JProcedimientoTramite tr WHERE (tr.procedimiento.codigo = WF.codigo OR tr.procedimiento.codigo = WF2.codigo) AND (tr.tramitPresencial is true OR tr.tipoTramitacion.tramitPresencial is true)) OR WF.tramitPresencial is true OR WF2.tramitPresencial is true)");
                        } else {
                            sql.append("(EXISTS (SELECT 1 FROM JProcedimientoTramite tr WHERE tr.procedimiento.codigo = WF.codigo AND (tr.tramitPresencial is true OR tr.tipoTramitacion.tramitPresencial is true)) OR WF.tramitPresencial is true)");
                        }
                        break;
                    case "T":
                        if (ambosWf) {
                            sql.append("(EXISTS (SELECT 1 FROM JProcedimientoTramite tr WHERE (tr.procedimiento.codigo = WF.codigo OR tr.procedimiento.codigo = WF2.codigo) AND (tr.tramitElectronica is true OR tr.tipoTramitacion.tramitElectronica is true)) OR WF.tramitElectronica is true OR WF2.tramitElectronica is true)");
                        } else {
                            sql.append("(EXISTS (SELECT 1 FROM JProcedimientoTramite tr WHERE tr.procedimiento.codigo = WF.codigo AND (tr.tramitElectronica is true OR tr.tipoTramitacion.tramitElectronica is true)) OR WF.tramitElectronica is true)");
                        }
                        break;
                    case "F":
                        if (ambosWf) {
                            sql.append("(EXISTS (SELECT 1 FROM JProcedimientoTramite tr WHERE (tr.procedimiento.codigo = WF.codigo OR tr.procedimiento.codigo = WF2.codigo) AND (tr.tramitTelefonica is true OR tr.tipoTramitacion.tramitTelefonica is true)) OR WF.tramitTelefonica is true OR WF2.tramitTelefonica is true)");
                        } else {
                            sql.append("(EXISTS (SELECT 1 FROM JProcedimientoTramite tr WHERE tr.procedimiento.codigo = WF.codigo AND (tr.tramitTelefonica is true OR tr.tipoTramitacion.tramitTelefonica is true)) OR WF.tramitTelefonica is true)");
                        }
                        break;
                    default:
                        break;
                }
                primerCanal = false;
            }
            sql.append(")");
        }

        if (filtro.isRellenoPlantilla()) {
            if (filtro.getEsProcedimiento()) {
                if (ambosWf) {
                    if (filtro.getPlantilla().getCodigo().compareTo(-1l) == 0) {
                        sql.append(" AND EXISTS (SELECT j FROM JProcedimientoTramite j where (j.procedimiento.codigo = WF.codigo OR j.procedimiento.codigo = WF2.codigo  ) AND j.tipoTramitacionPlantilla.codigo is null ) ");
                    } else {
                        sql.append(" AND EXISTS (SELECT j FROM JProcedimientoTramite j where (j.procedimiento.codigo = WF.codigo OR j.procedimiento.codigo = WF2.codigo  ) AND j.tipoTramitacionPlantilla.codigo = :plantilla ) ");
                    }
                } else {
                    if (filtro.getPlantilla().getCodigo().compareTo(-1l) == 0) {
                        sql.append(" AND EXISTS (SELECT j FROM JProcedimientoTramite j where (j.procedimiento.codigo = WF.codigo) AND j.tipoTramitacionPlantilla.codigo is null ) ");
                    } else {
                        sql.append(" AND EXISTS (SELECT j FROM JProcedimientoTramite j where (j.procedimiento.codigo = WF.codigo) AND j.tipoTramitacionPlantilla.codigo = :plantilla ) ");
                    }
                }
            } else {
                if (ambosWf) {
                    if (filtro.getPlantilla().getCodigo().compareTo(-1l) == 0) {
                        sql.append(" AND (WF.tramiteElectronicoPlantilla.codigo is null AND WF.tramitElectronica is true) OR (WF2.tramiteElectronicoPlantilla.codigo is null AND WF2.tramitElectronica is true) ");
                    } else {
                        sql.append(" AND WF.tramiteElectronicoPlantilla.codigo = :plantilla OR WF2.tramiteElectronicoPlantilla.codigo = :plantilla   ");
                    }
                } else {
                    if (filtro.getPlantilla().getCodigo().compareTo(-1l) == 0) {
                        sql.append(" AND (WF.tramiteElectronicoPlantilla.codigo is null AND WF.tramitElectronica is true) ");
                    } else {
                        sql.append(" AND WF.tramiteElectronicoPlantilla.codigo = :plantilla ");
                    }
                }
            }


        }
        if (filtro.isRellenoPlantillaTramitacionCodigo()) {
            if (filtro.getEsProcedimiento()) {
                if (ambosWf) {
                    sql.append(" AND EXISTS (SELECT j FROM JProcedimientoTramite j where (j.procedimiento.codigo = WF.codigo OR j.procedimiento.codigo = WF2.codigo) AND j.tipoTramitacionPlantilla.codigo = :plantillaTramitacionCodigo) ");
                } else {
                    sql.append(" AND EXISTS (SELECT j FROM JProcedimientoTramite j where j.procedimiento.codigo = WF.codigo AND j.tipoTramitacionPlantilla.codigo = :plantillaTramitacionCodigo) ");
                }
            } else {
                if (ambosWf) {
                    sql.append(" AND (WF.tramiteElectronicoPlantilla.codigo = :plantillaTramitacionCodigo OR WF2.tramiteElectronicoPlantilla.codigo = :plantillaTramitacionCodigo) ");
                } else {
                    sql.append(" AND WF.tramiteElectronicoPlantilla.codigo = :plantillaTramitacionCodigo ");
                }
            }
        }
        if (filtro.isRellenoPlantillaTramitacionNombre()) {
            if (filtro.getEsProcedimiento()) {
                if (ambosWf) {
                    sql.append(" AND EXISTS (SELECT j FROM JProcedimientoTramite j inner join j.tipoTramitacionPlantilla p inner join p.traducciones pTrad where (j.procedimiento.codigo = WF.codigo OR j.procedimiento.codigo = WF2.codigo) AND pTrad.idioma = :idioma AND LOWER(TRIM(pTrad.descripcion)) LIKE :plantillaTramitacionNombre) ");
                } else {
                    sql.append(" AND EXISTS (SELECT j FROM JProcedimientoTramite j inner join j.tipoTramitacionPlantilla p inner join p.traducciones pTrad where j.procedimiento.codigo = WF.codigo AND pTrad.idioma = :idioma AND LOWER(TRIM(pTrad.descripcion)) LIKE :plantillaTramitacionNombre) ");
                }
            } else {
                if (ambosWf) {
                    sql.append(" AND EXISTS (SELECT p FROM JTipoTramitacion p inner join p.traducciones pTrad where (p.codigo = WF.tramiteElectronicoPlantilla.codigo OR p.codigo = WF2.tramiteElectronicoPlantilla.codigo) AND pTrad.idioma = :idioma AND LOWER(TRIM(pTrad.descripcion)) LIKE :plantillaTramitacionNombre) ");
                } else {
                    sql.append(" AND EXISTS (SELECT p FROM JTipoTramitacion p inner join p.traducciones pTrad where p.codigo = WF.tramiteElectronicoPlantilla.codigo AND pTrad.idioma = :idioma AND LOWER(TRIM(pTrad.descripcion)) LIKE :plantillaTramitacionNombre) ");
                }
            }
        }
        if (filtro.isRellenoTipoTramitacionCodigo()) {
            if ("P".equals(filtro.getTipo())) {
                if (ambosWf) {
                    sql.append(" AND EXISTS (SELECT t FROM JProcedimientoTramite t inner join t.tipoTramitacion tipo where (t.procedimiento.codigo = WF.codigo OR t.procedimiento.codigo = WF2.codigo) AND tipo.codigo = :tipoTramitacionCodigo) ");
                } else {
                    sql.append(" AND EXISTS (SELECT t FROM JProcedimientoTramite t inner join t.tipoTramitacion tipo where t.procedimiento.codigo = WF.codigo AND tipo.codigo = :tipoTramitacionCodigo) ");
                }
            } else {
                if (ambosWf) {
                    sql.append(" AND EXISTS (SELECT t FROM JTipoTramitacion t where (t.codigo = WF.tramiteElectronico.codigo OR t.codigo = WF2.tramiteElectronico.codigo OR t.codigo = WF.tramiteElectronicoPlantilla.codigo OR t.codigo = WF2.tramiteElectronicoPlantilla.codigo) AND t.codigo = :tipoTramitacionCodigo) ");
                } else {
                    sql.append(" AND EXISTS (SELECT t FROM JTipoTramitacion t where (t.codigo = WF.tramiteElectronico.codigo OR t.codigo = WF.tramiteElectronicoPlantilla.codigo) AND t.codigo = :tipoTramitacionCodigo) ");
                }
            }
        }
        if (filtro.isRellenoTipoTramitacionNombre()) {
            if ("P".equals(filtro.getTipo())) {
                if (ambosWf) {
                    sql.append(" AND EXISTS (SELECT t FROM JProcedimientoTramite t inner join t.tipoTramitacion tipo inner join tipo.traducciones tipoTrad where (t.procedimiento.codigo = WF.codigo OR t.procedimiento.codigo = WF2.codigo) AND tipoTrad.idioma = :idioma AND LOWER(TRIM(tipoTrad.descripcion)) LIKE :tipoTramitacionNombre) ");
                } else {
                    sql.append(" AND EXISTS (SELECT t FROM JProcedimientoTramite t inner join t.tipoTramitacion tipo inner join tipo.traducciones tipoTrad where t.procedimiento.codigo = WF.codigo AND tipoTrad.idioma = :idioma AND LOWER(TRIM(tipoTrad.descripcion)) LIKE :tipoTramitacionNombre) ");
                }
            } else {
                if (ambosWf) {
                    sql.append(" AND EXISTS (SELECT t FROM JTipoTramitacion t inner join t.traducciones tipoTrad where (t.codigo = WF.tramiteElectronico.codigo OR t.codigo = WF2.tramiteElectronico.codigo OR t.codigo = WF.tramiteElectronicoPlantilla.codigo OR t.codigo = WF2.tramiteElectronicoPlantilla.codigo) AND tipoTrad.idioma = :idioma AND LOWER(TRIM(tipoTrad.descripcion)) LIKE :tipoTramitacionNombre) ");
                } else {
                    sql.append(" AND EXISTS (SELECT t FROM JTipoTramitacion t inner join t.traducciones tipoTrad where (t.codigo = WF.tramiteElectronico.codigo OR t.codigo = WF.tramiteElectronicoPlantilla.codigo) AND tipoTrad.idioma = :idioma AND LOWER(TRIM(tipoTrad.descripcion)) LIKE :tipoTramitacionNombre) ");
                }
            }
        }
        if (filtro.isRellenoTramitacionPresencial()) {
            if ("P".equals(filtro.getTipo())) {
                if (ambosWf) {
                    sql.append(" AND EXISTS (SELECT t FROM JProcedimientoTramite t where (t.procedimiento.codigo = WF.codigo OR t.procedimiento.codigo = WF2.codigo) AND t.tramitPresencial = :tramitacionPresencial) ");
                } else {
                    sql.append(" AND EXISTS (SELECT t FROM JProcedimientoTramite t where t.procedimiento.codigo = WF.codigo AND t.tramitPresencial = :tramitacionPresencial) ");
                }
            } else {
                if (ambosWf) {
                    sql.append(" AND (WF.tramitPresencial = :tramitacionPresencial OR WF2.tramitPresencial = :tramitacionPresencial) ");
                } else {
                    sql.append(" AND WF.tramitPresencial = :tramitacionPresencial ");
                }
            }
        }
        if (filtro.isRellenoTramitacionTelefonica()) {
            if ("P".equals(filtro.getTipo())) {
                if (ambosWf) {
                    sql.append(" AND EXISTS (SELECT t FROM JProcedimientoTramite t where (t.procedimiento.codigo = WF.codigo OR t.procedimiento.codigo = WF2.codigo) AND t.tramitTelefonica = :tramitacionTelefonica) ");
                } else {
                    sql.append(" AND EXISTS (SELECT t FROM JProcedimientoTramite t where t.procedimiento.codigo = WF.codigo AND t.tramitTelefonica = :tramitacionTelefonica) ");
                }
            } else {
                if (ambosWf) {
                    sql.append(" AND (WF.tramitTelefonica = :tramitacionTelefonica OR WF2.tramitTelefonica = :tramitacionTelefonica) ");
                } else {
                    sql.append(" AND WF.tramitTelefonica = :tramitacionTelefonica ");
                }
            }
        }
        if (filtro.isRellenoTramitacionElectronica()) {
            if ("P".equals(filtro.getTipo())) {
                if (ambosWf) {
                    sql.append(" AND EXISTS (SELECT t FROM JProcedimientoTramite t where (t.procedimiento.codigo = WF.codigo OR t.procedimiento.codigo = WF2.codigo) AND t.tramitElectronica = :tramitacionElectronica) ");
                } else {
                    sql.append(" AND EXISTS (SELECT t FROM JProcedimientoTramite t where t.procedimiento.codigo = WF.codigo AND t.tramitElectronica = :tramitacionElectronica) ");
                }
            } else {
                if (ambosWf) {
                    sql.append(" AND (WF.tramitElectronica = :tramitacionElectronica OR WF2.tramitElectronica = :tramitacionElectronica) ");
                } else {
                    sql.append(" AND WF.tramitElectronica = :tramitacionElectronica ");
                }
            }
        }
        if (filtro.isRellenoPlataforma()) {
            if (filtro.getEsProcedimiento()) {
                if (ambosWf) {
                    sql.append(" AND EXISTS (SELECT t FROM JProcedimientoTramite t inner join t.tipoTramitacion as tipo inner join tipo.codPlatTramitacion plataforma where (t.procedimiento.codigo = WF.codigo OR t.procedimiento.codigo = WF2.codigo  ) AND ( plataforma.codigo = :plataforma) ) ");
                } else {
                    sql.append(" AND EXISTS (SELECT t FROM JProcedimientoTramite t inner join t.tipoTramitacion as tipo inner join tipo.codPlatTramitacion plataforma where (t.procedimiento.codigo = WF.codigo) AND ( plataforma.codigo = :plataforma) ) ");
                }
            } else {
                if (ambosWf) {
                    sql.append(" AND EXISTS (SELECT t FROM JTipoTramitacion t inner join t.codPlatTramitacion as plataforma where (t.codigo = WF.tramiteElectronico.codigo OR t.codigo = WF2.tramiteElectronico.codigo  ) AND ( plataforma.codigo = :plataforma) )");
                } else {
                    sql.append(" AND EXISTS (SELECT t FROM JTipoTramitacion t inner join t.codPlatTramitacion as plataforma where (t.codigo = WF.tramiteElectronico.codigo ) AND ( plataforma.codigo = :plataforma) ) ");
                }
            }
        }
        if (filtro.isRellenoPlataformaTramitacionCodigo()) {
            if ("P".equals(filtro.getTipo())) {
                if (ambosWf) {
                    sql.append(" AND EXISTS (SELECT t FROM JProcedimientoTramite t inner join t.tipoTramitacion tipo inner join tipo.codPlatTramitacion plataforma where (t.procedimiento.codigo = WF.codigo OR t.procedimiento.codigo = WF2.codigo) AND plataforma.codigo = :plataformaTramitacionCodigo) ");
                } else {
                    sql.append(" AND EXISTS (SELECT t FROM JProcedimientoTramite t inner join t.tipoTramitacion tipo inner join tipo.codPlatTramitacion plataforma where t.procedimiento.codigo = WF.codigo AND plataforma.codigo = :plataformaTramitacionCodigo) ");
                }
            } else {
                if (ambosWf) {
                    sql.append(" AND EXISTS (SELECT t FROM JTipoTramitacion t inner join t.codPlatTramitacion plataforma where (t.codigo = WF.tramiteElectronico.codigo OR t.codigo = WF2.tramiteElectronico.codigo) AND plataforma.codigo = :plataformaTramitacionCodigo) ");
                } else {
                    sql.append(" AND EXISTS (SELECT t FROM JTipoTramitacion t inner join t.codPlatTramitacion plataforma where t.codigo = WF.tramiteElectronico.codigo AND plataforma.codigo = :plataformaTramitacionCodigo) ");
                }
            }
        }
        if (filtro.isRellenoPlataformaTramitacionNombre()) {
            if ("P".equals(filtro.getTipo())) {
                if (ambosWf) {
                    sql.append(" AND EXISTS (SELECT t FROM JProcedimientoTramite t inner join t.tipoTramitacion tipo inner join tipo.codPlatTramitacion plataforma inner join plataforma.traducciones ptTrad where (t.procedimiento.codigo = WF.codigo OR t.procedimiento.codigo = WF2.codigo) AND ptTrad.idioma = :idioma AND LOWER(TRIM(ptTrad.descripcion)) LIKE :plataformaTramitacionNombre) ");
                } else {
                    sql.append(" AND EXISTS (SELECT t FROM JProcedimientoTramite t inner join t.tipoTramitacion tipo inner join tipo.codPlatTramitacion plataforma inner join plataforma.traducciones ptTrad where t.procedimiento.codigo = WF.codigo AND ptTrad.idioma = :idioma AND LOWER(TRIM(ptTrad.descripcion)) LIKE :plataformaTramitacionNombre) ");
                }
            } else {
                if (ambosWf) {
                    sql.append(" AND EXISTS (SELECT t FROM JTipoTramitacion t inner join t.codPlatTramitacion plataforma inner join plataforma.traducciones ptTrad where (t.codigo = WF.tramiteElectronico.codigo OR t.codigo = WF2.tramiteElectronico.codigo) AND ptTrad.idioma = :idioma AND LOWER(TRIM(ptTrad.descripcion)) LIKE :plataformaTramitacionNombre) ");
                } else {
                    sql.append(" AND EXISTS (SELECT t FROM JTipoTramitacion t inner join t.codPlatTramitacion plataforma inner join plataforma.traducciones ptTrad where t.codigo = WF.tramiteElectronico.codigo AND ptTrad.idioma = :idioma AND LOWER(TRIM(ptTrad.descripcion)) LIKE :plataformaTramitacionNombre) ");
                }
            }
        }
        if (filtro.isRellenoIdPlataforma()) {
            if ("P".equals(filtro.getTipo())) {
                if (ambosWf) {
                    sql.append(" AND EXISTS (SELECT t FROM JProcedimientoTramite t inner join t.tipoTramitacion as tipo inner join tipo.codPlatTramitacion plataforma where (t.procedimiento.codigo = WF.codigo OR t.procedimiento.codigo = WF2.codigo  ) AND ( plataforma.identificador = :idPlataforma) ) ");
                } else {
                    sql.append(" AND EXISTS (SELECT t FROM JProcedimientoTramite t inner join t.tipoTramitacion as tipo inner join tipo.codPlatTramitacion plataforma where (t.procedimiento.codigo = WF.codigo) AND ( plataforma.identificador = :idPlataforma) ) ");
                }
            } else {
                if (ambosWf) {
                    sql.append(" AND EXISTS (SELECT t FROM JTipoTramitacion t inner join t.codPlatTramitacion as plataforma where (t.codigo = WF.tramiteElectronico.codigo OR t.codigo = WF2.tramiteElectronico.codigo OR t.codigo =  WF.tramiteElectronicoPlantilla.codigo OR t.codigo = WF2.tramiteElectronicoPlantilla.codigo ) AND ( plataforma.identificador = :idPlataforma) )");
                } else {
                    sql.append(" AND EXISTS (SELECT t FROM JTipoTramitacion t inner join t.codPlatTramitacion as plataforma where (t.codigo = WF.tramiteElectronico.codigo OR t.codigo = WF.tramiteElectronicoPlantilla.codigo ) AND ( plataforma.identificador = :idPlataforma) ) ");
                }
            }
        }
        if (filtro.isRellenoIdTramite()) {
            if (filtro.getEsProcedimiento()) {
                if (ambosWf) {
                    sql.append(" AND EXISTS (SELECT t FROM JProcedimientoTramite t inner join t.tipoTramitacion as tipo where (t.procedimiento.codigo = WF.codigo OR t.procedimiento.codigo = WF2.codigo  ) AND ( tipo.tramiteId = :idTramite) ) ");
                } else {
                    sql.append(" AND EXISTS (SELECT t FROM JProcedimientoTramite t inner join t.tipoTramitacion as tipo where (t.procedimiento.codigo = WF.codigo) AND ( tipo.tramiteId = :idTramite) ) ");
                }
            } else {
                if (ambosWf) {
                    sql.append(" AND EXISTS (SELECT t FROM JTipoTramitacion t where (t.codigo = WF.tramiteElectronico.codigo OR t.codigo = WF2.tramiteElectronico.codigo OR t.codigo = WF.tramiteElectronicoPlantilla.codigo OR t.codigo = WF2.tramiteElectronicoPlantilla.codigo  ) AND ( t.tramiteId = :idTramite) )");
                } else {
                    sql.append(" AND EXISTS (SELECT t FROM JTipoTramitacion t where (t.codigo = WF.tramiteElectronico.codigo OR t.codigo = WF.tramiteElectronicoPlantilla.codigo ) AND ( t.tramiteId = :idTramite) ) ");
                }
            }
        }

        if (filtro.isRellenoVersion()) {
            if (filtro.getEsProcedimiento()) {
                if (ambosWf) {
                    sql.append(" AND EXISTS (SELECT t FROM JProcedimientoTramite t inner join t.tipoTramitacion as tipo where (t.procedimiento.codigo = WF.codigo OR t.procedimiento.codigo = WF2.codigo  ) AND ( tipo.tramiteVersion = :version) ) ");
                } else {
                    sql.append(" AND EXISTS (SELECT t FROM JProcedimientoTramite t inner join t.tipoTramitacion as tipo where (t.procedimiento.codigo = WF.codigo) AND ( tipo.tramiteVersion = :version) ) ");
                }
            } else {
                if (ambosWf) {
                    sql.append(" AND EXISTS (SELECT t FROM JTipoTramitacion t where (t.codigo = WF.tramiteElectronico.codigo OR t.codigo = WF2.tramiteElectronico.codigo OR t.codigo =  WF.tramiteElectronicoPlantilla.codigo OR t.codigo = WF2.tramiteElectronicoPlantilla.codigo  ) AND ( t.tramiteVersion = :version) )");
                } else {
                    sql.append(" AND EXISTS (SELECT t FROM JTipoTramitacion t where (t.codigo = WF.tramiteElectronico.codigo OR t.codigo = WF.tramiteElectronicoPlantilla.codigo) AND ( t.tramiteVersion = :version) ) ");
                }
            }
        }

        if (filtro.isRellenoIdTramiteTelematico()) {
            if (!filtro.getEsProcedimiento()) {
                if (ambosWf) {
                    sql.append(" AND EXISTS (SELECT t FROM JTipoTramitacion t where (t.codigo = WF.tramiteElectronico.codigo OR t.codigo = WF2.tramiteElectronico.codigo OR t.codigo =  WF.tramiteElectronicoPlantilla.codigo OR t.codigo = WF2.tramiteElectronicoPlantilla.codigo  ) AND ( t.tramiteId = :idTramiteTelematico) )");
                } else {
                    sql.append(" AND EXISTS (SELECT t FROM JTipoTramitacion t where (t.codigo = WF.tramiteElectronico.codigo OR t.codigo = WF.tramiteElectronicoPlantilla.codigo) AND ( t.tramiteId = :idTramiteTelematico) ) ");
                }
            }
        }

        if (filtro.isRellenoVersionTramiteTelematico()) {
            if (!filtro.getEsProcedimiento()) {
                if (ambosWf) {
                    sql.append(" AND EXISTS (SELECT t FROM JTipoTramitacion t where (t.codigo = WF.tramiteElectronico.codigo OR t.codigo = WF2.tramiteElectronico.codigo OR t.codigo =  WF.tramiteElectronicoPlantilla.codigo OR t.codigo = WF2.tramiteElectronicoPlantilla.codigo  ) AND ( t.tramiteVersion = :versionTramiteTelematico) )");
                } else {
                    sql.append(" AND EXISTS (SELECT t FROM JTipoTramitacion t where (t.codigo = WF.tramiteElectronico.codigo OR t.codigo = WF.tramiteElectronicoPlantilla.codigo) AND ( t.tramiteVersion = :versionTramiteTelematico) ) ");
                }

            }
        }

        if (filtro.isRellenoParametrosTramiteElectronico()) {
            if (!filtro.getEsProcedimiento()) {
                if (ambosWf) {
                    sql.append(" AND EXISTS (SELECT t FROM JTipoTramitacion t where (t.codigo = WF.tramiteElectronico.codigo OR t.codigo = WF2.tramiteElectronico.codigo OR t.codigo =  WF.tramiteElectronicoPlantilla.codigo OR t.codigo = WF2.tramiteElectronicoPlantilla.codigo  ) AND ( t.tramiteParametros like :parametrosTramiteElectronico) )");
                } else {
                    sql.append(" AND EXISTS (SELECT t FROM JTipoTramitacion t where (t.codigo = WF.tramiteElectronico.codigo OR t.codigo = WF.tramiteElectronicoPlantilla.codigo) AND ( t.tramiteParametros like :parametrosTramiteElectronico) ) ");
                }

            }
        }

        if (filtro.isRellenoComun()) {
            if (ambosWf) {
                sql.append(" AND (wf.comun = :comun or wf2.comun = :comun) ");
            } else {
                sql.append(" AND (wf.comun = :comun) ");
            }
        }

        if (filtro.isRellenoIntegrarPdu()) {
            if (ambosWf) {
                if (filtro.getIntegrarPdu()) {
                    sql.append(" AND (WF.integrarPdu = 1 OR WF2.integrarPdu = 1) ");
                } else {
                    sql.append(" AND ( WF.integrarPdu = 0 OR WF2.integrarPdu = 0)");
                }
            } else {
                if (filtro.getIntegrarPdu()) {
                    sql.append(" AND WF.integrarPdu = 1 ");
                } else {
                    sql.append(" AND WF.integrarPdu = 0");
                }

            }

        }

        if (filtro.isRellenoIntegradoPdu()) {
            if (filtro.getIntegradoPdu()) {
                sql.append(" AND j.estadoPdu = 1 ");
            } else {
                sql.append(" AND ( j.estadoPdu = 0 OR j.estadoPdu is null) ");
            }
        }

        if (filtro.isRellenoTramitacionPersonaApoderada()) {
            if (ambosWf) {
                sql.append(" AND (wf.habilitadoApoderado = :tramitacionPersonaApoderada or wf2.habilitadoApoderado = :tramitacionPersonaApoderada) ");
            } else {
                sql.append(" AND (wf.habilitadoApoderado = :tramitacionPersonaApoderada) ");
            }
        }
        boolean rellenoDisponibleFuncionarioHabilitado = filtro.isRellenoDisponibleFuncionarioHabilitado() || filtro.isRellenoHabilitadoFuncionario();
        if (rellenoDisponibleFuncionarioHabilitado) {
            if (ambosWf) {
                sql.append(" AND (wf.habilitadoFuncionario = :disponibleFuncionarioHabilitado or wf2.habilitadoFuncionario = :disponibleFuncionarioHabilitado) ");
            } else {
                sql.append(" AND (wf.habilitadoFuncionario = :disponibleFuncionarioHabilitado) ");
            }
        }
        if (filtro.isRellenoTerminoResolucion() && ambosWf) {
            sql.append(" AND (LOWER(TRIM(t.terminoResolucion)) LIKE :terminoResolucion OR LOWER(TRIM(t2.terminoResolucion)) LIKE :terminoResolucion) ");
        } else if (filtro.isRellenoTerminoResolucion()) {
            sql.append(" AND LOWER(TRIM(t.terminoResolucion)) LIKE :terminoResolucion ");
        }
        if (filtro.isRellenoUAInterna()) {
            if (ambosWf) {
                if (filtro.getuAInterna()) {
                    sql.append(" AND (WF.uaInstructor IN (select ua.codigo from JUnidadAdministrativa ua where ua.fechaBaja is not null) or WF2.uaInstructor IN (select ua.codigo from JUnidadAdministrativa ua where ua.fechaBaja is not null)) ");
                } else {
                    sql.append(" AND (WF.uaInstructor IN (select ua.codigo from JUnidadAdministrativa ua where ua.fechaBaja is null) or WF2.uaInstructor IN (select ua.codigo from JUnidadAdministrativa ua where ua.fechaBaja is null)) ");
                }
            } else {
                if (filtro.getuAInterna()) {
                    sql.append(" AND (WF.uaInstructor IN (select ua.codigo from JUnidadAdministrativa ua where ua.fechaBaja is not null)) ");
                } else {
                    sql.append(" AND (WF.uaInstructor IN (select ua.codigo from JUnidadAdministrativa ua where ua.fechaBaja is null)) ");
                }
            }
        }

        if (filtro.isRellenoNombre() && ambosWf) {
            sql.append(" AND (LOWER(t.nombre) LIKE :nombre OR LOWER(t2.nombre) LIKE :nombre) ");
        } else if (filtro.isRellenoNombre()) {
            sql.append(" AND LOWER(t.nombre) LIKE :nombre ");
        }
        if (filtro.isRellenoActivoLopd() && ambosWf) {
            sql.append(" AND (WF.activoLOPD = :activoLopd OR WF2.activoLOPD = :activoLopd) ");
        } else if (filtro.isRellenoActivoLopd()) {
            sql.append(" AND WF.activoLOPD = :activoLopd ");
        }
        if (filtro.isRellenoResponsableEmail() && ambosWf) {
            sql.append(" AND (LOWER(WF.responsableEmail) LIKE :responsableEmail OR LOWER(WF2.responsableEmail) LIKE :responsableEmail) ");
        } else if (filtro.isRellenoResponsableEmail()) {
            sql.append(" AND LOWER(WF.responsableEmail) LIKE :responsableEmail ");
        }
        if (filtro.isRellenoIncidenciasEmail() && ambosWf) {
            sql.append(" AND (LOWER(WF.incidenciasEmail) LIKE :incidenciasEmail OR LOWER(WF2.incidenciasEmail) LIKE :incidenciasEmail) ");
        } else if (filtro.isRellenoIncidenciasEmail()) {
            sql.append(" AND LOWER(WF.incidenciasEmail) LIKE :incidenciasEmail ");
        }
        if (filtro.isRellenoResponsableTelefono() && ambosWf) {
            sql.append(" AND (LOWER(WF.responsableTelefono) LIKE :responsableTelefono OR LOWER(WF2.responsableTelefono) LIKE :responsableTelefono) ");
        } else if (filtro.isRellenoResponsableTelefono()) {
            sql.append(" AND LOWER(WF.responsableTelefono) LIKE :responsableTelefono ");
        }
        if (filtro.isRellenoInicioFechaActualitzacion()) {
            sql.append(" AND j.fechaActualizacion >= :inicioFechaActualitzacion ");
        }
        if (filtro.isRellenoFinFechaActualitzacion()) {
            sql.append(" AND j.fechaActualizacion <= :finFechaActualitzacion ");
        }
        if (filtro.isRellenoUaResponsableCodigo() && ambosWf) {
            sql.append(" AND (WF.uaCompetente.codigo = :uaResponsableCodigo OR WF2.uaCompetente.codigo = :uaResponsableCodigo) ");
        } else if (filtro.isRellenoUaResponsableCodigo()) {
            sql.append(" AND WF.uaCompetente.codigo = :uaResponsableCodigo ");
        }
        if (filtro.isRellenoUaResponsableNombre() && ambosWf) {
            sql.append(" AND (EXISTS (SELECT 1 FROM JProcedimientoWorkflow wfSec JOIN wfSec.seccionResponsable sec JOIN sec.traducciones tradSec WHERE wfSec.codigo = WF.codigo AND tradSec.idioma = :idioma AND LOWER(TRIM(tradSec.descripcion)) LIKE :uaResponsableNombre) OR EXISTS (SELECT 1 FROM JProcedimientoWorkflow wfSec JOIN wfSec.seccionResponsable sec JOIN sec.traducciones tradSec WHERE wfSec.codigo = WF2.codigo AND tradSec.idioma = :idioma AND LOWER(TRIM(tradSec.descripcion)) LIKE :uaResponsableNombre)) ");
        } else if (filtro.isRellenoUaResponsableNombre()) {
            sql.append(" AND EXISTS (SELECT 1 FROM JProcedimientoWorkflow wfSec JOIN wfSec.seccionResponsable sec JOIN sec.traducciones tradSec WHERE wfSec.codigo = WF.codigo AND tradSec.idioma = :idioma AND LOWER(TRIM(tradSec.descripcion)) LIKE :uaResponsableNombre) ");
        }
        if (filtro.isRellenoLopdResponsableNombre() && ambosWf) {
            sql.append(" AND (LOWER(WF.lopdResponsable) LIKE :lopdResponsableNombre OR LOWER(WF2.lopdResponsable) LIKE :lopdResponsableNombre) ");
        } else if (filtro.isRellenoLopdResponsableNombre()) {
            sql.append(" AND LOWER(WF.lopdResponsable) LIKE :lopdResponsableNombre ");
        }
        if (filtro.isRellenoLopdFinalidad() && ambosWf) {
            sql.append(" AND (LOWER(t.lopdFinalidad) LIKE :lopdFinalidad OR LOWER(t2.lopdFinalidad) LIKE :lopdFinalidad) ");
        } else if (filtro.isRellenoLopdFinalidad()) {
            sql.append(" AND LOWER(t.lopdFinalidad) LIKE :lopdFinalidad ");
        }
        if (filtro.isRellenoLopdDestinatarioNombre() && ambosWf) {
            sql.append(" AND (LOWER(t.lopdDestinatario) LIKE :lopdDestinatarioNombre OR LOWER(t2.lopdDestinatario) LIKE :lopdDestinatarioNombre) ");
        } else if (filtro.isRellenoLopdDestinatarioNombre()) {
            sql.append(" AND LOWER(t.lopdDestinatario) LIKE :lopdDestinatarioNombre ");
        }
        if (filtro.getOrderBy() != null) {
            sql.append(" order by ").append(getOrden(filtro.getOrderBy(), filtro.isAscendente(), ambosWf));
            sql.append(filtro.isAscendente() ? " asc " : " desc ");

            // Order de control. Como cuando se ordena por un campo los registros con el mismo valor no tienen garantizado el orden, se aÃ±ade
            // un segundo criterio de orden, en este caso cÃ³digo para que el ordenamiento sea por completo determinÃ­stico
            if (!"codigo".equals(filtro.getOrderBy())) {
                sql.append(", j.codigo").append(filtro.isAscendente() ? " asc " : " desc ");
            }

        }

        String sSql = sql.toString();
        Query query = entityManager.createQuery(sSql);
        query.setParameter("idioma", filtro.getIdioma());
        if (filtro.isRellenoTipo()) {
            query.setParameter("tipo", filtro.getTipo());
        }
        if (filtro.isRellenoSiaFecha()) {
            try {
                DateFormat df = new SimpleDateFormat("dd/MM/yyyy");
                Date fechaInicio = df.parse(filtro.getSiaFecha());
                Calendar cal = Calendar.getInstance();
                cal.setTime(fechaInicio);
                cal.add(Calendar.DAY_OF_MONTH, 1);
                Date fechaFin = cal.getTime();

                query.setParameter("siaFecha", new Timestamp(fechaInicio.getTime()));
                query.setParameter("siaFechaFin", new Timestamp(fechaFin.getTime()));
            } catch (ParseException e) {
                LOG.error("Error al parsear la fecha de SIA", e);
            }
        }
        if (filtro.isRellenoInicioFechaSIA()) {
            try {
                DateFormat df = new SimpleDateFormat("dd/MM/yyyy");
                Date date = df.parse(filtro.getInicioFechaSIA());
                Timestamp timeStampDate = new Timestamp(date.getTime());
                query.setParameter("inicioFechaSIA", timeStampDate);
            } catch (ParseException e) {
                LOG.error("Error al parsear la fecha inicial de SIA", e);
            }
        }
        if (filtro.isRellenoFinFechaSIA()) {
            try {
                DateFormat df = new SimpleDateFormat("dd/MM/yyyy");
                Date date = df.parse(filtro.getFinFechaSIA());
                Timestamp timeStampDate = new Timestamp(date.getTime());
                query.setParameter("finFechaSIA", timeStampDate);
            } catch (ParseException e) {
                LOG.error("Error al parsear la fecha final de SIA", e);
            }
        }
        if (filtro.isRellenoFechaPublicacionDesde()) {
            try {
                DateFormat df = new SimpleDateFormat("dd/MM/yyyy");
                Date date = df.parse(filtro.getFechaPublicacionDesde());
                Timestamp timeStampDate = new Timestamp(date.getTime());
                query.setParameter("fechaPublicacionDesde", timeStampDate);
            } catch (ParseException e) {
                e.printStackTrace();
            }
        }
        if (filtro.isRellenoFechaPublicacionHasta()) {
            try {
                DateFormat df = new SimpleDateFormat("dd/MM/yyyy");
                Date date = df.parse(filtro.getFechaPublicacionHasta());
                Timestamp timeStampDate = new Timestamp(date.getTime());
                query.setParameter("fechaPublicacionHasta", timeStampDate);
            } catch (ParseException e) {
                e.printStackTrace();
            }
        }

        if (filtro.isRellenoInicioFechaCaducidad()) {
            try {
                DateFormat df = new SimpleDateFormat("dd/MM/yyyy");
                Date date = df.parse(filtro.getInicioFechaCaducidad());
                Timestamp timeStampDate = new Timestamp(date.getTime());
                query.setParameter("inicioFechaCaducidad", timeStampDate);
            } catch (ParseException e) {
                LOG.error("Error al parsear la fecha inicial de caducidad", e);
            }
        }
        if (filtro.isRellenoFinFechaCaducidad()) {
            try {
                DateFormat df = new SimpleDateFormat("dd/MM/yyyy");
                Date date = df.parse(filtro.getFinFechaCaducidad());
                Timestamp timeStampDate = new Timestamp(date.getTime());
                query.setParameter("finFechaCaducidad", timeStampDate);
            } catch (ParseException e) {
                LOG.error("Error al parsear la fecha final de caducidad", e);
            }
        }
        if (filtro.isRellenoFechaCierreTramiteDesde()) {
            java.util.Calendar calDesde = java.util.Calendar.getInstance();
            calDesde.setTime(filtro.getFechaCierreTramiteDesde());
            calDesde.set(java.util.Calendar.HOUR_OF_DAY, 0);
            calDesde.set(java.util.Calendar.MINUTE, 0);
            calDesde.set(java.util.Calendar.SECOND, 0);
            calDesde.set(java.util.Calendar.MILLISECOND, 0);
            Timestamp timeStampDate = new Timestamp(calDesde.getTimeInMillis());
            query.setParameter("fechaCierreTramiteDesde", timeStampDate);
        }

        if (filtro.isRellenoFechaCierreTramiteHasta()) {
            java.util.Calendar calHasta = java.util.Calendar.getInstance();
            calHasta.setTime(filtro.getFechaCierreTramiteHasta());
            calHasta.set(java.util.Calendar.HOUR_OF_DAY, 23);
            calHasta.set(java.util.Calendar.MINUTE, 59);
            calHasta.set(java.util.Calendar.SECOND, 59);
            calHasta.set(java.util.Calendar.MILLISECOND, 999);
            Timestamp timeStampDate = new Timestamp(calHasta.getTimeInMillis());
            query.setParameter("fechaCierreTramiteHasta", timeStampDate);
        }

        if (filtro.isRellenoTexto()) {
            query.setParameter("filtro", "%" + filtro.getTexto().toLowerCase() + "%");
        }
        if (filtro.isRellenoFormaInicio()) {
            query.setParameter("formaInicio", filtro.getFormaInicio().getCodigo());
        }
        if (filtro.isRellenoEntidad()) {
            query.setParameter("idEntidad", filtro.getIdEntidad());
        }
        if (filtro.isRellenoPublicoObjetivo()) {
            query.setParameter("tipoPublicoObjetivo", filtro.getPublicoObjetivo().getCodigo());
        }
        if (filtro.isRellenoTipoProcedimiento()) {
            query.setParameter("tipoProcedimiento", filtro.getTipoProcedimiento().getCodigo());
        }
        if (filtro.isRellenoCodigoTipoProcedimiento()) {
            query.setParameter("codigoTipoProcedimiento", filtro.getCodigoTipoProcedimiento());
        }
        if (filtro.isRellenoNombreTipoProcedimiento()) {
            String nombreTipoProcedimiento = filtro.getNombreTipoProcedimiento().trim().toLowerCase().replaceAll("\\s+", "%");
            query.setParameter("nombreTipoProcedimiento", "%" + nombreTipoProcedimiento + "%");
        }
        if (filtro.isRellenoServicioResponsable()) {
            String servicioResponsable = filtro.getServicioResponsable().trim().toLowerCase().replaceAll("\\s+", "%");
            query.setParameter("servicioResponsable", "%" + servicioResponsable + "%");
        }
        if (filtro.isRellenoCodigoSeccionResponsable()) {
            query.setParameter(
                    "codigoSeccionResponsable",
                    filtro.getCodigoSeccionResponsable());
        }

        if (filtro.isRellenoUaInstructorCodigo() || filtro.isRellenoCodigoUAInstructora()) {
            Long uaInstructorCodigo = filtro.isRellenoUaInstructorCodigo() ? filtro.getUaInstructorCodigo() : filtro.getCodigoUAInstructora();
            query.setParameter("uaInstructorCodigo", uaInstructorCodigo);
        }
        if (filtro.isRellenoNombreUAInstructora()) {
            String nombreUAInstructora = filtro.getNombreUAInstructora().trim().toLowerCase().replaceAll("\\s+", "%");
            query.setParameter("nombreUAInstructora", "%" + nombreUAInstructora + "%");
        }
        if (filtro.isRellenoCodigoUACompetente()) {
            query.setParameter("codigoUACompetente", filtro.getCodigoUACompetente());
        }
        if (filtro.isRellenoNombreUACompetente()) {
            String nombreUACompetente = filtro.getNombreUACompetente().trim().toLowerCase().replaceAll("\\s+", "%");
            query.setParameter("nombreUACompetente", "%" + nombreUACompetente + "%");
        }
        if (filtro.isRellenoSilencioAdministrativo()) {
            query.setParameter("tipoSilencio", filtro.getSilencioAdministrativo().getCodigo());
        }
        if (filtro.isRellenoCodigo()) {
            query.setParameter("codigo", filtro.getCodigo());
        }
        if (filtro.isRellenoCodigoProc()) {
            query.setParameter("codigoProc", filtro.getCodigoProc());
        } else if (filtro.isRellenoCodigoProcBusqueda()) {
            query.setParameter("codigoProcBusqueda", "%" + filtro.getCodigoProcBusqueda().trim() + "%");
        }
        if (filtro.isRellenoCodigosProc()) {
            query.setParameter("codigosProc", filtro.getCodigosProc());
        }
        if (filtro.isRellenoCodigoWF()) {
            query.setParameter("codigoWF", filtro.getCodigoWF());
        }
        if (filtro.isRellenoCodigoSIA()) {
            query.setParameter("codigoSIA", filtro.getCodigoSIA());
        }
        if (filtro.isRellenoEstadoSIA() && !"N".equals(filtro.getEstadoSIA())) {
            query.setParameter("estadoSIA", filtro.getEstadoSIA());
        }
        if (filtro.isRellenoEstado()
                && !TypeProcedimientoEstado.PUBLICADO_MODIFICACION.toString().equals(filtro.getEstado())
                && !TypeProcedimientoEstado.PUBLICADO_PENDIENTE_PUBLICAR.toString().equals(filtro.getEstado())) {
            query.setParameter("estado", filtro.getEstado());
        }
        if (filtro.isRellenoEstados()) {
            query.setParameter("estados", filtro.getEstados());
        }
        if (filtro.isRellenoCodigoUaDir3()) {
            query.setParameter("codigoUaDir3", "%" + filtro.getCodigoUaDir3().toUpperCase() + "%");
        }
//        if ((filtro.isRellenoHijasActivas() && !filtro.isRellenoUasAux()) || filtro.isRellenoTodasUnidadesOrganicas()) {
//            query.setParameter("idUAs", filtro.getIdUAsHijas());
//        } else if ((filtro.isRellenoHijasActivas() && filtro.isRellenoUasAux()) || filtro.isRellenoTodasUnidadesOrganicas()) {
//            query.setParameter("idUAs", filtro.getIdUAsHijas());
//            query.setParameter("idUAsAux", filtro.getIdsUAsHijasAux());
//        } else if (filtro.isRellenoIdUA()) {
//            query.setParameter("idUA", filtro.getIdUA());
//        }

        if (filtro.isRellenoIdUA()) {
            query.setParameter("idUA", filtro.getIdUA());
        }
        if (filtro.isRellenoIdUAs()) {
            query.setParameter("idUAs", filtro.getIdUAs());
        }

        if (filtro.isRellenoUasInstructor()) {
            query.setParameter("idUAsInstructor", filtro.getIdUAsInstructor());
        } else if (filtro.isRellenoUaInstructorOComun()) {
            query.setParameter("idUAInstructorOComun", filtro.getIdUAInstructorOComun());
        } else if (filtro.isRellenoUaInstructor()) {
            query.setParameter("idUAInstructor", filtro.getIdUAInstructor());
        }

        if (filtro.isRellenoNormativas()) {
            query.setParameter("normativas", filtro.getNormativasId());
        }
        if (filtro.isRellenoPublicoObjetivos()) {
            query.setParameter("publicoObjetivos", filtro.getPublicoObjetivosId());
        }
        if (filtro.isRellenoMaterias()) {
            query.setParameter("materias", filtro.getMateriasId());
        }
        if (filtro.isRellenoTemas()) {
            query.setParameter("temas", filtro.getTemasId());
        }
        if (filtro.isRellenoCodigoMateria()) {
            query.setParameter("codigoMateria", filtro.getCodigoMateria());
        }

        if (filtro.isRellenoFinVia()) {
            query.setParameter("finVia", filtro.getFinVia().getCodigo());
        }
        if (filtro.isRellenoTipoTramitacionCodigo()) {
            query.setParameter("tipoTramitacionCodigo", filtro.getTipoTramitacionCodigo());
        }
        if (filtro.isRellenoTipoTramitacionNombre()) {
            String tipoTramitacionNombre = filtro.getTipoTramitacionNombre().trim().toLowerCase().replaceAll("\\s+", "%");
            query.setParameter("tipoTramitacionNombre", "%" + tipoTramitacionNombre + "%");
        }
        if (filtro.isRellenoTramitacionPresencial()) {
            query.setParameter("tramitacionPresencial", filtro.getTramitacionPresencial());
        }
        if (filtro.isRellenoTramitacionTelefonica()) {
            query.setParameter("tramitacionTelefonica", filtro.getTramitacionTelefonica());
        }
        if (filtro.isRellenoTramitacionElectronica()) {
            query.setParameter("tramitacionElectronica", filtro.getTramitacionElectronica());
        }
        if (filtro.isRellenoPlataforma()) {
            query.setParameter("plataforma", filtro.getPlataforma().getCodigo());
        }
        if (filtro.isRellenoPlantilla() && filtro.getPlantilla().getCodigo().compareTo(-1l) != 0) {
            query.setParameter("plantilla", filtro.getPlantilla().getCodigo());
        }
        if (filtro.isRellenoPlataformaTramitacionCodigo()) {
            query.setParameter("plataformaTramitacionCodigo", filtro.getPlataformaTramitacionCodigo());
        }
        if (filtro.isRellenoPlataformaTramitacionNombre()) {
            String plataformaTramitacionNombre = filtro.getPlataformaTramitacionNombre().trim().toLowerCase().replaceAll("\\s+", "%");
            query.setParameter("plataformaTramitacionNombre", "%" + plataformaTramitacionNombre + "%");
        }
        if (filtro.isRellenoPlantillaTramitacionCodigo()) {
            query.setParameter("plantillaTramitacionCodigo", filtro.getPlantillaTramitacionCodigo());
        }
        if (filtro.isRellenoPlantillaTramitacionNombre()) {
            String plantillaTramitacionNombre = filtro.getPlantillaTramitacionNombre().trim().toLowerCase().replaceAll("\\s+", "%");
            query.setParameter("plantillaTramitacionNombre", "%" + plantillaTramitacionNombre + "%");
        }
        if (filtro.isRellenoComun()) {
            query.setParameter("comun", "S".equals(filtro.getComun()) ? 1 : 0);
        }
        if (filtro.isRellenoIdTramite()) {
            query.setParameter("idTramite", filtro.getIdTramite());
        }
        if (filtro.isRellenoIdPlataforma()) {
            query.setParameter("idPlataforma", filtro.getIdentificadorPlataforma());
        }
        if (filtro.isRellenoVersion()) {
            query.setParameter("version", filtro.getVersion());
        }
        if (filtro.isRellenoCodigoTramite()) {
            query.setParameter("codigoTramite", filtro.getCodigoTramite());
        }
        if (filtro.isRellenoCodigoTramiteWf()) {
            query.setParameter("codigoTramiteWf", filtro.getCodigoTramiteWf());
        }
        if (filtro.isRellenoIdTramiteTelematico()) {
            query.setParameter("idTramiteTelematico", filtro.getIdTramiteTelematico());
        }
        if (filtro.isRellenoVersionTramiteTelematico()) {
            query.setParameter("versionTramiteTelematico", filtro.getVersionTramiteTelematico());
        }
        if (filtro.isRellenoParametrosTramiteElectronico()) {
            query.setParameter("parametrosTramiteElectronico", "%" + filtro.getParametrosTramiteElectronico() + "%");
        }
        if (filtro.isRellenoTramitacionPersonaApoderada()) {
            query.setParameter("tramitacionPersonaApoderada", "S".equals(filtro.getTramitacionPersonaApoderada()));
        }
        if (filtro.isRellenoDisponibleFuncionarioHabilitado() || filtro.isRellenoHabilitadoFuncionario()) {
            String disponibleFuncionarioHabilitado = filtro.isRellenoDisponibleFuncionarioHabilitado()
                    ? filtro.getDisponibleFuncionarioHabilitado().trim().toUpperCase()
                    : (Boolean.TRUE.equals(filtro.getHabilitadoFuncionario()) ? "S" : "N");
            query.setParameter("disponibleFuncionarioHabilitado", disponibleFuncionarioHabilitado);
        }
        if (filtro.isRellenoTerminoResolucion()) {
            query.setParameter("terminoResolucion", "%" + filtro.getTerminoResolucion().trim().toLowerCase() + "%");
        }
        if (filtro.isRellenoNombre()) {
            query.setParameter("nombre", "%" + filtro.getNombre().toLowerCase() + "%");
        }
        if (filtro.isRellenoActivoLopd()) {
            query.setParameter("activoLopd", filtro.getActivoLopd());
        }
        if (filtro.isRellenoResponsableEmail()) {
            query.setParameter("responsableEmail", "%" + filtro.getResponsableEmail().toLowerCase() + "%");
        }
        if (filtro.isRellenoIncidenciasEmail()) {
            query.setParameter("incidenciasEmail", "%" + filtro.getIncidenciasEmail().toLowerCase() + "%");
        }
        if (filtro.isRellenoResponsableTelefono()) {
            query.setParameter("responsableTelefono", "%" + filtro.getResponsableTelefono().toLowerCase() + "%");
        }
        if (filtro.isRellenoInicioFechaActualitzacion()) {
            try {
                DateFormat df = new SimpleDateFormat("dd/MM/yyyy");
                Date date = df.parse(filtro.getInicioFechaActualitzacion());
                Timestamp timeStampDate = new Timestamp(date.getTime());
                query.setParameter("inicioFechaActualitzacion", timeStampDate);
            } catch (ParseException e) {
                LOG.error("Error al parsear inicioFechaActualitzacion", e);
            }
        }
        if (filtro.isRellenoFinFechaActualitzacion()) {
            try {
                DateFormat df = new SimpleDateFormat("dd/MM/yyyy");
                Date date = df.parse(filtro.getFinFechaActualitzacion());
                Timestamp timeStampDate = new Timestamp(date.getTime());
                query.setParameter("finFechaActualitzacion", timeStampDate);
            } catch (ParseException e) {
                LOG.error("Error al parsear finFechaActualitzacion", e);
            }
        }
        if (filtro.isRellenoUaResponsableCodigo()) {
            query.setParameter("uaResponsableCodigo", filtro.getUaResponsableCodigo());
        }
        if (filtro.isRellenoUaResponsableNombre()) {
            String uaResponsableNombre = filtro.getUaResponsableNombre().trim().toLowerCase().replaceAll("\\s+", "%");
            query.setParameter("uaResponsableNombre", "%" + uaResponsableNombre + "%");
        }
        if (filtro.isRellenoLopdResponsableNombre()) {
            query.setParameter("lopdResponsableNombre", "%" + filtro.getLopdResponsableNombre().toLowerCase() + "%");
        }
        if (filtro.isRellenoLopdFinalidad()) {
            query.setParameter("lopdFinalidad", "%" + filtro.getLopdFinalidad().toLowerCase() + "%");
        }
        if (filtro.isRellenoLopdDestinatarioNombre()) {
            query.setParameter("lopdDestinatarioNombre", "%" + filtro.getLopdDestinatarioNombre().toLowerCase() + "%");
        }
        return query;
    }

    private String getOrden(String order, boolean ascendente, boolean ambosWf) {
        // Se puede hacer un switch/if pero en este caso, con j.+order sobra
        if ("nombre".equals(order)) {
            return "t.nombre " + (ascendente ? " asc " : "desc ") + " , t2.nombre ";
        }
        if ("fechaPublicacion".equals(order)) {
            if (ambosWf) {
                return "CASE WHEN WF.fechaPublicacion is null THEN WF2.fechaPublicacion ELSE WF.fechaPublicacion END";
            } else {
                return "WF.fechaPublicacion";
            }
        }
        if ("fechaCaducidad".equals(order) || "dataCaducitat".equals(order)) {
            if (ambosWf) {
                return "CASE WHEN WF.fechaCaducidad is null THEN WF2.fechaCaducidad ELSE WF.fechaCaducidad END";
            } else {
                return "WF.fechaCaducidad";
            }
        }
        if ("siaFecha".equals(order) || "dataSIA".equals(order)) {
            return "j.siaFecha";
        }
        if ("tipoProcedimiento".equals(order)) {
            if (ambosWf) {
                return "CASE WHEN tipoPro1 is null THEN tipoPro2.descripcion ELSE tipoPro1.descripcion END";
            } else {
                return "tipoPro1.descripcion";
            }
        }
        if ("comun".equals(order)) {
            if (ambosWf) {
                return "CASE WHEN WF.comun is null THEN WF2.comun ELSE WF.comun END";
            } else {
                return "WF.comun";
            }
        }
        return "j." + order;
    }

    @Override
    public Optional<JProcedimiento> findById(String id) {
        TypedQuery<JProcedimiento> query = entityManager.createNamedQuery(JProcedimiento.FIND_BY_ID, JProcedimiento.class);
        query.setParameter("codigo", id);
        List<JProcedimiento> result = query.getResultList();
        return Optional.ofNullable(result.isEmpty() ? null : result.get(0));
    }

    public ProcedimientoConverter getConverter() {
        return converter;
    }

    public void setConverter(ProcedimientoConverter converter) {
        this.converter = converter;
    }

    public TipoPublicoObjetivoEntidadConverter getPublicoObjetivoConverter() {
        return publicoObjetivoConverter;
    }

    public void setPublicoObjetivoConverter(TipoPublicoObjetivoEntidadConverter publicoObjetivoConverter) {
        this.publicoObjetivoConverter = publicoObjetivoConverter;
    }


    @Override
    public List<NormativaDTO> getNormativasByWFRest(Long codigoWF, Long codigoWF2, String enlaceWF) {
        List<NormativaDTO> lista = new ArrayList<>();

        StringBuilder sql = null;

        switch (enlaceWF) {
            case "A":
                sql = new StringBuilder("SELECT j FROM JProcedimientoNormativa j where j.procedimiento.codigo = :codigoWF and j.procedimiento.codigo = :codigoWF2 ");
                break;
            case "T":
            default:
                sql = new StringBuilder("SELECT j FROM JProcedimientoMateriaSIA j where j.procedimiento.codigo = :codigoWF or j.procedimiento.codigo = :codigoWF2 ");
        }

        Query query = entityManager.createQuery(sql.toString());
        query.setParameter("codigoWF", codigoWF);
        query.setParameter("codigoWF2", codigoWF2);
        List<JProcedimientoNormativa> jlista = query.getResultList();
        if (jlista != null && !jlista.isEmpty()) {
            for (JProcedimientoNormativa elemento : jlista) {
                if (elemento.getNormativa() != null) {
                    lista.add(normativaConverter.createDTO(elemento.getNormativa()));
                }
            }
        }
        return lista;
    }

    @Override
    public List<CategoriaPDUDTO> getCategoriasPDUByWFRest(Long codigoWF, Long codigoWF2, String enlaceWF) {
        List<CategoriaPDUDTO> lista = new ArrayList<>();

        StringBuilder sql = null;

        switch (enlaceWF) {
            case "A":
                sql = new StringBuilder("SELECT j FROM JProcedimientoCategoriaPDU j where j.procedimiento.codigo = :codigoWF and j.procedimiento.codigo = :codigoWF2 ");
                break;
            case "T":
            default:
                sql = new StringBuilder("SELECT j FROM JProcedimientoCategoriaPDU j where j.procedimiento.codigo = :codigoWF or j.procedimiento.codigo = :codigoWF2 ");
        }

        Query query = entityManager.createQuery(sql.toString());
        query.setParameter("codigoWF", codigoWF);
        query.setParameter("codigoWF2", codigoWF2);
        List<JProcedimientoCategoriaPDU> jlista = query.getResultList();
        if (jlista != null && !jlista.isEmpty()) {
            for (JProcedimientoCategoriaPDU elemento : jlista) {
                if (elemento.getCategoriaPDU() != null) {
                    lista.add(categoriaPDUConverter.createDTO(elemento.getCategoriaPDU()));
                }
            }
        }
        return lista;
    }

    @Override
    public List<TipoPublicoObjetivoEntidadDTO> getTipoPubObjEntByWFRest(Long codigoWF, Long codigoWF2, String enlaceWF) {
        List<TipoPublicoObjetivoEntidadDTO> lista = new ArrayList<>();

        StringBuilder sql = null;

        switch (enlaceWF) {
            case "A":
                sql = new StringBuilder("SELECT j FROM JProcedimientoPublicoObjectivo j where j.procedimiento.codigo = :codigoWF and j.procedimiento.codigo = :codigoWF2 ");
                break;
            case "T":
            default:
                sql = new StringBuilder("SELECT j FROM JProcedimientoPublicoObjectivo j where j.procedimiento.codigo = :codigoWF or j.procedimiento.codigo = :codigoWF2 ");
        }

        Query query = entityManager.createQuery(sql.toString());
        query.setParameter("codigoWF", codigoWF);
        query.setParameter("codigoWF2", codigoWF2);
        List<JProcedimientoPublicoObjectivo> jlista = query.getResultList();
        if (jlista != null && !jlista.isEmpty()) {
            for (JProcedimientoPublicoObjectivo elemento : jlista) {
                if (elemento.getTipoPublicoObjetivo() != null) {
                    lista.add(publicoObjetivoConverter.createDTO(elemento.getTipoPublicoObjetivo()));
                }
            }
        }
        return lista;
    }


    public void clonarPublicoObjetivo(Long codigoWF, Long idProcWFDestino) {
        StringBuilder sql = new StringBuilder("SELECT distinct j.tipoPublicoObjetivo FROM JProcedimientoPublicoObjectivo j where j.procedimiento.codigo = :codigoWF ");
        Query query = entityManager.createQuery(sql.toString());
        query.setParameter("codigoWF", codigoWF);

        List<JTipoPublicoObjetivoEntidad> jlista = query.getResultList();
        JProcedimientoWorkflow procWFDestino = entityManager.find(JProcedimientoWorkflow.class, idProcWFDestino);
        if (jlista != null && !jlista.isEmpty()) {
            for (JTipoPublicoObjetivoEntidad elemento : jlista) {
                JProcedimientoPublicoObjectivo jProcedimientoPublicoObjectivo = new JProcedimientoPublicoObjectivo();
                jProcedimientoPublicoObjectivo.setProcedimiento(procWFDestino);
                jProcedimientoPublicoObjectivo.setTipoPublicoObjetivo(elemento);
                JProcedimientoPublicoObjectivoPK codigo = new JProcedimientoPublicoObjectivoPK();
                codigo.setProcedimiento(procWFDestino.getCodigo());
                codigo.setTipoPublicoObjetivo(elemento.getCodigo());
                jProcedimientoPublicoObjectivo.setCodigo(codigo);
                entityManager.persist(jProcedimientoPublicoObjectivo);
            }
        }
    }

    public void clonarDocumentos(Long codigoWF, Long idProcWFDestino, String ruta) {

        JProcedimientoWorkflow jProcedimientoWorkflow = entityManager.find(JProcedimientoWorkflow.class, codigoWF);
        JProcedimientoWorkflow jProcedimientoWorkflowDestino = entityManager.find(JProcedimientoWorkflow.class, idProcWFDestino);
        if (jProcedimientoWorkflow.getListaDocumentos() != null && jProcedimientoWorkflow.getListaDocumentos().getCodigo() != null) {
            JListaDocumentos jListaDocumentos = clonarListaDocumentos(jProcedimientoWorkflow.getListaDocumentos().getCodigo(), ruta, idProcWFDestino);
            jProcedimientoWorkflowDestino.setListaDocumentos(jListaDocumentos);
        }
        if (jProcedimientoWorkflow.getListaDocumentosLOPD() != null && jProcedimientoWorkflow.getListaDocumentosLOPD().getCodigo() != null) {
            JListaDocumentos jListaDocumentos = clonarListaDocumentos(jProcedimientoWorkflow.getListaDocumentosLOPD().getCodigo(), ruta, idProcWFDestino);
            jProcedimientoWorkflowDestino.setListaDocumentosLOPD(jListaDocumentos);
        }

    }

    public void clonarTramites(Long codigoWF, Long idProcWFDestino, String ruta) {
        StringBuilder sql = new StringBuilder("SELECT distinct j FROM JProcedimientoTramite j where j.procedimiento.codigo = :codigoWF ");
        Query query = entityManager.createQuery(sql.toString());
        query.setParameter("codigoWF", codigoWF);

        List<JProcedimientoTramite> jlista = query.getResultList();
        JProcedimientoWorkflow procWFDestino = entityManager.find(JProcedimientoWorkflow.class, idProcWFDestino);
        if (jlista != null && !jlista.isEmpty()) {
            for (JProcedimientoTramite elemento : jlista) {
                JProcedimientoTramite jprocTramite = JProcedimientoTramite.clonar(elemento, procWFDestino);
                if (elemento.getListaDocumentos() != null && elemento.getListaDocumentos().getCodigo() != null) {
                    JListaDocumentos jListaDocumentos = clonarListaDocumentos(elemento.getListaDocumentos().getCodigo(), ruta, idProcWFDestino);
                    jprocTramite.setListaDocumentos(jListaDocumentos);
                }
                if (elemento.getListaModelos() != null && elemento.getListaModelos().getCodigo() != null) {
                    JListaDocumentos jListaDocumentos = clonarListaDocumentos(elemento.getListaModelos().getCodigo(), ruta, idProcWFDestino);
                    jprocTramite.setListaModelos(jListaDocumentos);
                }
                if (jprocTramite.getTipoTramitacion() != null) {
                    entityManager.persist(jprocTramite.getTipoTramitacion());
                }
                if (jprocTramite.getCodigoTramite() == null) {
                    BigDecimal nextVal = (BigDecimal) entityManager.createNativeQuery("SELECT RS2_PRCTRM_SEQ.NEXTVAL FROM DUAL")
                            .getSingleResult();
                    jprocTramite.setCodigoTramite(nextVal.longValue());
                }
                entityManager.persist(jprocTramite);
                // Clonar tasas
                List<JProcedimientoTasa> tasasOrigen = getTasas(elemento.getCodigo());
                if (tasasOrigen != null) {
                    for (JProcedimientoTasa tasaOrigen : tasasOrigen) {
                        JProcedimientoTasa tasaClonada = new JProcedimientoTasa();
                        tasaClonada.setTramite(jprocTramite);
                        tasaClonada.setTraducciones(new ArrayList<>());
                        entityManager.persist(tasaClonada);
                        if (tasaOrigen.getTraducciones() != null) {
                            for (JProcedimientoTasaTraduccion tradOrigen : tasaOrigen.getTraducciones()) {
                                JProcedimientoTasaTraduccion tradClonada = new JProcedimientoTasaTraduccion();
                                tradClonada.setTasa(tasaClonada);
                                tradClonada.setIdioma(tradOrigen.getIdioma());
                                tradClonada.setIdentificador(tradOrigen.getIdentificador());
                                tradClonada.setDescripcion(tradOrigen.getDescripcion());
                                tradClonada.setFormaPago(tradOrigen.getFormaPago());
                                tradClonada.setUrl(tradOrigen.getUrl());
                                tasaClonada.getTraducciones().add(tradClonada);
                            }
                        }
                    }
                }
            }
        }
    }

    private JListaDocumentos clonarListaDocumentos(Long codigoListaElementos, String ruta, Long idProcWF) {
        JListaDocumentos jListaDocumentos = new JListaDocumentos();
        entityManager.persist(jListaDocumentos);
        List<JProcedimientoDocumento> docs = getDocumentos(codigoListaElementos);
        if (docs != null && !docs.isEmpty()) {
            for (JProcedimientoDocumento doc : docs) {
                JProcedimientoDocumento jProcedimientoDocumento = JProcedimientoDocumento.clonar(doc, jListaDocumentos.getCodigo());
                if (jProcedimientoDocumento.getTraducciones() != null) {
                    for (JProcedimientoDocumentoTraduccion jProcedimientoDocumentoTraduccion : jProcedimientoDocumento.getTraducciones()) {
                        if (jProcedimientoDocumentoTraduccion.getFichero() != null) {
                            Long idFichero = clonarFichero(jProcedimientoDocumentoTraduccion.getFichero(), ruta, idProcWF);
                            jProcedimientoDocumentoTraduccion.setFichero(idFichero);
                        }
                    }
                }
                entityManager.persist(jProcedimientoDocumento);
            }
        }
        return jListaDocumentos;
    }

    private Long clonarFichero(Long fichero, String pathAlmacenmiento, Long idElementoFicheroExterno) {
        //JFicheroExterno jfichero = ficheroExternoRepository.findById(fichero);
        FicheroDTO ficheroDTO = ficheroExternoRepository.getContentById(fichero, pathAlmacenmiento);
        byte[] contenido = ficheroDTO.getContenido();
        String filename = ficheroDTO.getFilename();
        TypeFicheroExterno tipoFichero = ficheroDTO.getTipo();
        Long codigoMigracion = null;

        return ficheroExternoRepository.createFicheroExternoMigracion(contenido, filename, tipoFichero, idElementoFicheroExterno, pathAlmacenmiento, codigoMigracion);
    }


    /*
    private void clonarListaDocumentos(Long codigoListaElementos, Long codigoListaElementosDestino) {
        List<JProcedimientoDocumento> docs = getDocumentos(codigoListaElementos);
        if (docs != null && !docs.isEmpty()) {
            for (JProcedimientoDocumento doc : docs) {
                JProcedimientoDocumento jProcedimientoDocumento = JProcedimientoDocumento.clonar(doc, codigoListaElementosDestino);
                entityManager.persist(jProcedimientoDocumento);
            }
        }
    } */


    @Override
    public List<ProcedimientoDocumentoDTO> getDocumentosByListaDocumentos(JListaDocumentos listaDocumentos, JListaDocumentos listaDocumentos2, String enlaceWF) {
        List<ProcedimientoDocumentoDTO> docs = new ArrayList<>();
        if (listaDocumentos != null) {
            List<JProcedimientoDocumento> jdocs = getDocumentos(listaDocumentos.getCodigo());
            if (jdocs != null) {
                for (JProcedimientoDocumento jdoc : jdocs) {
                    ProcedimientoDocumentoDTO doc = jdoc.toModel();
                    docs.add(doc);
                }
            }
        }

        if (listaDocumentos2 != null) {
            List<JProcedimientoDocumento> jdocs = getDocumentos(listaDocumentos2.getCodigo());
            if (jdocs != null) {
                for (JProcedimientoDocumento jdoc : jdocs) {
                    if (!contiene(docs, jdoc)) {
                        ProcedimientoDocumentoDTO doc = jdoc.toModel();
                        docs.add(doc);
                    }

                }
            }
        }

        return docs;
    }

    /**
     * Actualiza la ua de todos los procedimientos asignados a una UA (codigoUAOriginal) y cambiados a otra UA (codigoUANueva)
     *
     * @param codigoUAOriginal UA original
     * @param codigoUANueva    UA nueva
     * @param literal          literal de la evolucion
     * @param nombreAntiguo    nombre antiguo de la UA
     * @param nombreNuevo      nombre nuevo de la UA
     * @param perfil           perfil del usuario
     * @param usuario          usuario
     */
    @Override
    public void actualizarUA(List<Long> codigoUAOriginal, Long codigoUANueva, String literal, String nombreAntiguo, String nombreNuevo, TypePerfiles perfil, String usuario) {


        Query queryProcsAfectados = entityManager.createQuery("select distinct j.procedimiento.codigo from JProcedimientoWorkflow j where j.estado NOT LIKE '" + TypeProcedimientoEstado.CERRADO.toString() + "' AND j.uaCompetente.codigo in (:uas) OR j.uaInstructor.codigo in (:uas)");
        queryProcsAfectados.setParameter("uas", codigoUAOriginal);
        List<Long> procsAfectados = queryProcsAfectados.getResultList();
        if (procsAfectados != null && !procsAfectados.isEmpty()) {
            for (Long proc : procsAfectados) {
                //Generamos la auditoria a cada una
                JProcedimientoAuditoria jProcedimientoAuditoria = new JProcedimientoAuditoria();
                JProcedimiento jproc = entityManager.find(JProcedimiento.class, proc);
                jProcedimientoAuditoria.setProcedimiento(jproc);
                jProcedimientoAuditoria.setFechaModificacion(new Date());
                jProcedimientoAuditoria.setUsuarioModificacion(usuario);
                jProcedimientoAuditoria.setUsuarioPerfil(perfil.toString());
                jProcedimientoAuditoria.setLiteralFlujo(literal + ".procedimientoSin");
                jProcedimientoAuditoria.setAccion(TypeAccionAuditoria.MODIFICACION.toString());

                final AuditoriaCambio auditoria = new AuditoriaCambio();
                final AuditoriaValorCampo valorCampo = new AuditoriaValorCampo();
                valorCampo.setValorAnterior(nombreAntiguo);
                valorCampo.setValorNuevo(nombreNuevo);
                auditoria.setIdCampo(literal + ".procedimiento");
                auditoria.setValoresModificados(Arrays.asList(valorCampo));
                jProcedimientoAuditoria.setListaModificaciones(UtilJSON.toJSON(Arrays.asList(auditoria)));
                entityManager.persist(jProcedimientoAuditoria);

            }
        }

        Query queryUAInstructor = entityManager.createQuery("update JProcedimientoWorkflow  set uaInstructor = " + codigoUANueva + " WHERE estado NOT LIKE '" + TypeProcedimientoEstado.CERRADO.toString() + "' AND uaInstructor.codigo  in (:uas)");
        queryUAInstructor.setParameter("uas", codigoUAOriginal);
        queryUAInstructor.executeUpdate();

        Query queryUACompente = entityManager.createQuery("update JProcedimientoWorkflow  set uaCompetente = " + codigoUANueva + " WHERE estado NOT LIKE '" + TypeProcedimientoEstado.CERRADO.toString() + "' AND uaCompetente.codigo  in (:uas)");
        queryUACompente.setParameter("uas", codigoUAOriginal);
        queryUACompente.executeUpdate();

        Query queryUATramites = entityManager.createQuery("update JProcedimientoTramite j set j.unidadAdministrativa = " + codigoUANueva + " WHERE j.procedimiento in (select codigo from JProcedimientoWorkflow where estado NOT LIKE '" + TypeProcedimientoEstado.CERRADO.toString() + "') AND j.unidadAdministrativa.codigo in (:uas)");
        queryUATramites.setParameter("uas", codigoUAOriginal);
        queryUATramites.executeUpdate();
    }

    /**
     * Evoluciona un procedimiento haciendole cambiar de UA.
     *
     * @param codigoProcedimiento procedimiento a evolucionar
     * @param codigoUAVieja       UA vieja
     * @param codigoUANueva       UA nueva
     * @param literal             literal de la evolucion
     * @param nombreAntiguo       nombre antiguo de la UA
     * @param nombreNuevo         nombre nuevo de la UA
     * @param perfil              perfil del usuario
     * @param usuario             usuario
     */
    @Override
    public void evolucionarProc(Long codigoProcedimiento, Long codigoUAVieja, Long codigoUANueva, String literal, String nombreAntiguo, String nombreNuevo, TypePerfiles perfil, String usuario) {

        JProcedimiento jproc = entityManager.find(JProcedimiento.class, codigoProcedimiento);
        JUnidadAdministrativa uaNueva = entityManager.find(JUnidadAdministrativa.class, codigoUANueva);
        if (jproc.getProcedimientoWF() != null) {
            for (JProcedimientoWorkflow jProcedimientoWorkflow : jproc.getProcedimientoWF()) {

                if (jProcedimientoWorkflow.getEstado().equals(TypeProcedimientoEstado.CERRADO.toString())) {
                    //Los de reserva no se evolucionan
                    continue;
                }

                //Actualizamos las unidades administrativas
                if (jProcedimientoWorkflow.getUaInstructor() != null && jProcedimientoWorkflow.getUaInstructor().getCodigo().compareTo(codigoUAVieja) == 0) {
                    jProcedimientoWorkflow.setUaInstructor(uaNueva);
                }
                if (jProcedimientoWorkflow.getUaCompetente() != null && jProcedimientoWorkflow.getUaCompetente().getCodigo().compareTo(codigoUAVieja) == 0) {
                    jProcedimientoWorkflow.setUaCompetente(uaNueva);
                }

                entityManager.merge(jProcedimientoWorkflow);

                //Actualizamos los tramites
                Query query = entityManager.createQuery("Select tram from JProcedimientoTramite tram where tram.procedimiento.codigo = :codigoProc");
                query.setParameter("codigoProc", codigoProcedimiento);
                List<JProcedimientoTramite> tramites = query.getResultList();
                if (tramites != null) {
                    for (JProcedimientoTramite tram : tramites) {
                        if (tram.getUnidadAdministrativa() != null && tram.getUnidadAdministrativa().getCodigo().compareTo(codigoUAVieja) == 0) {
                            tram.setUnidadAdministrativa(uaNueva);
                            entityManager.merge(tram);
                        }
                    }
                }
            }
        }

        //Generamos la auditoria a cada una
        JProcedimientoAuditoria jProcedimientoAuditoria = new JProcedimientoAuditoria();

        jProcedimientoAuditoria.setProcedimiento(jproc);
        jProcedimientoAuditoria.setFechaModificacion(new Date());
        jProcedimientoAuditoria.setUsuarioModificacion(usuario);
        jProcedimientoAuditoria.setUsuarioPerfil(perfil.toString());
        jProcedimientoAuditoria.setLiteralFlujo(literal + ".procedimientoSin");
        jProcedimientoAuditoria.setAccion(TypeAccionAuditoria.MODIFICACION.toString());

        final AuditoriaCambio auditoria = new AuditoriaCambio();
        final AuditoriaValorCampo valorCampo = new AuditoriaValorCampo();
        valorCampo.setValorAnterior(nombreAntiguo);
        valorCampo.setValorNuevo(nombreNuevo);
        auditoria.setIdCampo(literal + ".procedimiento");
        auditoria.setValoresModificados(Arrays.asList(valorCampo));
        jProcedimientoAuditoria.setListaModificaciones(UtilJSON.toJSON(Arrays.asList(auditoria)));
        entityManager.persist(jProcedimientoAuditoria);

    }

    @Override
    public List<ProcedimientoBaseDTO> getProcedimientosByUas(List<Long> uas, String tipo, String idioma, Boolean visible) {

        Query query = getProcedimientosByUas(false, uas, tipo, idioma, visible);
        List<Object[]> resultados = query.getResultList();
        List<ProcedimientoBaseDTO> procedimientos = new ArrayList<>();
        if (resultados != null) {
            for (Object[] resultado : resultados) {
                ProcedimientoBaseDTO proc = new ProcedimientoBaseDTO();
                proc.setCodigo((Long) resultado[0]);
                if (resultado[1] != null) {
                    proc.setCodigoWF((Long) resultado[1]);
                } else {
                    proc.setCodigoWF((Long) resultado[2]);
                }
                proc.setTipo((String) resultado[3]);
                if (resultado[4] != null) {
                    proc.setEstado(TypeProcedimientoEstado.fromString((String) resultado[4]));
                } else {
                    proc.setEstado(TypeProcedimientoEstado.fromString((String) resultado[5]));
                }
                Literal literal = new Literal();
                if (resultado[6] != null) {
                    literal.add(new Traduccion(idioma, (String) resultado[6]));
                    proc.setNombre((String) resultado[6]);
                } else {
                    literal.add(new Traduccion(idioma, (String) resultado[7]));
                    proc.setNombre((String) resultado[7]);
                }
                proc.setNombreProcedimientoWorkFlow(literal);
                procedimientos.add(proc);
            }
        }
        return procedimientos;
    }

    @Override
    public Long getProcedimientosTotalByUas(List<Long> uas, String tipo, String idioma, Boolean visible) {
        Query query = getProcedimientosByUas(true, uas, tipo, idioma, visible);
        return (Long) query.getSingleResult();
    }

    private Query getProcedimientosByUas(boolean total, List<Long> uas, String tipo, String idioma, Boolean visible) {
        StringBuilder sql;
        if (total) {
            sql = new StringBuilder("SELECT count(j.codigo) ");
        } else {
            sql = new StringBuilder("SELECT j.codigo, wf.codigo, wf2.codigo, j.tipo, wf.estado, wf2.estado, t.nombre, t2.nombre ");
        }
        sql.append(" FROM JProcedimiento j LEFT OUTER JOIN j.procedimientoWF WF ON wf.workflow = false LEFT OUTER JOIN WF.traducciones t ON t.idioma=:idioma LEFT OUTER JOIN j.procedimientoWF WF2 ON wf.workflow = true LEFT OUTER JOIN WF2.traducciones t2 ON t2.idioma=:idioma");
        sql.append(" WHERE ");

        if (tipo == null) {
            sql.append(" wf.uaInstructor.codigo in (:uas) OR wf2.uaInstructor.codigo in (:uas) OR wf.uaInstructor.codigo in (:uas) OR wf2.uaInstructor.codigo in (:uas) OR wf.uaCompetente.codigo in (:uas) OR wf2.uaCompetente.codigo in (:uas) ");
        } else {
            sql.append(" j.tipo = :tipo");
            if (tipo.equals(Constantes.PROCEDIMIENTO)) {
                //En procedimientos solo se muestran los que tienen uaInstructor (antes uaResponsable)
                sql.append(" AND (wf.uaInstructor.codigo in (:uas) OR wf2.uaInstructor.codigo in (:uas) ) ");
            } else {
                //En servicios solo se muestran los que tienen uaInstructor
                sql.append(" AND (wf.uaInstructor.codigo in (:uas) OR wf2.uaInstructor.codigo in (:uas) ) ");
            }
        }
        if (visible != null) {
            if (visible) {
                sql.append(" AND wf.workflow = " + JProcedimientoWorkflow.WORKFLOW_DEFINITIVO + " AND wf.estado like '" + TypeProcedimientoEstado.PUBLICADO.toString() + "'");
            } else {
                sql.append(" AND ( wf.workflow != " + JProcedimientoWorkflow.WORKFLOW_DEFINITIVO + " OR wf.estado NOT like '" + TypeProcedimientoEstado.PUBLICADO.toString() + "')");
            }
        }

        Query query = entityManager.createQuery(sql.toString());
        query.setParameter("uas", uas);
        query.setParameter("idioma", idioma);
        if (tipo != null) {
            query.setParameter("tipo", tipo);
        }
        return query;

    }


    private boolean contiene(List<ProcedimientoDocumentoDTO> docs, JProcedimientoDocumento jdoc) {
        for (ProcedimientoDocumentoDTO doc : docs) {
            if (doc.getCodigo().longValue() == jdoc.getCodigo().longValue()) {
                return true;
            }
        }
        return false;
    }


    private ProcedimientoBaseDTO createDTO(JProcedimiento jproc) {
        ProcedimientoBaseDTO dato = null;
        if (jproc.getTipo().equals(Constantes.PROCEDIMIENTO)) {
            dato = new ProcedimientoDTO();
        }
        if (jproc.getTipo().equals(Constantes.SERVICIO)) {
            dato = new ServicioDTO();
        }
        dato.setCodigo(jproc.getCodigo());
        // ;jproc.getCodigoDir3SIA();
        dato.setCodigoSIA(jproc.getCodigoSIA());
        dato.setEstadoSIA(jproc.getEstadoSIA());
        dato.setMensajes(jproc.getMensajes());
        if (jproc.getSiaFecha() != null) {
            dato.setFechaSIA(jproc.getSiaFecha());
        }
        dato.setErrorSIA(jproc.getMensajeIndexacionSIA());
        dato.setTipo(jproc.getTipo());

        dato.setEstadoPdu(jproc.getEstadoPdu());
        return dato;
    }

    @Override
    public ProcedimientoBaseDTO recargarDTOParaAuditoria(Long codigoWF) {
        // Las operaciones masivas sobre relaciones no actualizan las colecciones
        // ya cargadas en el contexto de persistencia. Flush antes de clear
        // conserva todas las escrituras dentro de la misma transacción.
        entityManager.flush();
        entityManager.clear();
        JProcedimientoWorkflow workflow = getWFByCodigoWF(codigoWF);
        return workflow == null ? null : convertDTO(workflow, false);
    }

    @Override
    public ProcedimientoBaseDTO convertDTO(JProcedimientoWorkflow jprocWF, boolean simplificado) {
        JProcedimiento jproc = jprocWF.getProcedimiento();
        ProcedimientoBaseDTO proc = createDTO(jproc);

        // JProcedimientoWorkflow jprocWF = procedimientoRepository.getWF(id,
        // Constantes.PROCEDIMIENTO_ENMODIFICACION);
        proc.setCodigoWF(jprocWF.getCodigo());
        proc.setFechaPublicacion(jprocWF.getFechaPublicacion());
        proc.setFechaCaducidad(jprocWF.getFechaCaducidad());
        proc.setFechaActualizacion(jproc.getFechaActualizacion());
        proc.setResponsableEmail(jprocWF.getResponsableEmail());
        proc.setIncidenciasEmail(jprocWF.getIncidenciasEmail());
        proc.setResponsableTelefono(jprocWF.getResponsableTelefono());
        proc.setWorkflow(TypeProcedimientoWorkflow.fromBoolean(jprocWF.getWorkflow()));
        proc.setEstado(TypeProcedimientoEstado.fromString(jprocWF.getEstado()));
        proc.setMensajes(jproc.getMensajes());
        proc.setResponsable(jprocWF.getResponsableNombre());
        proc.setLopdResponsable(jprocWF.getLopdResponsable());
        proc.setComun(jprocWF.getComun());

        if (jprocWF.getSeccionResponsable() != null) {
            proc.setSeccionResponsable(
                    seccionResponsableConverter.createDTO(jprocWF.getSeccionResponsable()));
        }

        if (jprocWF.getTramitElectronica() != null) {
            proc.setTramitElectronica(jprocWF.getTramitElectronica());
        }
        if (jprocWF.getTramitPresencial() != null) {
            proc.setTramitPresencial(jprocWF.getTramitPresencial());
        }
        if (jprocWF.getTramitTelefonica() != null) {
            proc.setTramitTelefonica(jprocWF.getTramitTelefonica());
        }
        if (jprocWF.getUaInstructor() != null) {
            if (simplificado) {
                proc.setUaInstructor(jprocWF.getUaInstructor().toDTOSimple());
            } else {
                proc.setUaInstructor(jprocWF.getUaInstructor().toDTO());
            }

            //Obtenemos la info de lopd de la entidad asociada a la ua instructora
            JEntidad entidadInstructor = jprocWF.getUaInstructor().getEntidad();
            List<JEntidadTraduccion> descripcionEntidad = entidadInstructor != null ? entidadInstructor.getDescripcion() : null;
            if (descripcionEntidad != null) {
                Literal lopdInfoAdicional = new Literal();
                Literal lopdDerechos = new Literal();
                Literal lopdCabecera = new Literal();
                Literal lopdComun = new Literal();

                for (JEntidadTraduccion jtrad : descripcionEntidad) {
                    lopdInfoAdicional.add(new Traduccion(jtrad.getIdioma(), jtrad.getLopdDestinatario()));
                    lopdDerechos.add(new Traduccion(jtrad.getIdioma(), jtrad.getLopdDerechos()));
                    lopdCabecera.add(new Traduccion(jtrad.getIdioma(), jtrad.getLopdCabecera()));
                    lopdComun.add(new Traduccion(jtrad.getIdioma(), jtrad.getLopdComun()));
                }

                proc.setLopdInfoAdicional(lopdInfoAdicional);
                proc.setLopdDerechos(lopdDerechos);
                proc.setLopdCabecera(lopdCabecera);
                proc.setLopdComun(lopdComun);
            }
        }
        if (jprocWF.getUaCompetente() != null) {
            if (simplificado) {
                proc.setUaCompetente(jprocWF.getUaCompetente().toDTOSimple());
            } else {
                proc.setUaCompetente(jprocWF.getUaCompetente().toDTO());
            }
        }
        if (jprocWF.getFormaInicio() != null) {
            if (simplificado) {
                proc.setIniciacion(jprocWF.getFormaInicio().toDTOSimple());
            } else {
                proc.setIniciacion(tipoFormaInicioConverter.createDTO(jprocWF.getFormaInicio()));
            }
        }
        if (jprocWF.getSilencioAdministrativo() != null) {
            if (simplificado) {
                proc.setSilencio(jprocWF.getSilencioAdministrativo().createDTOSimple());
            } else {
                proc.setSilencio(tipoSilencioAdministrativoConverter.createDTO(jprocWF.getSilencioAdministrativo()));
            }
        }
        if (jprocWF.getTipoProcedimiento() != null) {
            if (simplificado) {
                proc.setTipoProcedimiento(jprocWF.getTipoProcedimiento().createDTOSimple());
            } else {
                proc.setTipoProcedimiento(tipoProcedimientoConverter.createDTO(jprocWF.getTipoProcedimiento()));
            }
        }
        if (jprocWF.getTipoVia() != null) {
            if (simplificado) {
                proc.setTipoVia(jprocWF.getTipoVia().createDTOSimple());
            } else {
                proc.setTipoVia(tipoViaConverter.createDTO(jprocWF.getTipoVia()));
            }
        }
        if (jprocWF.getDatosPersonalesLegitimacion() != null) {
            if (simplificado) {
                proc.setDatosPersonalesLegitimacion(jprocWF.getDatosPersonalesLegitimacion().createDTOSimple());
            } else {
                proc.setDatosPersonalesLegitimacion(tipoLegitimacionConverter.createDTO(jprocWF.getDatosPersonalesLegitimacion()));
            }
        }

        Literal nombreProcedimientoWorkFlow = new Literal();
        Literal requisitos = new Literal();
        Literal objeto = new Literal();
        Literal destinatarios = new Literal();
        Literal terminoResolucion = new Literal();
        Literal observaciones = new Literal();
        Literal keywords = new Literal();
        Literal lopdFinalidad = new Literal();
        Literal lopdDestinatario = new Literal();
        Literal urlPdu = new Literal();
        Literal uaResponsableLiteral = jprocWF.obtenerSeccionResponsableLiteral();

        if (jprocWF.getTraducciones() != null) {
            for (JProcedimientoWorkflowTraduccion trad : jprocWF.getTraducciones()) {
                nombreProcedimientoWorkFlow.add(new Traduccion(trad.getIdioma(), trad.getNombre()));
                requisitos.add(new Traduccion(trad.getIdioma(), trad.getRequisitos()));
                objeto.add(new Traduccion(trad.getIdioma(), trad.getObjeto()));
                destinatarios.add(new Traduccion(trad.getIdioma(), trad.getDestinatarios()));
                terminoResolucion.add(new Traduccion(trad.getIdioma(), trad.getTerminoResolucion()));
                observaciones.add(new Traduccion(trad.getIdioma(), trad.getObservaciones()));
                keywords.add(new Traduccion(trad.getIdioma(), trad.getKeywords()));
                lopdFinalidad.add(new Traduccion(trad.getIdioma(), trad.getLopdFinalidad()));
                lopdDestinatario.add(new Traduccion(trad.getIdioma(), trad.getLopdDestinatario()));
                urlPdu.add(new Traduccion(trad.getIdioma(), trad.getUrlPdu()));

            }
        }


        proc.setNombreProcedimientoWorkFlow(nombreProcedimientoWorkFlow);
        proc.setRequisitos(requisitos);
        proc.setObjeto(objeto);
        proc.setDestinatarios(destinatarios);
        proc.setTerminoResolucion(terminoResolucion);
        proc.setObservaciones(observaciones);
        proc.setKeywords(keywords);
        proc.setLopdFinalidad(lopdFinalidad);
        proc.setLopdDestinatario(lopdDestinatario);
        proc.setUrlPdu(urlPdu);
        proc.setUaResponsableLiteral(uaResponsableLiteral);

        if (!simplificado) {
            // Usar relaciones inversas en lugar de queries separadas
            List<TipoPublicoObjetivoEntidadGridDTO> publicosObjetivo = new ArrayList<>();
            if (jprocWF.getPublicosObjetivo() != null) {
                for (JProcedimientoPublicoObjectivo elemento : jprocWF.getPublicosObjetivo()) {
                    publicosObjetivo.add(elemento.toModel());
                }
            }
            proc.setPublicosObjetivo(publicosObjetivo);

            List<NormativaGridDTO> normativas = new ArrayList<>();
            if (jprocWF.getNormativas() != null) {
                for (JProcedimientoNormativa elemento : jprocWF.getNormativas()) {
                    normativas.add(elemento.toModelGrid());
                }
            }
            proc.setNormativas(normativas);

            proc.setDocumentos(getDocumentosByListaDocumentos(jprocWF.getListaDocumentos()));
            proc.setDocumentosLOPD(getDocumentosByListaDocumentos(jprocWF.getListaDocumentosLOPD()));

            List<CategoriaPDUGridDTO> categoriasPDU = new ArrayList<>();
            if (jprocWF.getCategoriasPDU() != null) {
                for (JProcedimientoCategoriaPDU elemento : jprocWF.getCategoriasPDU()) {
                    categoriasPDU.add(elemento.toModelGrid());
                }
            }
            proc.setCategoriasPDU(categoriasPDU);

            // Reordenamos por posicion
            Collections.sort(proc.getNormativas());
            Collections.sort(proc.getDocumentos());
            Collections.sort(proc.getCategoriasPDU());
        }

        if (simplificado) {
            proc.setTemas(new ArrayList<>());
        } else {
            if (jprocWF.getTemas() != null) {
                List<TemaGridDTO> temasDTO = new ArrayList<>();
                for (JTema tema : jprocWF.getTemas()) {
                    TemaGridDTO temaGridDTO = new TemaGridDTO();
                    temaGridDTO.setCodigo(tema.getCodigo());
                    temaGridDTO.setIdentificador(tema.getIdentificador());
                    temaGridDTO.setEntidad(tema.getEntidad().getCodigo());
                    temaGridDTO.setMathPath(tema.getMathPath());
                    if (tema.getTipoMateriaSIA() != null) {
                        temaGridDTO.setTipoMateriaSIA(converterSIA.createDTO(tema.getTipoMateriaSIA()));
                    }
                    if (tema.getTemaPadre() != null) {
                        temaGridDTO.setTemaPadre(tema.getTemaPadre().getIdentificador());
                    }
                    List<Traduccion> traducciones = new ArrayList<>();
                    for (JTemaTraduccion temaTraduccion : tema.getDescripcion()) {
                        traducciones.add(new Traduccion(temaTraduccion.getIdioma(), temaTraduccion.getDescripcion()));
                    }
                    Literal descripcion = new Literal();
                    descripcion.setTraducciones(traducciones);
                    temaGridDTO.setDescripcion(descripcion);

                    temasDTO.add(temaGridDTO);
                }
                proc.setTemas(temasDTO);
            }
        }

        if (proc instanceof ProcedimientoDTO) {

            if (simplificado) {
                ((ProcedimientoDTO) proc).setTramites(new ArrayList<>());
            } else {
                ((ProcedimientoDTO) proc).setTramites(this.convertTramitesFromEntity(jprocWF));

                Collections.sort(((ProcedimientoDTO) proc).getTramites());
                if (((ProcedimientoDTO) proc).getTramites() != null && !((ProcedimientoDTO) proc).getTramites().isEmpty()) {
                    for (ProcedimientoTramiteDTO tram : ((ProcedimientoDTO) proc).getTramites()) {
                        if (tram.getListaModelos() != null && !tram.getListaModelos().isEmpty()) {
                            Collections.sort(tram.getListaModelos());
                        }
                        if (tram.getListaDocumentos() != null && !tram.getListaDocumentos().isEmpty()) {
                            Collections.sort(tram.getListaDocumentos());
                        }
                    }

                }
            }
            ((ProcedimientoDTO) proc).setHabilitadoApoderado(jprocWF.isHabilitadoApoderado());
            ((ProcedimientoDTO) proc).setHabilitadoFuncionario(jprocWF.getHabilitadoFuncionario());
        }

        ((ProcedimientoBaseDTO) proc).setHabilitadoApoderado(jprocWF.isHabilitadoApoderado());
        ((ProcedimientoBaseDTO) proc).setHabilitadoFuncionario(jprocWF.getHabilitadoFuncionario());


        if (proc instanceof ServicioDTO) {
            ((ServicioDTO) proc).setTramitElectronica(jprocWF.isTramitElectronica());
            ((ServicioDTO) proc).setTramitPresencial(jprocWF.isTramitPresencial());
            ((ServicioDTO) proc).setTramitTelefonica(jprocWF.isTramitTelefonica());
            ((ServicioDTO) proc).setActivoLOPD(jprocWF.getActivoLOPD());

            if (jprocWF.getTramiteElectronico() != null) {
                TipoTramitacionDTO tipo = tipoTramitacionConverter.createDTO(jprocWF.getTramiteElectronico());
                ((ServicioDTO) proc).setTipoTramitacion(tipo);

            } else if (jprocWF.getTramiteElectronicoPlantilla() != null) {
                TipoTramitacionDTO tipo = tipoTramitacionConverter.createDTO(jprocWF.getTramiteElectronicoPlantilla());
                ((ServicioDTO) proc).setPlantillaSel(tipo);
            }

            if (jprocWF.getListaTasas() != null && !jprocWF.getListaTasas().isEmpty()) {
                JProcedimientoTasa jtasa = jprocWF.getListaTasas().get(0);
                TasaServicioDTO tasaDTO = new TasaServicioDTO();
                tasaDTO.setCodigo(jtasa.getCodigo());
                tasaDTO.setCodigoString(String.valueOf(jtasa.getCodigo()));
                tasaDTO.setIdentificador(Literal.createInstance());
                tasaDTO.setDescripcion(Literal.createInstance());
                tasaDTO.setFormaPago(Literal.createInstance());
                tasaDTO.setUrl(Literal.createInstance());

                if (jtasa.getTraducciones() != null) {
                    for (JProcedimientoTasaTraduccion jtrad : jtasa.getTraducciones()) {
                        tasaDTO.getIdentificador().add(new Traduccion(jtrad.getIdioma(), jtrad.getIdentificador()));
                        tasaDTO.getDescripcion().add(new Traduccion(jtrad.getIdioma(), jtrad.getDescripcion()));
                        tasaDTO.getFormaPago().add(new Traduccion(jtrad.getIdioma(), jtrad.getFormaPago()));
                        tasaDTO.getUrl().add(new Traduccion(jtrad.getIdioma(), jtrad.getUrl()));
                    }
                }
                ((ServicioDTO) proc).setTasaServicio(tasaDTO);
            }

        }

        proc.setIntegrarPdu(jprocWF.isIntegrarPdu());
        return proc;
    }

    @Override
    public ProcedimientoBaseDTO convertDTOExport(JProcedimientoWorkflow jprocWF) {
        long startTotal = System.currentTimeMillis();
        String startMsg = String.format("convertDTO start: codigoWF=%s simplificado=%s", jprocWF != null ? jprocWF.getCodigo() : null, false);
        LOG.info(startMsg);
        writeExportLog(startMsg);
        JProcedimiento jproc = jprocWF.getProcedimiento();
        ProcedimientoBaseDTO proc = createDTO(jproc);

        // JProcedimientoWorkflow jprocWF = procedimientoRepository.getWF(id,
        // Constantes.PROCEDIMIENTO_ENMODIFICACION);
        proc.setCodigoWF(jprocWF.getCodigo());
        proc.setFechaPublicacion(jprocWF.getFechaPublicacion());
        proc.setFechaCaducidad(jprocWF.getFechaCaducidad());
        proc.setFechaActualizacion(jproc.getFechaActualizacion());
        proc.setResponsableEmail(jprocWF.getResponsableEmail());
        proc.setIncidenciasEmail(jprocWF.getIncidenciasEmail());
        proc.setResponsableTelefono(jprocWF.getResponsableTelefono());
        proc.setWorkflow(TypeProcedimientoWorkflow.fromBoolean(jprocWF.getWorkflow()));
        proc.setEstado(TypeProcedimientoEstado.fromString(jprocWF.getEstado()));
        proc.setMensajes(jproc.getMensajes());
        proc.setResponsable(jprocWF.getResponsableNombre());
        proc.setLopdResponsable(jprocWF.getLopdResponsable());
        proc.setComun(jprocWF.getComun());

        if (jprocWF.getSeccionResponsable() != null) {
            proc.setSeccionResponsable(
                    seccionResponsableConverter.createDTO(jprocWF.getSeccionResponsable()));
        }
        if (jprocWF.getTramitElectronica() != null) {
            proc.setTramitElectronica(jprocWF.getTramitElectronica());
        }
        if (jprocWF.getTramitPresencial() != null) {
            proc.setTramitPresencial(jprocWF.getTramitPresencial());
        }
        if (jprocWF.getTramitTelefonica() != null) {
            proc.setTramitTelefonica(jprocWF.getTramitTelefonica());
        }
        if (jprocWF.getUaInstructor() != null) {
            proc.setUaInstructor(jprocWF.getUaInstructor().toDTO());

            //Obtenemos la info de lopd de la entidad asociada a la ua instructora
            if (jprocWF.getUaInstructor().getEntidad() != null && jprocWF.getUaInstructor().getEntidad().getDescripcion() != null) {
                Literal lopdInfoAdicional = new Literal();
                Literal lopdDerechos = new Literal();
                Literal lopdCabecera = new Literal();
                Literal lopdComun = new Literal();

                for (JEntidadTraduccion jtrad : jprocWF.getUaInstructor().getEntidad().getDescripcion()) {
                    lopdInfoAdicional.add(new Traduccion(jtrad.getIdioma(), jtrad.getLopdDestinatario()));
                    lopdDerechos.add(new Traduccion(jtrad.getIdioma(), jtrad.getLopdDerechos()));
                    lopdCabecera.add(new Traduccion(jtrad.getIdioma(), jtrad.getLopdCabecera()));
                    lopdComun.add(new Traduccion(jtrad.getIdioma(), jtrad.getLopdComun()));
                }

                proc.setLopdInfoAdicional(lopdInfoAdicional);
                proc.setLopdDerechos(lopdDerechos);
                proc.setLopdCabecera(lopdCabecera);
                proc.setLopdComun(lopdComun);
            }
        }
        if (jprocWF.getUaCompetente() != null) {
            proc.setUaCompetente(jprocWF.getUaCompetente().toDTO());
        }
        if (jprocWF.getFormaInicio() != null) {
            proc.setIniciacion(tipoFormaInicioConverter.createDTO(jprocWF.getFormaInicio()));
        }
        if (jprocWF.getSilencioAdministrativo() != null) {
            proc.setSilencio(tipoSilencioAdministrativoConverter.createDTO(jprocWF.getSilencioAdministrativo()));
        }
        if (jprocWF.getTipoProcedimiento() != null) {
            proc.setTipoProcedimiento(tipoProcedimientoConverter.createDTO(jprocWF.getTipoProcedimiento()));
        }
        if (jprocWF.getTipoVia() != null) {
            proc.setTipoVia(tipoViaConverter.createDTO(jprocWF.getTipoVia()));
        }
        if (jprocWF.getDatosPersonalesLegitimacion() != null) {
            proc.setDatosPersonalesLegitimacion(tipoLegitimacionConverter.createDTO(jprocWF.getDatosPersonalesLegitimacion()));
        }

        Literal nombreProcedimientoWorkFlow = new Literal();
        Literal requisitos = new Literal();
        Literal objeto = new Literal();
        Literal destinatarios = new Literal();
        Literal terminoResolucion = new Literal();
        Literal observaciones = new Literal();
        Literal keywords = new Literal();
        Literal lopdFinalidad = new Literal();
        Literal lopdDestinatario = new Literal();
        Literal urlPdu = new Literal();
        Literal uaResponsableLiteral = jprocWF.obtenerSeccionResponsableLiteral();

        if (jprocWF.getTraducciones() != null) {
            for (JProcedimientoWorkflowTraduccion trad : jprocWF.getTraducciones()) {
                nombreProcedimientoWorkFlow.add(new Traduccion(trad.getIdioma(), trad.getNombre()));
                requisitos.add(new Traduccion(trad.getIdioma(), trad.getRequisitos()));
                objeto.add(new Traduccion(trad.getIdioma(), trad.getObjeto()));
                destinatarios.add(new Traduccion(trad.getIdioma(), trad.getDestinatarios()));
                terminoResolucion.add(new Traduccion(trad.getIdioma(), trad.getTerminoResolucion()));
                observaciones.add(new Traduccion(trad.getIdioma(), trad.getObservaciones()));
                keywords.add(new Traduccion(trad.getIdioma(), trad.getKeywords()));
                lopdFinalidad.add(new Traduccion(trad.getIdioma(), trad.getLopdFinalidad()));
                lopdDestinatario.add(new Traduccion(trad.getIdioma(), trad.getLopdDestinatario()));
                urlPdu.add(new Traduccion(trad.getIdioma(), trad.getUrlPdu()));
            }
        }
        proc.setNombreProcedimientoWorkFlow(nombreProcedimientoWorkFlow);
        proc.setRequisitos(requisitos);
        proc.setObjeto(objeto);
        proc.setDestinatarios(destinatarios);
        proc.setTerminoResolucion(terminoResolucion);
        proc.setObservaciones(observaciones);
        proc.setKeywords(keywords);
        proc.setLopdFinalidad(lopdFinalidad);
        proc.setLopdDestinatario(lopdDestinatario);
        proc.setUrlPdu(urlPdu);
        proc.setUaResponsableLiteral(uaResponsableLiteral);

        proc.setPublicosObjetivo(getTipoPubObjEntByWF(proc.getCodigoWF()));
        proc.setNormativas(getNormativasByWF(proc.getCodigoWF()));
        proc.setDocumentos(getDocumentosByListaDocumentos(jprocWF.getListaDocumentos()));
        proc.setDocumentosLOPD(getDocumentosByListaDocumentos(jprocWF.getListaDocumentosLOPD()));
        proc.setCategoriasPDU(getCategoriasPDUByWF(proc.getCodigoWF()));

        // Reordenamos por posicion
        Collections.sort(proc.getNormativas());
        Collections.sort(proc.getDocumentos());
        Collections.sort(proc.getCategoriasPDU());

        if (jprocWF.getTemas() != null) {
            List<TemaGridDTO> temasDTO = new ArrayList<>();
            for (JTema tema : jprocWF.getTemas()) {
                TemaGridDTO temaGridDTO = new TemaGridDTO();
                temaGridDTO.setCodigo(tema.getCodigo());
                temaGridDTO.setIdentificador(tema.getIdentificador());
                temaGridDTO.setEntidad(tema.getEntidad().getCodigo());
                temaGridDTO.setMathPath(tema.getMathPath());
                if (tema.getTipoMateriaSIA() != null) {
                    temaGridDTO.setTipoMateriaSIA(converterSIA.createDTO(tema.getTipoMateriaSIA()));
                }
                if (tema.getTemaPadre() != null) {
                    temaGridDTO.setTemaPadre(tema.getTemaPadre().getIdentificador());
                }
                List<Traduccion> traducciones = new ArrayList<>();
                for (JTemaTraduccion temaTraduccion : tema.getDescripcion()) {
                    traducciones.add(new Traduccion(temaTraduccion.getIdioma(), temaTraduccion.getDescripcion()));
                }
                Literal descripcion = new Literal();
                descripcion.setTraducciones(traducciones);
                temaGridDTO.setDescripcion(descripcion);

                temasDTO.add(temaGridDTO);
            }
            proc.setTemas(temasDTO);
        }

        if (proc instanceof ProcedimientoDTO) {
            ((ProcedimientoDTO) proc).setTramites(this.getTramitesByWF(proc.getCodigoWF()));

            Collections.sort(((ProcedimientoDTO) proc).getTramites());
            if (((ProcedimientoDTO) proc).getTramites() != null && !((ProcedimientoDTO) proc).getTramites().isEmpty()) {
                for (ProcedimientoTramiteDTO tram : ((ProcedimientoDTO) proc).getTramites()) {
                    if (tram.getListaModelos() != null && !tram.getListaModelos().isEmpty()) {
                        Collections.sort(tram.getListaModelos());
                    }
                    if (tram.getListaDocumentos() != null && !tram.getListaDocumentos().isEmpty()) {
                        Collections.sort(tram.getListaDocumentos());
                    }
                }
            }
            ((ProcedimientoDTO) proc).setHabilitadoApoderado(jprocWF.isHabilitadoApoderado());
            ((ProcedimientoDTO) proc).setHabilitadoFuncionario(jprocWF.getHabilitadoFuncionario());
        }

        ((ProcedimientoBaseDTO) proc).setHabilitadoApoderado(jprocWF.isHabilitadoApoderado());
        ((ProcedimientoBaseDTO) proc).setHabilitadoFuncionario(jprocWF.getHabilitadoFuncionario());


        if (proc instanceof ServicioDTO) {
            ((ServicioDTO) proc).setTramitElectronica(jprocWF.isTramitElectronica());
            ((ServicioDTO) proc).setTramitPresencial(jprocWF.isTramitPresencial());
            ((ServicioDTO) proc).setTramitTelefonica(jprocWF.isTramitTelefonica());
            ((ServicioDTO) proc).setActivoLOPD(jprocWF.getActivoLOPD());

            if (jprocWF.getTramiteElectronico() != null) {
                TipoTramitacionDTO tipo = tipoTramitacionConverter.createDTO(jprocWF.getTramiteElectronico());
                ((ServicioDTO) proc).setTipoTramitacion(tipo);

            } else if (jprocWF.getTramiteElectronicoPlantilla() != null) {
                TipoTramitacionDTO tipo = tipoTramitacionConverter.createDTO(jprocWF.getTramiteElectronicoPlantilla());
                ((ServicioDTO) proc).setPlantillaSel(tipo);
            }

            if (jprocWF.getListaTasas() != null && !jprocWF.getListaTasas().isEmpty()) {
                JProcedimientoTasa jtasa = jprocWF.getListaTasas().get(0);
                TasaServicioDTO tasaDTO = new TasaServicioDTO();
                tasaDTO.setCodigo(jtasa.getCodigo());
                tasaDTO.setCodigoString(String.valueOf(jtasa.getCodigo()));
                tasaDTO.setIdentificador(Literal.createInstance());
                tasaDTO.setDescripcion(Literal.createInstance());
                tasaDTO.setFormaPago(Literal.createInstance());
                tasaDTO.setUrl(Literal.createInstance());

                if (jtasa.getTraducciones() != null) {
                    for (JProcedimientoTasaTraduccion jtrad : jtasa.getTraducciones()) {
                        tasaDTO.getIdentificador().add(new Traduccion(jtrad.getIdioma(), jtrad.getIdentificador()));
                        tasaDTO.getDescripcion().add(new Traduccion(jtrad.getIdioma(), jtrad.getDescripcion()));
                        tasaDTO.getFormaPago().add(new Traduccion(jtrad.getIdioma(), jtrad.getFormaPago()));
                        tasaDTO.getUrl().add(new Traduccion(jtrad.getIdioma(), jtrad.getUrl()));
                    }
                }
                ((ServicioDTO) proc).setTasaServicio(tasaDTO);
            }

        }

        proc.setIntegrarPdu(jprocWF.isIntegrarPdu());
        long duration = System.currentTimeMillis() - startTotal;
        String endMsg = String.format("convertDTO total time: %d ms", duration);
        LOG.info(endMsg);
        writeExportLog(endMsg);

        long calls = convertDtoCalls.incrementAndGet();
        long total = convertDtoTotalTime.addAndGet(duration);
        long avg = total / calls;
        String avgMsg = String.format("convertDTO media: %d ms en %d llamadas", avg, calls);
        LOG.info(avgMsg);
        writeExportLog(avgMsg);
        return proc;
    }

    @Override
    public String obtenerIdiomaEntidad(Long codigoProc) {
        Query query = entityManager.createQuery("select j.uaInstructor.entidad.idiomaDefectoRest from JProcedimientoWorkflow j where j.procedimiento.codigo = :codigoProc ");
        query.setParameter("codigoProc", codigoProc);
        List<String> idiomas = query.getResultList();
        if (idiomas != null && !idiomas.isEmpty()) {
            return idiomas.get(0);
        }


        query = entityManager.createQuery("select j.uaCompetente.entidad.idiomaDefectoRest from JProcedimientoWorkflow j where j.procedimiento.codigo = :codigoProc ");
        query.setParameter("codigoProc", codigoProc);
        idiomas = query.getResultList();
        if (idiomas != null && !idiomas.isEmpty()) {
            return idiomas.get(0);
        }


        //Hay que pasar un idioma a la fuerza
        return "ca";

    }

    @Override
    public boolean checkExisteWF(Long id, boolean tipoWF) {
        String sql = "SELECT COUNT (j) FROM JProcedimientoWorkflow j WHERE j.procedimiento.codigo = :codigo and j.workflow = :wf";
        Query query = entityManager.createQuery(sql, Long.class);
        query.setParameter("codigo", id);
        query.setParameter("wf", tipoWF);
        return (Long) query.getSingleResult() > 0;
    }

    @Override
    public JTipoTramitacion guardarTipoTramitacion(JTipoTramitacion tramiteElectronico) {
        if (tramiteElectronico == null) {
            return null;
        }

        // Utilizado en la clonacion: el tipo propio del procedimiento/servicio
        // debe tener un PRES_CODIGO nuevo, incluso si comparte tramiteId con el origen.
        // Las plantillas no pasan por este metodo: se referencian directamente.
        if (tramiteElectronico.getCodigo() != null) {
            throw new IllegalArgumentException("El tipo de tramitacion clonado ya tiene codigo");
        }
        entityManager.persist(tramiteElectronico);
        return tramiteElectronico;
    }

    @Override
    public List<Long> revisarProcsPublicadosSIACaducados(Long idEntidad) {
        String sql = "SELECT j.procedimiento.codigo FROM JProcedimientoWorkflow j WHERE j.estado like '" + TypeProcedimientoEstado.PUBLICADO.toString() + "' AND j.procedimiento.estadoSIA LIKE 'A' AND j.procedimiento.tipo LIKE 'P' AND j.fechaCaducidad < CURRENT_DATE AND j.uaCompetente.entidad.codigo = :codigo";
        Query query = entityManager.createQuery(sql, Long.class);
        List<Long> lista = query.setParameter("codigo", idEntidad).getResultList();
        return lista != null ? lista : List.of();
    }

    @Override
    public List<Long> revisarServsPublicadosSIACaducados(Long idEntidad) {
        String sql = "SELECT j.procedimiento.codigo FROM JProcedimientoWorkflow j WHERE j.estado like '" + TypeProcedimientoEstado.PUBLICADO.toString() + "' AND j.procedimiento.estadoSIA LIKE 'A' AND j.procedimiento.tipo LIKE 'S' AND j.fechaCaducidad < CURRENT_DATE AND j.uaCompetente.entidad.codigo = :codigo";
        Query query = entityManager.createQuery(sql, Long.class);
        List<Long> lista = query.setParameter("codigo", idEntidad).getResultList();
        return lista != null ? lista : List.of();
    }

    @Override
    public Date getFechaPublicacionByCodigo(Long codigo) {
        String sql = "SELECT jw.fechaPublicacion FROM JProcedimiento j, JProcedimientoWorkflow jw WHERE j.codigo = :codigo AND j.codigo = jw.procedimiento.codigo AND jw.workflow = false";
        Query query = entityManager.createQuery(sql, Date.class);
        query.setParameter("codigo", codigo);
        List<Date> fechas = query.getResultList();
        if (fechas != null && !fechas.isEmpty()) {
            return fechas.get(0);
        }
        return null;
    }

    @Override
    public String getWorkflowEstados(Long codigo) {
        /** Obtiene el estado de WORKFLOW definitivo y modificado del procedimiento y los concatena (teniendo en cuenta que puede no existir alguno de los dos) */
        String sql = "SELECT jw.estado FROM JProcedimientoWorkflow jw WHERE jw.procedimiento.codigo = :codigo ORDER BY jw.workflow ASC";
        Query query = entityManager.createQuery(sql.toString(), String.class);
        query.setParameter("codigo", codigo);
        List<String> estados = query.getResultList();
        if (estados != null && !estados.isEmpty()) {
            if (estados.size() == 2) {
                return estados.get(0) + estados.get(1);
            } else if (estados.get(0) != null) {
                return estados.get(0);
            } else if (estados.get(1) != null) {
                return estados.get(1);
            }
        }
        return null;
    }

}
