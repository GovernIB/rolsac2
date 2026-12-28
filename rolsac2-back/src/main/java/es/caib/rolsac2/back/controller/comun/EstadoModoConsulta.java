package es.caib.rolsac2.back.controller.comun;

import es.caib.rolsac2.back.controller.SessionBean;
import es.caib.rolsac2.service.facade.ModoConsultaServiceFacade;
import es.caib.rolsac2.service.model.types.TypePerfiles;

import javax.enterprise.context.RequestScoped;
import javax.inject.Inject;
import javax.inject.Named;

@Named
@RequestScoped
public class EstadoModoConsulta {

    @Inject
    private ModoConsultaServiceFacade modoConsultaServiceFacade;

    @Inject
    private SessionBean sessionBean;

    private Boolean escrituraRestringida;

    public boolean isEscrituraRestringida() {
        if (escrituraRestringida == null) {
            TypePerfiles perfil = sessionBean.getPerfil();

            boolean perfilAfectado =
                    perfil == TypePerfiles.GESTOR
                            || perfil == TypePerfiles.ADMINISTRADOR_CONTENIDOS;

            escrituraRestringida =
                    perfilAfectado && modoConsultaServiceFacade.isActivo();
        }

        return escrituraRestringida;
    }
}
