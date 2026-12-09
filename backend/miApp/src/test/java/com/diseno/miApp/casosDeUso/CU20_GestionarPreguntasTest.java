package com.diseno.miApp.casosDeUso;

import com.diseno.miApp.Pregunta.*;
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
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("CU20 - Gestionar Preguntas")
public class CU20_GestionarPreguntasTest {

    @Mock
    private PreguntaRepository preguntaRepository;

    private PreguntaService preguntaService;

    @BeforeEach
    void setUp() {
        preguntaService = new PreguntaService(preguntaRepository);
    }

    @Test
    @DisplayName("20.1 - Buscar preguntas por competencia, factor o nombre aplica criterio 'contiene' en MAYÚSCULAS")
    void buscarPreguntasConteniendoFiltraConPatron() {
        Pregunta p = new Pregunta();
        p.setId(1L);
        p.setName("WBS ALCANCE");
        p.setTextoPregunta("¿LA WBS FORMA PARTE DEL ALCANCE?");
        p.setEstaActivo(true);

        when(preguntaRepository.buscarConteniendo(1L, null, "%GESTION%", null, "%WBS%"))
                .thenReturn(List.of(p));

        List<Pregunta> resultado = preguntaService.buscarConteniendo(
                new PreguntaBuscarRequest(1L, null, "gestion", "", "wbs")
        );

        assertEquals(1, resultado.size());
        assertEquals("WBS ALCANCE", resultado.getFirst().getName());
    }

    @Test
    @DisplayName("20.2 - Buscar preguntas sin ningún criterio lanza 400 BAD_REQUEST")
    void buscarPreguntasSinCriteriosLanza400() {
        assertThrows(ResponseStatusException.class,
                () -> preguntaService.buscarConteniendo(null));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> preguntaService.buscarConteniendo(
                        new PreguntaBuscarRequest(null, null, " ", "", null)));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    @DisplayName("20.2b - IDs negativos en filtro de competencia o factor lanzan 400 BAD_REQUEST")
    void buscarPreguntasConIdsNegativosLanza400() {
        assertThrows(ResponseStatusException.class,
                () -> preguntaService.buscarConteniendo(
                        new PreguntaBuscarRequest(-1L, null, null, null, null)));
        assertThrows(ResponseStatusException.class,
                () -> preguntaService.buscarConteniendo(
                        new PreguntaBuscarRequest(null, 0L, null, null, null)));
    }

    @Test
    @DisplayName("20.Extra - Buscar por ID, contar activas por factor y reactivar pregunta")
    void operacionesAuxiliaresDePreguntaService() {
        Pregunta p = new Pregunta();
        p.setId(15L);
        p.setEstaActivo(false);

        when(preguntaRepository.findById(15L)).thenReturn(Optional.of(p));
        when(preguntaRepository.save(p)).thenReturn(p);
        when(preguntaRepository.countByFactor_IdAndEstaActivoTrue(3L)).thenReturn(4L);

        assertEquals(4L, preguntaService.contarActivasPorFactor(3L));
        Pregunta reactivada = preguntaService.reactivarPregunta(15L);
        assertTrue(reactivada.getEstaActivo());

        when(preguntaRepository.findById(999L)).thenReturn(Optional.empty());
        ResponseStatusException notFound = assertThrows(ResponseStatusException.class,
                () -> preguntaService.buscarPorId(999L));
        assertEquals(HttpStatus.NOT_FOUND, notFound.getStatusCode());
    }
}
