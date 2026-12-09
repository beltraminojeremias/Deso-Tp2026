package com.diseno.miApp.casosDeUso;

import com.diseno.miApp.CaracteristicasPuesto.CaracteristicasPuestoRepository;
import com.diseno.miApp.Competencia.Competencia;
import com.diseno.miApp.Competencia.CompetenciaRepository;
import com.diseno.miApp.Consultor.Consultor;
import com.diseno.miApp.Cuestionario.CuestionarioRepository;
import com.diseno.miApp.Factor.Factor;
import com.diseno.miApp.Factor.FactorRepository;
import com.diseno.miApp.Pregunta.Pregunta;
import com.diseno.miApp.Pregunta.PreguntaRepository;
import com.diseno.miApp.Puesto.Puesto;
import com.diseno.miApp.Puesto.PuestoRepository;
import com.diseno.miApp.RegistroAuditoria.*;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("CU23 - Dar de baja una Pregunta (y auditoría de bajas lógicas CU11/15/19)")
public class CU23_DarBajaPreguntaTest {

    @Mock
    private PuestoRepository puestoRepository;
    @Mock
    private CuestionarioRepository cuestionarioRepository;
    @Mock
    private CompetenciaRepository competenciaRepository;
    @Mock
    private CaracteristicasPuestoRepository caracteristicasRepository;
    @Mock
    private FactorRepository factorRepository;
    @Mock
    private PreguntaRepository preguntaRepository;
    @Mock
    private RegistroAuditoriaService auditoriaService;
    @Mock
    private ApplicationEventPublisher eventPublisher;
    @Mock
    private HttpSession session;

    private GestionBajasService gestionBajasService;
    private Consultor consultor;

    @BeforeEach
    void setUp() {
        gestionBajasService = new GestionBajasService(
                puestoRepository,
                cuestionarioRepository,
                competenciaRepository,
                caracteristicasRepository,
                factorRepository,
                preguntaRepository,
                auditoriaService,
                eventPublisher
        );
        consultor = new Consultor("MARTIN");
    }

    @Test
    @DisplayName("23.2 / 23.4 - Eliminar pregunta aplica baja lógica (estaActivo=false) y publica evento de auditoría")
    void darBajaPreguntaMarcaInactivaYPublicaAuditoria() {
        Pregunta p = new Pregunta();
        p.setId(25L);
        p.setName("PREGUNTA WBS");
        p.setEstaActivo(true);

        when(auditoriaService.consultorDeSesion(session)).thenReturn(consultor);
        when(preguntaRepository.findById(25L)).thenReturn(Optional.of(p));

        gestionBajasService.darBajaPregunta(25L, session);

        assertFalse(p.getEstaActivo());
        verify(preguntaRepository).save(p);

        ArgumentCaptor<BajaLogicaRealizada> captor = ArgumentCaptor.forClass(BajaLogicaRealizada.class);
        verify(eventPublisher).publishEvent(captor.capture());
        assertEquals(TipoEntidadAuditoria.PREGUNTA, captor.getValue().tipoEntidad());
        assertEquals(25L, captor.getValue().idEntidad());
        assertEquals("MARTIN", captor.getValue().consultor().getNombre());
    }

    @Test
    @DisplayName("23.Extra1 - Dar de baja pregunta ya inactiva lanza 409 CONFLICT")
    void darBajaPreguntaYaInactivaLanzaConflicto() {
        Pregunta p = new Pregunta();
        p.setId(25L);
        p.setEstaActivo(false);

        when(auditoriaService.consultorDeSesion(session)).thenReturn(consultor);
        when(preguntaRepository.findById(25L)).thenReturn(Optional.of(p));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> gestionBajasService.darBajaPregunta(25L, session));
        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    }

    @Test
    @DisplayName("23.Extra2 - Dar de baja factor elimina en cascada sus preguntas activas y audita cada una")
    void darBajaFactorEliminaSusPreguntasYAuditaTodas() {
        Factor factor = new Factor();
        factor.setId(8L);
        factor.setNombre("ALCANCE");
        factor.setEstaActivo(true);

        Pregunta p1 = new Pregunta();
        p1.setId(101L);
        p1.setName("P1");
        p1.setEstaActivo(true);

        Pregunta p2 = new Pregunta();
        p2.setId(102L);
        p2.setName("P2");
        p2.setEstaActivo(true);

        when(auditoriaService.consultorDeSesion(session)).thenReturn(consultor);
        when(factorRepository.findById(8L)).thenReturn(Optional.of(factor));
        when(preguntaRepository.findByFactor_IdAndEstaActivoTrue(8L)).thenReturn(List.of(p1, p2));

        gestionBajasService.darBajaFactor(8L, session);

        assertFalse(factor.isEstaActvivo());
        assertFalse(p1.getEstaActivo());
        assertFalse(p2.getEstaActivo());
        verify(eventPublisher, times(3)).publishEvent(any(BajaLogicaRealizada.class));
    }

    @Test
    @DisplayName("23.Extra3 - Impide dar de baja puesto con cuestionarios o competencia con factores (409 CONFLICT)")
    void bloqueaBajaDePuestoOCompetenciaEnUso() {
        when(auditoriaService.consultorDeSesion(session)).thenReturn(consultor);

        Puesto puesto = new Puesto();
        puesto.setId(1L);
        puesto.setEstaActiva(true);
        when(puestoRepository.findById(1L)).thenReturn(Optional.of(puesto));
        when(cuestionarioRepository.existsByPuesto_Id(1L)).thenReturn(true);

        assertEquals(HttpStatus.CONFLICT,
                assertThrows(ResponseStatusException.class,
                        () -> gestionBajasService.darBajaPuesto(1L, session)).getStatusCode());

        Competencia comp = new Competencia();
        comp.setId(2L);
        comp.setEstaActivo(true);
        when(competenciaRepository.findById(2L)).thenReturn(Optional.of(comp));
        when(factorRepository.existsByCompetencia_Id(2L)).thenReturn(true);

        assertEquals(HttpStatus.CONFLICT,
                assertThrows(ResponseStatusException.class,
                        () -> gestionBajasService.darBajaCompetencia(2L, session)).getStatusCode());
    }
}
