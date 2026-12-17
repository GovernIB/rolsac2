-- Funcion compartida por MIGRAR_PROC y MIGRAR_SERV.
-- Reutiliza una seccion existente por su literal catalan; si no existe,
-- solo la crea si la UA de origen existe y carece de codigo DIR3.
-- Ejecutar DESPUES de crear RS2_SECRESP/RS2_TRASECR y sus secuencias
-- y ANTES de compilar 18_MIGRAR_PROC.sql y 19_MIGRAR_SERV.sql.
-- Parametros: codigo de UA ROLSAC1 y literales CA, ES, EN.
CREATE OR REPLACE FUNCTION OBTENER_CREAR_SECRESP(
      p_codua NUMBER,
      p_nombre_ca VARCHAR2,
      p_nombre_es VARCHAR2,
      p_nombre_en VARCHAR2
  ) RETURN NUMBER IS
      v_codigo NUMBER(10,0);
      v_coddir3 R1_UNIADM.UNA_CODDR3%TYPE;
      v_ca VARCHAR2(4000 CHAR) := TRIM(p_nombre_ca);
      v_es VARCHAR2(4000 CHAR) := TRIM(p_nombre_es);
      v_en VARCHAR2(4000 CHAR) := TRIM(p_nombre_en);
  BEGIN
      IF v_ca IS NULL THEN
          RETURN NULL; -- Sin literal catalan no se puede identificar la seccion
      END IF;

      -- Prioridad absoluta: reutilizar una seccion ya existente.
      SELECT MIN(s.SECRESP_CODIGO)
        INTO v_codigo
        FROM RS2_SECRESP s
        JOIN RS2_TRASECR t ON t.TRASECR_CODSECR = s.SECRESP_CODIGO
       WHERE t.TRASECR_IDIOMA = 'ca'
         AND TRIM(t.TRASECR_DESCR) = v_ca;

      IF v_codigo IS NOT NULL THEN
          RETURN v_codigo;
      END IF;

      IF p_codua IS NULL THEN
          RETURN NULL;
      END IF;

      BEGIN
          SELECT UNA_CODDR3 INTO v_coddir3
            FROM R1_UNIADM WHERE UNA_CODI = p_codua;
      EXCEPTION
          WHEN NO_DATA_FOUND THEN RETURN NULL;
      END;

      IF TRIM(v_coddir3) IS NOT NULL THEN
          RETURN NULL; -- Las UA con DIR3 no se convierten en secciones
      END IF;

      SELECT RS2_SECRESP_SEQ.NEXTVAL INTO v_codigo FROM DUAL;
      INSERT INTO RS2_SECRESP
          (SECRESP_CODIGO, SECRESP_FECRE, SECRESP_FECAD, SECRESP_ESTADO, SECRESP_MIGRADA)
      VALUES (v_codigo, SYSDATE, NULL, 'A', 'S');

      INSERT INTO RS2_TRASECR
          (TRASECR_CODIGO, TRASECR_CODSECR, TRASECR_IDIOMA, TRASECR_DESCR)
      VALUES (RS2_TRASECR_SEQ.NEXTVAL, v_codigo, 'ca', v_ca);
      IF v_es IS NOT NULL THEN
          INSERT INTO RS2_TRASECR
              (TRASECR_CODIGO, TRASECR_CODSECR, TRASECR_IDIOMA, TRASECR_DESCR)
          VALUES (RS2_TRASECR_SEQ.NEXTVAL, v_codigo, 'es', v_es);
      END IF;
      IF v_en IS NOT NULL THEN
          INSERT INTO RS2_TRASECR
              (TRASECR_CODIGO, TRASECR_CODSECR, TRASECR_IDIOMA, TRASECR_DESCR)
          VALUES (RS2_TRASECR_SEQ.NEXTVAL, v_codigo, 'en', v_en);
      END IF;
      RETURN v_codigo;
  END OBTENER_CREAR_SECRESP;
/
