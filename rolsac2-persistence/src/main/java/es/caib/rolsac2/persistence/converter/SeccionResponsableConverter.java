package es.caib.rolsac2.persistence.converter;

import es.caib.rolsac2.persistence.model.JSeccionResponsable;
import es.caib.rolsac2.persistence.model.JUsuario;
import es.caib.rolsac2.persistence.model.traduccion.JSeccionResponsableTraduccion;
import es.caib.rolsac2.service.model.Literal;
import es.caib.rolsac2.service.model.SeccionResponsableDTO;
import es.caib.rolsac2.service.model.Traduccion;
import es.caib.rolsac2.service.model.types.TypeEstadoSeccionResp;
import org.mapstruct.InjectionStrategy;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

import java.util.*;

@Mapper(componentModel = "cdi", injectionStrategy = InjectionStrategy.CONSTRUCTOR,
        uses = {SeccionResponsableConverter.class})
public interface SeccionResponsableConverter extends Converter<JSeccionResponsable, SeccionResponsableDTO> {

    @Override
    @Mapping(target = "descripcion",
            expression = "java(convierteTraduccionToLiteral(entity.getTraducciones()))")
    @Mapping(target = "usuarios", expression = "java(convertUsuariosToListLong(entity, seccionResponsableDTO))")
    @Mapping(target = "estado", expression = "java(convertEstado(entity.getEstado()))")
    SeccionResponsableDTO createDTO(JSeccionResponsable entity);


    @Mapping(target = "traducciones",
            expression = "java(convierteLiteralToTraduccion(jSeccionResponsable,dto.getDescripcion()))")
    @Mapping(target = "usuarios", expression = "java(convertUsuarios(jSeccionResponsable, dto))")
    @Mapping(target = "estado", expression = "java(dto.getEstado() != null ? dto.getEstado().getCode() : null)")
    JSeccionResponsable createEntity(SeccionResponsableDTO dto);

    @Override
    @Mapping(target = "traducciones",
            expression = "java(convierteLiteralToTraduccion(entity,dto.getDescripcion()))")
    @Mapping(target = "usuarios", expression = "java(convertUsuarios(entity, dto))")
    @Mapping(target = "estado", expression = "java(dto.getEstado() != null ? dto.getEstado().getCode() : null)")
    void mergeEntity(@MappingTarget JSeccionResponsable entity, SeccionResponsableDTO dto);


    default TypeEstadoSeccionResp convertEstado(String estado) {
        return estado != null ? TypeEstadoSeccionResp.fromString(estado) : null;
    }

    default Set<JUsuario> convertUsuarios(JSeccionResponsable jSeccionResponsable, SeccionResponsableDTO dto) {
        Set<JUsuario> jUsuarios;
        if (jSeccionResponsable == null || jSeccionResponsable.getUsuarios() == null) {
            jUsuarios = new HashSet<>();
        } else {
            jUsuarios = jSeccionResponsable.getUsuarios();
        }
        if (dto != null && dto.getUsuarios() != null) {
            for (Long codigo : dto.getUsuarios()) {
                // si el usuario ya existe, no hacemos nada, si no existe, lo añadimos

                if (codigo != null) {
                    jUsuarios.stream().filter(a -> a.getCodigo().compareTo(codigo) == 0).findFirst()
                            .ifPresentOrElse(a -> {
                            }, () -> {
                                JUsuario jUsuario = new JUsuario();
                                jUsuario.setCodigo(codigo);
                                jUsuarios.add(jUsuario);
                            });
                }
            }
        }
        return jUsuarios;

    }

    default List<Long> convertUsuariosToListLong(JSeccionResponsable jSeccionResponsable, SeccionResponsableDTO dto) {
        List<Long> listaUsuarios;
        if (dto == null || dto.getUsuarios() == null) {
            listaUsuarios = new ArrayList<>();
        } else {
            listaUsuarios = dto.getUsuarios();
        }
        if (jSeccionResponsable != null && jSeccionResponsable.getUsuarios() != null) {
            for (JUsuario jUsuario : jSeccionResponsable.getUsuarios()) {
                // si el usuario ya existe, no hacemos nada, si no existe, lo añadimos

                if (jUsuario.getCodigo() != null) {
                    listaUsuarios.stream().filter(a -> a.compareTo(jUsuario.getCodigo()) == 0).findFirst()
                            .ifPresentOrElse(a -> {
                            }, () -> {
                                listaUsuarios.add(jUsuario.getCodigo());
                            });
                }
            }
        }
        return listaUsuarios;

    }


    default List<JSeccionResponsableTraduccion> convierteLiteralToTraduccion(
            JSeccionResponsable jSeccionResponsable, Literal descripcion) {

        //Iteramos sobre el literal para ver que idiomas se han rellenado
        List<String> idiomasRellenos = new ArrayList<>();
        for (String idioma : descripcion.getIdiomas()) {
            if (descripcion.getTraduccion(idioma) != null && !descripcion.getTraduccion(idioma).isEmpty()) {
                idiomasRellenos.add(idioma);
            }
        }

        //Comprobamos si aún no se ha creado la entidad
        if (jSeccionResponsable.getTraducciones() == null || jSeccionResponsable.getTraducciones().isEmpty()) {
            jSeccionResponsable.setTraducciones(JSeccionResponsableTraduccion.createInstance(idiomasRellenos));
            for (JSeccionResponsableTraduccion jtrad : jSeccionResponsable.getTraducciones()) {
                jtrad.setSeccionResponsable(jSeccionResponsable);
            }
        } else if (idiomasRellenos.size() > jSeccionResponsable.getTraducciones().size()) {
            //En caso de que no se haya creado, comprobamos que tenga todas las traducciones (pueden haberse añadido nuevos idiomas)
            List<JSeccionResponsableTraduccion> tradsAux = jSeccionResponsable.getTraducciones();
            List<String> idiomasNuevos = new ArrayList<>(idiomasRellenos);

            for (JSeccionResponsableTraduccion traduccion : jSeccionResponsable.getTraducciones()) {
                if (idiomasNuevos.contains(traduccion.getIdioma())) {
                    idiomasNuevos.remove(traduccion.getIdioma());
                }
            }
            for (String idioma : idiomasNuevos) {
                JSeccionResponsableTraduccion trad = new JSeccionResponsableTraduccion();
                trad.setIdioma(idioma);
                trad.setSeccionResponsable(jSeccionResponsable);
                tradsAux.add(trad);
            }
            jSeccionResponsable.setTraducciones(tradsAux);
        }
        for (JSeccionResponsableTraduccion traduccion : jSeccionResponsable.getTraducciones()) {
            if (descripcion != null) {
                traduccion.setDescripcion(descripcion.getTraduccion(traduccion.getIdioma()));
            }
        }
        return jSeccionResponsable.getTraducciones();
    }

    default Literal convierteTraduccionToLiteral(List<JSeccionResponsableTraduccion> traducciones) {
        Literal resultado = null;

        if (Objects.nonNull(traducciones) && !traducciones.isEmpty()) {
            resultado = new Literal();
            resultado.setCodigo(traducciones.stream().map(t -> t.getSeccionResponsable().getCodigo()).findFirst()
                    .orElse(null));
            for (JSeccionResponsableTraduccion traduccion : traducciones) {
                Traduccion trad = new Traduccion();
                trad.setCodigo(traduccion.getCodigo());
                trad.setIdioma(traduccion.getIdioma());
                trad.setLiteral(traduccion.getDescripcion());
                resultado.add(trad);
            }
        }

        return resultado;
    }
}
