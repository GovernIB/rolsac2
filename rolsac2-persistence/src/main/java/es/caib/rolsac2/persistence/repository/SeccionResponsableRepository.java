package es.caib.rolsac2.persistence.repository;


import es.caib.rolsac2.persistence.model.JSeccionResponsable;
import es.caib.rolsac2.service.model.SeccionResponsableGridDTO;
import es.caib.rolsac2.service.model.filtro.SeccionResponsableFiltro;


import java.util.List;
import java.util.Optional;

public interface SeccionResponsableRepository extends CrudRepository<JSeccionResponsable, Long> {
    Optional<JSeccionResponsable> findById(String id);

    List<SeccionResponsableGridDTO> findPageByFiltro(SeccionResponsableFiltro filtro);

    long countByFiltro(SeccionResponsableFiltro filtro);

    JSeccionResponsable findByIdParaActualizar(Long id);

    boolean tieneProcedimientosAsociados(Long codigo);

    List<Long> findCodigosProcedimientosAsociados(Long codigo);

    void desvincularProcedimientos(Long codigo);


}
