package com.diseno.miApp.casosDeUso;

import com.diseno.miApp.Competencia.Competencia;
import com.diseno.miApp.Factor.Factor;
import com.diseno.miApp.Factor.FactorService;
import com.diseno.miApp.OpcionRespuesta.DetalleOpcionRespuestaResponse;
import com.diseno.miApp.OpcionRespuesta.GestionOpcionRespuestaService;
import com.diseno.miApp.OpcionRespuesta.OpcionRespuestaResponse;
import com.diseno.miApp.Pregunta.*;
import com.diseno.miApp.Pregunta.PreguntaIADTO.*;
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
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("CU33 - Generar pregunta con Inteligencia Artificial (Opcional)")
public class CU33_GenerarPreguntaIATest {

    @Mock
    private FactorService factorService;
    @Mock
    private GeneradorPreguntaOpenAI generadorOpenAI;
    @Mock
    private GestionOpcionRespuestaService opcionRespuestaService;
    @Mock
    private GestionPreguntaService gestionPreguntaService;

    private PreguntaIAService preguntaIAService;

    @BeforeEach
    void setUp() {
        preguntaIAService = new PreguntaIAService(
                factorService, generadorOpenAI, opcionRespuestaService, gestionPreguntaService
        );
    }

    private Factor crearFactorActivo() {
        Competencia comp = new Competencia();
        comp.setId(1L);
        comp.setNombre("GESTION DE PROYECTOS");
        comp.setEstaActivo(true);

        Factor factor = new Factor();
        factor.setId(10L);
        factor.setNombre("ALCANCE");
        factor.setCompetencia(comp);
        factor.setEstaActivo(true);
        return factor;
    }

    private Borrador crearBorradorValido() {
        return new Borrador(
                "pregunta wbs ia",
                "¿para que sirve la wbs?",
                "generada por ia",
                "escala wbs",
                "cinco niveles",
                List.of(
                        new DetalleBorrador(1, "nada", 0),
                        new DetalleBorrador(2, "poco", 1),
                        new DetalleBorrador(3, "regular", 2),
                        new DetalleBorrador(4, "bastante", 3),
                        new DetalleBorrador(5, "totalmente", 4)
                )
        );
    }

    @Test
    @DisplayName("33.1 - Generar vista previa normaliza a MAYÚSCULAS, valida 5 opciones que suman 10 y agrega sufijo IA")
    void generarVistaPreviaConIAValida() {
        Factor factor = crearFactorActivo();
        when(factorService.buscarPorId(10L)).thenReturn(factor);
        when(generadorOpenAI.generar(factor, "enfocar en PMBOK")).thenReturn(crearBorradorValido());

        VistaPrevia vista = preguntaIAService.generar(new GenerarRequest(10L, "enfocar en PMBOK"));

        assertEquals(10L, vista.idFactor());
        assertEquals("PREGUNTA WBS IA", vista.borrador().nombre());
        assertTrue(vista.borrador().nombreOpcionRespuesta().startsWith("ESCALA WBS IA-"));
        assertEquals(5, vista.borrador().detalles().size());
    }

    @Test
    @DisplayName("33.2 - Confirmar borrador de IA crea la opción de respuesta y la pregunta asociada")
    void confirmarBorradorIACreaOpcionYPregunta() {
        Factor factor = crearFactorActivo();
        when(factorService.buscarPorId(10L)).thenReturn(factor);

        OpcionRespuestaResponse opcionCreada = new OpcionRespuestaResponse(
                77L, "ESCALA WBS", "CINCO NIVELES", true,
                List.of(
                        new DetalleOpcionRespuestaResponse(1L, 1, "NADA"),
                        new DetalleOpcionRespuestaResponse(2L, 2, "POCO"),
                        new DetalleOpcionRespuestaResponse(3L, 3, "REGULAR"),
                        new DetalleOpcionRespuestaResponse(4L, 4, "BASTANTE"),
                        new DetalleOpcionRespuestaResponse(5L, 5, "TOTALMENTE")
                )
        );
        when(opcionRespuestaService.crear(any())).thenReturn(opcionCreada);

        Pregunta guardada = new Pregunta();
        guardada.setId(888L);
        when(gestionPreguntaService.crearPregunta(any(PreguntaCrearRequest.class))).thenReturn(guardada);

        PreguntaGuardada resp = preguntaIAService.confirmar(new ConfirmarRequest(10L, crearBorradorValido()));

        assertEquals(888L, resp.idPregunta());
        verify(opcionRespuestaService).crear(any());
        verify(gestionPreguntaService).crearPregunta(any(PreguntaCrearRequest.class));
    }

    @Test
    @DisplayName("33.3 - Rechaza generación si falta el factor o si la respuesta de IA no suma 10 puntos")
    void rechazaSinFactorOBorradorInvalido() {
        assertEquals(HttpStatus.BAD_REQUEST,
                assertThrows(ResponseStatusException.class,
                        () -> preguntaIAService.generar(new GenerarRequest(null, null))).getStatusCode());

        Factor factor = crearFactorActivo();
        when(factorService.buscarPorId(10L)).thenReturn(factor);

        Borrador sumaInvalida = new Borrador(
                "N", "T", "D", "ESC", "DESC",
                List.of(
                        new DetalleBorrador(1, "A", 1),
                        new DetalleBorrador(2, "B", 1),
                        new DetalleBorrador(3, "C", 1),
                        new DetalleBorrador(4, "D", 1),
                        new DetalleBorrador(5, "E", 1)
                )
        );
        when(generadorOpenAI.generar(factor, null)).thenReturn(sumaInvalida);

        assertEquals(HttpStatus.BAD_REQUEST,
                assertThrows(ResponseStatusException.class,
                        () -> preguntaIAService.generar(new GenerarRequest(10L, null))).getStatusCode());
    }
}
