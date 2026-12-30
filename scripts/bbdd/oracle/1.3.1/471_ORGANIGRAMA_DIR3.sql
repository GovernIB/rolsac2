-- Oracle / ROLSAC2. Aplicar antes de desplegar el código de la adaptación DIR3.
-- Ejecución repetible: solo incorpora las columnas si aún no existen.
ALTER TABLE RS2_UNIADM ADD (
    UNAD_PENDREV NUMBER(1,0) DEFAULT 0 NOT NULL,
    UNAD_MOTREV VARCHAR2(1000 CHAR)
);
/
COMMENT ON COLUMN RS2_UNIADM.UNAD_PENDREV IS '0=Revisión finalizada, 1=Pendiente de revisión tras evolución global';
COMMENT ON COLUMN RS2_UNIADM.UNAD_MOTREV IS 'Motivo de revisión de la unidad administrativa (también unidades dadas de baja)';
-- Estado inicial: todas las unidades existentes quedan no pendientes.
-- Los bloques de evolución global posteriores utilizarán RevisionOrganigramaFacade.marcarPendiente().
