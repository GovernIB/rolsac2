package es.caib.rolsac2.service.exception;

import javax.ejb.ApplicationException;
import java.util.Locale;

@ApplicationException(rollback = true)
public class ModoSoloConsultaException extends ServiceException {

    private static final long serialVersionUID = 1L;

    @Override
    public String getLocalizedMessage(Locale locale) {
        return translate(locale, "error.modoSoloConsulta");
    }
}
