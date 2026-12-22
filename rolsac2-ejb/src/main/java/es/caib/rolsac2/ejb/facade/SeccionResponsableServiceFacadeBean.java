package es.caib.rolsac2.ejb.facade;

import es.caib.rolsac2.ejb.interceptor.ExceptionTranslate;
import es.caib.rolsac2.ejb.interceptor.Logged;
import es.caib.rolsac2.persistence.converter.SeccionResponsableConverter;
import es.caib.rolsac2.persistence.model.JAlerta;
import es.caib.rolsac2.persistence.model.JSeccionResponsable;
import es.caib.rolsac2.persistence.model.JUsuario;
import es.caib.rolsac2.persistence.model.traduccion.JAlertaTraduccion;
import es.caib.rolsac2.persistence.repository.AlertaRepository;
import es.caib.rolsac2.persistence.repository.EntidadRepository;
import es.caib.rolsac2.persistence.repository.SeccionResponsableRepository;
import es.caib.rolsac2.persistence.repository.UsuarioRepository;
import es.caib.rolsac2.service.exception.BorradoConReferenciasException;
import es.caib.rolsac2.service.exception.DatoDuplicadoException;
import es.caib.rolsac2.service.exception.RecursoNoEncontradoException;
import es.caib.rolsac2.service.facade.SeccionResponsableServiceFacade;
import es.caib.rolsac2.service.model.Pagina;
import es.caib.rolsac2.service.model.SeccionResponsableDTO;
import es.caib.rolsac2.service.model.SeccionResponsableGridDTO;
import es.caib.rolsac2.service.model.filtro.SeccionResponsableFiltro;
import es.caib.rolsac2.service.model.types.TypeAlertas;
import es.caib.rolsac2.service.model.types.TypeEstadoSeccionResp;
import es.caib.rolsac2.service.model.types.TypePerfiles;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.annotation.Resource;
import javax.annotation.security.RolesAllowed;
import javax.ejb.*;
import javax.inject.Inject;
import java.util.*;

@Logged
@ExceptionTranslate
@Stateless
@Local(SeccionResponsableServiceFacade.class)
@TransactionAttribute(TransactionAttributeType.REQUIRES_NEW)
public class SeccionResponsableServiceFacadeBean implements SeccionResponsableServiceFacade {

    private static final Logger LOG = LoggerFactory.getLogger(SeccionResponsableServiceFacadeBean.class);

    @Resource
    SessionContext context;

    @Inject
    EntidadRepository entidadRepository;

    @Inject
    SeccionResponsableConverter converter;

    @Inject
    SeccionResponsableRepository seccionResponsableRepository;

    @Inject
    UsuarioRepository usuarioRepository;


    @Inject
    private AlertaRepository alertaRepository;


    @Override
    @RolesAllowed({TypePerfiles.ADMINISTRADOR_ENTIDAD_VALOR, TypePerfiles.SUPER_ADMINISTRADOR_VALOR})
    public Long create(SeccionResponsableDTO dto) {
        if (dto != null && dto.getCodigo() != null) {
            throw new DatoDuplicadoException(dto.getCodigo());
        }
        validar(dto, true);
        JSeccionResponsable jSeccionResponsable = converter.createEntity(dto);
        if (jSeccionResponsable.getFechaCreacion() == null) {
            jSeccionResponsable.setFechaCreacion(new Date());
        }

        jSeccionResponsable.setUsuarios(resolverUsuarios(dto.getUsuarios()));
        seccionResponsableRepository.create(jSeccionResponsable);
        return jSeccionResponsable.getCodigo();
    }

    @Override
    @RolesAllowed({TypePerfiles.ADMINISTRADOR_ENTIDAD_VALOR, TypePerfiles.SUPER_ADMINISTRADOR_VALOR})
    public void update(SeccionResponsableDTO dto) throws RecursoNoEncontradoException {
        validar(dto, false);

        JSeccionResponsable jSeccionResponsable = seccionResponsableRepository.findByIdParaActualizar(dto.getCodigo());

        if (jSeccionResponsable == null) {
            throw new RecursoNoEncontradoException();
        }

        boolean usuariosEditables = !TypeEstadoSeccionResp.ACEPTADA.getCode()
                .equals(jSeccionResponsable.getEstado());
        converter.mergeEntity(jSeccionResponsable, dto);
        converter.convierteLiteralToTraduccion(jSeccionResponsable, dto.getDescripcion());
        if (usuariosEditables) {
            actualizarUsuarios(jSeccionResponsable, resolverUsuarios(dto.getUsuarios()));
        }
        seccionResponsableRepository.update(jSeccionResponsable);
    }

    @Override
    @RolesAllowed({TypePerfiles.ADMINISTRADOR_ENTIDAD_VALOR, TypePerfiles.SUPER_ADMINISTRADOR_VALOR})
    public void delete(Long id) throws RecursoNoEncontradoException {
        JSeccionResponsable jSeccionResponsable = seccionResponsableRepository.findByIdParaActualizar(id);
        if (jSeccionResponsable == null) {
            throw new RecursoNoEncontradoException();
        }
        if (seccionResponsableRepository.tieneProcedimientosAsociados(id)) {
            throw new BorradoConReferenciasException();
        }
        seccionResponsableRepository.delete(jSeccionResponsable);
    }

    @Override
    @RolesAllowed({TypePerfiles.ADMINISTRADOR_CONTENIDOS_VALOR, TypePerfiles.ADMINISTRADOR_ENTIDAD_VALOR, TypePerfiles.SUPER_ADMINISTRADOR_VALOR, TypePerfiles.GESTOR_VALOR, TypePerfiles.INFORMADOR_VALOR})
    public SeccionResponsableDTO findById(Long id) {
        JSeccionResponsable entity = seccionResponsableRepository.findById(id);
        if (entity == null) {
            throw new RecursoNoEncontradoException();
        }
        return converter.createDTO(seccionResponsableRepository.findById(id));
    }

    @Override
    @RolesAllowed({TypePerfiles.ADMINISTRADOR_CONTENIDOS_VALOR, TypePerfiles.ADMINISTRADOR_ENTIDAD_VALOR, TypePerfiles.SUPER_ADMINISTRADOR_VALOR, TypePerfiles.GESTOR_VALOR, TypePerfiles.INFORMADOR_VALOR})
    public Pagina<SeccionResponsableGridDTO> findByFiltro(SeccionResponsableFiltro filtro) {
        try {
//            List<SeccionResponsableGridDTO> items = seccionResponsableRepository.findPageByFiltro(filtro);
//            long total = seccionResponsableRepository.countByFiltro(filtro);
//            return new Pagina<>(items, total);
            return findByFiltroSinError(filtro);
        } catch (Exception e) {
            LOG.error("Error", e);
            List<SeccionResponsableGridDTO> items = new ArrayList<>();
            return new Pagina<>(items, 0L);
        }
    }

    @RolesAllowed({TypePerfiles.ADMINISTRADOR_CONTENIDOS_VALOR, TypePerfiles.ADMINISTRADOR_ENTIDAD_VALOR, TypePerfiles.SUPER_ADMINISTRADOR_VALOR, TypePerfiles.GESTOR_VALOR, TypePerfiles.INFORMADOR_VALOR})
    @Override
    public Pagina<SeccionResponsableGridDTO> findByFiltroSinError(SeccionResponsableFiltro filtro) {
        //try {
        List<SeccionResponsableGridDTO> items = seccionResponsableRepository.findPageByFiltro(filtro);
        long total = seccionResponsableRepository.countByFiltro(filtro);
        return new Pagina<>(items, total);
        //
    }

    @Override
    @RolesAllowed({TypePerfiles.ADMINISTRADOR_CONTENIDOS_VALOR, TypePerfiles.ADMINISTRADOR_ENTIDAD_VALOR, TypePerfiles.SUPER_ADMINISTRADOR_VALOR, TypePerfiles.GESTOR_VALOR, TypePerfiles.INFORMADOR_VALOR})
    public int countByFiltro(SeccionResponsableFiltro filtro) {
        return (int) seccionResponsableRepository.countByFiltro(filtro);
    }

    private Set<JUsuario> resolverUsuarios(List<Long> ids) {
        Set<JUsuario> usuarios = new LinkedHashSet<>();
        if (ids == null) {
            return usuarios;
        }

        for (Long id : ids) {
            if (id == null) {
                throw new IllegalArgumentException(
                        "El código de usuario no puede ser nulo");
            }
            JUsuario usuario = usuarioRepository.findById(id);
            if (usuario == null) {
                throw new RecursoNoEncontradoException();
            }
            usuarios.add(usuario);
        }
        return usuarios;
    }

    private void actualizarUsuarios(
            JSeccionResponsable entity, Set<JUsuario> usuarios) {
        if (entity.getUsuarios() == null) {
            entity.setUsuarios(new LinkedHashSet<>());
        } else {
            entity.getUsuarios().clear();
        }
        entity.getUsuarios().addAll(usuarios);
    }

    private void validar(SeccionResponsableDTO dto, boolean crear) {
        if (dto == null) {
            throw new IllegalArgumentException("Los datos son obligatorios");
        }
        if (dto.getEstado() == null) {
            throw new IllegalArgumentException("El estado es obligatorio");
        }
        if (dto.getDescripcion() == null || dto.getDescripcion().estaVacio()) {
            throw new IllegalArgumentException("La descripción de la sección responsable es obligatoria");
        }
        if (crear && dto.getFechaCreacion() == null) {
            dto.setFechaCreacion(new Date());
        }
        if (!crear && dto.getCodigo() == null) {
            throw new IllegalArgumentException("El código es obligatorio");
        }

    }


    @Override
    @RolesAllowed({TypePerfiles.ADMINISTRADOR_ENTIDAD_VALOR, TypePerfiles.SUPER_ADMINISTRADOR_VALOR})
    public void denegarPropuesta(SeccionResponsableDTO data, String mensaje, Long entidadCodigo, String idioma, String introduccion) {

        if (data == null || data.getCodigo() == null || mensaje == null || mensaje.trim().isEmpty()) {
            throw new IllegalArgumentException("El código y el motivo de denegación son obligatorios");
        }

        JSeccionResponsable seccion = seccionResponsableRepository.findByIdParaActualizar(data.getCodigo());
        if (seccion == null) {
            throw new RecursoNoEncontradoException();
        }
        if (!TypeEstadoSeccionResp.PENDIENTE.getCode().equals(seccion.getEstado())) {
            throw new IllegalStateException(
                    "La sección responsable no está pendiente de validación");
        }

        actualizarUsuarios(seccion, resolverUsuarios(data.getUsuarios()));
        String textoAlerta = introduccion + "\n" + mensaje.trim()
                + referenciasProcedimientos(seccion.getCodigo(), idioma);

        // Enviar notificación a los usuarios asociados a la sección responsable
        for (JUsuario usuario : seccion.getUsuarios()) {
            //crear notificación por usuario,
            JAlerta alerta = new JAlerta();
            alerta.setUsuario(usuario);
            alerta.setEntidad(entidadRepository.getReference(entidadCodigo));
            alerta.setTipo(TypeAlertas.ALERTAS_VALOR.toString());
            alerta.setAmbito("USU");
            alerta.setFechaIni(new Date());

            JAlertaTraduccion traduccion = new JAlertaTraduccion();
            traduccion.setAlerta(alerta);
            traduccion.setIdioma(idioma);
            traduccion.setDescripcion(textoAlerta.trim());
            alerta.setTraducciones(new ArrayList<>(Collections.singletonList(traduccion)));

            alertaRepository.create(alerta);

        }

        seccionResponsableRepository.desvincularProcedimientos(seccion.getCodigo());
        seccionResponsableRepository.delete(seccion);
    }

    @RolesAllowed({TypePerfiles.ADMINISTRADOR_ENTIDAD_VALOR, TypePerfiles.SUPER_ADMINISTRADOR_VALOR})
    @Override
    public void aceptarPropuesta(SeccionResponsableDTO data, Long entidadCodigo, String idioma, String introduccion) {
        // Validar que los parámetros no sean nulos
        if (data == null || entidadCodigo == null || idioma == null || introduccion == null) {
            throw new IllegalArgumentException("Los parámetros  no pueden ser nulos");
        }
        // Validar que la sección responsable exista
        JSeccionResponsable seccion = seccionResponsableRepository.findByIdParaActualizar(data.getCodigo());
        if (seccion == null) {
            throw new RecursoNoEncontradoException();
        }
        if (!TypeEstadoSeccionResp.PENDIENTE.getCode().equals(seccion.getEstado())) {
            throw new IllegalStateException(
                    "La sección responsable no está pendiente de validación");
        }

        if (data.getDescripcion() == null
                || data.getDescripcion().getTraduccion(idioma) == null
                || data.getDescripcion().getTraduccion(idioma).isBlank()) {
            throw new IllegalArgumentException("La descripción de la sección responsable es obligatoria");
        }

        converter.convierteLiteralToTraduccion(seccion, data.getDescripcion());

        // Conservar la lista de destinatarios editada antes de aceptar.
        actualizarUsuarios(seccion, resolverUsuarios(data.getUsuarios()));

        // Conservar la caducidad editada durante la validación.
        seccion.setFechaCaducidad(data.getFechaCaducidad());
        seccion.setEstado(TypeEstadoSeccionResp.ACEPTADA.getCode());

        String textoAlerta = introduccion + "\n" + data.getDescripcion().getTraduccion(idioma).trim()
                + referenciasProcedimientos(seccion.getCodigo(), idioma);

        // Enviar notificación a los usuarios asociados a la sección responsable
        for (JUsuario usuario : seccion.getUsuarios()) {

            JAlerta alerta = new JAlerta();
            alerta.setUsuario(usuario);
            alerta.setEntidad(entidadRepository.getReference(entidadCodigo));
            alerta.setTipo(TypeAlertas.ALERTAS_VALOR.toString());
            alerta.setAmbito("USU");
            alerta.setFechaIni(new Date());

            JAlertaTraduccion traduccion = new JAlertaTraduccion();
            traduccion.setAlerta(alerta);
            traduccion.setIdioma(idioma);
            traduccion.setDescripcion(textoAlerta.trim());
            alerta.setTraducciones(new ArrayList<>(Collections.singletonList(traduccion)));

            //crear notificación por usuario,
            alertaRepository.create(alerta);

        }


        // Actualizar la sección responsable en la base de datos
        seccionResponsableRepository.update(seccion);

    }


    private String referenciasProcedimientos(Long codigo, String idioma) {
        List<Long> referencias = seccionResponsableRepository.findCodigosProcedimientosAsociados(codigo);
        if (referencias.isEmpty()) {
            return "";
        }
        String etiqueta = "ca".equals(idioma) ? "Procediments/serveis: " : "Procedimientos/servicios: ";
        return "\n" + etiqueta + referencias.stream().map(String::valueOf)
                .collect(java.util.stream.Collectors.joining(", "));
    }

    @Override
    // Si se invoca desde el diálogo, inicia su propia transacción; si ya existe una, se une a ella.
    @TransactionAttribute(TransactionAttributeType.REQUIRED)
    @RolesAllowed({TypePerfiles.ADMINISTRADOR_CONTENIDOS_VALOR, TypePerfiles.ADMINISTRADOR_ENTIDAD_VALOR, TypePerfiles.SUPER_ADMINISTRADOR_VALOR, TypePerfiles.GESTOR_VALOR, TypePerfiles.INFORMADOR_VALOR})
    public Long crearPropuestaEnTransaccion(SeccionResponsableDTO dto) {
        if (dto == null || dto.getCodigo() != null) {
            throw new IllegalArgumentException("La propuesta debe ser nueva y no tener código");
        }

        if (dto.getEstado() != TypeEstadoSeccionResp.PENDIENTE) {
            throw new IllegalArgumentException("La propuesta debe estar pendiente de validación");
        }

        String identificador = context.getCallerPrincipal().getName();
        JUsuario usuario = usuarioRepository.findByIdentificador(identificador);

        if (usuario == null) {
            LOG.error(
                    "No se puede crear la propuesta: el usuario autenticado {} no existe",
                    identificador);
            throw new RecursoNoEncontradoException();
        }

        List<Long> usuarios = dto.getUsuarios() == null
                ? new ArrayList<>()
                : new ArrayList<>(dto.getUsuarios());

        if (!usuarios.contains(usuario.getCodigo())) {
            usuarios.add(usuario.getCodigo());
        }

        dto.setUsuarios(usuarios);
        // La fecha de caducidad se establece desde la administración, no en la propuesta.
        dto.setFechaCaducidad(null);

        return create(dto);
    }

}
