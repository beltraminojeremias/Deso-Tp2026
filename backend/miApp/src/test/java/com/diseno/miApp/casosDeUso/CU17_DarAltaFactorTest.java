package com.diseno.miApp.casosDeUso;

import com.diseno.miApp.Competencia.Competencia;
import com.diseno.miApp.Competencia.CompetenciaService;
import com.diseno.miApp.Competencia.FactorModificarRequest;
import com.diseno.miApp.Factor.*;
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
@DisplayName("CU17 - Dar de alta Factor (y CU16/CU18 Gestión de Factores)")
public class CU17_DarAltaFactorTest {

    @Mock
    private FactorRepository factorRepository;
    @Mock
    private CompetenciaService competenciaService;

    private FactorService factorService;
    private GestionFactorService gestionFactorService;

    @BeforeEach
    void setUp() {
        factorService = new FactorService(factorRepository);
        gestionFactorService = new GestionFactorService(factorService, competenciaService);
    }

    @Test
    @DisplayName("17.1 - Alta de factor con código, nombre, descripción, competencia y nroOrden guarda en MAYÚSCULAS")
    void crearFactorValidoNormalizaAMayusculas() {
        Competencia comp = new Competencia();
        comp.setId(3L);
        comp.setNombre("LEALTAD");

        FactorCrearRequest req = new FactorCrearRequest();
        req.setCodigo("f-01");
        req.setNombre("credibilidad");
        req.setDescripcion("cumple su palabra");
        req.setCompetencia_id(3L);
        req.setNroOrden(1);

        when(competenciaService.buscarPorId(3L)).thenReturn(comp);
        when(factorRepository.save(any(Factor.class))).thenAnswer(inv -> {
            Factor f = inv.getArgument(0);
            f.setId(20L);
            return f;
        });

        FactorResponse creado = gestionFactorService.crearFactor(req);

        assertEquals(20L, creado.id());
        assertEquals("F-01", creado.codigo());
        assertEquals("CREDIBILIDAD", creado.nombre());
        assertEquals("CUMPLE SU PALABRA", creado.descripcion());
        assertEquals(1, creado.nroOrden());
        assertEquals(3L, creado.competenciaId());
        assertTrue(creado.estaActivo());
    }

    @Test
    @DisplayName("17.2 - Campos vacíos (sin código, sin nombre o sin competencia) lanzan 400 BAD_REQUEST")
    void crearFactorCamposVaciosLanzaError() {
        assertThrows(ResponseStatusException.class, () -> gestionFactorService.crearFactor(null));

        FactorCrearRequest sinComp = new FactorCrearRequest();
        sinComp.setCodigo("F1");
        sinComp.setNombre("Factor");
        assertThrows(ResponseStatusException.class, () -> gestionFactorService.crearFactor(sinComp));

        Competencia comp = new Competencia();
        comp.setId(1L);
        when(competenciaService.buscarPorId(1L)).thenReturn(comp);

        FactorCrearRequest sinNombre = new FactorCrearRequest();
        sinNombre.setCodigo("F1");
        sinNombre.setNombre("   ");
        sinNombre.setCompetencia_id(1L);
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> gestionFactorService.crearFactor(sinNombre));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    @DisplayName("17.5 - Precondición: si la competencia no existe en el sistema lanza 404 NOT_FOUND")
    void crearFactorConCompetenciaInexistenteLanza404() {
        FactorCrearRequest req = new FactorCrearRequest();
        req.setCodigo("F1");
        req.setNombre("Factor");
        req.setCompetencia_id(999L);

        when(competenciaService.buscarPorId(999L))
                .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Competencia no encontrada"));

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> gestionFactorService.crearFactor(req)
        );
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    @DisplayName("17.Extra - Buscar factores con 'contiene' y modificar factor")
    void buscarYModificarFactor() {
        assertThrows(ResponseStatusException.class,
                () -> factorService.buscarConteniendo(new FactorBuscarRequest(null, "", " ", null)));

        Factor f = new Factor();
        f.setId(10L);
        f.setCodigo("F10");
        f.setNombre("COMPROMISO");
        f.setEstaActivo(true);

        when(factorRepository.buscarConteniendo(null, null, null, "%COMP%")).thenReturn(List.of(f));
        List<Factor> encontrados = factorService.buscarConteniendo(
                new FactorBuscarRequest(null, null, null, "comp"));
        assertEquals(1, encontrados.size());

        when(factorRepository.findById(10L)).thenReturn(Optional.of(f));
        when(factorRepository.save(any(Factor.class))).thenAnswer(inv -> inv.getArgument(0));

        FactorModificarRequest mod = new FactorModificarRequest();
        mod.setNombre("compromiso total");
        mod.setNroOrden(2);

        FactorResponse modResp = gestionFactorService.modificarFactor(10L, mod);
        assertEquals("COMPROMISO TOTAL", modResp.nombre());
        assertEquals(2, modResp.nroOrden());
    }
}
