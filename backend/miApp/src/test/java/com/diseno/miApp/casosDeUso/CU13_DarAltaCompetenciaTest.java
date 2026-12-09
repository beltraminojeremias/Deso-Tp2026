package com.diseno.miApp.casosDeUso;

import com.diseno.miApp.Competencia.*;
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
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("CU13 - Dar de alta Competencia (y CU12/CU14 Gestión de Competencias)")
public class CU13_DarAltaCompetenciaTest {

    @Mock
    private CompetenciaRepository competenciaRepository;

    private CompetenciaService competenciaService;

    @BeforeEach
    void setUp() {
        competenciaService = new CompetenciaService(competenciaRepository);
    }

    @Test
    @DisplayName("13.1 / 13.4 - Alta de competencia con código, nombre y descripción guarda en MAYÚSCULAS y activa")
    void crearCompetenciaNormalizaAMayusculas() {
        CompetenciaCrearRequest req = new CompetenciaCrearRequest();
        req.setCodigo("comp-01");
        req.setNombre("trabajo en equipo");
        req.setDescripcion("colaboracion activa");

        when(competenciaRepository.save(any(Competencia.class))).thenAnswer(inv -> {
            Competencia c = inv.getArgument(0);
            c.setId(1L);
            return c;
        });

        Competencia creada = competenciaService.crearCompetencia(req);

        assertEquals(1L, creada.getId());
        assertEquals("COMP-01", creada.getCodigo());
        assertEquals("TRABAJO EN EQUIPO", creada.getNombre());
        assertEquals("COLABORACION ACTIVA", creada.getDescripcion());
        assertTrue(creada.getEstaActivo());
    }

    @Test
    @DisplayName("13.2 - Campos obligatorios vacíos (código o nombre) lanzan 400 BAD_REQUEST")
    void crearCompetenciaCamposVaciosLanzaError() {
        assertThrows(ResponseStatusException.class, () -> competenciaService.crearCompetencia(null));

        CompetenciaCrearRequest sinCodigo = new CompetenciaCrearRequest();
        sinCodigo.setCodigo(" ");
        sinCodigo.setNombre("Lealtad");
        ResponseStatusException ex1 = assertThrows(ResponseStatusException.class,
                () -> competenciaService.crearCompetencia(sinCodigo));
        assertEquals(HttpStatus.BAD_REQUEST, ex1.getStatusCode());

        CompetenciaCrearRequest sinNombre = new CompetenciaCrearRequest();
        sinNombre.setCodigo("C1");
        sinNombre.setNombre("");
        ResponseStatusException ex2 = assertThrows(ResponseStatusException.class,
                () -> competenciaService.crearCompetencia(sinNombre));
        assertEquals(HttpStatus.BAD_REQUEST, ex2.getStatusCode());
    }

    @Test
    @DisplayName("13.Extra - Buscar competencias aplica patrón 'contiene' y permite búsqueda vacía para traer todas")
    void buscarCompetenciasConteniendo() {
        Competencia c = new Competencia();
        c.setId(1L);
        c.setCodigo("C1");
        c.setNombre("LEALTAD");

        when(competenciaRepository.buscarConteniendo(null, "%LEAL%")).thenReturn(List.of(c));
        List<Competencia> filtradas = competenciaService.buscarConteniendo(new CompetenciaBuscarRequest("", "leal"));
        assertEquals(1, filtradas.size());

        when(competenciaRepository.buscarConteniendo(null, null)).thenReturn(List.of(c));
        List<Competencia> todas = competenciaService.buscarConteniendo(new CompetenciaBuscarRequest(null, null));
        assertEquals(1, todas.size());
    }

    @Test
    @DisplayName("13.Extra2 - Modificar y reactivar competencia valida campos y normaliza a MAYÚSCULAS")
    void modificarYReactivarCompetencia() {
        Competencia existente = new Competencia();
        existente.setId(5L);
        existente.setCodigo("C5");
        existente.setNombre("VIEJO");
        existente.setEstaActivo(false);

        when(competenciaRepository.findById(5L)).thenReturn(Optional.of(existente));
        when(competenciaRepository.save(any(Competencia.class))).thenAnswer(inv -> inv.getArgument(0));

        CompetenciaModificarRequest mod = new CompetenciaModificarRequest();
        mod.setNombre("nuevo nombre");
        mod.setDescripcion("nueva desc");

        Competencia modificada = competenciaService.modificarCompetencia(5L, mod);
        assertEquals("NUEVO NOMBRE", modificada.getNombre());
        assertEquals("NUEVA DESC", modificada.getDescripcion());

        Competencia reactivada = competenciaService.reactivarCompetencia(5L);
        assertTrue(reactivada.getEstaActivo());
    }
}
