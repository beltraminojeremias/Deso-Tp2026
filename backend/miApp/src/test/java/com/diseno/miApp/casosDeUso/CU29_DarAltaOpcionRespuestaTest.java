package com.diseno.miApp.casosDeUso;

import com.diseno.miApp.DetalleOpcionRespuesta.DetalleOpcionRespuesta;
import com.diseno.miApp.DetalleOpcionRespuesta.DetalleOpcionRespuestaRepository;
import com.diseno.miApp.DetalleOpcionRespuesta.DetalleOpcionRespuestaService;
import com.diseno.miApp.OpcionRespuesta.*;
import com.diseno.miApp.Pregunta.PreguntaService;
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
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("CU29 - Dar de alta Opción de Respuesta")
public class CU29_DarAltaOpcionRespuestaTest {

    @Mock
    private OpcionRespuestaRepository opcionRepository;
    @Mock
    private DetalleOpcionRespuestaRepository detalleRepository;
    @Mock
    private PreguntaService preguntaService;

    private GestionOpcionRespuestaService gestionService;

    @BeforeEach
    void setUp() {
        OpcionRespuestaService opcionService = new OpcionRespuestaService(opcionRepository);
        DetalleOpcionRespuestaService detalleService = new DetalleOpcionRespuestaService(detalleRepository);
        gestionService = new GestionOpcionRespuestaService(opcionService, preguntaService, detalleService);
    }

    @Test
    @DisplayName("29.1 - Alta con nombre, descripción y lista de opciones consecutivas 1..n guarda en MAYÚSCULAS")
    void crearOpcionRespuestaValida() {
        when(opcionRepository.save(any(OpcionRespuesta.class))).thenAnswer(inv -> {
            OpcionRespuesta op = inv.getArgument(0);
            op.setId(1L);
            return op;
        });
        when(detalleRepository.saveAll(anyList())).thenAnswer(inv -> {
            List<DetalleOpcionRespuesta> lista = inv.getArgument(0);
            long id = 100L;
            for (DetalleOpcionRespuesta d : lista) {
                d.setId(id++);
            }
            return lista;
        });

        OpcionRespuestaCrearRequest req = new OpcionRespuestaCrearRequest(
                "escala likert",
                "cinco niveles",
                List.of(
                        new DetalleOpcionCrearRequest(2, "regular"),
                        new DetalleOpcionCrearRequest(1, "malo"),
                        new DetalleOpcionCrearRequest(3, "bueno")
                )
        );

        OpcionRespuestaResponse creada = gestionService.crear(req);

        assertEquals(1L, creada.id());
        assertEquals("ESCALA LIKERT", creada.nombre());
        assertEquals("CINCO NIVELES", creada.descripcion());
        assertTrue(creada.estaActivo());
        assertEquals(3, creada.detalles().size());
        assertEquals(1, creada.detalles().get(0).ordenVisualizacion());
        assertEquals("MALO", creada.detalles().get(0).descripcion());
        assertEquals("REGULAR", creada.detalles().get(1).descripcion());
        assertEquals("BUENO", creada.detalles().get(2).descripcion());
    }

    @Test
    @DisplayName("29.2 - Campos vacíos (nombre, descripción o sin lista de detalles) lanzan 400 BAD_REQUEST")
    void crearOpcionCamposVaciosSeRechaza() {
        assertThrows(ResponseStatusException.class, () -> gestionService.crear(null));

        OpcionRespuestaCrearRequest sinNombre = new OpcionRespuestaCrearRequest(
                " ", "desc", List.of(new DetalleOpcionCrearRequest(1, "SI"))
        );
        assertEquals(HttpStatus.BAD_REQUEST,
                assertThrows(ResponseStatusException.class,
                        () -> gestionService.crear(sinNombre)).getStatusCode());

        when(opcionRepository.save(any(OpcionRespuesta.class))).thenAnswer(inv -> inv.getArgument(0));
        OpcionRespuestaCrearRequest sinDetalles = new OpcionRespuestaCrearRequest(
                "VF", "desc", List.of()
        );
        assertEquals(HttpStatus.BAD_REQUEST,
                assertThrows(ResponseStatusException.class,
                        () -> gestionService.crear(sinDetalles)).getStatusCode());
    }

    @Test
    @DisplayName("29.4 - Orden de visualización salteado (no consecutivo: 1, 2, 4) lanza 400 BAD_REQUEST")
    void crearOpcionOrdenNoConsecutivoSeRechaza() {
        when(opcionRepository.save(any(OpcionRespuesta.class))).thenAnswer(inv -> inv.getArgument(0));

        OpcionRespuestaCrearRequest ordenSalteado = new OpcionRespuestaCrearRequest(
                "ESCALA",
                "DESC",
                List.of(
                        new DetalleOpcionCrearRequest(1, "MALO"),
                        new DetalleOpcionCrearRequest(2, "REGULAR"),
                        new DetalleOpcionCrearRequest(4, "EXCELENTE")
                )
        );

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> gestionService.crear(ordenSalteado));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    @DisplayName("29.5 - Descripción repetida dentro de la misma opción de respuesta lanza 400 BAD_REQUEST")
    void crearOpcionDescripcionRepetidaSeRechaza() {
        when(opcionRepository.save(any(OpcionRespuesta.class))).thenAnswer(inv -> inv.getArgument(0));

        OpcionRespuestaCrearRequest descRepetida = new OpcionRespuestaCrearRequest(
                "ESCALA",
                "DESC",
                List.of(
                        new DetalleOpcionCrearRequest(1, "bueno"),
                        new DetalleOpcionCrearRequest(2, "BUENO")
                )
        );

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> gestionService.crear(descRepetida));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }
}
