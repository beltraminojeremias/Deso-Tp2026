package com.diseno.miApp.casosDeUso;

import com.diseno.miApp.CaracteristicasPuesto.CaracteristicasPuesto;
import com.diseno.miApp.CaracteristicasPuesto.CaracteristicasPuestoRepository;
import com.diseno.miApp.Competencia.Competencia;
import com.diseno.miApp.Competencia.CompetenciaService;
import com.diseno.miApp.Empresa.Empresa;
import com.diseno.miApp.Empresa.EmpresaService;
import com.diseno.miApp.Puesto.*;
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
@DisplayName("CU09 - Dar de alta Puesto o función (y CU08 Gestionar Puestos)")
public class CU09_DarAltaPuestoTest {

    @Mock
    private PuestoRepository puestoRepository;
    @Mock
    private CaracteristicasPuestoRepository caracteristicasRepository;
    @Mock
    private EmpresaService empresaService;
    @Mock
    private CompetenciaService competenciaService;

    private PuestoService puestoService;
    private GestionPuestoService gestionPuestoService;

    @BeforeEach
    void setUp() {
        puestoService = new PuestoService(puestoRepository, caracteristicasRepository);
        gestionPuestoService = new GestionPuestoService(puestoService, empresaService, competenciaService);
    }

    @Test
    @DisplayName("09.1 / 09.7 - Alta de puesto con todos los datos normaliza literales a MAYÚSCULAS y guarda características")
    void crearPuestoValidoGuardaEnMayusculasYConCaracteristicas() {
        Empresa empresa = new Empresa(1L, "ACME");
        Competencia comp = new Competencia();
        comp.setId(10L);
        comp.setNombre("LIDERAZGO");

        CaracteristicasPuesto car = new CaracteristicasPuesto();
        car.setCompetencia(comp);
        car.setPonderacion(8);

        PuestoCrearRequest req = new PuestoCrearRequest(
                "p-01",
                "desarrollador java",
                "backend spring boot",
                empresa,
                List.of(car)
        );

        when(empresaService.buscarPorId(1L)).thenReturn(empresa);
        when(competenciaService.buscarPorId(10L)).thenReturn(comp);
        when(puestoRepository.save(any(Puesto.class))).thenAnswer(inv -> {
            Puesto p = inv.getArgument(0);
            p.setId(100L);
            return p;
        });

        Puesto creado = gestionPuestoService.crear(req);

        assertEquals(100L, creado.getId());
        assertEquals("P-01", creado.getCodigo());
        assertEquals("DESARROLLADOR JAVA", creado.getNombre());
        assertEquals("BACKEND SPRING BOOT", creado.getDescripcion());
        assertTrue(creado.getEstaActiva());
        verify(caracteristicasRepository, times(1)).save(any(CaracteristicasPuesto.class));
    }

    @Test
    @DisplayName("09.3 - Omisión de empresa o de código/nombre lanza 400 BAD_REQUEST")
    void crearPuestoSinDatosObligatoriosLanzaError() {
        PuestoCrearRequest sinEmpresa = new PuestoCrearRequest("P1", "Dev", "Desc", null, List.of());
        assertThrows(ResponseStatusException.class, () -> gestionPuestoService.crear(sinEmpresa));

        Empresa empresa = new Empresa(1L, "ACME");
        PuestoCrearRequest sinCodigo = new PuestoCrearRequest("  ", "Dev", "Desc", empresa, List.of());
        when(empresaService.buscarPorId(1L)).thenReturn(empresa);
        assertThrows(ResponseStatusException.class, () -> gestionPuestoService.crear(sinCodigo));
    }

    @Test
    @DisplayName("09.6 - Ponderación fuera del rango 0..10 (-1 u 11) se rechaza con 400 BAD_REQUEST")
    void crearPuestoPonderacionFueraDeRangoSeRechaza() {
        Empresa empresa = new Empresa(1L, "ACME");
        Competencia comp = new Competencia();
        comp.setId(10L);

        CaracteristicasPuesto carNegativa = new CaracteristicasPuesto();
        carNegativa.setCompetencia(comp);
        carNegativa.setPonderacion(-1);

        CaracteristicasPuesto carMayorADiez = new CaracteristicasPuesto();
        carMayorADiez.setCompetencia(comp);
        carMayorADiez.setPonderacion(11);

        when(empresaService.buscarPorId(1L)).thenReturn(empresa);

        ResponseStatusException ex1 = assertThrows(ResponseStatusException.class, () ->
                gestionPuestoService.crear(new PuestoCrearRequest("P1", "Dev", null, empresa, List.of(carNegativa))));
        assertEquals(HttpStatus.BAD_REQUEST, ex1.getStatusCode());

        ResponseStatusException ex2 = assertThrows(ResponseStatusException.class, () ->
                gestionPuestoService.crear(new PuestoCrearRequest("P2", "Dev2", null, empresa, List.of(carMayorADiez))));
        assertEquals(HttpStatus.BAD_REQUEST, ex2.getStatusCode());
    }

    @Test
    @DisplayName("09.8 - Búsqueda en CU08 aplica criterio 'contiene' (%TEXTO%) y exige al menos un filtro")
    void buscarPuestosConteniendoValidaYFiltra() {
        assertThrows(ResponseStatusException.class,
                () -> puestoService.buscarPuestosConteniendo(new PuestoRequest("", " ", null)));

        Puesto p = new Puesto(1L, "P-01", "DESC", "DESARROLLADOR", true, new Empresa(1L, "ACME"));
        when(puestoRepository.buscarPuestoPorCodigoNombreYEmpresaConteniendo(null, "%DESA%", null))
                .thenReturn(List.of(p));

        List<Puesto> hallados = puestoService.buscarPuestosConteniendo(new PuestoRequest(null, "desa", null));
        assertEquals(1, hallados.size());
        assertEquals("DESARROLLADOR", hallados.getFirst().getNombre());
    }

    @Test
    @DisplayName("09.Extra - Modificar puesto reemplaza características y actualiza nombre en MAYÚSCULAS")
    void modificarPuestoActualizaDatosYCaracteristicas() {
        Empresa empresa = new Empresa(1L, "ACME");
        Puesto existente = new Puesto(50L, "P-50", "DESC", "ANTERIOR", true, empresa);
        Competencia comp = new Competencia();
        comp.setId(10L);

        CaracteristicasPuesto nuevaCar = new CaracteristicasPuesto();
        nuevaCar.setCompetencia(comp);
        nuevaCar.setPonderacion(7);

        PuestoModificarRequest mod = new PuestoModificarRequest();
        mod.setNombre("arquitecto cloud");
        mod.setCaracteristicasPuesto(List.of(nuevaCar));

        when(competenciaService.buscarPorId(10L)).thenReturn(comp);
        when(puestoRepository.findById(50L)).thenReturn(Optional.of(existente));
        when(puestoRepository.save(any(Puesto.class))).thenAnswer(inv -> inv.getArgument(0));

        Puesto resultado = gestionPuestoService.modificar(50L, mod);

        assertEquals("ARQUITECTO CLOUD", resultado.getNombre());
        verify(caracteristicasRepository).eliminarPorPuestoId(50L);
        verify(caracteristicasRepository).save(any(CaracteristicasPuesto.class));
    }
}
