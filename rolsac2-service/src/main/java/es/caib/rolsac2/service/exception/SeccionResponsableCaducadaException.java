package es.caib.rolsac2.service.exception;

import javax.ejb.ApplicationException;

@ApplicationException(rollback = true)
public class SeccionResponsableCaducadaException extends ServiceException {

    private static final long serialVersionUID = 1L;
}
