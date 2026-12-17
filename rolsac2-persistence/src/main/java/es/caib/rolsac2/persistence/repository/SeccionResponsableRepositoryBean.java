package es.caib.rolsac2.persistence.repository;

import es.caib.rolsac2.persistence.model.JProcedimientoWorkflow;
import es.caib.rolsac2.persistence.model.JSeccionResponsable;
import es.caib.rolsac2.service.model.Literal;
import es.caib.rolsac2.service.model.SeccionResponsableGridDTO;
import es.caib.rolsac2.service.model.Traduccion;
import es.caib.rolsac2.service.model.filtro.SeccionResponsableFiltro;
import es.caib.rolsac2.service.model.types.TypeEstadoSeccionResp;

import javax.ejb.Local;
import javax.ejb.Stateless;
import javax.ejb.TransactionAttribute;
import javax.ejb.TransactionAttributeType;
import javax.persistence.LockModeType;
import javax.persistence.Query;
import javax.persistence.TypedQuery;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Optional;

@Stateless
@Local(SeccionResponsableRepository.class)
@TransactionAttribute(TransactionAttributeType.MANDATORY)
public class SeccionResponsableRepositoryBean extends AbstractCrudRepository<JSeccionResponsable, Long> implements SeccionResponsableRepository {

    protected SeccionResponsableRepositoryBean() {
        super(JSeccionResponsable.class);
    }

    private Query getQuery(boolean isTotal, SeccionResponsableFiltro filtro) {
        StringBuilder sql;
        if (isTotal) {
            sql = new StringBuilder("SELECT count(s) ");

        } else {
            sql = new StringBuilder("select s.codigo, s.fechaCreacion, s.fechaCaducidad, "
                    + " s.estado, t.descripcion ");
        }
        sql.append(" from JSeccionResponsable s ")
                .append(" left join s.traducciones t on t.idioma = :idioma ")
                .append(" where 1 = 1 ");

        if (filtro.isRellenoTexto()) {
            sql.append(" and (LOWER(t.descripcion)) LIKE :filtro ");
        }

        if (filtro.isRellenoEstado()) {
            sql.append(" and s.estado = :estado ");
        }

        if (filtro.isRellenoSoloVigentes() && filtro.isSoloVigentes()) {
            sql.append(" and (s.fechaCaducidad is null or s.fechaCaducidad >= CURRENT_DATE) ");
        }


        if (!isTotal) {
            sql.append(" order by ").append(getOrden(filtro.getOrderBy()));
            sql.append(filtro.isAscendente() ? " asc " : " desc ");
        }

        Query query = entityManager.createQuery(sql.toString());

        if (filtro.isRellenoTexto()) {
            query.setParameter("filtro", "%" + filtro.getTexto().toLowerCase() + "%");
        }
        if (filtro.isRellenoEstado()) {
            query.setParameter("estado", filtro.getEstado().getCode());
        }
        if (filtro.isRellenoIdioma()) {
            query.setParameter("idioma", filtro.getIdioma());
        }


        return query;
    }

    @Override
    public Optional<JSeccionResponsable> findById(String id) {
        TypedQuery<JSeccionResponsable> query =
                entityManager.createNamedQuery(JSeccionResponsable.FIND_BY_ID, JSeccionResponsable.class);
        query.setParameter("id", id);
        List<JSeccionResponsable> result = query.getResultList();
        return Optional.ofNullable(result.isEmpty() ? null : result.get(0));
    }

    @Override
    public List<SeccionResponsableGridDTO> findPageByFiltro(SeccionResponsableFiltro filtro) {
        Query query = getQuery(false, filtro);

        if (filtro.isPaginacionActiva()) {
            query.setFirstResult(Math.max(0, filtro.getPaginaFirst()));
            query.setMaxResults(filtro.getPaginaTamanyo());
        }


        List<Object[]> resultados = query.getResultList();
        List<SeccionResponsableGridDTO> seccionResponsableGridDTOS = new ArrayList<>();

        if (resultados != null) {
            for (Object[] seccionResponsable : resultados) {
                SeccionResponsableGridDTO seccionResponsableGridDTO = new SeccionResponsableGridDTO();
                seccionResponsableGridDTO.setCodigo((Long) seccionResponsable[0]);
                seccionResponsableGridDTO.setFechaCreacion((((Date) seccionResponsable[1]) != null) ? ((Date) seccionResponsable[1]) : null);
                seccionResponsableGridDTO.setFechaCaducidad((Date) seccionResponsable[2] != null ? (Date) seccionResponsable[2] : null);
                seccionResponsableGridDTO.setEstado((seccionResponsable[3] != null) ? (TypeEstadoSeccionResp) TypeEstadoSeccionResp.fromString((String) seccionResponsable[3]) : null);
                seccionResponsableGridDTO.setDescripcion(createLiteral((String) seccionResponsable[4], filtro.getIdioma()));

                seccionResponsableGridDTOS.add(seccionResponsableGridDTO);
            }
        }
        return seccionResponsableGridDTOS;
    }


    @Override
    public long countByFiltro(SeccionResponsableFiltro filtro) {

        return (long) getQuery(true, filtro).getSingleResult();
    }

    private Literal createLiteral(String literalStr, String idioma) {
        Literal literal = new Literal();
        literal.add(new Traduccion(idioma, literalStr));
        return literal;
    }

    private String getOrden(String order) {

        switch (order) {
            case "codigo":
            case "fechaCreacion":
            case "fechaCaducidad":
                return "s." + order;
            case "descripcion":
                return "t.descripcion";
            default:
                return "s." + order;
        }

    }

    @Override
    public JSeccionResponsable findByIdParaActualizar(Long id) {
        JSeccionResponsable seccion =
                entityManager.find(JSeccionResponsable.class, id);

        if (seccion != null) {
            entityManager.refresh(seccion, LockModeType.PESSIMISTIC_WRITE);
        }

        return seccion;
    }

    @Override
    public boolean tieneProcedimientosAsociados(Long codigo) {
        Long total = entityManager.createQuery("select count(w) from JProcedimientoWorkflow w where w.seccionResponsable.codigo = :codigo", Long.class)
                .setParameter("codigo", codigo)
                .getSingleResult();

        return total > 0;
    }

    @Override
    public List<Long> findCodigosProcedimientosAsociados(Long codigo) {
        return entityManager.createQuery(
                "select distinct w.procedimiento.codigo from JProcedimientoWorkflow w "
                        + "where w.seccionResponsable.codigo = :codigo order by w.procedimiento.codigo", Long.class)
                .setParameter("codigo", codigo).getResultList();
    }

    @Override
    public void desvincularProcedimientos(Long codigo) {
        List<JProcedimientoWorkflow> workflows = entityManager.createQuery(
                "select w from JProcedimientoWorkflow w where w.seccionResponsable.codigo = :codigo",
                JProcedimientoWorkflow.class).setParameter("codigo", codigo).getResultList();
        for (JProcedimientoWorkflow workflow : workflows) {
            workflow.setSeccionResponsable(null);
        }
        entityManager.flush();
    }
}
