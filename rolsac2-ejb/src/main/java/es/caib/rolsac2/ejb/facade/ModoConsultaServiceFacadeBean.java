package es.caib.rolsac2.ejb.facade;

import es.caib.rolsac2.ejb.interceptor.ExceptionTranslate;
import es.caib.rolsac2.ejb.interceptor.Logged;
import es.caib.rolsac2.persistence.model.*;
import es.caib.rolsac2.persistence.model.traduccion.JAlertaTraduccion;
import es.caib.rolsac2.persistence.repository.*;
import es.caib.rolsac2.service.exception.ModoSoloConsultaException;
import es.caib.rolsac2.service.facade.ModoConsultaServiceFacade;
import es.caib.rolsac2.service.model.ConfiguracionGlobalGridDTO;
import es.caib.rolsac2.service.model.types.TypeAlertas;
import es.caib.rolsac2.service.model.types.TypePerfiles;

import javax.annotation.Resource;
import javax.annotation.security.RolesAllowed;
import javax.ejb.*;
import javax.inject.Inject;
import java.util.ArrayList;
import java.util.List;


@Logged
@ExceptionTranslate
@Stateless
@Local(ModoConsultaServiceFacade.class)
@TransactionAttribute(TransactionAttributeType.REQUIRED)
public class ModoConsultaServiceFacadeBean
        implements ModoConsultaServiceFacade {

    @Inject
    private ConfiguracionGlobalRepository configuracionGlobalRepository;

    @Resource
    private SessionContext sessionContext;


    @Inject
    private UsuarioRepository usuarioRepository;

    @Inject
    private SesionRepository sesionRepository;

    @Inject
    private EntidadRepository entidadRepository;

    @Inject
    private AlertaRepository alertaRepository;

    @Override
    @RolesAllowed({
            TypePerfiles.SUPER_ADMINISTRADOR_VALOR,
            TypePerfiles.ADMINISTRADOR_ENTIDAD_VALOR,
            TypePerfiles.ADMINISTRADOR_CONTENIDOS_VALOR,
            TypePerfiles.GESTOR_VALOR,
            TypePerfiles.INFORMADOR_VALOR
    })
    public boolean isActivo() {

        ConfiguracionGlobalGridDTO configuracion = configuracionGlobalRepository.findByPropiedad(PROPIEDAD_MODO_CONSULTA);

        return interpretarValor(configuracion.getValor());
    }

    @Override
    @RolesAllowed(TypePerfiles.SUPER_ADMINISTRADOR_VALOR)
    public boolean establecerActivo(boolean activo, String mensajeAlerta) {

        if (obtenerPerfilActivo() != TypePerfiles.SUPER_ADMINISTRADOR) {
            throw new SecurityException(
                    "Es necesario tener activo el perfil de superadministrador"
            );
        }

        if (mensajeAlerta == null
                || mensajeAlerta.isBlank()
                || mensajeAlerta.length() > 1000) {
            throw new IllegalArgumentException(
                    "El mensaje de alerta es obligatorio y no puede superar 1000 caracteres"
            );
        }

        ConfiguracionGlobalGridDTO configuracion = configuracionGlobalRepository.findByPropiedad(PROPIEDAD_MODO_CONSULTA);

        boolean estadoActual = interpretarValor(configuracion.getValor());

        if (estadoActual == activo) {
            return false;
        }

        JConfiguracionGlobal propiedad = configuracionGlobalRepository.findById(configuracion.getCodigo());
        propiedad.setValor(Boolean.toString(activo));

        configuracionGlobalRepository.update(propiedad);

        crearAlertaCambioModo(mensajeAlerta);

        // La entidad esta gestionada por JPA y se guardara al confirmar
        // la transaccion.

        return true;
    }

    @Override
    @RolesAllowed({
            TypePerfiles.SUPER_ADMINISTRADOR_VALOR,
            TypePerfiles.ADMINISTRADOR_ENTIDAD_VALOR,
            TypePerfiles.ADMINISTRADOR_CONTENIDOS_VALOR,
            TypePerfiles.GESTOR_VALOR,
            TypePerfiles.INFORMADOR_VALOR
    })
    @TransactionAttribute(TransactionAttributeType.MANDATORY)
    public void comprobarEscrituraPermitida() {
        ConfiguracionGlobalGridDTO configuracion = configuracionGlobalRepository.findByPropiedad(PROPIEDAD_MODO_CONSULTA);

        boolean activo = interpretarValor(configuracion.getValor());
        TypePerfiles perfilActivo = obtenerPerfilActivo();

        boolean perfilAfectado = perfilActivo == TypePerfiles.ADMINISTRADOR_CONTENIDOS || perfilActivo == TypePerfiles.GESTOR;

        if (activo && perfilAfectado) {
            throw new ModoSoloConsultaException();
        }
    }

    private boolean interpretarValor(String valor) {
        if ("true".equals(valor)) {
            return true;
        }

        if ("false".equals(valor)) {
            return false;
        }

        throw new IllegalStateException(
                "Valor invalido para " + PROPIEDAD_MODO_CONSULTA + ": " + valor
        );
    }

    private TypePerfiles obtenerPerfilActivo() {

        JSesion sesion = obtenerSesionUsuario();

        TypePerfiles perfil = TypePerfiles.fromString(sesion.getPerfil());

        if (perfil == null || perfil == TypePerfiles.RESTAPI) {
            throw new IllegalStateException(
                    "El perfil activo de la sesion no es valido"
            );
        }

        if (!sessionContext.isCallerInRole(perfil.toString())) {
            throw new SecurityException(
                    "El perfil activo no corresponde a un rol del usuario autenticado"
            );
        }

        return perfil;
    }

    private JEntidad obtenerEntidadActiva() {
        JSesion sesion = obtenerSesionUsuario();
        Long idEntidad = sesion.getIdEntidad();

        if (idEntidad == null) {
            throw new IllegalStateException(
                    "Es necesario seleccionar una entidad activa para generar la alerta"
            );
        }


        JEntidad entidad = entidadRepository.findById(idEntidad);

        if (entidad == null) {
            throw new IllegalStateException(
                    "No existe la entidad activa de la sesion: " + idEntidad
            );
        }

        if (!Boolean.TRUE.equals(entidad.getActiva())) {
            throw new IllegalStateException(
                    "La entidad activa de la sesion no esta activa"
            );
        }

        String identificador = sessionContext.getCallerPrincipal().getName();
        JUsuario usuario = usuarioRepository.findByIdentificador(identificador);

        if (usuario == null || usuario.getEntidades() == null
                || usuario.getEntidades().stream()
                .noneMatch(e -> entidad.getCodigo().equals(e.getCodigo()))) {
            throw new SecurityException(
                    "La entidad activa no esta asignada al usuario"
            );
        }

        return entidad;
    }

    private void crearAlertaCambioModo(String mensajeAlerta) {
        JAlerta alerta = new JAlerta();

        alerta.setEntidad(obtenerEntidadActiva());
        alerta.setTipo(TypeAlertas.ALERTAS_VALOR);
        alerta.setAmbito("TOD");
        alerta.setFechaIni(alertaRepository.obtenerFechaActual());
        alerta.setFechaFin(null);
        alerta.setDescendientes(false);

        List<JAlertaTraduccion> traducciones = new ArrayList<>();
        traducciones.add(crearTraduccionAlerta(alerta, "ca", mensajeAlerta));
        traducciones.add(crearTraduccionAlerta(alerta, "es", mensajeAlerta));

        alerta.setTraducciones(traducciones);
        alertaRepository.create(alerta);
    }

    private JAlertaTraduccion crearTraduccionAlerta(
            JAlerta alerta,
            String idioma,
            String descripcion) {

        JAlertaTraduccion traduccion = new JAlertaTraduccion();
        traduccion.setAlerta(alerta);
        traduccion.setIdioma(idioma);
        traduccion.setDescripcion(descripcion);

        return traduccion;
    }

    private JSesion obtenerSesionUsuario() {
        String identificador = sessionContext.getCallerPrincipal().getName();

        JUsuario usuario = usuarioRepository.findByIdentificador(identificador);
        if (usuario == null) {
            throw new IllegalStateException(
                    "No se ha encontrado el usuario autenticado: " + identificador
            );
        }

        JSesion sesion = sesionRepository.findById(usuario.getCodigo());
        if (sesion == null) {
            throw new IllegalStateException(
                    "No se ha encontrado la sesion del usuario: " + identificador
            );
        }

        return sesion;
    }

}
