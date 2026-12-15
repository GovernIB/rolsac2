package es.caib.rolsac2.back.converters;

import es.caib.rolsac2.service.exception.RecursoNoEncontradoException;
import es.caib.rolsac2.service.facade.SeccionResponsableServiceFacade;
import es.caib.rolsac2.service.model.SeccionResponsableDTO;

import javax.ejb.EJB;
import javax.faces.application.FacesMessage;
import javax.faces.component.UIComponent;
import javax.faces.context.FacesContext;
import javax.faces.convert.Converter;
import javax.faces.convert.ConverterException;
import javax.inject.Named;

@Named
public class SeccionResponsableDTOConverter implements Converter {

    @EJB
    private SeccionResponsableServiceFacade seccionResponsableService;

    @Override
    public Object getAsObject(FacesContext context, UIComponent component, String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }

        final Long codigo;
        try {
            codigo = Long.valueOf(value);
        } catch (NumberFormatException e) {
            throw error(context, "seccionResponsable.converter.codigoInvalido");
        }

        try {
            return seccionResponsableService.findById(codigo);
        } catch (RecursoNoEncontradoException e) {
            throw error(context, "seccionResponsable.converter.noEncontrada");
        }
    }

    @Override
    public String getAsString(FacesContext context, UIComponent component, Object value) {
        if (value == null) {
            return "";
        }

        if (!(value instanceof SeccionResponsableDTO)) {
            throw error(context, "seccionResponsable.converter.tipoInvalido");
        }

        SeccionResponsableDTO seccion = (SeccionResponsableDTO) value;
        if (seccion.getCodigo() == null) {
            throw error(context, "seccionResponsable.converter.sinCodigo");
        }

        return seccion.getCodigo().toString();
    }


    private ConverterException error(FacesContext context, String clave) {
        String mensaje = context.getApplication()
                .getResourceBundle(context, "labels")
                .getString(clave);

        return new ConverterException(new FacesMessage(
                FacesMessage.SEVERITY_ERROR, mensaje, null));
    }
}