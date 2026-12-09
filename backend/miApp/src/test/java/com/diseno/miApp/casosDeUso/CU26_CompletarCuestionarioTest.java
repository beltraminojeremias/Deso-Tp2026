package com.diseno.miApp.casosDeUso;

import com.diseno.miApp.Candidato.Candidato;
import com.diseno.miApp.Cuestionario.*;
import com.diseno.miApp.EstadoCuestionario.*;
import com.diseno.miApp.ModeloCuestionario.*;
import com.diseno.miApp.RespuestaPreguntaCuestionario.RespuestaPreguntaCuestionario;
import com.diseno.miApp.RespuestaPreguntaCuestionario.RespuestaPreguntaCuestionarioService;
import com.diseno.miApp.helpers.CalculoPuntajeHelper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("CU26 - Completar Cuestionario")
public class CU26_CompletarCuestionarioTest {

    @Mock
    private CuestionarioRepository cuestionarioRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private ModeloPreguntaRepository preguntaRepository;
    @Mock
    private ModeloOpcionRepository opcionRepository;
    @Mock
    private RespuestaPreguntaCuestionarioService respuestaService;

    private CalculoPuntajeHelper calculoPuntajeHelper;
    private EstadoCuestionarioStateMachine stateMachine;
    private CompletarCuestionarioService service;

    @BeforeEach
    void setUp() {
        calculoPuntajeHelper = new CalculoPuntajeHelper();
        stateMachine = new EstadoCuestionarioStateMachine(List.of(
                new EstadoCuestionarioActivo(),
                new EstadoCuestionarioEnProceso(),
                new EstadoCuestionarioCompletado(),
                new EstadoCuestionarioIncompleto(),
                new EstadoCuestionarioSinContestar()
        ));
        service = new CompletarCuestionarioService(
                cuestionarioRepository,
                passwordEncoder,
                preguntaRepository,
                opcionRepository,
                respuestaService,
                calculoPuntajeHelper,
                stateMachine,
                Duration.ofHours(2),
                5
        );
    }

    private ModeloCuestionario crearModeloConDosBloques() {
        ModeloCuestionario modelo = new ModeloCuestionario();
        modelo.setId(50L);

        ModeloCompetencia comp = new ModeloCompetencia();
        comp.setId(1L);
        comp.setIdCompetenciaOriginal(10L);
        comp.setNombreCompetencia("JAVA");
        comp.setPonderacionMinima(7);
        modelo.agregarCompetencia(comp);

        ModeloPregunta p1 = crearPreguntaModelo(101L, 10L, 20L, 1, 1, 501L, 8);
        ModeloPregunta p2 = crearPreguntaModelo(102L, 10L, 20L, 2, 1, 502L, 10);
        modelo.agregarPregunta(p1);
        modelo.agregarPregunta(p2);
        return modelo;
    }

    private ModeloPregunta crearPreguntaModelo(
            Long idPregunta, Long idComp, Long idFactor,
            int bloque, int orden, Long idOpcion, int ponderacion) {
        ModeloPregunta p = new ModeloPregunta();
        p.setId(idPregunta);
        p.setIdCompetenciaOriginal(idComp);
        p.setIdFactorOriginal(idFactor);
        p.setTexto("PREGUNTA " + idPregunta);
        p.setBloque(bloque);
        p.setOrden(orden);

        ModeloOpcion op = new ModeloOpcion();
        op.setId(idOpcion);
        op.setDescripcion("OPCION CORRECTA");
        op.setOrdenVisualizacion(1);
        op.setPonderacion(ponderacion);
        p.agregarOpcion(op);
        return p;
    }

    private Cuestionario crearCuestionarioBase(EstadoCuestionario estado, ModeloCuestionario modelo) {
        Candidato cand = new Candidato();
        cand.setId(1L);

        Cuestionario c = new Cuestionario();
        c.setId(900L);
        c.setCandidato(cand);
        c.setModelo(modelo);
        c.setClaveIngreso("HASH_CLAVE");
        c.setEstadoCuestionario(estado);
        c.setCantidadAccesos(0);
        c.setFechaLimiteActivo(LocalDateTime.now().plusHours(24));
        return c;
    }

    @Test
    @DisplayName("26.3 - Aceptar/acceder por primera vez cambia de ACTIVO a EN_PROCESO, registra inicio y devuelve bloque 1")
    void primerAccesoPasaAEnProcesoYDevuelvePrimerBloque() {
        ModeloCuestionario modelo = crearModeloConDosBloques();
        Cuestionario c = crearCuestionarioBase(EstadoCuestionario.ACTIVO, modelo);

        when(cuestionarioRepository.findFirstByCandidato_IdAndEstadoCuestionarioIn(eq(1L), anyList()))
                .thenReturn(Optional.of(c));
        when(passwordEncoder.matches("AB12CD34", "HASH_CLAVE")).thenReturn(true);
        when(preguntaRepository.findByModelo_IdOrderByBloqueAscOrdenAsc(50L))
                .thenReturn(modelo.getPreguntas());
        when(respuestaService.obtenerPorCuestionario(900L)).thenReturn(List.of());

        CuestionarioDTO dto = service.accederCuestionario(1L, "AB12CD34");

        assertEquals(EstadoCuestionario.EN_PROCESO, c.getEstadoCuestionario());
        assertEquals(1, c.getCantidadAccesos());
        assertNotNull(c.getFechaInicio());
        assertEquals(1, dto.bloque());
        assertEquals(1, dto.preguntas().size());
        assertEquals(101L, dto.preguntas().getFirst().idPreguntaModelo());
    }

    @Test
    @DisplayName("26.4 - Avanzar sin responder todas las preguntas del bloque lanza 400 indicando las faltantes")
    void finalizarBloqueConPreguntasSinResponderLanza400() {
        ModeloCuestionario modelo = crearModeloConDosBloques();
        Cuestionario c = crearCuestionarioBase(EstadoCuestionario.EN_PROCESO, modelo);

        when(cuestionarioRepository.findById(900L)).thenReturn(Optional.of(c));
        when(preguntaRepository.findByModelo_IdOrderByBloqueAscOrdenAsc(50L))
                .thenReturn(modelo.getPreguntas());
        when(respuestaService.obtenerPorCuestionario(900L)).thenReturn(List.of());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.finalizarBloque(1L, 900L, new GuardarRespuestasRequest(List.of())));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        assertTrue(ex.getReason().contains("101"));
    }

    @Test
    @DisplayName("26.5 / 26.6 - No permite modificar preguntas de un bloque anterior ya completado y retoma en el bloque 2")
    void bloqueCompletadoNoPermiteVolverAtrasYRetomaEnBloqueSiguiente() {
        ModeloCuestionario modelo = crearModeloConDosBloques();
        Cuestionario c = crearCuestionarioBase(EstadoCuestionario.EN_PROCESO, modelo);

        // El bloque 1 (pregunta 101) ya fue respondido previamente
        RespuestaPreguntaCuestionario r1 = new RespuestaPreguntaCuestionario();
        r1.setCuestionario(c);
        r1.setPregunta(modelo.getPreguntas().get(0));
        r1.setOpcionSeleccionada(modelo.getPreguntas().get(0).getOpciones().getFirst());

        when(cuestionarioRepository.findById(900L)).thenReturn(Optional.of(c));
        when(preguntaRepository.findByModelo_IdOrderByBloqueAscOrdenAsc(50L))
                .thenReturn(modelo.getPreguntas());
        when(respuestaService.obtenerPorCuestionario(900L)).thenReturn(List.of(r1));

        // Intentar enviar de nuevo una respuesta para la pregunta 101 (bloque 1 ya cerrado) -> 400
        GuardarRespuestasRequest intentoVolverAtras = new GuardarRespuestasRequest(
                List.of(new RespuestaMarcadaRequest(101L, 501L))
        );
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.guardarRespuestasParciales(1L, 900L, intentoVolverAtras));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        assertTrue(ex.getReason().contains("no pertenece al bloque pendiente"));
    }

    @Test
    @DisplayName("26.7 / 26.8 - Completar último bloque pasa a COMPLETO y calcula puntaje exacto (sumaFactor/2 = (8+10)/2 = 9.0)")
    void completarUltimoBloquePasaACompletoYCalculaPuntaje() {
        ModeloCuestionario modelo = crearModeloConDosBloques();
        Cuestionario c = crearCuestionarioBase(EstadoCuestionario.EN_PROCESO, modelo);

        ModeloPregunta p1 = modelo.getPreguntas().get(0); // pond 8
        ModeloPregunta p2 = modelo.getPreguntas().get(1); // pond 10

        RespuestaPreguntaCuestionario r1 = new RespuestaPreguntaCuestionario();
        r1.setPregunta(p1);
        r1.setOpcionSeleccionada(p1.getOpciones().getFirst());

        List<RespuestaPreguntaCuestionario> almacenadas = new ArrayList<>(List.of(r1));

        when(cuestionarioRepository.findById(900L)).thenReturn(Optional.of(c));
        when(preguntaRepository.findByModelo_IdOrderByBloqueAscOrdenAsc(50L))
                .thenReturn(modelo.getPreguntas());
        when(opcionRepository.findByIdAndPregunta_Id(502L, 102L))
                .thenReturn(Optional.of(p2.getOpciones().getFirst()));
        when(respuestaService.obtenerPorCuestionario(900L)).thenAnswer(inv -> List.copyOf(almacenadas));
        doAnswer(inv -> {
            List<RespuestaPreguntaCuestionario> nuevas = inv.getArgument(1);
            almacenadas.addAll(nuevas);
            return null;
        }).when(respuestaService).guardarOActualizar(eq(c), anyList());

        CuestionarioDTO finalDto = service.finalizarBloque(
                1L, 900L,
                new GuardarRespuestasRequest(List.of(new RespuestaMarcadaRequest(102L, 502L)))
        );

        assertEquals(EstadoCuestionario.COMPLETO, c.getEstadoCuestionario());
        assertEquals(9.0f, finalDto.puntajeFinal(), 0.001f);
        assertTrue(finalDto.cumplePonderacionMinima());
    }

    @Test
    @DisplayName("26.9 / 26.10 / 26.11 - Vencimientos pasan a SIN_CONTESTAR (activo vencido) o INCOMPLETO (plazo/accesos)")
    void vencimientosPorTiempoYMaximoAccesosCambianEstado() {
        ModeloCuestionario modelo = crearModeloConDosBloques();

        // 26.10: Activo vencido (> 24h) -> SIN_CONTESTAR
        Cuestionario activoVencido = crearCuestionarioBase(EstadoCuestionario.ACTIVO, modelo);
        activoVencido.setFechaLimiteActivo(LocalDateTime.now().minusMinutes(5));
        when(cuestionarioRepository.findFirstByCandidato_IdAndEstadoCuestionarioIn(eq(1L), anyList()))
                .thenReturn(Optional.of(activoVencido));
        when(passwordEncoder.matches("CLAVE", "HASH_CLAVE")).thenReturn(true);

        assertThrows(CuestionarioVencidoException.class,
                () -> service.accederCuestionario(1L, "CLAVE"));
        assertEquals(EstadoCuestionario.SIN_CONTESTAR, activoVencido.getEstadoCuestionario());

        // 26.9: En proceso vencido (> 2h) -> INCOMPLETO
        Cuestionario enProcesoVencido = crearCuestionarioBase(EstadoCuestionario.EN_PROCESO, modelo);
        enProcesoVencido.setFechaLimiteFinalizacion(LocalDateTime.now().minusMinutes(1));
        when(cuestionarioRepository.findFirstByCandidato_IdAndEstadoCuestionarioIn(eq(1L), anyList()))
                .thenReturn(Optional.of(enProcesoVencido));

        assertThrows(CuestionarioVencidoException.class,
                () -> service.accederCuestionario(1L, "CLAVE"));
        assertEquals(EstadoCuestionario.INCOMPLETO, enProcesoVencido.getEstadoCuestionario());

        // 26.11: Superó máximo de 5 accesos -> INCOMPLETO
        Cuestionario excesoAccesos = crearCuestionarioBase(EstadoCuestionario.EN_PROCESO, modelo);
        excesoAccesos.setCantidadAccesos(5);
        excesoAccesos.setFechaLimiteFinalizacion(LocalDateTime.now().plusHours(1));
        when(cuestionarioRepository.findFirstByCandidato_IdAndEstadoCuestionarioIn(eq(1L), anyList()))
                .thenReturn(Optional.of(excesoAccesos));

        assertThrows(CuestionarioVencidoException.class,
                () -> service.accederCuestionario(1L, "CLAVE"));
        assertEquals(EstadoCuestionario.INCOMPLETO, excesoAccesos.getEstadoCuestionario());
    }
}
