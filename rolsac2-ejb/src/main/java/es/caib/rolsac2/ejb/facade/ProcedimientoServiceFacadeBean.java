package es.caib.rolsac2.ejb.facade;

import es.caib.rolsac2.commons.plugins.indexacion.api.IPluginIndexacion;
import es.caib.rolsac2.commons.plugins.indexacion.api.model.DataIndexacion;
import es.caib.rolsac2.commons.plugins.indexacion.api.model.IndexFile;
import es.caib.rolsac2.commons.plugins.indexacion.api.model.PathUA;
import es.caib.rolsac2.commons.plugins.indexacion.api.model.ResultadoAccion;
import es.caib.rolsac2.commons.plugins.sia.api.model.ResultadoSIA;
import es.caib.rolsac2.ejb.facade.procesos.sia.SiaCumpleDatos;
import es.caib.rolsac2.ejb.facade.procesos.sia.SiaEnviableResultado;
import es.caib.rolsac2.ejb.facade.procesos.sia.SiaMessages;
import es.caib.rolsac2.ejb.facade.procesos.sia.SiaUtils;
import es.caib.rolsac2.ejb.facade.procesos.solr.CastUtil;
import es.caib.rolsac2.ejb.interceptor.ExceptionTranslate;
import es.caib.rolsac2.ejb.interceptor.Logged;
import es.caib.rolsac2.ejb.util.JSONUtil;
import es.caib.rolsac2.ejb.util.JSONUtilException;
import es.caib.rolsac2.persistence.converter.*;
import es.caib.rolsac2.persistence.model.*;
import es.caib.rolsac2.persistence.model.traduccion.JProcedimientoTasaTraduccion;
import es.caib.rolsac2.persistence.model.traduccion.JProcedimientoWorkflowTraduccion;
import es.caib.rolsac2.persistence.repository.*;
import es.caib.rolsac2.service.exception.*;
import es.caib.rolsac2.service.facade.ModoConsultaServiceFacade;
import es.caib.rolsac2.service.facade.ProcedimientoServiceFacade;
import es.caib.rolsac2.service.facade.SeccionResponsableServiceFacade;
import es.caib.rolsac2.service.model.*;
import es.caib.rolsac2.service.model.auditoria.AuditoriaCambio;
import es.caib.rolsac2.service.model.auditoria.AuditoriaGridDTO;
import es.caib.rolsac2.service.model.auditoria.AuditoriaValorCampo;
import es.caib.rolsac2.service.model.auditoria.ConstantesAuditoria;
import es.caib.rolsac2.service.model.exportar.ExportarDatos;
import es.caib.rolsac2.service.model.filtro.ProcedimientoDocumentoFiltro;
import es.caib.rolsac2.service.model.filtro.ProcedimientoFiltro;
import es.caib.rolsac2.service.model.filtro.ProcedimientoTramiteFiltro;
import es.caib.rolsac2.service.model.types.*;
import es.caib.rolsac2.service.model.util.SiaCumpleEnviable;
import es.caib.rolsac2.service.utils.AuditoriaUtil;
import es.caib.rolsac2.service.utils.UtilPDU;
import org.jboss.ejb3.annotation.TransactionTimeout;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.annotation.security.PermitAll;
import javax.annotation.security.RolesAllowed;
import javax.ejb.Local;
import javax.ejb.Stateless;
import javax.ejb.TransactionAttribute;
import javax.ejb.TransactionAttributeType;
import javax.inject.Inject;
import java.util.*;
import java.util.concurrent.TimeUnit;

/**
 * Implementación de los casos de uso de mantenimiento de personal. Es
 * responsabilidad de esta caap definir el limite de las transacciones y la
 * seguridad.
 * <p>
 * Les excepcions específiques es llancen mitjançant
 * l'{@link ExceptionTranslate} que transforma els errors JPA amb les excepcions
 * de servei com la {@link RecursoNoEncontradoException}
 *
 * @author Indra
 */
@Logged
@ExceptionTranslate
@Stateless
@Local(ProcedimientoServiceFacade.class)
@TransactionAttribute(TransactionAttributeType.REQUIRES_NEW)
public class ProcedimientoServiceFacadeBean implements ProcedimientoServiceFacade {

    private static final Logger LOG = LoggerFactory.getLogger(ProcedimientoServiceFacade.class);

    private static final int EXPORT_BATCH_SIZE = 100;

    @Inject
    ProcedimientoRepository procedimientoRepository;

    @Inject
    UnidadAdministrativaRepository uaRepository;

    @Inject
    EntidadRaizRepository entidadRaizRepository;

    @Inject
    TipoTramitacionRepository tipoTramitacionRepository;

    @Inject
    IndexacionRepository indexacionRepository;

    @Inject
    IndexacionSIARepository indexacionSIARepository;

    @Inject
    IndexacionPDURepository indexacionPDURepository;

    @Inject
    PlatTramitElectronicaConverter platTramitElectronicaConverter;

    @Inject
    TipoFormaInicioConverter tipoFormaInicioConverter;

    @Inject
    ProcedimientoAuditoriaConverter procedimientoAuditoriaConverter;

    @Inject
    TipoSilencioAdministrativoConverter tipoSilencioAdministrativoConverter;

    @Inject
    TipoProcedimientoConverter tipoProcedimientoConverter;

    @Inject
    TipoViaConverter tipoViaConverter;

    @Inject
    TemaConverter temaConverter;

    @Inject
    TipoTramitacionConverter tipoTramitacionConverter;

    @Inject
    TipoLegitimacionConverter tipoLegitimacionConverter;

    @Inject
    ProcedimientoTramiteConverter procedimientoTramiteConverter;

    @Inject
    ProcedimientoTramiteRepository procedimientoTramiteRepository;

    @Inject
    ProcedimientoDocumentoRepository procedimientoDocumentoRepository;

    @Inject
    FicheroExternoRepository ficheroExternoRepository;

    @Inject
    TemaRepository temaRepository;

    @Inject
    ProcedimientoAuditoriaRepository auditoriaRepository;

    @Inject
    SeccionResponsableRepository seccionResponsableRepository;

    @Inject
    SeccionResponsableServiceFacade seccionResponsableService;

    @Inject
    SeccionResponsableConverter seccionResponsableConverter;

    @Inject
    ModoConsultaServiceFacade modoConsultaServiceFacade;

    @Override
    @RolesAllowed({TypePerfiles.ADMINISTRADOR_CONTENIDOS_VALOR, TypePerfiles.ADMINISTRADOR_ENTIDAD_VALOR, TypePerfiles.SUPER_ADMINISTRADOR_VALOR, TypePerfiles.GESTOR_VALOR, TypePerfiles.INFORMADOR_VALOR})
    public Long create(ProcedimientoBaseDTO dto, TypePerfiles perfil, String ruta) throws RecursoNoEncontradoException, DatoDuplicadoException {
        modoConsultaServiceFacade.comprobarEscrituraPermitida();
        return create(dto, perfil, true, ruta);
    }

    private Long create(ProcedimientoBaseDTO dto, TypePerfiles perfil, boolean conAuditoria, String ruta) throws RecursoNoEncontradoException, DatoDuplicadoException {
        // Comprovam que el codigo no existeix ja
        if (dto.getCodigoWF() != null) {
            throw new DatoDuplicadoException(dto.getCodigo());
        }

        JProcedimientoWorkflow jProcWF = new JProcedimientoWorkflow();
        mergear(jProcWF, dto);
        List<JProcedimientoWorkflowTraduccion> traducciones = crearTraducciones(dto, jProcWF);

        JProcedimiento jProcedimiento;
        if (dto.getCodigo() == null) {
            jProcedimiento = new JProcedimiento();
            if (dto instanceof ProcedimientoDTO) {
                jProcedimiento.setTipo(Constantes.PROCEDIMIENTO);
            }
            if (dto instanceof ServicioDTO) {
                jProcedimiento.setTipo(Constantes.SERVICIO);
            }
        } else {
            jProcedimiento = procedimientoRepository.findById(dto.getCodigo());
        }
        jProcedimiento.setFechaActualizacion(new Date());

        procedimientoRepository.create(jProcedimiento);
        dto.setCodigo(jProcedimiento.getCodigo());
        jProcWF.setProcedimiento(jProcedimiento);
        jProcWF.setTraducciones(traducciones);

        // Añadimos los temas asociados al DTO
        Set<JTema> temas = new HashSet<>();
        if (dto.getTemas() != null) {
            for (TemaGridDTO tema : dto.getTemas()) {
                JTema jTema = temaRepository.getReference(tema.getCodigo());
                temas.add(jTema);
            }
        }
        jProcWF.setTemas(temas);

        procedimientoRepository.createWF(jProcWF);

        procedimientoRepository.mergePublicoObjetivoProcWF(jProcWF.getCodigo(), dto.getPublicosObjetivo());
        procedimientoRepository.mergeNormativaProcWF(jProcWF.getCodigo(), dto.getNormativas());
        procedimientoRepository.mergeCategoriasPDUProcWF(jProcWF.getCodigo(), dto.getCategoriasPDU());
        if (dto instanceof ServicioDTO) {
            procedimientoRepository.mergeTasaServicio(jProcWF.getCodigo(), ((ServicioDTO) dto).getTasaServicio());
        }
        procedimientoRepository.mergeDocumentos(jProcWF.getCodigo(), jProcWF.getListaDocumentos() == null ? null : jProcWF.getListaDocumentos().getCodigo(), false, dto.getDocumentos(), ruta);
        procedimientoRepository.mergeDocumentos(jProcWF.getCodigo(), jProcWF.getListaDocumentosLOPD() == null ? null : jProcWF.getListaDocumentosLOPD().getCodigo(), true, dto.getDocumentosLOPD(), ruta);
        if (dto instanceof ProcedimientoDTO) {
            List<ProcedimientoTramiteDTO> tramites = ((ProcedimientoDTO) dto).getTramites();

            // Si procedimiento es común el organo competente para la tramitación tiene que ser el organo intructor
            if (dto.esComun()) {
                if (tramites != null && !tramites.isEmpty()) {
                    tramites.forEach(t -> t.setUnidadAdministrativa(dto.getUaInstructor()));
                }

            }
            procedimientoRepository.mergeTramitesProcWF(jProcWF.getCodigo(), tramites, ruta);
        }
        dto.setCodigoWF(jProcWF.getCodigo());
        ProcedimientoBaseDTO dtoAntiguo = ProcedimientoBaseDTO.createInstance(dto.getNombreProcedimientoWorkFlow().getIdiomas());
        if (conAuditoria) {
            crearAuditoria(dtoAntiguo, dto, perfil, "auditoria.flujo.CREAR", TypeAccionAuditoria.ALTA.toString(), ruta);
        }
        // return jProcedimiento.getCodigo();
        return jProcWF.getCodigo();
    }

    private List<JProcedimientoWorkflowTraduccion> crearTraducciones(ProcedimientoBaseDTO dto, JProcedimientoWorkflow jProcWF) {
        List<JProcedimientoWorkflowTraduccion> traducciones = new ArrayList<>();
        for (final String idioma : dto.getNombreProcedimientoWorkFlow().getIdiomas()) {
            JProcedimientoWorkflowTraduccion trad = new JProcedimientoWorkflowTraduccion();
            trad.setProcedimientoWorkflow(jProcWF);
            trad.setIdioma(idioma);
            mergeTraduccion(trad, dto);
            traducciones.add(trad);
        }
        return traducciones;
    }

    private void mergear(JProcedimientoWorkflow jProcWF, ProcedimientoBaseDTO dto) {
        jProcWF.setWorkflow(dto.getWorkflow().getValor());
        jProcWF.setFechaCaducidad(dto.getFechaCaducidad());
        jProcWF.setFechaPublicacion(dto.getFechaPublicacion());
        jProcWF.setEstado(dto.getEstado().toString());
        jProcWF.setInterno(dto.isInterno());
        jProcWF.setResponsableEmail(dto.getResponsableEmail());
        jProcWF.setIncidenciasEmail(dto.getIncidenciasEmail());
        jProcWF.setResponsableNombre(dto.getResponsable());
        jProcWF.setResponsableTelefono(dto.getResponsableTelefono());
        jProcWF.setUaInstructor(uaRepository.findJUAById(dto.getUaInstructor()));
        jProcWF.setUaCompetente(uaRepository.findJUAById(dto.getUaCompetente()));
        jProcWF.setFormaInicio(tipoFormaInicioConverter.createEntity(dto.getIniciacion()));
        jProcWF.setSilencioAdministrativo(tipoSilencioAdministrativoConverter.createEntity(dto.getSilencio()));
        jProcWF.setTipoProcedimiento(tipoProcedimientoConverter.createEntity(dto.getTipoProcedimiento()));
        jProcWF.setTipoVia(tipoViaConverter.createEntity(dto.getTipoVia()));
        jProcWF.setDatosPersonalesLegitimacion(tipoLegitimacionConverter.createEntity(dto.getDatosPersonalesLegitimacion()));
        jProcWF.setLopdResponsable(dto.getLopdResponsable());

        jProcWF.setComun(dto.getComun());
        // Actualizamos temas
        Set<JTema> temas = new HashSet<>();
        if (dto.getTemas() != null) {
            for (TemaGridDTO tema : dto.getTemas()) {
                JTema jTema = temaRepository.getReference(tema.getCodigo());
                temas.add(jTema);
            }
        }

        if (jProcWF.getTemas() == null) {
            jProcWF.setTemas(new HashSet<>());
        }
        jProcWF.getTemas().clear();
        jProcWF.getTemas().addAll(temas);

        jProcWF.setIntegrarPdu(dto.isIntegrarPdu());

        SeccionResponsableDTO propuesta = dto.getPropuestaSeccionResponsable();
        JSeccionResponsable seccionActual = jProcWF.getSeccionResponsable();
        if (seccionActual != null
                && TypeEstadoSeccionResp.PENDIENTE.getCode().equals(seccionActual.getEstado())
                && (propuesta != null || dto.getSeccionResponsable() == null
                || !Objects.equals(seccionActual.getCodigo(), dto.getSeccionResponsable().getCodigo()))) {
            throw new SeccionResponsablePendienteException();
        }

        if (propuesta != null) {
            JSeccionResponsable seccion;
            if (propuesta.getCodigo() == null) {
                // Mantener la compatibilidad con propuestas sin persistir de otros clientes.
                Long codigoPropuesta = seccionResponsableService.crearPropuestaEnTransaccion(propuesta);
                seccion = seccionResponsableRepository.findById(codigoPropuesta);
            } else {
                // Ya se guardó desde el diálogo: asociar la existente, sin volver a crearla.
                // Bloquearla para evitar que se deniegue o elimine durante la asociación.
                seccion = seccionResponsableRepository.findByIdParaActualizar(propuesta.getCodigo());
            }

            if (seccion == null) {
                throw new RecursoNoEncontradoException();
            }

            if (propuesta.getCodigo() != null) {
                // Si la descripción o el estado cambió mientras el formulario estaba abierto,
                // utilizar los datos actuales también en la auditoría.
                dto.setPropuestaSeccionResponsable(seccionResponsableConverter.createDTO(seccion));
            }
            jProcWF.setSeccionResponsable(seccion);
        } else {
            SeccionResponsableDTO seccionDTO = dto.getSeccionResponsable();
            if (seccionDTO == null) {
                jProcWF.setSeccionResponsable(null);
            } else {
                if (seccionDTO.getCodigo() == null) {
                    throw new IllegalArgumentException("La sección responsable seleccionada no tiene código");
                }

                JSeccionResponsable seccion = seccionResponsableRepository.findById(seccionDTO.getCodigo());

                if (seccion == null) {
                    throw new RecursoNoEncontradoException();
                }

                jProcWF.setSeccionResponsable(seccion);
            }
        }


        if (dto instanceof ProcedimientoDTO) {
            jProcWF.setHabilitadoApoderado(dto.isHabilitadoApoderado());
            jProcWF.setHabilitadoFuncionario(dto.getHabilitadoFuncionario());
        }
        if (dto instanceof ServicioDTO) {
            jProcWF.setActivoLOPD(((ServicioDTO) dto).isActivoLOPD());
            jProcWF.setTramitElectronica(dto.isTramitElectronica());
            jProcWF.setTramitPresencial(dto.isTramitPresencial());
            jProcWF.setTramitTelefonica(dto.isTramitTelefonica());
            if (((ServicioDTO) dto).getPlantillaSel() != null || ((ServicioDTO) dto).getTipoTramitacion() != null) {
                JTipoTramitacion jTipoTramitacion = null;
                if (((ServicioDTO) dto).getPlantillaSel() != null && ((ServicioDTO) dto).getPlantillaSel().getCodigo() != null) {
                    jTipoTramitacion = tipoTramitacionRepository.findById(((ServicioDTO) dto).getPlantillaSel().getCodigo());
                    jProcWF.setTramiteElectronicoPlantilla(jTipoTramitacion);
                    if (jProcWF.getTramiteElectronico() != null && jProcWF.getTramiteElectronico().getCodigo() != null) {
                        tipoTramitacionRepository.borrarByServicio(jProcWF.getCodigo(), jProcWF.getTramiteElectronico().getCodigo());
                    }
                    jProcWF.setTramiteElectronico(null);
                } else if (((ServicioDTO) dto).getTipoTramitacion() != null) {
                    if (((ServicioDTO) dto).getTipoTramitacion().getCodigo() == null) {
                        jTipoTramitacion = tipoTramitacionConverter.createEntity(((ServicioDTO) dto).getTipoTramitacion());
                        tipoTramitacionRepository.create(jTipoTramitacion);
                    } else {
                        jTipoTramitacion = tipoTramitacionRepository.findById(((ServicioDTO) dto).getTipoTramitacion().getCodigo());
                        jTipoTramitacion.merge(((ServicioDTO) dto).getTipoTramitacion());
                        if (((ServicioDTO) dto).getTipoTramitacion().getCodPlatTramitacion() == null) {
                            jTipoTramitacion.setCodPlatTramitacion(null);
                        } else {
                            JPlatTramitElectronica jplataforma = platTramitElectronicaConverter.createEntity(((ServicioDTO) dto).getTipoTramitacion().getCodPlatTramitacion());
                            // JPlatTramitElectronica jplataforma =
                            // entityManager.find(JPlatTramitElectronica.class,
                            // elemento.getTipoTramitacion().getCodPlatTramitacion().getCodigo());
                            jTipoTramitacion.setCodPlatTramitacion(jplataforma);
                        }
                        tipoTramitacionRepository.update(jTipoTramitacion);
                    }
                    jProcWF.setTramiteElectronicoPlantilla(null);
                    jProcWF.setTramiteElectronico(jTipoTramitacion);

                    if (((ServicioDTO) dto).getTipoTramitacion().getCodigo() == null) {
                        jTipoTramitacion = tipoTramitacionConverter.createEntity(((ServicioDTO) dto).getTipoTramitacion());
                        jTipoTramitacion = tipoTramitacionRepository.crearActualizar(jTipoTramitacion);
                        jProcWF.setTramiteElectronicoPlantilla(null);
                        jProcWF.setTramiteElectronico(jTipoTramitacion);
                    } else {
                        jTipoTramitacion = tipoTramitacionRepository.findById(((ServicioDTO) dto).getTipoTramitacion().getCodigo());
                        jTipoTramitacion.merge(((ServicioDTO) dto).getTipoTramitacion());
                        jTipoTramitacion.setPlantilla(false);
                        jTipoTramitacion = tipoTramitacionRepository.crearActualizar(jTipoTramitacion);
                    }

                }
            } else {
                jProcWF.setTramiteElectronicoPlantilla(null);
                if (jProcWF.getTramiteElectronico() != null && jProcWF.getTramiteElectronico().getCodigo() != null) {
                    //JTipoTramitacion jTipoProcedimiento = jProcWF.getTramiteElectronico();
                    tipoTramitacionRepository.borrarByServicio(jProcWF.getCodigo(), jProcWF.getTramiteElectronico().getCodigo());
                    //tipoTramitacionRepository.delete(jProcWF.getTramiteElectronico());
                }
                jProcWF.setTramiteElectronico(null);
            }
        }

    }

    @Override
    @RolesAllowed({TypePerfiles.ADMINISTRADOR_CONTENIDOS_VALOR, TypePerfiles.ADMINISTRADOR_ENTIDAD_VALOR, TypePerfiles.SUPER_ADMINISTRADOR_VALOR, TypePerfiles.GESTOR_VALOR, TypePerfiles.INFORMADOR_VALOR})
    public void update(ProcedimientoBaseDTO dto, ProcedimientoBaseDTO dtoAntiguo, TypePerfiles perfil, Long idEntidad, String ruta) throws RecursoNoEncontradoException {
        modoConsultaServiceFacade.comprobarEscrituraPermitida();
        JProcedimientoWorkflow jProcWF = procedimientoRepository.getWF(dto.getCodigo(), dto.getWorkflow().getValor());
        this.updateWF(dto, jProcWF, ruta);
        TypeIndexacion tipo = (dto instanceof ProcedimientoDTO) ? TypeIndexacion.PROCEDIMIENTO : TypeIndexacion.SERVICIO;
        indexacionRepository.guardarIndexar(dto.getCodigo(), tipo, idEntidad, 1);
        indexacionSIARepository.guardarIndexar(dto.getCodigo(), tipo.toString(), idEntidad, 1, 1);

        if (!dto.isIntegrarPdu() && dtoAntiguo.isIntegrarPdu()) {
            indexacionPDURepository.deleteByCodElemento(dtoAntiguo.getCodigo());
        }

        crearAuditoria(dtoAntiguo, dto, perfil, "auditoria.flujo.modificar", TypeAccionAuditoria.MODIFICACION.toString(), ruta);
    }

    private void updateWF(ProcedimientoBaseDTO dto, JProcedimientoWorkflow jProcWF, String ruta) throws RecursoNoEncontradoException {
        mergear(jProcWF, dto);
        mergearTraducciones(jProcWF, dto);
        jProcWF.getProcedimiento().setFechaActualizacion(new Date());
        procedimientoRepository.updateWF(jProcWF);
        procedimientoRepository.mergePublicoObjetivoProcWF(jProcWF.getCodigo(), dto.getPublicosObjetivo());
        procedimientoRepository.mergeNormativaProcWF(jProcWF.getCodigo(), dto.getNormativas());
        procedimientoRepository.mergeCategoriasPDUProcWF(jProcWF.getCodigo(), dto.getCategoriasPDU());
        if (dto instanceof ProcedimientoDTO) {
            List<ProcedimientoTramiteDTO> tramites = ((ProcedimientoDTO) dto).getTramites();
            if (dto.esComun()) {
                tramites.forEach(t -> t.setUnidadAdministrativa(dto.getUaInstructor()));
            }
            procedimientoRepository.mergeTramitesProcWF(jProcWF.getCodigo(), tramites, ruta);
        }
        if (dto instanceof ServicioDTO) {
            procedimientoRepository.mergeTasaServicio(jProcWF.getCodigo(), ((ServicioDTO) dto).getTasaServicio());
        }
        procedimientoRepository.mergeDocumentos(jProcWF.getCodigo(), jProcWF.getListaDocumentos() == null ? null : jProcWF.getListaDocumentos().getCodigo(), false, dto.getDocumentos(), ruta);
        procedimientoRepository.mergeDocumentos(jProcWF.getCodigo(), jProcWF.getListaDocumentosLOPD() == null ? null : jProcWF.getListaDocumentosLOPD().getCodigo(), true, dto.getDocumentosLOPD(), ruta);
        procedimientoRepository.actualizarFechaActualizacion(dto.getCodigo());

    }

    private void mergearTraducciones(JProcedimientoWorkflow jProcWF, ProcedimientoBaseDTO dto) {

        List<String> idiomas = dto.getNombreProcedimientoWorkFlow().getIdiomas();

        for (String idioma : idiomas) {
            Optional<JProcedimientoWorkflowTraduccion> traduccionIdioma = jProcWF.getTraducciones().stream().filter(t -> t.getIdioma().equals(idioma)).findFirst();
            if (traduccionIdioma.isPresent()) {
                mergeTraduccion(traduccionIdioma.get(), dto);
            } else {
                JProcedimientoWorkflowTraduccion traduccion = new JProcedimientoWorkflowTraduccion();
                traduccion.setProcedimientoWorkflow(jProcWF);
                traduccion.setIdioma(idioma);
                mergeTraduccion(traduccion, dto);
                jProcWF.getTraducciones().add(traduccion);
            }

        }

//        if (jProcWF.getTraducciones() != null) {
//            for (JProcedimientoWorkflowTraduccion traduccion : jProcWF.getTraducciones()) {
//                mergeTraduccion(traduccion, dto);
//            }
//        }
    }

    private void mergeTraduccion(JProcedimientoWorkflowTraduccion traduccion, ProcedimientoBaseDTO dto) {
        if (dto.getNombreProcedimientoWorkFlow() != null) {
            traduccion.setNombre(dto.getNombreProcedimientoWorkFlow().getTraduccion(traduccion.getIdioma()));
        }
        if (dto.getLopdInfoAdicional() != null) {
            traduccion.setLopdDestinatario(dto.getLopdInfoAdicional().getTraduccion(traduccion.getIdioma()));
        }
        if (dto.getLopdFinalidad() != null) {
            traduccion.setLopdFinalidad(dto.getLopdFinalidad().getTraduccion(traduccion.getIdioma()));
        }
        if (dto.getLopdDestinatario() != null) {
            traduccion.setLopdDestinatario(dto.getLopdDestinatario().getTraduccion(traduccion.getIdioma()));
        }
        if (dto.getRequisitos() != null) {
            traduccion.setRequisitos(dto.getRequisitos().getTraduccion(traduccion.getIdioma()));
        }
        if (dto.getObjeto() != null) {
            traduccion.setObjeto(dto.getObjeto().getTraduccion(traduccion.getIdioma()));
        }
        if (dto.getDestinatarios() != null) {
            traduccion.setDestinatarios(dto.getDestinatarios().getTraduccion(traduccion.getIdioma()));
        }
        if (dto.getTerminoResolucion() != null) {
            traduccion.setTerminoResolucion(dto.getTerminoResolucion().getTraduccion(traduccion.getIdioma()));
        }
        if (dto.getObservaciones() != null) {
            traduccion.setObservaciones(dto.getObservaciones().getTraduccion(traduccion.getIdioma()));
        }
        if (dto.getKeywords() != null) {
            traduccion.setKeywords(dto.getKeywords().getTraduccion(traduccion.getIdioma()));
        }
    }

    @Override
    @RolesAllowed({TypePerfiles.ADMINISTRADOR_CONTENIDOS_VALOR, TypePerfiles.ADMINISTRADOR_ENTIDAD_VALOR, TypePerfiles.SUPER_ADMINISTRADOR_VALOR, TypePerfiles.GESTOR_VALOR, TypePerfiles.INFORMADOR_VALOR})
    public void delete(Long id) throws RecursoNoEncontradoException {
        JProcedimiento jproc = procedimientoRepository.getReference(id);
        JProcedimientoWorkflow jprocMod = procedimientoRepository.getWF(id, true);
        if (jprocMod != null) {
            procedimientoRepository.deleteWF(jprocMod.getCodigo());
        }
        JProcedimientoWorkflow jprocPub = procedimientoRepository.getWF(id, false);
        if (jprocPub != null) {
            procedimientoRepository.deleteWF(jprocPub.getCodigo());
        }
        procedimientoRepository.delete(jproc);
    }

    @Override
    @RolesAllowed({TypePerfiles.ADMINISTRADOR_CONTENIDOS_VALOR, TypePerfiles.ADMINISTRADOR_ENTIDAD_VALOR, TypePerfiles.SUPER_ADMINISTRADOR_VALOR, TypePerfiles.GESTOR_VALOR, TypePerfiles.INFORMADOR_VALOR})
    public void deleteWF(Long idWF) throws RecursoNoEncontradoException {
        deleteWF(idWF, null, null);
    }

    @Override
    @RolesAllowed({TypePerfiles.ADMINISTRADOR_CONTENIDOS_VALOR, TypePerfiles.ADMINISTRADOR_ENTIDAD_VALOR, TypePerfiles.SUPER_ADMINISTRADOR_VALOR, TypePerfiles.GESTOR_VALOR, TypePerfiles.INFORMADOR_VALOR})
    public void deleteWF(Long idWF, String usuario, TypePerfiles perfil) throws RecursoNoEncontradoException {
        modoConsultaServiceFacade.comprobarEscrituraPermitida();
        JProcedimientoWorkflow jprocWF = procedimientoRepository.getWFByCodigoWF(idWF);

        // cuando un procedimiento este publicado o cerrado no se puede borrar el estado
        if (jprocWF != null && !TypeProcedimientoEstado.PUBLICADO.toString().equals(jprocWF.getEstado()) && !TypeProcedimientoEstado.CERRADO.toString().equals(jprocWF.getEstado())) {

            JProcedimiento jproc = jprocWF.getProcedimiento();
            boolean borradorConDefinitivo = Boolean.TRUE.equals(jprocWF.getWorkflow())
                    && procedimientoRepository.getWF(jproc.getCodigo(), Constantes.PROCEDIMIENTO_DEFINITIVO) != null;

            procedimientoRepository.deleteWF(idWF);

            // El dato definitivo permanece: registrar el descarte del borrador, no una baja.
            if (borradorConDefinitivo) {
                if (usuario != null && perfil != null) {
                    String literalFlujo = Constantes.SERVICIO.equals(jproc.getTipo())
                            ? "auditoria.flujo.borrarBorradorServicio"
                            : "auditoria.flujo.borrarBorradorProcedimiento";
                    generarAuditoria(literalFlujo, jproc.getCodigo(), usuario, perfil,
                            TypeAccionAuditoria.MODIFICACION.toString(), null, null);
                }
            } else if (jproc.getProcedimientoWF() == null) {
                // Se mantiene el comportamiento anterior cuando no queda un dato definitivo.
                procedimientoRepository.delete(jproc);
            }
        }
    }

    @Override
    @RolesAllowed({TypePerfiles.ADMINISTRADOR_CONTENIDOS_VALOR, TypePerfiles.ADMINISTRADOR_ENTIDAD_VALOR, TypePerfiles.SUPER_ADMINISTRADOR_VALOR, TypePerfiles.GESTOR_VALOR, TypePerfiles.INFORMADOR_VALOR})
    public void deleteProcedimientoCompleto(Long id) {

        modoConsultaServiceFacade.comprobarEscrituraPermitida();

        // Primero borramos las auditorias asociadas al procedimiento
        auditoriaRepository.borrarAuditoriasByIdProcedimiento(id);
        // Borramos los workflows asociados
        this.delete(id);
    }

    @Override
    @RolesAllowed({TypePerfiles.ADMINISTRADOR_CONTENIDOS_VALOR, TypePerfiles.ADMINISTRADOR_ENTIDAD_VALOR, TypePerfiles.SUPER_ADMINISTRADOR_VALOR, TypePerfiles.GESTOR_VALOR, TypePerfiles.INFORMADOR_VALOR})
    public Long generarModificacion(Long codigoWFPub, String usuario, TypePerfiles perfil, String ruta) {
        modoConsultaServiceFacade.comprobarEscrituraPermitida();
        ProcedimientoBaseDTO procPublicado = getProcedimientoDTOByCodigoWF(codigoWFPub);
        Literal urlPDU = procPublicado.getUrlPdu(); // Se guarda la URL PDU para el procedimiento publicado
        ProcedimientoBaseDTO procModificar = limpiar(procPublicado, ruta);
        procModificar.setEstado(TypeProcedimientoEstado.MODIFICACION);
        procModificar.setWorkflow(TypeProcedimientoWorkflow.MODIFICACION);
        procModificar.setUsuarioAuditoria(usuario);
        procModificar.setUrlPdu(urlPDU);
        Long codigoNuevo = this.create(procModificar, perfil, false, ruta);
        procModificar.setCodigoWF(codigoNuevo);
        // Se registra la creación del borrador, sin detalle de cambio de estado.
        generarAuditoria("auditoria.flujo.crearDesdePublicado", procModificar.getCodigo(), usuario, perfil,
                TypeAccionAuditoria.MODIFICACION.toString(), null, null);
        return procModificar.getCodigoWF();
    }

    private void anteponerCambioEstado(List<AuditoriaCambio> cambios,
                                      TypeProcedimientoEstado estadoAnterior,
                                      TypeProcedimientoEstado estadoDestino) {
        if (estadoAnterior == null || estadoDestino == null) {
            return;
        }

        // La transición real sustituye a la posible diferencia entre versiones del workflow.
        cambios.removeIf(cambio -> ConstantesAuditoria.PROCEDIMIENTO_ESTADO.equals(cambio.getIdCampo()));

        List<AuditoriaCambio> cambiosEstado = new ArrayList<>();
        AuditoriaUtil.auditar(estadoDestino, estadoAnterior, cambiosEstado);
        cambios.addAll(0, cambiosEstado);
    }

    private void generarAuditoria(String literal, Long codigo, String usuario, TypePerfiles perfil, String accion,
                                  TypeProcedimientoEstado estadoAnterior, TypeProcedimientoEstado estadoDestino) {
        List<AuditoriaCambio> cambios = new ArrayList<>();
        anteponerCambioEstado(cambios, estadoAnterior, estadoDestino);
        try {
            String auditoriaJson = JSONUtil.toJSON(cambios);
            JProcedimientoAuditoria jprocAudit = new JProcedimientoAuditoria();
            JProcedimiento jproc = this.procedimientoRepository.findById(codigo);
            jprocAudit.setProcedimiento(jproc);
            Calendar calendar = Calendar.getInstance();
            jprocAudit.setFechaModificacion(calendar.getTime());
            jprocAudit.setListaModificaciones(auditoriaJson);
            jprocAudit.setUsuarioModificacion(usuario);
            jprocAudit.setUsuarioPerfil(perfil.toString());
            jprocAudit.setLiteralFlujo(literal);
            jprocAudit.setAccion(accion);
            this.auditoriaRepository.guardar(jprocAudit);
        } catch (Exception e) {
            LOG.error("Error creando auditoria", e);
        }
    }

    @Override
    @RolesAllowed({TypePerfiles.ADMINISTRADOR_CONTENIDOS_VALOR, TypePerfiles.ADMINISTRADOR_ENTIDAD_VALOR, TypePerfiles.SUPER_ADMINISTRADOR_VALOR, TypePerfiles.GESTOR_VALOR, TypePerfiles.INFORMADOR_VALOR})
    public List<AuditoriaGridDTO> findProcedimientoAuditoriasById(Long id) {
        return auditoriaRepository.findProcedimientoAuditoriasById(id);

    }

    /**
     * Método para quitar los códigos de cualquier dato que tenga.
     */
    private ProcedimientoBaseDTO limpiar(ProcedimientoBaseDTO proc, String ruta) {
        proc.setCodigoWF(null);
        // this.setCodigo(); El código del procedimiento se queda, no se altera
        if (proc.getDocumentosLOPD() != null) {
            for (ProcedimientoDocumentoDTO documento : proc.getDocumentosLOPD()) {
                limpiarDocumento(documento, ruta);
            }
        }

        if (proc.getDocumentos() != null) {
            for (ProcedimientoDocumentoDTO documento : proc.getDocumentos()) {
                limpiarDocumento(documento, ruta);
            }
        }

        // Normativas y publico objetivo, no hace falta tocar nada
        if (proc instanceof ProcedimientoDTO) {
            if (((ProcedimientoDTO) proc).getTramites() != null) {
                for (ProcedimientoTramiteDTO tramite : ((ProcedimientoDTO) proc).getTramites()) {
                    tramite.setCodigo(null);
                    if (tramite.getTipoTramitacion() != null) {
                        tramite.getTipoTramitacion().setCodigo(null);
                    }
                    if (tramite.getListaDocumentos() != null) {
                        for (ProcedimientoDocumentoDTO documento : tramite.getListaDocumentos()) {
                            limpiarDocumento(documento, ruta);
                        }
                    }

                    if (tramite.getListaModelos() != null) {
                        for (ProcedimientoDocumentoDTO documento : tramite.getListaModelos()) {
                            limpiarDocumento(documento, ruta);
                        }
                    }
                }
            }
        }
        if (proc instanceof ServicioDTO) {
            if (((ServicioDTO) proc).getTipoTramitacion() != null) {
                ((ServicioDTO) proc).getTipoTramitacion().setCodigo(null);
            }
            if (((ServicioDTO) proc).getTasaServicio() != null) {
                ((ServicioDTO) proc).getTasaServicio().setCodigo(null);
                ((ServicioDTO) proc).getTasaServicio().setCodigoString(null);
            }
        }
        return proc;
    }

    private void limpiarDocumento(ProcedimientoDocumentoDTO documento, String ruta) {
        documento.setCodigo(null);
        if (documento.getDocumentos() != null && documento.getDocumentos().getTraducciones() != null) {
            for (DocumentoTraduccion trad : documento.getDocumentos().getTraducciones()) {
                if (trad.getFicheroDTO() != null && trad.getFicheroDTO().getCodigo() != null) {
                    FicheroDTO ficheroDTO = ficheroExternoRepository.getContentById(trad.getFicheroDTO().getCodigo(), ruta);
                    Long idFicheroNuevo = ficheroExternoRepository.createFicheroExterno(ficheroDTO.getContenido(), ficheroDTO.getFilename(), ficheroDTO.getTipo(), null, ruta);
                    trad.getFicheroDTO().setCodigo(idFicheroNuevo);
                }
            }
        }
    }

    private void completarNombresFicherosDocumentos(List<ProcedimientoDocumentoDTO> documentos, String ruta) {
        if (documentos == null) {
            return;
        }
        for (ProcedimientoDocumentoDTO documento : documentos) {
            if (documento.getDocumentos() == null || documento.getDocumentos().getTraducciones() == null) {
                continue;
            }
            for (DocumentoTraduccion trad : documento.getDocumentos().getTraducciones()) {
                Long codigoFichero = trad.getFicheroDTO() != null ? trad.getFicheroDTO().getCodigo() : trad.getFichero();
                if (codigoFichero != null && (trad.getFicheroDTO() == null || trad.getFicheroDTO().getFilename() == null)) {
                    trad.setFicheroDTO(ficheroExternoRepository.getMetadata(codigoFichero, ruta));
                }
            }
        }
    }

    @Override
    @RolesAllowed({TypePerfiles.ADMINISTRADOR_CONTENIDOS_VALOR, TypePerfiles.ADMINISTRADOR_ENTIDAD_VALOR, TypePerfiles.SUPER_ADMINISTRADOR_VALOR, TypePerfiles.GESTOR_VALOR, TypePerfiles.INFORMADOR_VALOR, TypePerfiles.RESTAPI_VALOR})
    public ProcedimientoDTO findProcedimientoById(Long codigoWF) {
        return (ProcedimientoDTO) getProcedimientoDTOByCodigoWF(codigoWF);
    }

    @Override
    @RolesAllowed({TypePerfiles.ADMINISTRADOR_CONTENIDOS_VALOR, TypePerfiles.ADMINISTRADOR_ENTIDAD_VALOR, TypePerfiles.SUPER_ADMINISTRADOR_VALOR, TypePerfiles.GESTOR_VALOR, TypePerfiles.INFORMADOR_VALOR, TypePerfiles.RESTAPI_VALOR})
    public ProcedimientoDTO findProcedimientoByCodigo(Long codigo) {
        return (ProcedimientoDTO) getProcedimientoDTOByCodigo(codigo);
    }

    @Override
    @RolesAllowed({TypePerfiles.RESTAPI_VALOR})
    public List<TipoPublicoObjetivoEntidadDTO> getTipoPubObjEntByProc(Long codigo, String enlaceWF) {
        List<JProcedimientoWorkflow> listJprocWF = new ArrayList<>();

        JProcedimientoWorkflow jprocWF = obtenerProcedimientosWorkflow(codigo, enlaceWF, listJprocWF);

        if (jprocWF != null) {
            return procedimientoRepository.getTipoPubObjEntByWFRest(jprocWF.getCodigo());
        } else if (listJprocWF.size() == 1) {
            return procedimientoRepository.getTipoPubObjEntByWFRest(listJprocWF.get(0).getCodigo());
        } else if (listJprocWF.size() == 2) {
            return procedimientoRepository.getTipoPubObjEntByWFRest(listJprocWF.get(0).getCodigo(), listJprocWF.get(1).getCodigo(), enlaceWF);
        }

        return new ArrayList<>();
    }

    private JProcedimientoWorkflow obtenerProcedimientosWorkflow(Long codigo, String enlaceWF, List<JProcedimientoWorkflow> listJprocWF) {
        JProcedimientoWorkflow jprocWFAux;
        JProcedimientoWorkflow jprocWF = null;
        switch (enlaceWF) {
            case "D":
                jprocWF = procedimientoRepository.getWFByCodigoWF(getCodigoPublicado(codigo));
                break;
            case "M":
                jprocWF = procedimientoRepository.getWFByCodigoWF(getCodigoModificacion(codigo));
                break;
            case "A":
            case "T":
            default:
                jprocWFAux = procedimientoRepository.getWFByCodigoWF(getCodigoPublicado(codigo));

                if (jprocWFAux != null) {
                    listJprocWF.add(jprocWFAux);
                }

                jprocWFAux = procedimientoRepository.getWFByCodigoWF(getCodigoModificacion(codigo));

                if (jprocWFAux != null) {
                    listJprocWF.add(jprocWFAux);
                }
        }
        return jprocWF;
    }

    @Override
    @RolesAllowed({TypePerfiles.RESTAPI_VALOR})
    public List<ProcedimientoDocumentoDTO> getDocumentosByProc(Long codigo, String enlaceWF) {
        List<JProcedimientoWorkflow> listJprocWF = new ArrayList<>();

        JProcedimientoWorkflow jprocWF = obtenerProcedimientosWorkflow(codigo, enlaceWF, listJprocWF);

        if (jprocWF != null && jprocWF.getListaDocumentos() != null) {
            return procedimientoRepository.getDocumentosByListaDocumentos(jprocWF.getListaDocumentos());
        } else if (!listJprocWF.isEmpty() && listJprocWF.size() == 1) {
            return procedimientoRepository.getDocumentosByListaDocumentos(listJprocWF.get(0).getListaDocumentos());
        } else if (!listJprocWF.isEmpty() && listJprocWF.size() == 2) {
            return procedimientoRepository.getDocumentosByListaDocumentos(listJprocWF.get(0).getListaDocumentos(), listJprocWF.get(1).getListaDocumentos(), enlaceWF);
        }

        return new ArrayList<>();
    }

    @Override
    @RolesAllowed({TypePerfiles.RESTAPI_VALOR})
    public List<ProcedimientoDocumentoDTO> getDocumentosLOPDByProc(Long codigo, String enlaceWF) {
        List<JProcedimientoWorkflow> listJprocWF = new ArrayList<>();

        JProcedimientoWorkflow jprocWF = obtenerProcedimientosWorkflow(codigo, enlaceWF, listJprocWF);

        if (jprocWF != null && jprocWF.getListaDocumentosLOPD() != null) {
            return procedimientoRepository.getDocumentosByListaDocumentos(jprocWF.getListaDocumentosLOPD());
        } else if (!listJprocWF.isEmpty() && listJprocWF.size() == 1) {
            return procedimientoRepository.getDocumentosByListaDocumentos(listJprocWF.get(0).getListaDocumentosLOPD());
        } else if (!listJprocWF.isEmpty() && listJprocWF.size() == 2) {
            return procedimientoRepository.getDocumentosByListaDocumentos(listJprocWF.get(0).getListaDocumentosLOPD(), listJprocWF.get(1).getListaDocumentosLOPD(), enlaceWF);
        }

        return new ArrayList<>();
    }

    @Override
    @RolesAllowed({TypePerfiles.RESTAPI_VALOR})
    public List<NormativaDTO> getNormativasByProc(Long codigo, String enlaceWF) {
        List<JProcedimientoWorkflow> listJprocWF = new ArrayList<>();

        JProcedimientoWorkflow jprocWF = obtenerProcedimientosWorkflow(codigo, enlaceWF, listJprocWF);

        if (jprocWF != null) {
            return procedimientoRepository.getNormativasByWFRest(jprocWF.getCodigo());
        } else if (listJprocWF.size() == 1) {
            return procedimientoRepository.getNormativasByWFRest(listJprocWF.get(0).getCodigo());
        } else if (listJprocWF.size() == 2) {
            return procedimientoRepository.getNormativasByWFRest(listJprocWF.get(0).getCodigo(), listJprocWF.get(1).getCodigo(), enlaceWF);
        }

        return new ArrayList<>();

    }

    @Override
    @RolesAllowed({TypePerfiles.RESTAPI_VALOR})
    public List<CategoriaPDUDTO> getCategoriasPDUByProc(Long codigo, String enlaceWF) {
        List<JProcedimientoWorkflow> listJprocWF = new ArrayList<>();

        JProcedimientoWorkflow jprocWF = obtenerProcedimientosWorkflow(codigo, enlaceWF, listJprocWF);

        if (jprocWF != null) {
            return procedimientoRepository.getCategoriasPDUByWFRest(jprocWF.getCodigo());
        } else if (listJprocWF.size() == 1) {
            return procedimientoRepository.getCategoriasPDUByWFRest(listJprocWF.get(0).getCodigo());
        } else if (listJprocWF.size() == 2) {
            return procedimientoRepository.getCategoriasPDUByWFRest(listJprocWF.get(0).getCodigo(), listJprocWF.get(1).getCodigo(), enlaceWF);
        }

        return new ArrayList<>();

    }

    @Override
    @RolesAllowed({TypePerfiles.RESTAPI_VALOR})
    public List<TemaDTO> getTemasByProc(Long codigo, String enlaceWF) {
        List<JProcedimientoWorkflow> listJprocWF = new ArrayList<>();
        List<TemaDTO> temasDTO = new ArrayList<>();

        JProcedimientoWorkflow jprocWF = obtenerProcedimientosWorkflow(codigo, enlaceWF, listJprocWF);

        if (jprocWF != null && jprocWF.getTemas() != null) {
            for (JTema tema : jprocWF.getTemas()) {
                temasDTO.add(temaConverter.createDTO(tema));
            }
        } else if (!listJprocWF.isEmpty() && listJprocWF.size() == 1) {
            for (JTema tema : listJprocWF.get(0).getTemas()) {
                temasDTO.add(temaConverter.createDTO(tema));
            }
        } else if (!listJprocWF.isEmpty() && listJprocWF.size() == 2) {
            for (JTema tema : listJprocWF.get(0).getTemas()) {
                temasDTO.add(temaConverter.createDTO(tema));
            }

            for (JTema tema : listJprocWF.get(1).getTemas()) {
                if (!contiene(temasDTO, tema)) {
                    temasDTO.add(temaConverter.createDTO(tema));
                }
            }
        }

        return temasDTO;
    }

    private boolean contiene(List<TemaDTO> temasDTO, JTema tema) {
        for (TemaDTO temaDTO : temasDTO) {
            if (temaDTO.getCodigo().longValue() == tema.getCodigo().longValue()) {
                return true;
            }
        }
        return false;
    }

    private ProcedimientoBaseDTO getProcedimientoDTOByCodigo(Long codigo) {
        JProcedimiento jproc = procedimientoRepository.findById(codigo);

        JProcedimientoWorkflow jprocWF = procedimientoRepository.getWFByCodigoWF(getCodigoPublicado(codigo));

        ProcedimientoBaseDTO proc = createDTO(jproc);

        // JProcedimientoWorkflow jprocWF = procedimientoRepository.getWF(id,
        // Constantes.PROCEDIMIENTO_ENMODIFICACION);
        proc.setCodigoWF(jprocWF.getCodigo());
        proc.setFechaPublicacion(jprocWF.getFechaPublicacion());
        proc.setFechaCaducidad(jprocWF.getFechaCaducidad());
        proc.setResponsableEmail(jprocWF.getResponsableEmail());
        proc.setIncidenciasEmail(jprocWF.getIncidenciasEmail());
        proc.setResponsableTelefono(jprocWF.getResponsableTelefono());
        proc.setWorkflow(TypeProcedimientoWorkflow.fromBoolean(jprocWF.getWorkflow()));
        proc.setEstado(TypeProcedimientoEstado.fromString(jprocWF.getEstado()));
        proc.setMensajes(jproc.getMensajes());
        proc.setResponsable(jprocWF.getResponsableNombre());
        proc.setLopdResponsable(jprocWF.getLopdResponsable());
        proc.setComun(jprocWF.getComun());
        // proc.setHabilitadoApoderado(jprocWF.isHabilitadoApoderado());
        // proc.setHabilitadoFuncionario(jprocWF.getHabilitadoFuncionario());
        if (jprocWF.getUaInstructor() != null) {
            proc.setUaInstructor(jprocWF.getUaInstructor().toDTO());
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
        Literal lopdDestinatario = new Literal();
        Literal lopdFinalidad = new Literal();
        Literal objeto = new Literal();
        Literal destinatarios = new Literal();
        Literal terminoResolucion = new Literal();
        Literal observaciones = new Literal();
        Literal keywords = new Literal();
        if (jprocWF.getSeccionResponsable() != null) {
            proc.setSeccionResponsable(seccionResponsableConverter.createDTO(jprocWF.getSeccionResponsable()));
        }
        Literal uaResponsableLiteral = jprocWF.obtenerSeccionResponsableLiteral();

        if (jprocWF.getTraducciones() != null) {
            for (JProcedimientoWorkflowTraduccion trad : jprocWF.getTraducciones()) {
                nombreProcedimientoWorkFlow.add(new Traduccion(trad.getIdioma(), trad.getNombre()));
                requisitos.add(new Traduccion(trad.getIdioma(), trad.getRequisitos()));
                lopdDestinatario.add(new Traduccion(trad.getIdioma(), trad.getLopdDestinatario()));
                lopdFinalidad.add(new Traduccion(trad.getIdioma(), trad.getLopdFinalidad()));
                objeto.add(new Traduccion(trad.getIdioma(), trad.getObjeto()));
                destinatarios.add(new Traduccion(trad.getIdioma(), trad.getDestinatarios()));
                terminoResolucion.add(new Traduccion(trad.getIdioma(), trad.getTerminoResolucion()));
                observaciones.add(new Traduccion(trad.getIdioma(), trad.getObservaciones()));
                keywords.add(new Traduccion(trad.getIdioma(), trad.getKeywords()));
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
        proc.setUaResponsableLiteral(uaResponsableLiteral);
        // proc.setLopdInfoAdicional(lopdInfoAdicional);
        proc.setPublicosObjetivo(procedimientoRepository.getTipoPubObjEntByWF(proc.getCodigoWF()));
        proc.setNormativas(procedimientoRepository.getNormativasByWF(proc.getCodigoWF()));
        proc.setCategoriasPDU(procedimientoRepository.getCategoriasPDUByWF(proc.getCodigoWF()));
        proc.setDocumentos(procedimientoRepository.getDocumentosByListaDocumentos(jprocWF.getListaDocumentos()));
        proc.setDocumentosLOPD(procedimientoRepository.getDocumentosByListaDocumentos(jprocWF.getListaDocumentosLOPD()));

        // Reordenamos por posicion
        Collections.sort(proc.getNormativas());
        Collections.sort(proc.getDocumentos());

        if (jprocWF.getTemas() != null) {
            List<TemaGridDTO> temasDTO = new ArrayList<>();
            for (JTema tema : jprocWF.getTemas()) {
                TemaGridDTO temaGridDTO = new TemaGridDTO();
                temaGridDTO.setCodigo(tema.getCodigo());
                temaGridDTO.setIdentificador(tema.getIdentificador());
                temaGridDTO.setEntidad(tema.getEntidad().getCodigo());
                temaGridDTO.setMathPath(tema.getMathPath());
                if (tema.getTemaPadre() != null) {
                    temaGridDTO.setTemaPadre(tema.getTemaPadre().getIdentificador());
                }
                temasDTO.add(temaGridDTO);
            }
            proc.setTemas(temasDTO);
        }

        if (proc instanceof ProcedimientoDTO) {
            ((ProcedimientoDTO) proc).setTramites(procedimientoRepository.getTramitesByWF(proc.getCodigoWF()));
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
            proc.setHabilitadoApoderado(jprocWF.isHabilitadoApoderado());
            proc.setHabilitadoFuncionario(jprocWF.getHabilitadoFuncionario());
        }
        if (proc instanceof ServicioDTO) {
            proc.setTramitElectronica(jprocWF.isTramitElectronica());
            proc.setTramitPresencial(jprocWF.isTramitPresencial());
            proc.setTramitTelefonica(jprocWF.isTramitTelefonica());
            ((ServicioDTO) proc).setActivoLOPD(jprocWF.getActivoLOPD());

            if (jprocWF.getTramiteElectronico() != null) {
                TipoTramitacionDTO tipo = tipoTramitacionConverter.createDTO(jprocWF.getTramiteElectronico());
                ((ServicioDTO) proc).setTipoTramitacion(tipo);

            } else if (jprocWF.getTramiteElectronicoPlantilla() != null) {
                TipoTramitacionDTO tipo = tipoTramitacionConverter.createDTO(jprocWF.getTramiteElectronicoPlantilla());
                ((ServicioDTO) proc).setPlantillaSel(tipo);
            }
        }
        return proc;
    }

    @Override
    @RolesAllowed({TypePerfiles.ADMINISTRADOR_CONTENIDOS_VALOR, TypePerfiles.ADMINISTRADOR_ENTIDAD_VALOR, TypePerfiles.SUPER_ADMINISTRADOR_VALOR, TypePerfiles.GESTOR_VALOR, TypePerfiles.INFORMADOR_VALOR, TypePerfiles.RESTAPI_VALOR})
    public ProcedimientoSolrDTO findDataIndexacionProcById(Long codigoWF, IPluginIndexacion pluginIndexacion) {
        ProcedimientoDTO procedimiento = (ProcedimientoDTO) getProcedimientoDTOByCodigoWF(codigoWF);
        PathUA pathUA = uaRepository.getPath(procedimiento.getUaInstructor().getUAGrid());
        DataIndexacion dataIndexacion = CastUtil.getDataIndexacion(procedimiento, pathUA, pluginIndexacion);
        ProcedimientoSolrDTO proc = new ProcedimientoSolrDTO();
        proc.setDataIndexacion(dataIndexacion);
        proc.setProcedimientoDTO(procedimiento);
        proc.setPathUA(pathUA);
        return proc;
    }

    @Override
    @RolesAllowed({TypePerfiles.ADMINISTRADOR_CONTENIDOS_VALOR, TypePerfiles.ADMINISTRADOR_ENTIDAD_VALOR, TypePerfiles.SUPER_ADMINISTRADOR_VALOR, TypePerfiles.GESTOR_VALOR, TypePerfiles.INFORMADOR_VALOR, TypePerfiles.RESTAPI_VALOR})
    public ServicioDTO findServicioById(Long codigoWF) {
        return (ServicioDTO) getProcedimientoDTOByCodigoWF(codigoWF);
    }

    @Override
    @RolesAllowed({TypePerfiles.ADMINISTRADOR_CONTENIDOS_VALOR, TypePerfiles.ADMINISTRADOR_ENTIDAD_VALOR, TypePerfiles.SUPER_ADMINISTRADOR_VALOR, TypePerfiles.GESTOR_VALOR, TypePerfiles.INFORMADOR_VALOR})
    public ProcedimientoSolrDTO findDataIndexacionServById(Long codigoWF, IPluginIndexacion pluginIndexacion) {
        ServicioDTO serv = (ServicioDTO) getProcedimientoDTOByCodigoWF(codigoWF);
        PathUA pathUA = uaRepository.getPath(serv.getUaInstructor().getUAGrid());
        DataIndexacion dataIndexacion = CastUtil.getDataIndexacion(serv, pathUA, pluginIndexacion);
        ProcedimientoSolrDTO proc = new ProcedimientoSolrDTO();
        proc.setDataIndexacion(dataIndexacion);
        proc.setServicioDTO(serv);
        proc.setPathUA(pathUA);
        return proc;
    }

    @Override
    @RolesAllowed({TypePerfiles.ADMINISTRADOR_CONTENIDOS_VALOR, TypePerfiles.ADMINISTRADOR_ENTIDAD_VALOR, TypePerfiles.SUPER_ADMINISTRADOR_VALOR, TypePerfiles.GESTOR_VALOR, TypePerfiles.INFORMADOR_VALOR, TypePerfiles.RESTAPI_VALOR})
    public ProcedimientoBaseDTO convertirDTO(Object obj) {
        JProcedimientoWorkflow jprocWF = (JProcedimientoWorkflow) obj;
        return procedimientoRepository.convertDTO(jprocWF, false);
    }

    private ProcedimientoBaseDTO getProcedimientoDTOByCodigoWF(Long codigoWF) {
        JProcedimientoWorkflow jprocWF = procedimientoRepository.getWFByCodigoWF(codigoWF);
        return procedimientoRepository.convertDTO(jprocWF, false);
    }

    @Override
    @RolesAllowed({TypePerfiles.ADMINISTRADOR_CONTENIDOS_VALOR, TypePerfiles.ADMINISTRADOR_ENTIDAD_VALOR, TypePerfiles.SUPER_ADMINISTRADOR_VALOR, TypePerfiles.GESTOR_VALOR, TypePerfiles.INFORMADOR_VALOR, TypePerfiles.RESTAPI_VALOR})
    public String getNombreProcedimientoServicio(Long codigo) {
        return procedimientoRepository.getNombreProcedimientoServicio(codigo);
    }

    /**
     * Crear auditoria
     *
     * @param procedimientoAntiguo Procedimiento antiguo
     * @param procedimientoNuevo   Procedimiento nuevo
     */
    private void crearAuditoria(final ProcedimientoBaseDTO procedimientoAntiguo, final ProcedimientoBaseDTO procedimientoNuevo,
                                TypePerfiles perfil, String literalFlujo, String accion, String ruta) {

        crearAuditoria(procedimientoAntiguo, procedimientoNuevo, perfil, literalFlujo, accion, ruta, false, null, null);
    }

    private void crearAuditoria(final ProcedimientoBaseDTO procedimientoAntiguo, final ProcedimientoBaseDTO procedimientoNuevo,
                                TypePerfiles perfil, String literalFlujo, String accion, String ruta, boolean registrarSinCambios,
                                TypeProcedimientoEstado estadoAnterior, TypeProcedimientoEstado estadoDestino) {

        completarNombresFicherosDocumentos(procedimientoAntiguo.getDocumentos(), ruta);
        completarNombresFicherosDocumentos(procedimientoNuevo.getDocumentos(), ruta);
        completarNombresFicherosDocumentos(procedimientoAntiguo.getDocumentosLOPD(), ruta);
        completarNombresFicherosDocumentos(procedimientoNuevo.getDocumentosLOPD(), ruta);

        List<AuditoriaCambio> cambios;

//        if(TypeAccionAuditoria.ALTA.toString().equals(accion)){
//            cambios = ProcedimientoDTO.auditar(procedimientoNuevo);
//        }else {
        cambios = ProcedimientoDTO.auditar(procedimientoAntiguo, procedimientoNuevo);
//        }
        anteponerCambioEstado(cambios, estadoAnterior, estadoDestino);

        if (registrarSinCambios || !cambios.isEmpty()) {
            try {
                String auditoriaJson = JSONUtil.toJSON(cambios);
                JProcedimientoAuditoria jprocAudit = new JProcedimientoAuditoria();
                JProcedimiento jproc = this.procedimientoRepository.findById(procedimientoNuevo.getCodigo());
                jprocAudit.setProcedimiento(jproc);
                Calendar calendar = Calendar.getInstance();
                jprocAudit.setFechaModificacion(calendar.getTime());
                jprocAudit.setListaModificaciones(auditoriaJson);
                jprocAudit.setUsuarioModificacion(procedimientoNuevo.getUsuarioAuditoria());
                jprocAudit.setUsuarioPerfil(perfil.toString());
                jprocAudit.setLiteralFlujo(literalFlujo);
                jprocAudit.setAccion(accion);
                this.auditoriaRepository.guardar(jprocAudit);

            } catch (final JSONUtilException e) {
                throw new AuditoriaException(e);
            }
        }
    }


//    private void crearAuditoria(final ProcedimientoBaseDTO procedimientoAntiguo, final ProcedimientoBaseDTO procedimientoNuevo,
//                                TypePerfiles perfil, String literalFlujo, String accion, String ruta) {
//
//        completarNombresFicherosDocumentos(procedimientoAntiguo.getDocumentos(), ruta);
//        completarNombresFicherosDocumentos(procedimientoNuevo.getDocumentos(), ruta);
//        completarNombresFicherosDocumentos(procedimientoAntiguo.getDocumentosLOPD(), ruta);
//        completarNombresFicherosDocumentos(procedimientoNuevo.getDocumentosLOPD(), ruta);
//
//        List<AuditoriaCambio> cambios;
//
////        if(TypeAccionAuditoria.ALTA.toString().equals(accion)){
////            cambios = ProcedimientoDTO.auditar(procedimientoNuevo);
////        }else {
//        cambios = ProcedimientoDTO.auditar(procedimientoAntiguo, procedimientoNuevo);

    /// /        }
//
//        if (!cambios.isEmpty()) {
//            try {
//                String auditoriaJson = JSONUtil.toJSON(cambios);
//                JProcedimientoAuditoria jprocAudit = new JProcedimientoAuditoria();
//                JProcedimiento jproc = this.procedimientoRepository.findById(procedimientoNuevo.getCodigo());
//                jprocAudit.setProcedimiento(jproc);
//                Calendar calendar = Calendar.getInstance();
//                jprocAudit.setFechaModificacion(calendar.getTime());
//                jprocAudit.setListaModificaciones(auditoriaJson);
//                jprocAudit.setUsuarioModificacion(procedimientoNuevo.getUsuarioAuditoria());
//                jprocAudit.setUsuarioPerfil(perfil.toString());
//                jprocAudit.setLiteralFlujo(literalFlujo);
//                jprocAudit.setAccion(accion);
//                this.auditoriaRepository.guardar(jprocAudit);
//
//            } catch (final JSONUtilException e) {
//                throw new AuditoriaException(e);
//            }
//        }
//    }
    private void crearAuditoriaAlta(final ProcedimientoBaseDTO procedimientoNuevo, TypePerfiles perfil, String literalFlujo) {

//        String accion = TypeAccionAuditoria.ALTA.toString();
//        List<AuditoriaCambio> cambios;
//
//        cambios = ProcedimientoDTO.auditar(procedimientoAntiguo, procedimientoNuevo);
//
//        if (!cambios.isEmpty()) {
//            try {
//                String auditoriaJson = JSONUtil.toJSON(cambios);
//                JProcedimientoAuditoria jprocAudit = new JProcedimientoAuditoria();
//                JProcedimiento jproc = this.procedimientoRepository.findById(procedimientoNuevo.getCodigo());
//                jprocAudit.setProcedimiento(jproc);
//                Calendar calendar = Calendar.getInstance();
//                jprocAudit.setFechaModificacion(calendar.getTime());
//                jprocAudit.setListaModificaciones(auditoriaJson);
//                jprocAudit.setUsuarioModificacion(procedimientoNuevo.getUsuarioAuditoria());
//                jprocAudit.setUsuarioPerfil(perfil.toString());
//                jprocAudit.setLiteralFlujo(literalFlujo);
//                jprocAudit.setAccion(accion);
//                this.auditoriaRepository.guardar(jprocAudit);
//
//            } catch (final JSONUtilException e) {
//                throw new AuditoriaException(e);
//            }
//        }
    }

    private ProcedimientoBaseDTO createDTO(JProcedimiento jproc) {
        ProcedimientoBaseDTO dato = null;
        if (jproc == null) {
            return null;
        }
        if (jproc.getTipo().equals(Constantes.PROCEDIMIENTO)) {
            dato = new ProcedimientoDTO();
        }
        if (jproc.getTipo().equals(Constantes.SERVICIO)) {
            dato = new ServicioDTO();
        }
        dato.setCodigo(jproc.getCodigo());
        dato.setCodigoSIA(jproc.getCodigoSIA());
        dato.setEstadoSIA(jproc.getEstadoSIA());
        dato.setMensajes(jproc.getMensajes());
        if (jproc.getSiaFecha() != null) {
            dato.setFechaSIA(jproc.getSiaFecha());
        }
        dato.setErrorSIA(jproc.getMensajeIndexacionSIA());
        dato.setTipo(jproc.getTipo());
        return dato;
    }

    @Override
    @RolesAllowed({TypePerfiles.ADMINISTRADOR_CONTENIDOS_VALOR, TypePerfiles.ADMINISTRADOR_ENTIDAD_VALOR, TypePerfiles.SUPER_ADMINISTRADOR_VALOR, TypePerfiles.GESTOR_VALOR, TypePerfiles.INFORMADOR_VALOR, TypePerfiles.RESTAPI_VALOR})
    public Pagina<ProcedimientoGridDTO> findProcedimientosByFiltro(ProcedimientoFiltro filtro) {
        List<ProcedimientoGridDTO> items = procedimientoRepository.findProcedimientosPagedByFiltro(filtro);
        long total = procedimientoRepository.countByFiltro(filtro);
        return new Pagina<>(items, total);
    }

    @Override
    @RolesAllowed({TypePerfiles.RESTAPI_VALOR})
    public String getEnlaceTelematicoByServicio(ProcedimientoFiltro filtro) {
        try {
            return procedimientoRepository.getEnlaceTelematico(filtro);
        } catch (Exception e) {
            LOG.error("Error obteniendo enlace telemático", e);
            throw e;
        }
    }

    @Override
    @RolesAllowed({TypePerfiles.RESTAPI_VALOR})
    public String getEnlaceTelematicoByTramite(ProcedimientoTramiteFiltro filtro) {
        try {
            return procedimientoTramiteRepository.getEnlaceTelematico(filtro);
        } catch (Exception e) {
            LOG.error("Error obteniendo enlace telemático", e);
            throw e;
        }
    }

    @Override
    @RolesAllowed({TypePerfiles.ADMINISTRADOR_CONTENIDOS_VALOR, TypePerfiles.ADMINISTRADOR_ENTIDAD_VALOR, TypePerfiles.SUPER_ADMINISTRADOR_VALOR, TypePerfiles.GESTOR_VALOR, TypePerfiles.INFORMADOR_VALOR, TypePerfiles.RESTAPI_VALOR})
    public ProcedimientoBaseDTO findProcedimientoBaseById(Long codigo) {
        JProcedimiento jproc = procedimientoRepository.findById(codigo);
        ProcedimientoBaseDTO proc = new ProcedimientoBaseDTO();
        if (jproc != null) {
            proc.setCodigoSIA(jproc.getCodigoSIA());
            proc.setFechaSIA(jproc.getSiaFecha());
            proc.setErrorSIA(jproc.getMensajeIndexacionSIA());
            proc.setEstadoSIA(jproc.getEstadoSIA());
        }
        return proc;
    }

    @Override
    //@RolesAllowed({TypePerfiles.RESTAPI_VALOR})
    @PermitAll
    public Pagina<ProcedimientoBaseDTO> findProcedimientosByFiltroRest(ProcedimientoFiltro filtro) {
        if (filtro.isRellenoBuscarEnDescendientesUA() && (filtro.isRellenoCodigoUaDir3() || filtro.isRellenoIdUA())) {
            Long idUA = null;
            if (filtro.isRellenoIdUA()) {
                idUA = filtro.getIdUA();
                if (idUA != null) {
                    filtro.setIdUA(null);
                }
            } else if (filtro.isRellenoCodigoUaDir3()) {
                idUA = uaRepository.obtenerCodigo(filtro.getCodigoUaDir3());
                if (idUA != null) {
                    filtro.setCodigoUaDir3(null);
                }
            }

            if (idUA != null) {
                List<Long> idUAs = uaRepository.listarDescendientes(idUA);
                if (idUAs == null) {
                    idUAs = new ArrayList<>();
                }
                idUAs.add(idUA);
                filtro.setIdUAsInstructor(idUAs);
            }
        }
        List<ProcedimientoBaseDTO> items = procedimientoRepository.findProcedimientosPagedByFiltroRest(filtro, false);
        long total = procedimientoRepository.countByFiltro(filtro);
        return new Pagina<>(items, total);
    }


    @Override
    @RolesAllowed({TypePerfiles.ADMINISTRADOR_CONTENIDOS_VALOR, TypePerfiles.ADMINISTRADOR_ENTIDAD_VALOR, TypePerfiles.SUPER_ADMINISTRADOR_VALOR, TypePerfiles.GESTOR_VALOR, TypePerfiles.INFORMADOR_VALOR, TypePerfiles.RESTAPI_VALOR})
    public Pagina<ServicioGridDTO> findServiciosByFiltro(ProcedimientoFiltro filtro) {
        List<ServicioGridDTO> items = procedimientoRepository.findServiciosPagedByFiltro(filtro);
        long total = procedimientoRepository.countByFiltro(filtro);
        return new Pagina<>(items, total);
    }

    @Override
    @RolesAllowed({TypePerfiles.ADMINISTRADOR_CONTENIDOS_VALOR, TypePerfiles.ADMINISTRADOR_ENTIDAD_VALOR, TypePerfiles.SUPER_ADMINISTRADOR_VALOR, TypePerfiles.GESTOR_VALOR, TypePerfiles.INFORMADOR_VALOR, TypePerfiles.RESTAPI_VALOR})
    public Long countByFiltro(ProcedimientoFiltro filtro) {
        return procedimientoRepository.countByFiltro(filtro);
    }

    @Override
    @RolesAllowed({TypePerfiles.ADMINISTRADOR_CONTENIDOS_VALOR, TypePerfiles.ADMINISTRADOR_ENTIDAD_VALOR, TypePerfiles.SUPER_ADMINISTRADOR_VALOR, TypePerfiles.GESTOR_VALOR, TypePerfiles.INFORMADOR_VALOR})
    public Long countByEntidad(Long entidadId) {
        return procedimientoRepository.countByEntidad(entidadId);
    }

    @Override
    @RolesAllowed({TypePerfiles.ADMINISTRADOR_CONTENIDOS_VALOR, TypePerfiles.ADMINISTRADOR_ENTIDAD_VALOR, TypePerfiles.SUPER_ADMINISTRADOR_VALOR, TypePerfiles.GESTOR_VALOR, TypePerfiles.INFORMADOR_VALOR})
    public Long countServicioByEntidad(Long entidadId) {
        return procedimientoRepository.countServicioByEntidad(entidadId);
    }

    @Override
    @RolesAllowed({TypePerfiles.ADMINISTRADOR_CONTENIDOS_VALOR, TypePerfiles.ADMINISTRADOR_ENTIDAD_VALOR, TypePerfiles.SUPER_ADMINISTRADOR_VALOR, TypePerfiles.GESTOR_VALOR, TypePerfiles.INFORMADOR_VALOR})
    public Optional<ProcedimientoTramiteDTO> findProcedimientoTramiteById(Long id) {
        Optional<JProcedimientoTramite> opt = procedimientoTramiteRepository.findById(id.toString());
        return opt.map(jProcedimientoTramite -> procedimientoTramiteConverter.createDTO(jProcedimientoTramite));
    }

    @Override
    @RolesAllowed({TypePerfiles.ADMINISTRADOR_CONTENIDOS_VALOR, TypePerfiles.ADMINISTRADOR_ENTIDAD_VALOR, TypePerfiles.SUPER_ADMINISTRADOR_VALOR, TypePerfiles.GESTOR_VALOR, TypePerfiles.INFORMADOR_VALOR})
    public List<ProcedimientoTramiteDTO> findProcTramitesByProcedimientoId(Long id) {
        return procedimientoTramiteConverter.createDTOs(procedimientoTramiteRepository.findByProcedimientoId(id));
    }

    @Override
    @RolesAllowed({TypePerfiles.ADMINISTRADOR_CONTENIDOS_VALOR, TypePerfiles.ADMINISTRADOR_ENTIDAD_VALOR, TypePerfiles.SUPER_ADMINISTRADOR_VALOR, TypePerfiles.GESTOR_VALOR, TypePerfiles.INFORMADOR_VALOR})
    public Long createProcedimientoTramite(ProcedimientoTramiteDTO dto) throws RecursoNoEncontradoException, DatoDuplicadoException {
        modoConsultaServiceFacade.comprobarEscrituraPermitida();
        // Comprovam que el codiSia no existeix ja (
        if (dto.getCodigo() != null) { // .isPresent()) {
            throw new DatoDuplicadoException(dto.getCodigo());
        }
        JProcedimientoTramite jProcedimientoTramite = procedimientoTramiteConverter.createEntity(dto);
        procedimientoTramiteRepository.create(jProcedimientoTramite);
        return jProcedimientoTramite.getCodigo();
    }

    @Override
    @RolesAllowed({TypePerfiles.ADMINISTRADOR_CONTENIDOS_VALOR, TypePerfiles.ADMINISTRADOR_ENTIDAD_VALOR, TypePerfiles.SUPER_ADMINISTRADOR_VALOR, TypePerfiles.GESTOR_VALOR, TypePerfiles.INFORMADOR_VALOR})
    public void updateProcedimientoTramite(ProcedimientoTramiteDTO dto) throws RecursoNoEncontradoException {
        modoConsultaServiceFacade.comprobarEscrituraPermitida();
        JProcedimientoTramite entidad = procedimientoTramiteRepository.getReference(dto.getCodigo());
        procedimientoTramiteConverter.mergeEntity(entidad, dto);
        procedimientoTramiteRepository.update(entidad);
    }

    @Override
    @RolesAllowed({TypePerfiles.ADMINISTRADOR_CONTENIDOS_VALOR, TypePerfiles.ADMINISTRADOR_ENTIDAD_VALOR, TypePerfiles.SUPER_ADMINISTRADOR_VALOR, TypePerfiles.GESTOR_VALOR, TypePerfiles.INFORMADOR_VALOR})
    public void deleteProcedimientoTramite(Long id) throws RecursoNoEncontradoException {
        modoConsultaServiceFacade.comprobarEscrituraPermitida();
        JProcedimientoTramite entidad = procedimientoTramiteRepository.getReference(id);
        procedimientoTramiteRepository.delete(entidad);
    }

    @Override
    @RolesAllowed({TypePerfiles.ADMINISTRADOR_CONTENIDOS_VALOR, TypePerfiles.ADMINISTRADOR_ENTIDAD_VALOR, TypePerfiles.SUPER_ADMINISTRADOR_VALOR, TypePerfiles.GESTOR_VALOR, TypePerfiles.INFORMADOR_VALOR})
    public void guardarFlujo(ProcedimientoBaseDTO data, ProcedimientoBaseDTO dataDefinitivo, TypeProcedimientoEstado estadoDestino, String mensajes, TypePerfiles perfil, boolean pendienteMensajeSupervisor, boolean pendienteMensajesGestor, Long idEntidad, String ruta) throws SeccionResponsablePendienteException {

        modoConsultaServiceFacade.comprobarEscrituraPermitida();
        validarSeccionResponsableParaFlujo(data);
        final TypeProcedimientoEstado estadoAnterior = data.getEstado();

        // Paso 0. Marcamos para indexar en solr/elastic y SIA.
        TypeIndexacion tipo = (data instanceof ProcedimientoDTO) ? TypeIndexacion.PROCEDIMIENTO : TypeIndexacion.SERVICIO;

        //Solo indexar en SOLR/SIA en estado publicado o cerrado
        if (estadoDestino != null && (estadoDestino == TypeProcedimientoEstado.PUBLICADO || estadoDestino == TypeProcedimientoEstado.CERRADO)) {
            // 2 == borrado ; 1 == insertar
            int accionIdx = (estadoDestino == TypeProcedimientoEstado.CERRADO) ? 2 : 1;
            indexacionRepository.guardarIndexar(data.getCodigo(), tipo, idEntidad, accionIdx);
            int accion = (estadoDestino == TypeProcedimientoEstado.CERRADO) ? 0 : 1;
            indexacionSIARepository.guardarIndexar(data.getCodigo(), tipo.toString(), idEntidad, 1, accion);
        }


        if (data instanceof ProcedimientoDTO && estadoDestino != null && estadoDestino.isEstadoValidacionPDUparaIndexar()) {
            Integer accionPDU = UtilPDU.getAccion((ProcedimientoDTO) data, (ProcedimientoDTO) dataDefinitivo, estadoDestino);
            if (accionPDU != null) {
                indexacionPDURepository.guardarIndexar(data.getCodigo(), tipo.toString(), idEntidad, accionPDU);
            }
        }

        if (data instanceof ProcedimientoDTO) {
            ProcedimientoBaseDTO procedimientoGuardado =
                    getProcedimientoDTOByCodigoWF(data.getCodigoWF());

            crearAuditoria(procedimientoGuardado, data, perfil, "auditoria.flujo.modificar", TypeAccionAuditoria.MODIFICACION.toString(), ruta);

        }

        // Primero borramos el wf destino (si es de destinto wf)
        String literalFlujo = "auditoria.flujo." + (estadoAnterior == null ? "" : estadoAnterior.toString()) + "." + (estadoDestino == null ? "" : estadoDestino.toString());
        if (TypeProcedimientoEstado.distintoWorkflow(estadoAnterior, estadoDestino)) {

            Long codigoWF = procedimientoRepository.getCodigoByWF(data.getCodigo(), true);// estadoDestino.getWorkflowSegunEstado().getValor());
            ProcedimientoBaseDTO procDestino = null;
            if (data instanceof ProcedimientoDTO && codigoWF != null) {
                procDestino = getProcedimientoDTOByCodigoWF(codigoWF);
            }
            if (data instanceof ServicioDTO && codigoWF != null) {
                procDestino = getProcedimientoDTOByCodigoWF(codigoWF);
            }

            if (procDestino == null && data.getCodigo() != null) {
                if (estadoDestino != null && estadoDestino.equals(TypeProcedimientoEstado.CERRADO)) {
                    generarAuditoria(literalFlujo, data.getCodigo(), data.getUsuarioAuditoria(), perfil, TypeAccionAuditoria.BAJA.toString(), estadoAnterior, estadoDestino);
                } else {
                    generarAuditoria(literalFlujo, data.getCodigo(), data.getUsuarioAuditoria(), perfil, TypeAccionAuditoria.MODIFICACION.toString(), estadoAnterior, estadoDestino);
                }

            } else {
                if (estadoDestino != null && estadoDestino.equals(TypeProcedimientoEstado.CERRADO)) {
                    crearAuditoria(procDestino, data, perfil, literalFlujo, TypeAccionAuditoria.BAJA.toString(), ruta, true, estadoAnterior, estadoDestino);
                } else {
                    crearAuditoria(procDestino, data, perfil, literalFlujo, TypeAccionAuditoria.MODIFICACION.toString(), ruta, true, estadoAnterior, estadoDestino);
                }
            }

            // Borramos el wf destino
            procedimientoRepository.deleteWF(data.getCodigo(), estadoDestino.getWorkflowSegunEstado().getValor());
        } else {
            // Cambio de estado en el mismo wf
            generarAuditoria(literalFlujo, data.getCodigo(), data.getUsuarioAuditoria(), perfil, TypeAccionAuditoria.MODIFICACION.toString(), estadoAnterior, estadoDestino);
        }

        // Segundo actualizamos el dato
        JProcedimientoWorkflow jProcWF = procedimientoRepository.getWFByCodigoWF(data.getCodigoWF());

        data.setEstado(estadoDestino);
        data.setWorkflow(estadoDestino.getWorkflowSegunEstado());
        this.updateWF(data, jProcWF, ruta);

        // Actualizamos los mensajes de procedimientos
        procedimientoRepository.actualizarMensajes(data.getCodigo(), mensajes, pendienteMensajeSupervisor, pendienteMensajesGestor);

    }


    @Override
    @RolesAllowed({TypePerfiles.ADMINISTRADOR_CONTENIDOS_VALOR, TypePerfiles.ADMINISTRADOR_ENTIDAD_VALOR, TypePerfiles.SUPER_ADMINISTRADOR_VALOR, TypePerfiles.GESTOR_VALOR, TypePerfiles.INFORMADOR_VALOR})
    public void actualizarMensajes(Long idProc, String mensajes, boolean pendienteMensajeSupervisor, boolean pendienteMensajesGestor) {
        procedimientoRepository.actualizarMensajes(idProc, mensajes, pendienteMensajeSupervisor, pendienteMensajesGestor);
    }

    @Override
    @RolesAllowed({TypePerfiles.ADMINISTRADOR_CONTENIDOS_VALOR, TypePerfiles.ADMINISTRADOR_ENTIDAD_VALOR, TypePerfiles.SUPER_ADMINISTRADOR_VALOR, TypePerfiles.GESTOR_VALOR, TypePerfiles.INFORMADOR_VALOR})
    public Long getCodigoByWF(Long codigo, boolean valor) {
        return procedimientoRepository.getCodigoByWF(codigo, valor);
    }

    @Override
    @RolesAllowed({TypePerfiles.ADMINISTRADOR_CONTENIDOS_VALOR, TypePerfiles.ADMINISTRADOR_ENTIDAD_VALOR, TypePerfiles.SUPER_ADMINISTRADOR_VALOR, TypePerfiles.GESTOR_VALOR, TypePerfiles.INFORMADOR_VALOR})
    public void actualizarSolr(IndexacionDTO proc, ResultadoAccion resultadoAccion) {
        indexacionRepository.actualizarDato(proc, resultadoAccion);
        procedimientoRepository.actualizarSolr(proc, resultadoAccion);
    }

    @Override
    @RolesAllowed({TypePerfiles.ADMINISTRADOR_CONTENIDOS_VALOR, TypePerfiles.ADMINISTRADOR_ENTIDAD_VALOR, TypePerfiles.SUPER_ADMINISTRADOR_VALOR, TypePerfiles.GESTOR_VALOR, TypePerfiles.INFORMADOR_VALOR})
    public void actualizarSIA(IndexacionSIADTO siadto, ResultadoSIA resultadoAccion) {
        if (siadto.getCodigo() != null) {
            indexacionSIARepository.actualizarDato(siadto, resultadoAccion);
        }
        //if (resultadoAccion.getResultado() != ResultadoSIA.RESULTADO_NO_HACER_NADA) {
        procedimientoRepository.actualizarSIA(siadto, resultadoAccion);
        //}
    }

    @Override
    @RolesAllowed({TypePerfiles.ADMINISTRADOR_CONTENIDOS_VALOR, TypePerfiles.ADMINISTRADOR_ENTIDAD_VALOR, TypePerfiles.SUPER_ADMINISTRADOR_VALOR, TypePerfiles.GESTOR_VALOR, TypePerfiles.INFORMADOR_VALOR, TypePerfiles.RESTAPI_VALOR})
    public Long getCodigoPublicado(Long codProc) {
        return procedimientoRepository.getCodigoByWF(codProc, Constantes.PROCEDIMIENTO_DEFINITIVO);
    }

    @Override
    @RolesAllowed({TypePerfiles.RESTAPI_VALOR})
    public Long getCodigoModificacion(Long codProc) {
        return procedimientoRepository.getCodigoByWF(codProc, Constantes.PROCEDIMIENTO_ENMODIFICACION);
    }

    @Override
    @RolesAllowed({TypePerfiles.ADMINISTRADOR_CONTENIDOS_VALOR, TypePerfiles.ADMINISTRADOR_ENTIDAD_VALOR, TypePerfiles.SUPER_ADMINISTRADOR_VALOR, TypePerfiles.GESTOR_VALOR, TypePerfiles.INFORMADOR_VALOR})
    public DataIndexacion findDataIndexacionTram(ProcedimientoTramiteDTO tramite, ProcedimientoDTO procedimientoDTO, PathUA pathUA, IPluginIndexacion pluginIndexacion) {
        return CastUtil.getDataIndexacion(tramite, procedimientoDTO, pathUA, pluginIndexacion);

    }

    @Override
    @RolesAllowed({TypePerfiles.ADMINISTRADOR_CONTENIDOS_VALOR, TypePerfiles.ADMINISTRADOR_ENTIDAD_VALOR, TypePerfiles.SUPER_ADMINISTRADOR_VALOR, TypePerfiles.GESTOR_VALOR, TypePerfiles.INFORMADOR_VALOR})
    public String getMensajesByCodigo(Long codigo) {
        return procedimientoRepository.getMensajesByCodigo(codigo);
    }

    @Override
    @RolesAllowed({TypePerfiles.ADMINISTRADOR_CONTENIDOS_VALOR, TypePerfiles.ADMINISTRADOR_ENTIDAD_VALOR, TypePerfiles.SUPER_ADMINISTRADOR_VALOR, TypePerfiles.GESTOR_VALOR, TypePerfiles.INFORMADOR_VALOR, TypePerfiles.RESTAPI_VALOR})
    public ServicioDTO findServicioByCodigo(Long codigo) {
        return (ServicioDTO) getProcedimientoDTOByCodigo(codigo);
    }

    @Override
    @RolesAllowed({TypePerfiles.ADMINISTRADOR_CONTENIDOS_VALOR, TypePerfiles.ADMINISTRADOR_ENTIDAD_VALOR, TypePerfiles.SUPER_ADMINISTRADOR_VALOR, TypePerfiles.GESTOR_VALOR, TypePerfiles.INFORMADOR_VALOR, TypePerfiles.RESTAPI_VALOR})
    public Pagina<IndexacionDTO> getProcedimientosParaIndexacion(boolean isTipoProcedimiento, Long idEntidad) {
        return procedimientoRepository.getProcedimientosParaIndexacion(isTipoProcedimiento, idEntidad);
    }

    @Override
    @RolesAllowed({TypePerfiles.ADMINISTRADOR_CONTENIDOS_VALOR, TypePerfiles.ADMINISTRADOR_ENTIDAD_VALOR, TypePerfiles.SUPER_ADMINISTRADOR_VALOR, TypePerfiles.GESTOR_VALOR, TypePerfiles.INFORMADOR_VALOR, TypePerfiles.RESTAPI_VALOR})
    public Pagina<IndexacionSIADTO> getProcedimientosParaIndexacionSIA(Long idEntidad) {
        return procedimientoRepository.getProcedimientosParaIndexacionSIA(idEntidad);
    }


    @Override
    @RolesAllowed({TypePerfiles.ADMINISTRADOR_CONTENIDOS_VALOR, TypePerfiles.ADMINISTRADOR_ENTIDAD_VALOR, TypePerfiles.SUPER_ADMINISTRADOR_VALOR, TypePerfiles.GESTOR_VALOR, TypePerfiles.INFORMADOR_VALOR, TypePerfiles.RESTAPI_VALOR})
    public IndexFile findDataIndexacionProcDoc(ProcedimientoDTO procedimientoDTO, ProcedimientoDocumentoDTO doc, DocumentoTraduccion documentoTraduccion, PathUA pathUA, String ruta, IPluginIndexacion pluginIndexacion) {
        FicheroDTO ficheroDTO = ficheroExternoRepository.getContentById(documentoTraduccion.getFicheroDTO().getCodigo(), ruta);
        return CastUtil.getDataIndexacion(procedimientoDTO, doc, documentoTraduccion, ficheroDTO, documentoTraduccion.getIdioma(), pathUA, pluginIndexacion);
    }

    @Override
    @RolesAllowed({TypePerfiles.RESTAPI_VALOR})
    public Pagina<ProcedimientoDocumentoDTO> findProcedimientoDocumentoByFiltroRest(ProcedimientoDocumentoFiltro filtro) {
        try {
            List<ProcedimientoDocumentoDTO> items = procedimientoDocumentoRepository.findPagedByFiltroRest(filtro);
            long total = procedimientoDocumentoRepository.countByFiltro(filtro);
            return new Pagina<>(items, total);
        } catch (Exception e) {
            LOG.error("Error", e);
            List<ProcedimientoDocumentoDTO> items = new ArrayList<>();
            return new Pagina<>(items, 0L);
        }
    }

    @Override
    @RolesAllowed({TypePerfiles.ADMINISTRADOR_CONTENIDOS_VALOR, TypePerfiles.ADMINISTRADOR_ENTIDAD_VALOR, TypePerfiles.SUPER_ADMINISTRADOR_VALOR, TypePerfiles.GESTOR_VALOR, TypePerfiles.INFORMADOR_VALOR, TypePerfiles.RESTAPI_VALOR})
    public IndexFile findDataIndexacionTramDoc(ProcedimientoTramiteDTO tramite, ProcedimientoDTO procedimientoDTO, ProcedimientoDocumentoDTO doc, DocumentoTraduccion fichero, PathUA pathUA, String ruta, IPluginIndexacion pluginIndexacion) {
        FicheroDTO ficheroDTO = ficheroExternoRepository.getContentById(fichero.getFicheroDTO().getCodigo(), ruta);
        return CastUtil.getDataIndexacion(procedimientoDTO, tramite, doc, fichero, ficheroDTO, fichero.getIdioma(), pathUA, pluginIndexacion);
    }

    @Override
    @RolesAllowed({TypePerfiles.RESTAPI_VALOR})
    public Pagina<ProcedimientoTramiteDTO> findProcedimientoTramiteByFiltroRest(ProcedimientoTramiteFiltro filtro) {
        try {
            if (filtro.getCodigoTramite() != null && filtro.getEstadoWF() != null) {
                List<ProcedimientoTramiteDTO> items = procedimientoTramiteRepository.findPagedByFiltroRest(filtro);
                List<ProcedimientoTramiteDTO> defs = new ArrayList<>();
                switch (filtro.getEstadoWF()) {
                    case "A":
                        defs.addAll((items));
                        break;
                    case "B":
                    case "M":
                        boolean definitivo = "M".equals(filtro.getEstadoWF());
                        for (ProcedimientoTramiteDTO item : items) {
                            if (item.getProcedimiento().getWorkflow() == definitivo) {
                                defs.add(item);
                                break;
                            }
                        }
                        break;
                    case "T":
                        for (ProcedimientoTramiteDTO item : items) {
                            if (item.getProcedimiento().getWorkflow() == TypeProcedimientoWorkflow.DEFINITIVO.getValor()) {
                                defs.add(item);
                                break;
                            }
                        }
                        if (defs.isEmpty() && !items.isEmpty()) {
                            defs.add(items.get(0));
                        }
                        break;
                    default:
                        defs = items;
                }

                return new Pagina<>(defs, defs.size());

            } else {
                List<ProcedimientoTramiteDTO> items = procedimientoTramiteRepository.findPagedByFiltroRest(filtro);
                long total = procedimientoTramiteRepository.countByFiltro(filtro);
                return new Pagina<>(items, total);
            }
        } catch (Exception e) {
            LOG.error("Error", e);
            List<ProcedimientoTramiteDTO> items = new ArrayList<>();
            return new Pagina<>(items, 0L);
        }
    }


    @Override
    @RolesAllowed({TypePerfiles.RESTAPI_VALOR})
    public List<ProcedimientoDocumentoDTO> getDocumentosByTram(Long codigo) {
        JProcedimientoTramite jtramite = procedimientoTramiteRepository.findById(codigo);

        if (jtramite != null && jtramite.getListaDocumentos() != null) {
            return procedimientoRepository.getDocumentosByListaDocumentos(jtramite.getListaDocumentos());
        }

        return new ArrayList<>();
    }

    @Override
    @RolesAllowed({TypePerfiles.RESTAPI_VALOR})
    public List<ProcedimientoDocumentoDTO> getModelosByTram(Long codigo) {
        JProcedimientoTramite jtramite = procedimientoTramiteRepository.findById(codigo);

        if (jtramite != null && jtramite.getListaModelos() != null) {
            return procedimientoRepository.getDocumentosByListaDocumentos(jtramite.getListaModelos());
        }

        return new ArrayList<>();
    }

    @Override
    @RolesAllowed({TypePerfiles.RESTAPI_VALOR})
    public List<TipoPublicoObjetivoEntidadDTO> getTipoPubObjEntByCodProcWF(Long codigoWF) {
        return procedimientoRepository.getTipoPubObjEntByWFRest(codigoWF);
    }

    @Override
    @RolesAllowed({TypePerfiles.RESTAPI_VALOR})
    public List<ProcedimientoDocumentoDTO> getDocumentosLOPDByCodProcWF(Long codigoWF) {
        JProcedimientoWorkflow jprocWF = procedimientoRepository.getWFByCodigoWF(codigoWF);

        if (jprocWF != null) {
            return procedimientoRepository.getDocumentosByListaDocumentos(jprocWF.getListaDocumentosLOPD());
        } else {
            return new ArrayList<>();
        }
    }

    @Override
    @RolesAllowed({TypePerfiles.RESTAPI_VALOR})
    public List<ProcedimientoDocumentoDTO> getDocumentosByCodProcWF(Long codigoWF) {
        JProcedimientoWorkflow jprocWF = procedimientoRepository.getWFByCodigoWF(codigoWF);

        if (jprocWF != null) {
            return procedimientoRepository.getDocumentosByListaDocumentos(jprocWF.getListaDocumentos());
        } else {
            return new ArrayList<>();
        }
    }

    @Override
    @RolesAllowed({TypePerfiles.RESTAPI_VALOR})
    public List<TemaDTO> getTemasByCodProcWF(Long codigoWF) {
        List<TemaDTO> temasDTO = new ArrayList<>();

        JProcedimientoWorkflow jprocWF = procedimientoRepository.getWFByCodigoWF(codigoWF);

        if (jprocWF != null && jprocWF.getTemas() != null) {
            for (JTema tema : jprocWF.getTemas()) {
                temasDTO.add(temaConverter.createDTO(tema));
            }
        }

        return temasDTO;
    }

    @Override
    @RolesAllowed({TypePerfiles.RESTAPI_VALOR})
    public List<NormativaDTO> getNormativasByCodProcWF(Long codigoWF) {
        return procedimientoRepository.getNormativasByWFRest(codigoWF);
    }

    @Override
    @RolesAllowed({TypePerfiles.RESTAPI_VALOR})
    public List<CategoriaPDUDTO> getCategoriasPDUByCodProcWF(Long codigoWF) {
        return procedimientoRepository.getCategoriasPDUByWFRest(codigoWF);
    }

    @Override
    @RolesAllowed({TypePerfiles.RESTAPI_VALOR})
    public List<TasaProcedimientoDTO> getTasasTramite(Long codigoTramite) {
        return procedimientoRepository.getTasasByListaTasas(codigoTramite);
    }

    @Override
    @RolesAllowed({TypePerfiles.RESTAPI_VALOR})
    public TasaServicioDTO getTasaServicioByCodProcWF(Long codigoWF) {
        JProcedimientoWorkflow jprocWF = procedimientoRepository.getWFByCodigoWF(codigoWF);

        if (jprocWF != null && jprocWF.getListaTasas() != null && !jprocWF.getListaTasas().isEmpty()) {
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
            return tasaDTO;
        }

        return null;
    }

    @Override
    @RolesAllowed({TypePerfiles.RESTAPI_VALOR, TypePerfiles.ADMINISTRADOR_CONTENIDOS_VALOR, TypePerfiles.ADMINISTRADOR_ENTIDAD_VALOR, TypePerfiles.SUPER_ADMINISTRADOR_VALOR, TypePerfiles.GESTOR_VALOR, TypePerfiles.INFORMADOR_VALOR, TypePerfiles.RESTAPI_VALOR})
    public String obtenerIdiomaEntidad(Long codigoProc) {
        return procedimientoRepository.obtenerIdiomaEntidad(codigoProc);
    }

    @Override
    @RolesAllowed({TypePerfiles.RESTAPI_VALOR, TypePerfiles.ADMINISTRADOR_CONTENIDOS_VALOR, TypePerfiles.ADMINISTRADOR_ENTIDAD_VALOR, TypePerfiles.SUPER_ADMINISTRADOR_VALOR, TypePerfiles.GESTOR_VALOR, TypePerfiles.INFORMADOR_VALOR, TypePerfiles.RESTAPI_VALOR})
    @TransactionTimeout(value = 30, unit = TimeUnit.MINUTES)
    public List<ProcedimientoCompletoDTO> findExportByFiltro(ProcedimientoFiltro filtro, ExportarDatos exportarDatos) {
        ProcedimientoFiltro filtroClonado = filtro.clone();
        if (filtroClonado.getEstadoWF() == null) {
            filtroClonado.setEstadoWF("T");
        }

        List<ProcedimientoCompletoDTO> procedimientos = new ArrayList<>();
        if (exportarDatos.isEstados()) {
            if ("T".equals(filtroClonado.getEstadoWF()) || "A".equals(filtroClonado.getEstadoWF())) {
                if (exportarDatos.getTodosLosDatos()) {
                    int offset = 0;
                    int batchSize = EXPORT_BATCH_SIZE;
                    while (batchSize == EXPORT_BATCH_SIZE) {
                        filtroClonado.setPaginaFirst(offset);
                        filtroClonado.setPaginaTamanyo(EXPORT_BATCH_SIZE);
                        List<ProcedimientoCompletoDTO> batch = procedimientoRepository.findProcedimientosPagedByFiltroExport(filtroClonado);
                        batchSize = batch.size();
                        procedimientos.addAll(batch);
                        offset += EXPORT_BATCH_SIZE;
                        LOG.debug("Exportar procedimientos (completo): lote procesado offset={}, obtenidos={}, total acumulado={}", offset, batchSize, procedimientos.size());
                    }
                } else {
                    procedimientos = procedimientoRepository.findProcedimientosPagedByFiltroExport(filtroClonado);
                }
            } else {
                List<ProcedimientoBaseDTO> allProcs = new ArrayList<>();
                if (exportarDatos.getTodosLosDatos()) {
                    int offset = 0;
                    int batchSize = EXPORT_BATCH_SIZE;
                    while (batchSize == EXPORT_BATCH_SIZE) {
                        filtroClonado.setPaginaFirst(offset);
                        filtroClonado.setPaginaTamanyo(EXPORT_BATCH_SIZE);
                        List<ProcedimientoBaseDTO> batch = procedimientoRepository.findProcedimientosPagedByFiltroRest(filtroClonado, true);
                        batchSize = batch.size();
                        allProcs.addAll(batch);
                        LOG.debug("Exportar procedimientos (REST): lote procesado offset={}, obtenidos={}, total acumulado={}", offset, batchSize, allProcs.size());
                        offset += EXPORT_BATCH_SIZE;
                    }
                } else {
                    allProcs = procedimientoRepository.findProcedimientosPagedByFiltroRest(filtroClonado, true);
                }
                for (ProcedimientoBaseDTO proc : allProcs) {
                    ProcedimientoCompletoDTO p = new ProcedimientoCompletoDTO();
                    p.addProcedimientoBase(proc);
                    p.setCodigo(proc.getCodigo());
                    procedimientos.add(p);
                }
            }
        } else {
            if (exportarDatos.getTodosLosDatos()) {
                int offset = 0;
                int batchSize = EXPORT_BATCH_SIZE;
                while (batchSize == EXPORT_BATCH_SIZE) {
                    filtroClonado.setPaginaFirst(offset);
                    filtroClonado.setPaginaTamanyo(EXPORT_BATCH_SIZE);
                    List<ProcedimientoCompletoDTO> batch = procedimientoRepository.findProcedimientosPagedByFiltroExport(filtroClonado);
                    batchSize = batch.size();
                    procedimientos.addAll(batch);
                    offset += EXPORT_BATCH_SIZE;
                    LOG.info("Exportar procedimientos (sin estados): lote procesado offset={}, obtenidos={}, total acumulado={}", offset, batchSize, procedimientos.size());
                }
            } else {
                procedimientos = procedimientoRepository.findProcedimientosPagedByFiltroExport(filtroClonado);
            }
            // Mantener ambos workflows en la exportación, también cuando no se filtra por estados.
            // UtilExport.getValoresCompletos() crea una fila independiente para cada versión.
            // Anteriormente se descartaba la modificación al existir una versión publicada,
            // lo que impedía exportar las dos filas del mismo procedimiento.
        }
        // Con "Mostrar solo un estado", priorizar el workflow publicado.
        // Si un procedimiento/servicio solo tiene una version en modificacion, se mantiene.
        // Se aplica tras recuperar los datos para no alterar el filtro ni la paginacion.
        if (!exportarDatos.isEstados()) {
            for (ProcedimientoCompletoDTO procedimiento : procedimientos) {
                if (procedimiento != null
                        && procedimiento.getProcedimientoBaseDTOPub() != null
                        && procedimiento.getProcedimientoBaseDTOPub().getCodigo() != null
                        && procedimiento.getProcedimientoBaseDTOMod() != null
                        && procedimiento.getProcedimientoBaseDTOMod().getCodigo() != null) {
                    procedimiento.setProcedimientoMod(new ProcedimientoBaseDTO());
                }
            }
        }

        // Consultar la auditoria SOLO cuando se haya seleccionado ese campo.
        // Se aplica a servicios, procedimientos y a los filtros de un solo WF.
        boolean exportarUsuarioAuditoria = exportarDatos.getCampos() != null
                && exportarDatos.getCampos().stream().anyMatch(
                campo -> campo.isSeleccionado() && "usuarioUltimaActualizacion".equals(campo.getCampo()));
        if (exportarUsuarioAuditoria) {
            completarUsuariosAuditoriaExportacion(procedimientos);
        }
        return procedimientos;
    }

    /**
     * Rellena NOM_USUARI_DARRERA_ACT sin N+1 queries de auditoria.
     * La auditoria corresponde al procedimiento/servicio completo; si tiene
     * workflow publicado y en modificacion, ambas versiones muestran el
     * ultimo usuario auditado de ese mismo procedimiento/servicio.
     */
    private void completarUsuariosAuditoriaExportacion(List<ProcedimientoCompletoDTO> procedimientos) {
        if (procedimientos == null || procedimientos.isEmpty()) {
            return;
        }
        Set<Long> codigos = new LinkedHashSet<>();
        for (ProcedimientoCompletoDTO procedimiento : procedimientos) {
            if (procedimiento != null && procedimiento.getCodigo() != null) {
                codigos.add(procedimiento.getCodigo());
            }
        }
        Map<Long, String> usuarios = procedimientoRepository.findUltimosUsuariosAuditoria(codigos);
        int informados = 0;
        for (ProcedimientoCompletoDTO procedimiento : procedimientos) {
            if (procedimiento == null) {
                continue;
            }
            String usuario = usuarios.get(procedimiento.getCodigo());
            if (usuario == null) {
                continue;
            }
            ProcedimientoBaseDTO publicado = procedimiento.getProcedimientoBaseDTOPub();
            ProcedimientoBaseDTO modificado = procedimiento.getProcedimientoBaseDTOMod();
            if (publicado != null && publicado.getCodigo() != null) {
                publicado.setUsuarioAuditoria(usuario);
            }
            if (modificado != null && modificado.getCodigo() != null) {
                modificado.setUsuarioAuditoria(usuario);
            }
            informados++;
        }
        LOG.info("Exportacion: usuarios de ultima auditoria encontrados para {} de {} procedimientos/servicios",
                informados, codigos.size());
    }

    @Override
    @RolesAllowed({TypePerfiles.RESTAPI_VALOR, TypePerfiles.ADMINISTRADOR_CONTENIDOS_VALOR, TypePerfiles.ADMINISTRADOR_ENTIDAD_VALOR, TypePerfiles.SUPER_ADMINISTRADOR_VALOR, TypePerfiles.GESTOR_VALOR, TypePerfiles.INFORMADOR_VALOR, TypePerfiles.RESTAPI_VALOR})
    public boolean tieneWF(Long id, boolean tipoWF) {
        return procedimientoRepository.checkExisteWF(id, tipoWF);
    }

    @Override
    @RolesAllowed({TypePerfiles.RESTAPI_VALOR, TypePerfiles.ADMINISTRADOR_CONTENIDOS_VALOR, TypePerfiles.ADMINISTRADOR_ENTIDAD_VALOR, TypePerfiles.SUPER_ADMINISTRADOR_VALOR, TypePerfiles.GESTOR_VALOR, TypePerfiles.INFORMADOR_VALOR, TypePerfiles.RESTAPI_VALOR})
    public Long clonarProcedimiento(Long idProcedimiento, boolean wfSeleccionado, String usuario, String ruta) {
        //LOG.debug("Clonar procedimiento");
        JProcedimiento jprocClonado = JProcedimiento.clonar(procedimientoRepository.getReference(idProcedimiento));
        Long idProcedimientoWF = procedimientoRepository.getCodigoByWF(idProcedimiento, wfSeleccionado);
        JProcedimientoWorkflow jprocWFClonado = JProcedimientoWorkflow.clonar(procedimientoRepository.getWF(idProcedimiento, wfSeleccionado), jprocClonado, usuario);

        procedimientoRepository.create(jprocClonado);
        // El tipo propio ya se ha clonado en JProcedimientoWorkflow.clonar().
        // Debe persistirse como un registro nuevo; nunca reutilizar el tipo del origen
        // por tener el mismo identificador SISTRA. Las plantillas se mantienen por referencia.
        if (jprocWFClonado.getTramiteElectronico() != null) {
            JTipoTramitacion tipoClonado = jprocWFClonado.getTramiteElectronico();
            jprocWFClonado.setTramiteElectronico(procedimientoRepository.guardarTipoTramitacion(tipoClonado));
        }
        Long idProcWFClonado = procedimientoRepository.createWF(jprocWFClonado);
        //LOG.debug("Proc clonado");

        //Normativa
        procedimientoRepository.clonarNormativas(idProcedimientoWF, idProcWFClonado);

        //Categorias PDU
        procedimientoRepository.clonarCategoriasPDU(idProcedimientoWF, idProcWFClonado);

        //Publicos objetivo
        procedimientoRepository.clonarPublicoObjetivo(idProcedimientoWF, idProcWFClonado);

        //Documentos
        procedimientoRepository.clonarDocumentos(idProcedimientoWF, idProcWFClonado, ruta);

        //Tramites
        procedimientoRepository.clonarTramites(idProcedimientoWF, idProcWFClonado, ruta);

        //Tasa servicio (Tasas Procedimiento en tramites)
        procedimientoRepository.clonarTasaServicio(idProcedimientoWF, idProcWFClonado);

        //Auditoria
        try {
            List<AuditoriaCambio> cambios = new ArrayList<>();
            //Mensaje de clonación
            AuditoriaCambio cambioClon = new AuditoriaCambio();
            if (Constantes.PROCEDIMIENTO.equals(jprocClonado.getTipo())) {
                cambioClon.setIdCampo("auditoria.procedimiento.clonar");
            } else {
                cambioClon.setIdCampo("auditoria.servicio.clonar");
            }
            AuditoriaValorCampo valorClon = new AuditoriaValorCampo();
            valorClon.setValorNuevo(procedimientoRepository.getNombreProcedimientoServicio(idProcedimiento));
            cambioClon.getValoresModificados().add(valorClon);
            cambios.add(cambioClon);

            //Mensaje de transición de flujo
            JProcedimientoWorkflow jprocWFOriginal = procedimientoRepository.getWF(idProcedimiento, wfSeleccionado);
            AuditoriaCambio cambioFlujo = new AuditoriaCambio();
            cambioFlujo.setIdCampo("auditoria.flujo." + jprocWFOriginal.getEstado() + "." + TypeProcedimientoEstado.MODIFICACION.toString());
            cambios.add(cambioFlujo);

            String auditoriaJson = JSONUtil.toJSON(cambios);
            JProcedimientoAuditoria jprocAudit = new JProcedimientoAuditoria();
            jprocAudit.setProcedimiento(jprocClonado);
            Calendar calendar = Calendar.getInstance();
            jprocAudit.setFechaModificacion(calendar.getTime());
            jprocAudit.setListaModificaciones(auditoriaJson);
            jprocAudit.setUsuarioModificacion(usuario);
            jprocAudit.setUsuarioPerfil("");
            jprocAudit.setLiteralFlujo("auditoria.flujo.clonar");
            jprocAudit.setAccion(TypeAccionAuditoria.ALTA.toString());
            this.auditoriaRepository.guardar(jprocAudit);
        } catch (Exception e) {
            LOG.error("Error creando auditoria de clonación", e);
        }

        // LOG.debug("Clonar procedimiento FIN");

        return idProcWFClonado;
    }

    @Override
    @PermitAll
    public boolean isPublicadoFuturo(IndexacionPDUDto dato) {
        try {
            JProcedimientoWorkflow procWf = procedimientoRepository.getWF(dato.getCodElemento(), false);
            return procWf.getFechaPublicacion() != null && procWf.getFechaPublicacion().after(new Date());
        } catch (Exception e) {
            LOG.error("Error obteniendo el procedimiento", e);
            throw e;
        }

    }

    @Override
    @PermitAll
    public SiaCumpleEnviable isProcServEnviableCumpleDatos(ProcedimientoBaseDTO data, String idioma) {
        final boolean isVisibleUA = uaRepository.isVisibleUA(data.getUaInstructor());
        final String codigoIdCentro = uaRepository.obtenerCodigoDIR3(data.getUaInstructor().getCodigo());
        SiaEnviableResultado siaEnviable;
        if (data instanceof ProcedimientoDTO) {
            siaEnviable = SiaUtils.isEnviable(isVisibleUA, codigoIdCentro, (ProcedimientoDTO) data, true, idioma);
        } else {
            siaEnviable = SiaUtils.isEnviable(isVisibleUA, codigoIdCentro, (ServicioDTO) data, true, idioma);
        }
        SiaCumpleDatos siaCumpleDatos = null;
        EntidadRaizDTO siaUA = entidadRaizRepository.getEntidadRaizByUA(data.getUaInstructor().getCodigo());
        if (siaUA == null) {
            final String keyEntidad = (data instanceof ServicioDTO) ? "sia.error.servicio.sin.entidad.arrel" : "sia.error.procedimiento.sin.entidad.arrel";
            siaCumpleDatos = new SiaCumpleDatos(false, SiaMessages.getMessage(keyEntidad, idioma));
        } else {
            //final String codigoDir3IdCentro = uaRepository.obtenerCodigoDIR3(data.getUaResponsable().getCodigo());
            final String codigoDir3SiaUA = uaRepository.obtenerCodigoDIR3(siaUA.getUa().getCodigo());
            siaCumpleDatos = SiaUtils.cumpleDatos(codigoIdCentro, codigoDir3SiaUA, data, siaEnviable, false, siaUA, idioma);
        }

        SiaCumpleEnviable siaCumpleEnviable = new SiaCumpleEnviable(true, "");
        if (!siaEnviable.isNotificiarSIA()) {
            siaCumpleEnviable.setCorrecto(false);
            siaCumpleEnviable.addMensaje(siaEnviable.getRespuesta());
        }
        if (!siaCumpleDatos.isCumpleDatos()) {
            siaCumpleEnviable.setCorrecto(false);
            siaCumpleEnviable.addMensaje(siaCumpleDatos.getRespuesta());
        }
        return siaCumpleEnviable;
    }

    @Override
    @PermitAll
    public void revisarProcsPublicadosSIACaducados(Long idEntidad) {
        List<Long> idProcedimientos = procedimientoRepository.revisarProcsPublicadosSIACaducados(idEntidad);
        if (idProcedimientos != null && !idProcedimientos.isEmpty()) {
            for (Long idProc : idProcedimientos) {
                indexacionSIARepository.guardarIndexar(idProc, TypeIndexacion.PROCEDIMIENTO.toString(), idEntidad, 1, 1);

            }
        }

        List<Long> idServicios = procedimientoRepository.revisarServsPublicadosSIACaducados(idEntidad);
        if (idServicios != null && !idServicios.isEmpty()) {
            for (Long idServ : idServicios) {
                indexacionSIARepository.guardarIndexar(idServ, TypeIndexacion.SERVICIO.toString(), idEntidad, 1, 1);

            }
        }
    }

    @Override
    @PermitAll
    public Date getFechaPublicacionByCodigo(Long codigo) {
        return procedimientoRepository.getFechaPublicacionByCodigo(codigo);
    }

    @Override
    @PermitAll
    public String getWorkflowEstados(Long codigo) {
        return procedimientoRepository.getWorkflowEstados(codigo);
    }

    private void validarSeccionResponsableParaFlujo(ProcedimientoBaseDTO data) {
        if (data == null) {
            throw new IllegalArgumentException(
                    "Los datos del procedimiento son obligatorios");
        }

        // Una propuesta sin guardar todavía no ha podido ser validada.
        if (data.getPropuestaSeccionResponsable() != null) {
            throw new SeccionResponsablePendienteException();
        }

        SeccionResponsableDTO seccionDTO = data.getSeccionResponsable();

        if (seccionDTO == null || seccionDTO.getCodigo() == null) {
            throw new SeccionResponsablePendienteException();
        }

        JSeccionResponsable seccion =
                seccionResponsableRepository.findByIdParaActualizar(
                        seccionDTO.getCodigo());

        if (seccion == null) {
            throw new RecursoNoEncontradoException();
        }

        if (!TypeEstadoSeccionResp.ACEPTADA.getCode().equals(seccion.getEstado())) {
            throw new SeccionResponsablePendienteException();
        }

        // Misma vigencia que el buscador de secciones responsables.
        if (data.getEstado() == TypeProcedimientoEstado.MODIFICACION
                && seccion.getFechaCaducidad() != null
                && seccion.getFechaCaducidad().before(new Date())) {
            throw new SeccionResponsableCaducadaException();
        }
    }
}