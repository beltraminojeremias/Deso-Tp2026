package com.diseno.miApp.casosDeUso;

import com.diseno.miApp.Competencia.CompetenciaService;
import com.diseno.miApp.DetalleOpcionRespuesta.DetalleOpcionRespuesta;
import com.diseno.miApp.DetalleOpcionRespuesta.DetalleOpcionRespuestaRepository;
import com.diseno.miApp.DetalleOpcionRespuesta.DetalleOpcionRespuestaService;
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
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("CU22 - Modificar Pregunta")
public class CU22_ModificarPreguntaTest {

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

    private PonderacionDetalleRequest pond(Long idDetalle, Integer valor) {
        PonderacionDetalleRequest p = new PonderacionDetalleRequest();
        p.setDetalleOpcionRespuestaId(idDetalle);
        p.setPonderacion(valor);
        return p;
    }

    @Test
    @DisplayName("22.2 - Modificación válida actualiza nombre, texto y reemplaza ponderaciones que suman 10")
    void modificarPreguntaValidaActualizaYReemplazaPonderaciones() {
        OpcionRespuesta op = new OpcionRespuesta();
        op.setId(3L);

        DetalleOpcionRespuesta d1 = new DetalleOpcionRespuesta();
        d1.setId(101L);
        DetalleOpcionRespuesta d2 = new DetalleOpcionRespuesta();
        d2.setId(102L);

        Pregunta existente = new Pregunta();
        existente.setId(10L);
        existente.setName("ANTERIOR");
        existente.setTextoPregunta("TEXTO ANTERIOR");
        existente.setOpcionRespuesta(op);
        existente.setEstaActivo(true);

        when(preguntaService.buscarPorId(10L)).thenReturn(existente);
        when(detalleRepository.findByOpcionRespuesta_Id(3L)).thenReturn(List.of(d1, d2));
        when(preguntaService.guardar(any(Pregunta.class))).thenAnswer(inv -> inv.getArgument(0));

        PreguntaModificarRequest req = new PreguntaModificarRequest();
        req.setNombre("nuevo nombre");
        req.setTextoPregunta("nuevo texto de pregunta");
        req.setPonderaciones(List.of(pond(101L, 6), pond(102L, 4)));

        Pregunta modificada = gestionPreguntaService.modificarPregunta(10L, req);

        assertEquals("NUEVO NOMBRE", modificada.getName());
        assertEquals("NUEVO TEXTO DE PREGUNTA", modificada.getTextoPregunta());
        verify(ponderacionRepository).deleteByPregunta_Id(10L);
        verify(ponderacionRepository).saveAll(anyList());
    }

    @Test
    @DisplayName("22.3 - Enviar todos los campos vacíos lanza 400 BAD_REQUEST")
    void modificarPreguntaSinCamposConValorLanza400() {
        PreguntaModificarRequest vacio = new PreguntaModificarRequest();
        vacio.setNombre("   ");
        vacio.setTextoPregunta("");

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> gestionPreguntaService.modificarPregunta(10L, vacio));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    @DisplayName("22.4 - Exceder longitud máxima (flujo 2.B) en nombre o descripción lanza 400 BAD_REQUEST")
    void modificarPreguntaExcedeLongitudMaximaLanza400() {
        PreguntaModificarRequest req = new PreguntaModificarRequest();
        req.setDescripcion("X".repeat(PreguntaValidacionConstantes.MAX_DESCRIPCION + 1));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> gestionPreguntaService.modificarPregunta(10L, req));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    @DisplayName("22.6 - Cambiar opción de respuesta sin enviar nuevas ponderaciones o con suma != 10 lanza 400")
    void modificarPreguntaCambioDeOpcionSinPonderacionesOSumaInvalidaLanza400() {
        OpcionRespuesta opActual = new OpcionRespuesta();
        opActual.setId(3L);
        OpcionRespuesta opNueva = new OpcionRespuesta();
        opNueva.setId(4L);

        Pregunta existente = new Pregunta();
        existente.setId(10L);
        existente.setOpcionRespuesta(opActual);

        when(preguntaService.buscarPorId(10L)).thenReturn(existente);
        when(opcionRespuestaService.buscarPorId(4L)).thenReturn(opNueva);

        PreguntaModificarRequest sinPonderaciones = new PreguntaModificarRequest();
        sinPonderaciones.setIdOpcionRespuesta(4L);

        ResponseStatusException ex1 = assertThrows(ResponseStatusException.class,
                () -> gestionPreguntaService.modificarPregunta(10L, sinPonderaciones));
        assertEquals(HttpStatus.BAD_REQUEST, ex1.getStatusCode());

        DetalleOpcionRespuesta d1 = new DetalleOpcionRespuesta();
        d1.setId(201L);
        when(detalleRepository.findByOpcionRespuesta_Id(4L)).thenReturn(List.of(d1));

        PreguntaModificarRequest sumaCinco = new PreguntaModificarRequest();
        sumaCinco.setIdOpcionRespuesta(4L);
        sumaCinco.setPonderaciones(List.of(pond(201L, 5)));

        ResponseStatusException ex2 = assertThrows(ResponseStatusException.class,
                () -> gestionPreguntaService.modificarPregunta(10L, sumaCinco));
        assertEquals(HttpStatus.BAD_REQUEST, ex2.getStatusCode());
    }
}
