package com.diseno.miApp.casosDeUso;

import com.diseno.miApp.Competencia.Competencia;
import com.diseno.miApp.Competencia.CompetenciaService;
import com.diseno.miApp.DetalleOpcionRespuesta.DetalleOpcionRespuesta;
import com.diseno.miApp.DetalleOpcionRespuesta.DetalleOpcionRespuestaRepository;
import com.diseno.miApp.DetalleOpcionRespuesta.DetalleOpcionRespuestaService;
import com.diseno.miApp.Factor.Factor;
import com.diseno.miApp.Factor.FactorService;
import com.diseno.miApp.OpcionRespuesta.OpcionRespuesta;
import com.diseno.miApp.OpcionRespuesta.OpcionRespuestaService;
import com.diseno.miApp.Pregunta.*;
import com.diseno.miApp.PreguntaOpcionPonderacion.PonderacionDetalleRequest;
import com.diseno.miApp.PreguntaOpcionPonderacion.PreguntaOpcionPonderacionRepository;
import com.diseno.miApp.PreguntaOpcionPonderacion.PreguntaOpcionPonderacionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("CU21 - Dar de alta Pregunta")
public class CU21_DarAltaPreguntaTest {

    @Mock
    private PreguntaService preguntaService;
    @Mock
    private CompetenciaService competenciaService;
    @Mock
    private FactorService factorService;
    @Mock
    private OpcionRespuestaService opcionRespuestaService;
    @Mock
    private DetalleOpcionRespuestaRepository detalleRepository;
    @Mock
    private PreguntaOpcionPonderacionRepository ponderacionRepository;

    private GestionPreguntaService gestionPreguntaService;

    @BeforeEach
    void setUp() {
        DetalleOpcionRespuestaService detalleService = new DetalleOpcionRespuestaService(detalleRepository);
        PreguntaOpcionPonderacionService ponderacionService = new PreguntaOpcionPonderacionService(ponderacionRepository);
        gestionPreguntaService = new GestionPreguntaService(
                preguntaService,
                competenciaService,
                factorService,
                opcionRespuestaService,
                detalleService,
                ponderacionService
        );
    }

    private Competencia crearCompetencia(Long id) {
        Competencia c = new Competencia();
        c.setId(id);
        c.setNombre("GESTION DE PROYECTOS");
        c.setEstaActivo(true);
        return c;
    }

    private Factor crearFactor(Long id, Competencia comp) {
        Factor f = new Factor();
        f.setId(id);
        f.setNombre("GESTION DEL ALCANCE");
        f.setCompetencia(comp);
        f.setEstaActivo(true);
        return f;
    }

    private OpcionRespuesta crearOpcion(Long id) {
        OpcionRespuesta o = new OpcionRespuesta();
        o.setId(id);
        o.setNombre("VERDADERO/FALSO");
        o.setEstaActivo(true);
        return o;
    }

    private List<DetalleOpcionRespuesta> crearDetallesVF(OpcionRespuesta op) {
        DetalleOpcionRespuesta d1 = new DetalleOpcionRespuesta();
        d1.setId(101L);
        d1.setDescrpicion("VERDADERO");
        d1.setOrdenVisualizacion(1);
        d1.setOpcionRespuesta(op);

        DetalleOpcionRespuesta d2 = new DetalleOpcionRespuesta();
        d2.setId(102L);
        d2.setDescrpicion("FALSO");
        d2.setOrdenVisualizacion(2);
        d2.setOpcionRespuesta(op);
        return List.of(d1, d2);
    }

    private PonderacionDetalleRequest pond(Long idDetalle, Integer valor) {
        PonderacionDetalleRequest p = new PonderacionDetalleRequest();
        p.setDetalleOpcionRespuestaId(idDetalle);
        p.setPonderacion(valor);
        return p;
    }

    @Test
    @DisplayName("21.3 - Alta válida con ponderaciones que suman 10 guarda pregunta en MAYÚSCULAS y asigna ponderaciones")
    void crearPreguntaValidaConSumaDiez() {
        Competencia comp = crearCompetencia(1L);
        Factor factor = crearFactor(2L, comp);
        OpcionRespuesta opcion = crearOpcion(3L);
        List<DetalleOpcionRespuesta> detalles = crearDetallesVF(opcion);

        when(competenciaService.buscarPorId(1L)).thenReturn(comp);
        when(factorService.buscarPorId(2L)).thenReturn(factor);
        when(opcionRespuestaService.buscarPorId(3L)).thenReturn(opcion);
        when(detalleRepository.findByOpcionRespuesta_Id(3L)).thenReturn(detalles);
        when(preguntaService.guardar(any(Pregunta.class))).thenAnswer(inv -> {
            Pregunta p = inv.getArgument(0);
            p.setId(500L);
            return p;
        });

        PreguntaCrearRequest req = new PreguntaCrearRequest();
        req.setCompetenciaId(1L);
        req.setIdFactor(2L);
        req.setIdOpcionRespuesta(3L);
        req.setNombre("wbs alcance");
        req.setTextoPregunta("¿la wbs forma parte del alcance?");
        req.setDescripcion("pregunta tecnica");
        req.setPonderaciones(List.of(pond(101L, 10), pond(102L, 0)));

        Pregunta creada = gestionPreguntaService.crearPregunta(req);

        assertEquals(500L, creada.getId());
        assertEquals("WBS ALCANCE", creada.getName());
        assertEquals("¿LA WBS FORMA PARTE DEL ALCANCE?", creada.getTextoPregunta());
        assertEquals("PREGUNTA TECNICA", creada.getDescripcion());
        assertTrue(creada.getEstaActivo());
        verify(ponderacionRepository).saveAll(anyList());
    }

    @Test
    @DisplayName("21.4 - Ponderaciones que no suman 10 o negativas se rechazan con 400 BAD_REQUEST")
    void crearPreguntaPonderacionesInvalidasSeRechaza() {
        Competencia comp = crearCompetencia(1L);
        Factor factor = crearFactor(2L, comp);
        OpcionRespuesta opcion = crearOpcion(3L);
        List<DetalleOpcionRespuesta> detalles = crearDetallesVF(opcion);

        when(competenciaService.buscarPorId(1L)).thenReturn(comp);
        when(factorService.buscarPorId(2L)).thenReturn(factor);
        when(opcionRespuestaService.buscarPorId(3L)).thenReturn(opcion);
        when(detalleRepository.findByOpcionRespuesta_Id(3L)).thenReturn(detalles);
        when(preguntaService.guardar(any(Pregunta.class))).thenAnswer(inv -> inv.getArgument(0));

        PreguntaCrearRequest reqSumaOcho = new PreguntaCrearRequest();
        reqSumaOcho.setCompetenciaId(1L);
        reqSumaOcho.setIdFactor(2L);
        reqSumaOcho.setIdOpcionRespuesta(3L);
        reqSumaOcho.setNombre("P1");
        reqSumaOcho.setTextoPregunta("Texto");
        reqSumaOcho.setPonderaciones(List.of(pond(101L, 5), pond(102L, 3)));

        ResponseStatusException ex1 = assertThrows(ResponseStatusException.class,
                () -> gestionPreguntaService.crearPregunta(reqSumaOcho));
        assertEquals(HttpStatus.BAD_REQUEST, ex1.getStatusCode());

        PreguntaCrearRequest reqNegativa = new PreguntaCrearRequest();
        reqNegativa.setCompetenciaId(1L);
        reqNegativa.setIdFactor(2L);
        reqNegativa.setIdOpcionRespuesta(3L);
        reqNegativa.setNombre("P2");
        reqNegativa.setTextoPregunta("Texto");
        reqNegativa.setPonderaciones(List.of(pond(101L, 12), pond(102L, -2)));

        ResponseStatusException ex2 = assertThrows(ResponseStatusException.class,
                () -> gestionPreguntaService.crearPregunta(reqNegativa));
        assertEquals(HttpStatus.BAD_REQUEST, ex2.getStatusCode());
    }

    @Test
    @DisplayName("21.1 - Factor que no pertenece a la competencia seleccionada lanza 400 BAD_REQUEST")
    void crearPreguntaFactorDeOtraCompetenciaSeRechaza() {
        Competencia comp1 = crearCompetencia(1L);
        Competencia comp2 = crearCompetencia(2L);
        Factor factorDeComp2 = crearFactor(20L, comp2);

        when(competenciaService.buscarPorId(1L)).thenReturn(comp1);
        when(factorService.buscarPorId(20L)).thenReturn(factorDeComp2);

        PreguntaCrearRequest req = new PreguntaCrearRequest();
        req.setCompetenciaId(1L);
        req.setIdFactor(20L);
        req.setIdOpcionRespuesta(3L);
        req.setNombre("P1");
        req.setTextoPregunta("Texto");
        req.setPonderaciones(List.of(pond(101L, 10)));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> gestionPreguntaService.crearPregunta(req));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    @DisplayName("21.6 - Nombre de pregunta que excede la longitud máxima (100 caracteres) lanza 400 BAD_REQUEST")
    void crearPreguntaExcedeLongitudMaximaSeRechaza() {
        Competencia comp = crearCompetencia(1L);
        Factor factor = crearFactor(2L, comp);
        OpcionRespuesta opcion = crearOpcion(3L);

        when(competenciaService.buscarPorId(1L)).thenReturn(comp);
        when(factorService.buscarPorId(2L)).thenReturn(factor);
        when(opcionRespuestaService.buscarPorId(3L)).thenReturn(opcion);

        PreguntaCrearRequest req = new PreguntaCrearRequest();
        req.setCompetenciaId(1L);
        req.setIdFactor(2L);
        req.setIdOpcionRespuesta(3L);
        req.setNombre("A".repeat(PreguntaValidacionConstantes.MAX_NOMBRE_PREGUNTA + 1));
        req.setTextoPregunta("Texto válido");
        req.setPonderaciones(List.of(pond(101L, 10)));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> gestionPreguntaService.crearPregunta(req));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }
}
