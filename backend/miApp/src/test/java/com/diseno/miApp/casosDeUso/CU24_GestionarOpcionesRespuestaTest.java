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
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("CU24 - Gestionar Opciones de Respuestas (incluye CU30 Modificar y CU31 Dar de baja)")
public class CU24_GestionarOpcionesRespuestaTest {

    @Mock
    private OpcionRespuestaRepository opcionRepository;
    @Mock
    private DetalleOpcionRespuestaRepository detalleRepository;
    @Mock
    private PreguntaService preguntaService;

    private OpcionRespuestaService opcionService;
    private DetalleOpcionRespuestaService detalleService;
    private GestionOpcionRespuestaService gestionService;

    @BeforeEach
    void setUp() {
        opcionService = new OpcionRespuestaService(opcionRepository);
        detalleService = new DetalleOpcionRespuestaService(detalleRepository);
        gestionService = new GestionOpcionRespuestaService(opcionService, preguntaService, detalleService);
    }

    @Test
    @DisplayName("24.1 / 24.2 - Buscar sin texto trae todas las activas y con texto aplica 'contiene' (%TEXTO%)")
    void buscarOpcionesVacioYConteniendo() {
        OpcionRespuesta op = new OpcionRespuesta();
        op.setId(1L);
        op.setNombre("ESCALA CALIDAD");
        op.setDescripcion("MALO A EXCELENTE");
        op.setEstaActivo(true);

        when(opcionRepository.buscarActivasPorNombreConteniendo(null)).thenReturn(List.of(op));
        when(opcionRepository.buscarActivasPorNombreConteniendo("%CALID%")).thenReturn(List.of(op));
        when(detalleRepository.findByOpcionRespuesta_Id(1L)).thenReturn(List.of());

        List<OpcionRespuestaResponse> todas = gestionService.buscarActivasPorNombreConteniendo("");
        assertEquals(1, todas.size());

        List<OpcionRespuestaResponse> filtradas = gestionService.buscarActivasPorNombreConteniendo("calid");
        assertEquals(1, filtradas.size());
        assertEquals("ESCALA CALIDAD", filtradas.getFirst().nombre());
    }

    @Test
    @DisplayName("30.1 - Modificar opción actualiza descripción y detalles sin permitir agregar o quitar opciones")
    void modificarOpcionActualizaYRechazaAgregarOQuitarDetalles() {
        OpcionRespuesta op = new OpcionRespuesta();
        op.setId(5L);
        op.setNombre("VF");
        op.setDescripcion("VIEJA");
        op.setEstaActivo(true);

        DetalleOpcionRespuesta d1 = new DetalleOpcionRespuesta();
        d1.setId(11L);
        d1.setOrdenVisualizacion(1);
        d1.setDescrpicion("SI");

        DetalleOpcionRespuesta d2 = new DetalleOpcionRespuesta();
        d2.setId(12L);
        d2.setOrdenVisualizacion(2);
        d2.setDescrpicion("NO");

        when(opcionRepository.findById(5L)).thenReturn(Optional.of(op));
        when(opcionRepository.save(any(OpcionRespuesta.class))).thenAnswer(inv -> inv.getArgument(0));
        when(detalleRepository.findByOpcionRespuesta_Id(5L)).thenReturn(List.of(d1, d2));
        when(detalleRepository.saveAll(anyList())).thenAnswer(inv -> inv.getArgument(0));

        // Intento de quitar una opción (enviar solo 1 detalle en lugar de los 2 existentes) -> 400
        OpcionRespuestaModificarRequest intentoQuitar = new OpcionRespuestaModificarRequest(
                "nueva",
                List.of(new DetalleOpcionModificarRequest(11L, 1, "VERDADERO"))
        );
        assertEquals(HttpStatus.BAD_REQUEST,
                assertThrows(ResponseStatusException.class,
                        () -> gestionService.modificar(5L, intentoQuitar)).getStatusCode());

        // Modificación válida con los mismos IDs
        OpcionRespuestaModificarRequest modValida = new OpcionRespuestaModificarRequest(
                "escala booleana",
                List.of(
                        new DetalleOpcionModificarRequest(11L, 1, "verdadero"),
                        new DetalleOpcionModificarRequest(12L, 2, "falso")
                )
        );
        OpcionRespuestaResponse resp = gestionService.modificar(5L, modValida);
        assertEquals("ESCALA BOOLEANA", resp.descripcion());
        assertEquals("VERDADERO", resp.detalles().get(0).descripcion());
        assertEquals("FALSO", resp.detalles().get(1).descripcion());
    }

    @Test
    @DisplayName("31.1 - Eliminar opción usada por alguna pregunta lanza 409 CONFLICT; libre realiza baja lógica")
    void eliminarOpcionEnUsoRechazaYLibreDaDeBaja() {
        OpcionRespuesta op = new OpcionRespuesta();
        op.setId(9L);
        op.setNombre("VF");
        op.setEstaActivo(true);

        when(opcionRepository.findById(9L)).thenReturn(Optional.of(op));

        // En uso por pregunta -> 409
        when(preguntaService.existeAsociadaAOpcionRespuesta(9L)).thenReturn(true);
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> gestionService.eliminar(9L));
        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        assertTrue(op.getEstaActivo());

        // Libre -> baja lógica
        when(preguntaService.existeAsociadaAOpcionRespuesta(9L)).thenReturn(false);
        gestionService.eliminar(9L);
        assertFalse(op.getEstaActivo());
        verify(opcionRepository).save(op);
    }
}
