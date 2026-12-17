package es.caib.rolsac2.service.facade;

import es.caib.rolsac2.service.exception.RecursoNoEncontradoException;
import es.caib.rolsac2.service.model.Pagina;
import es.caib.rolsac2.service.model.SeccionResponsableDTO;
import es.caib.rolsac2.service.model.SeccionResponsableGridDTO;
import es.caib.rolsac2.service.model.filtro.SeccionResponsableFiltro;
import es.caib.rolsac2.service.model.types.TypePerfiles;

import javax.annotation.security.RolesAllowed;

public interface SeccionResponsableServiceFacade {


    /**
     * Crea un nueva seccion responsable a la base de datos.
     *
     * @param dto datos de la seccion responsable a crear
     * @return EL identificador de la nueva seccion responsable
     */
    Long create(SeccionResponsableDTO dto);

    /**
     * Actualiza los datos de una seccion responsable a la base de datos.
     *
     * @param dto nuevos datos de la seccion responsable
     * @throws RecursoNoEncontradoException si la seccion responsable con el id no existe.
     */
    void update(SeccionResponsableDTO dto) throws RecursoNoEncontradoException;

    /**
     * Borra una seccion responsable de la bbdd
     *
     * @param id identificador de la seccion responsable a borrar
     * @throws RecursoNoEncontradoException si la seccion responsable con el id no existe.
     */
    void delete(Long id) throws RecursoNoEncontradoException;

    /**
     * Devuelve una seccion responsable indicada por el identificador.
     *
     * @param id identificador de la seccion responsable a buscar
     * @return un opcional con los datos de la seccion  responsable o vacio si no existe.
     */
    SeccionResponsableDTO findById(Long id);

    /**
     * Devuelve una página con la seccion responsable relacionado con los parámetros del filtro
     *
     * @param filtro filtro de la búsqueda
     * @return una pagina con el numero total de seccion responsable y la lista de secciones responsables por el rango indicado.
     */
    Pagina<SeccionResponsableGridDTO> findByFiltro(SeccionResponsableFiltro filtro);

    @RolesAllowed({TypePerfiles.ADMINISTRADOR_CONTENIDOS_VALOR, TypePerfiles.ADMINISTRADOR_ENTIDAD_VALOR, TypePerfiles.SUPER_ADMINISTRADOR_VALOR, TypePerfiles.GESTOR_VALOR, TypePerfiles.INFORMADOR_VALOR})
    Pagina<SeccionResponsableGridDTO> findByFiltroSinError(SeccionResponsableFiltro filtro);

    /**
     * Devuelve el total de secciones responsable relacionado con los parámetros del filtro.
     *
     * @param filtro
     * @return
     */
    int countByFiltro(SeccionResponsableFiltro filtro);


    /**
     * Deniega la propuesta de una seccion responsable.
     *
     * @param data          datos de la propuesta y destinatarios seleccionados
     * @param mensaje       mensaje de denegacion
     * @param entidadCodigo codigo de la entidad
     * @param idioma        idioma del mensaje
     * @param introduccion  introduccion del mensaje
     */
    void denegarPropuesta(SeccionResponsableDTO data, String mensaje, Long entidadCodigo, String idioma, String introduccion);

    /**
     * Acepta la propuesta de una seccion responsable.
     *
     * @param data          datos de la seccion responsable
     * @param entidadCodigo codigo de la entidad
     * @param idioma        idioma del mensaje
     * @param introduccion  introduccion del mensaje
     */
    void aceptarPropuesta(SeccionResponsableDTO data, Long entidadCodigo, String idioma, String introduccion);


    /**
     * Crea una propuesta de seccion responsable en transaccion.
     *
     * @param dto datos de la seccion responsable
     * @return codigo de la seccion responsable
     */
    Long crearPropuestaEnTransaccion(SeccionResponsableDTO dto);
}
