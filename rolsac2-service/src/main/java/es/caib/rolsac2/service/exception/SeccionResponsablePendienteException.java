package es.caib.rolsac2.service.exception;

import javax.ejb.ApplicationException;

@ApplicationException(rollback = true)
public class SeccionResponsablePendienteException extends ServiceException {

    private static final long serialVersionUID = 1L;

    public SeccionResponsablePendienteException() {
    }

    public SeccionResponsablePendienteException(Throwable cause) {
        super(cause);
    }
}
