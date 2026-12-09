package com.diseno.miApp.casosDeUso;

import com.diseno.miApp.Candidato.Candidato;
import com.diseno.miApp.Cuestionario.Cuestionario;
import com.diseno.miApp.Cuestionario.CuestionarioServices;
import com.diseno.miApp.Empresa.Empresa;
import com.diseno.miApp.EstadoCuestionario.EstadoCuestionario;
import com.diseno.miApp.ModeloCuestionario.ModeloCompetencia;
import com.diseno.miApp.ModeloCuestionario.ModeloCuestionario;
import com.diseno.miApp.OrdenDeMerito.OrdenMeritoGrupoDTO;
import com.diseno.miApp.Puesto.Puesto;
import com.diseno.miApp.Puesto.PuestoRequest;
import com.diseno.miApp.Puesto.PuestoResponse;
import com.diseno.miApp.Puesto.PuestoService;
import com.diseno.miApp.Reporte.ReporteServices;
import com.diseno.miApp.RespuestaPreguntaCuestionario.RespuestaPreguntaCuestionario;
import com.diseno.miApp.RespuestaPreguntaCuestionario.RespuestaPreguntaCuestionarioService;
import com.diseno.miApp.helpers.CalculoPuntajeHelper;
import com.diseno.miApp.tipoDocumento.TipoDocumento;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("CU28 - Emitir Orden de mérito")
public class CU28_EmitirOrdenMeritoTest {

    @Mock
    private CuestionarioServices cuestionarioServices;
    @Mock
    private PuestoService puestoServices;
    @Mock
    private RespuestaPreguntaCuestionarioService respuestaService;
    @Mock
    private CalculoPuntajeHelper calculoPuntajeHelper;

    private ReporteServices reporteServices;

    @BeforeEach
    void setUp() {
        reporteServices = new ReporteServices(
                cuestionarioServices,
                puestoServices,
                respuestaService,
                calculoPuntajeHelper
        );
    }

    private Candidato crearCandidato(Long id, String apellido, String nombre, String dni) {
        Candidato c = new Candidato();
        c.setId(id);
        c.setApellido(apellido);
        c.setNombre(nombre);
        c.setTipoDocumento(TipoDocumento.DNI);
        c.setNumeroDocumento(dni);
        return c;
    }

    private Cuestionario crearCuestionario(
            Long id, Candidato cand, Puesto puesto,
            EstadoCuestionario estado, ModeloCuestionario modelo) {
        Cuestionario q = new Cuestionario();
        q.setId(id);
        q.setCandidato(cand);
        q.setPuesto(puesto);
        q.setEstadoCuestionario(estado);
        q.setModelo(modelo);
        q.setFechaInicio(LocalDateTime.of(2026, 11, 1, 10, 0));
        q.setFechaRealizacion(estado == EstadoCuestionario.COMPLETO
                ? LocalDateTime.of(2026, 11, 1, 10, 45) : null);
        q.setUltimoIngreso(LocalDateTime.of(2026, 11, 1, 10, 20));
        q.setCantidadAccesos(2);
        return q;
    }

    @Test
    @DisplayName("28.1 - Buscar puestos devuelve grilla con código, nombre, empresa y evaluaciones completas")
    void obtenerResumenesPorPuestoDevuelveConteos() {
        Puesto puesto = new Puesto(1L, "P-01", "DESC", "BACKEND DEV", true, new Empresa(1L, "ACME"));
        PuestoRequest req = new PuestoRequest(null, "BACKEND", null);

        when(puestoServices.buscarPuestos(req)).thenReturn(List.of(puesto));
        when(cuestionarioServices.buscarCandidatosPorPuestoCuestionario(List.of(1L))).thenReturn(List.of());
        when(cuestionarioServices.contarCuestionariosCompletosPorPuestos(List.of(1L))).thenReturn(List.of());

        List<PuestoResponse> lista = reporteServices.obtenerResumenesPorPuesto(req);
        assertEquals(1, lista.size());
        assertEquals("P-01", lista.getFirst().getCodigoPuesto());
        assertEquals("ACME", lista.getFirst().getEmpresa());
    }

    @Test
    @DisplayName("28.2 - Puesto sin evaluaciones lanza 404 NOT_FOUND")
    void emitirOrdenMeritoPuestoSinEvaluacionesLanza404() {
        Puesto puesto = new Puesto(1L, "P-01", "DESC", "DEV", true, null);
        when(puestoServices.buscarPorId(1L)).thenReturn(puesto);
        when(cuestionarioServices.buscarTodosPorPuesto(1L)).thenReturn(List.of());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> reporteServices.emitirOrdenMerito(1L, true, null));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    @DisplayName("28.3 / 28.4 / 28.5 - Agrupa y ordena por mérito: 1° completos que cumplen mínimo, 2° completos sin mínimo, 3° incompletos sin puntaje")
    void emitirOrdenMeritoAgrupaYOrdenaCorrectamente() {
        Puesto puesto = new Puesto(1L, "P-01", "DESC", "DEV", true, new Empresa(1L, "ACME"));
        ModeloCuestionario modelo = new ModeloCuestionario();
        modelo.setId(50L);
        modelo.agregarCompetencia(new ModeloCompetencia());

        // Candidato A1: Completo, cumple mínimo, puntaje 8.0
        Cuestionario qA1 = crearCuestionario(101L, crearCandidato(1L, "GOMEZ", "ANA", "40111111"),
                puesto, EstadoCuestionario.COMPLETO, modelo);
        // Candidato A2: Completo, cumple mínimo, puntaje 9.5 (debe quedar 1° en orden de mérito)
        Cuestionario qA2 = crearCuestionario(102L, crearCandidato(2L, "ALVAREZ", "BRUNO", "40222222"),
                puesto, EstadoCuestionario.COMPLETO, modelo);
        // Candidato B: Completo, NO cumple mínimo, puntaje 5.0
        Cuestionario qB = crearCuestionario(103L, crearCandidato(3L, "PEREZ", "CARLA", "40333333"),
                puesto, EstadoCuestionario.COMPLETO, modelo);
        // Candidato C: Incompleto (no debe mostrar puntaje)
        Cuestionario qC = crearCuestionario(104L, crearCandidato(4L, "SUAREZ", "DIEGO", "40444444"),
                puesto, EstadoCuestionario.INCOMPLETO, modelo);

        when(puestoServices.buscarPorId(1L)).thenReturn(puesto);
        when(cuestionarioServices.buscarTodosPorPuesto(1L)).thenReturn(List.of(qA1, qA2, qB, qC));

        List<RespuestaPreguntaCuestionario> dummy1 = List.of(new RespuestaPreguntaCuestionario());
        List<RespuestaPreguntaCuestionario> dummy2 = List.of(new RespuestaPreguntaCuestionario());
        List<RespuestaPreguntaCuestionario> dummy3 = List.of(new RespuestaPreguntaCuestionario());

        when(respuestaService.obtenerPorCuestionario(101L)).thenReturn(dummy1);
        when(respuestaService.obtenerPorCuestionario(102L)).thenReturn(dummy2);
        when(respuestaService.obtenerPorCuestionario(103L)).thenReturn(dummy3);

        when(calculoPuntajeHelper.calcularResultado(eq(dummy1), anyList()))
                .thenReturn(new CalculoPuntajeHelper.ResultadoPuntaje(8.0f, true, Map.of()));
        when(calculoPuntajeHelper.calcularResultado(eq(dummy2), anyList()))
                .thenReturn(new CalculoPuntajeHelper.ResultadoPuntaje(9.5f, true, Map.of()));
        when(calculoPuntajeHelper.calcularResultado(eq(dummy3), anyList()))
                .thenReturn(new CalculoPuntajeHelper.ResultadoPuntaje(5.0f, false, Map.of()));

        List<OrdenMeritoGrupoDTO> grupos = reporteServices.emitirOrdenMerito(1L, true, null);

        // Grupo 1: COMPLETO_SI_CUMPLE_PONDERACION_MINIMA ordenado 9.5 -> 8.0 con mérito 1 y 2
        OrdenMeritoGrupoDTO cumple = grupos.get(0);
        assertEquals("COMPLETO_SI_CUMPLE_PONDERACION_MINIMA", cumple.getEstado());
        assertEquals(2, cumple.getCandidatos().size());
        assertEquals("ALVAREZ", cumple.getCandidatos().get(0).getApellido());
        assertEquals(1, cumple.getCandidatos().get(0).getOrdenMerito());
        assertEquals(9.5f, cumple.getCandidatos().get(0).getPuntajeObtenido());
        assertEquals("GOMEZ", cumple.getCandidatos().get(1).getApellido());
        assertEquals(2, cumple.getCandidatos().get(1).getOrdenMerito());

        // Grupo 2: COMPLETO_NO_CUMPLE_PONDERACION_MINIMA
        OrdenMeritoGrupoDTO noCumple = grupos.get(1);
        assertEquals("COMPLETO_NO_CUMPLE_PONDERACION_MINIMA", noCumple.getEstado());
        assertEquals(1, noCumple.getCandidatos().size());
        assertEquals("PEREZ", noCumple.getCandidatos().getFirst().getApellido());
        assertNull(noCumple.getCandidatos().getFirst().getOrdenMerito());

        // Grupo INCOMPLETO: puntajeObtenido debe ser null (Observación 1 del CU28)
        OrdenMeritoGrupoDTO incompletos = grupos.stream()
                .filter(g -> "INCOMPLETO".equals(g.getEstado()))
                .findFirst().orElseThrow();
        assertEquals(1, incompletos.getCandidatos().size());
        assertEquals("SUAREZ", incompletos.getCandidatos().getFirst().getApellido());
        assertNull(incompletos.getCandidatos().getFirst().getPuntajeObtenido());
        assertNotNull(incompletos.getCandidatos().getFirst().getUltimoIngreso());
    }
}
