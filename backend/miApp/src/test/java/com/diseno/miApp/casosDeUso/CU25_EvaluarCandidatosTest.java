package com.diseno.miApp.casosDeUso;

import com.diseno.miApp.Candidato.Candidato;
import com.diseno.miApp.Candidato.CandidatoService;
import com.diseno.miApp.CaracteristicasPuesto.CaracteristicasPuesto;
import com.diseno.miApp.CaracteristicasPuesto.CaracteristicasPuestoRepository;
import com.diseno.miApp.Competencia.Competencia;
import com.diseno.miApp.Cuestionario.Cuestionario;
import com.diseno.miApp.Cuestionario.CuestionarioCreado;
import com.diseno.miApp.Cuestionario.CuestionarioRepository;
import com.diseno.miApp.Cuestionario.CuestionarioServices;
import com.diseno.miApp.DetalleOpcionRespuesta.DetalleOpcionRespuesta;
import com.diseno.miApp.DetalleOpcionRespuesta.DetalleOpcionRespuestaService;
import com.diseno.miApp.Empresa.Empresa;
import com.diseno.miApp.EstadoCuestionario.EstadoCuestionario;
import com.diseno.miApp.EvaluarCandidato.*;
import com.diseno.miApp.Factor.Factor;
import com.diseno.miApp.Factor.FactorService;
import com.diseno.miApp.ModeloCuestionario.*;
import com.diseno.miApp.OpcionRespuesta.OpcionRespuesta;
import com.diseno.miApp.Pregunta.Pregunta;
import com.diseno.miApp.Pregunta.PreguntaService;
import com.diseno.miApp.PreguntaOpcionPonderacion.PreguntaOpcionPonderacionService;
import com.diseno.miApp.Puesto.Puesto;
import com.diseno.miApp.Puesto.PuestoService;
import com.diseno.miApp.tipoDocumento.TipoDocumento;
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
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("CU25 - Evaluar a Candidato")
public class CU25_EvaluarCandidatosTest {

    @Mock
    private CandidatoService candidatoService;
    @Mock
    private CuestionarioRepository cuestionarioRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private PuestoService puestoService;
    @Mock
    private FactorService factorService;
    @Mock
    private PreguntaService preguntaService;
    @Mock
    private ModeloCuestionarioService modeloCuestionarioService;
    @Mock
    private ModeloCuestionarioRepository modeloCuestionarioRepository;
    @Mock
    private CaracteristicasPuestoRepository caracteristicasRepository;
    @Mock
    private DetalleOpcionRespuestaService detalleService;
    @Mock
    private PreguntaOpcionPonderacionService ponderacionService;

    private CuestionarioServices cuestionarioServices;
    private EvaluarCandidatoService evaluarService;

    @BeforeEach
    void setUp() {
        cuestionarioServices = new CuestionarioServices(
                cuestionarioRepository, passwordEncoder, Duration.ofHours(24)
        );
        evaluarService = new EvaluarCandidatoService(
                candidatoService,
                cuestionarioServices,
                puestoService,
                factorService,
                preguntaService,
                modeloCuestionarioService,
                modeloCuestionarioRepository
        );
    }

    @Test
    @DisplayName("25.2 - Continuar sin seleccionar candidatos o con IDs repetidos lanza 400 BAD_REQUEST")
    void validarCandidatosSinSeleccionORepetidosLanza400() {
        assertEquals(HttpStatus.BAD_REQUEST,
                assertThrows(ResponseStatusException.class,
                        () -> evaluarService.validarCandidatosYListarPuestos(
                                new CandidatosSeleccionadosRequest(List.of()))).getStatusCode());

        assertEquals(HttpStatus.BAD_REQUEST,
                assertThrows(ResponseStatusException.class,
                        () -> evaluarService.validarCandidatosYListarPuestos(
                                new CandidatosSeleccionadosRequest(List.of(1L, 1L)))).getStatusCode());
    }

    @Test
    @DisplayName("25.4 - Candidato con cuestionario ACTIVO o EN_PROCESO no puede evaluarse de nuevo (409 CONFLICT)")
    void candidatoConCuestionarioAbiertoLanza409() {
        Candidato c = new Candidato();
        c.setId(7L);
        c.setNombre("JUAN");
        c.setApellido("PEREZ");

        Cuestionario abierto = new Cuestionario();
        abierto.setId(99L);
        abierto.setCandidato(c);
        abierto.setEstadoCuestionario(EstadoCuestionario.EN_PROCESO);

        when(candidatoService.buscarPorId(7L)).thenReturn(c);
        when(cuestionarioRepository.findFirstByCandidato_IdAndEstadoCuestionarioIn(
                eq(7L), anyList())).thenReturn(Optional.of(abierto));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> evaluarService.validarCandidatosYListarPuestos(
                        new CandidatosSeleccionadosRequest(List.of(7L))));
        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        assertTrue(ex.getReason().contains("PEREZ"));
    }

    @Test
    @DisplayName("25.7 - Puesto con competencia cuyos factores tienen menos de 2 preguntas activas se rechaza")
    void verificarPuestoConCompetenciaNoEvaluableLanza400() {
        Puesto puesto = new Puesto(1L, "P1", "DESC", "DEV", true, new Empresa(1L, "ACME"));
        Competencia comp = new Competencia();
        comp.setId(10L);
        comp.setNombre("GESTION DE PROYECTOS");

        CaracteristicasPuesto car = new CaracteristicasPuesto();
        car.setCompetencia(comp);
        car.setPonderacion(7);

        Factor factorConUnaPregunta = new Factor();
        factorConUnaPregunta.setId(20L);
        factorConUnaPregunta.setEstaActivo(true);

        when(puestoService.buscarPorId(1L)).thenReturn(puesto);
        when(puestoService.obtenerCaracteristicas(1L)).thenReturn(List.of(car));
        when(factorService.listarPorCompetencia(10L)).thenReturn(List.of(factorConUnaPregunta));
        when(preguntaService.contarActivasPorFactor(20L)).thenReturn(1L);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> evaluarService.verificarPuesto(new BuscarPuestoEvaluarCandidatoRequest(1L)));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        assertTrue(ex.getReason().contains("GESTION DE PROYECTOS"));
    }

    @Test
    @DisplayName("25.8 - Confirmar evaluación crea cuestionarios en estado ACTIVO con clave aleatoria de 8 caracteres")
    void confirmarEvaluacionCreaCuestionariosActivosConClaveDeOchoCaracteres() {
        Candidato cand = new Candidato();
        cand.setId(1L);
        cand.setNombre("MARIA");
        cand.setApellido("LOPEZ");
        cand.setTipoDocumento(TipoDocumento.DNI);
        cand.setNumeroDocumento("40555666");

        Puesto puesto = new Puesto(2L, "P2", "DESC", "QA", true, new Empresa(1L, "ACME"));
        ModeloCuestionario modelo = new ModeloCuestionario();
        modelo.setId(50L);

        when(candidatoService.buscarPorId(1L)).thenReturn(cand);
        when(puestoService.buscarPorId(2L)).thenReturn(puesto);
        when(modeloCuestionarioService.construirYValidar(puesto)).thenReturn(modelo);
        when(modeloCuestionarioRepository.save(modelo)).thenReturn(modelo);
        when(passwordEncoder.encode(anyString())).thenReturn("HASH_CLAVE");
        when(cuestionarioRepository.saveAll(anyList())).thenAnswer(inv -> inv.getArgument(0));

        List<EvaluarCandidatoResponse> resultado = evaluarService.confirmar(
                new EvaluarCandidatoRequest(List.of(1L), 2L)
        );

        assertEquals(1, resultado.size());
        String clave = resultado.getFirst().claveIngreso();
        assertNotNull(clave);
        assertEquals(8, clave.length());
        assertTrue(clave.matches("[A-Za-z0-9]{8}"));
        assertEquals("LOPEZ", resultado.getFirst().apellido());
    }

    @Test
    @DisplayName("25.Modelo - Builder selecciona exactamente 2 preguntas al azar por factor elegible y asigna bloques")
    void builderSeleccionaDosPreguntasPorFactorYAgrupaEnBloques() {
        Puesto puesto = new Puesto(1L, "P1", "DESC", "DEV", true, new Empresa(1L, "ACME"));
        Competencia comp = new Competencia();
        comp.setId(10L);
        comp.setCodigo("C10");
        comp.setNombre("JAVA");

        CaracteristicasPuesto car = new CaracteristicasPuesto();
        car.setCompetencia(comp);
        car.setPonderacion(6);

        Factor factor = new Factor();
        factor.setId(20L);
        factor.setNombre("POO");
        factor.setEstaActivo(true);

        OpcionRespuesta op = new OpcionRespuesta();
        op.setId(30L);

        DetalleOpcionRespuesta det = new DetalleOpcionRespuesta();
        det.setId(301L);
        det.setDescrpicion("SI");
        det.setOrdenVisualizacion(1);

        List<Pregunta> tresPreguntas = new ArrayList<>();
        for (long i = 1; i <= 3; i++) {
            Pregunta p = new Pregunta();
            p.setId(i);
            p.setName("P" + i);
            p.setTextoPregunta("TEXTO " + i);
            p.setOpcionRespuesta(op);
            p.setEstaActivo(true);
            tresPreguntas.add(p);
        }

        when(caracteristicasRepository.findByPuesto_Id(1L)).thenReturn(List.of(car));
        when(factorService.listarPorCompetencia(10L)).thenReturn(List.of(factor));
        when(preguntaService.listarActivasPorFactor(20L)).thenReturn(tresPreguntas);
        when(detalleService.listarPorOpcionRespuesta(30L)).thenReturn(List.of(det));
        when(ponderacionService.buscarPonderacion(anyLong(), eq(301L))).thenReturn(10);

        ModeloCuestionarioEstandarBuilder builder = new ModeloCuestionarioEstandarBuilder(
                caracteristicasRepository, factorService, preguntaService, detalleService, ponderacionService, 5
        );
        ModeloCuestionario construido = builder
                .iniciar(puesto)
                .copiarCompetenciasYPonderaciones()
                .agregarPreguntasYOpciones()
                .asignarOrdenYBloques()
                .build();

        assertEquals(2, construido.getPreguntas().size());
        assertEquals(1, construido.getPreguntas().get(0).getBloque());
    }
}
