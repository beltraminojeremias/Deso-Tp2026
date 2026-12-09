package com.diseno.miApp.casosDeUso;

import org.junit.platform.suite.api.SelectClasses;
import org.junit.platform.suite.api.Suite;
import org.junit.platform.suite.api.SuiteDisplayName;

/**
 * Suite agrupadora para ejecutar TODOS los tests de los casos de uso juntos:
 * - Desde IntelliJ IDEA: clic en el botón Play verde al lado de esta clase.
 * - Desde terminal Maven: .\mvnw -Dtest=EjecutarTodosLosCasosDeUsoSuite test
 */
@Suite
@SuiteDisplayName("TP DESO 2026 - Suite Completa de Casos de Uso")
@SelectClasses({
        CU01_AutenticarUsuarioTest.class,
        CU06_ImportarCandidatosTest.class,
        CU09_DarAltaPuestoTest.class,
        CU13_DarAltaCompetenciaTest.class,
        CU17_DarAltaFactorTest.class,
        CU20_GestionarPreguntasTest.class,
        CU21_DarAltaPreguntaTest.class,
        CU22_ModificarPreguntaTest.class,
        CU23_DarBajaPreguntaTest.class,
        CU24_GestionarOpcionesRespuestaTest.class,
        CU29_DarAltaOpcionRespuestaTest.class,
        CU25_EvaluarCandidatosTest.class,
        CU26_CompletarCuestionarioTest.class,
        CU28_EmitirOrdenMeritoTest.class,
        CU33_GenerarPreguntaIATest.class
})
public class EjecutarTodosLosCasosDeUsoSuite {
}
