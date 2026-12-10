package com.diseno.miApp.casosDeUso;

import com.diseno.miApp.Candidato.*;
import com.diseno.miApp.Nacionalidad.Nacionalidad;
import com.diseno.miApp.genero.Genero;
import com.diseno.miApp.tipoDocumento.TipoDocumento;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.lang.reflect.Method;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("CU06 - Importar candidatos (y operaciones base de CandidatoService)")
public class CU06_ImportarCandidatosTest {

    @Mock
    private CandidatoRepository candidatoRepository;
    @Mock
    private PasswordEncoder passwordEncoder;

    private CandidatoService candidatoService;

    @BeforeEach
    void setUp() {
        candidatoService = new CandidatoService(candidatoRepository, passwordEncoder);
    }

    @Test
    @DisplayName("06.1 - Verificar si existe endpoint/método de importación masiva CSV en backend")
    void verificarImplementacionImportacionCsvEnBackend() {
        boolean existeEnController = Arrays.stream(CandidatoController.class.getDeclaredMethods())
                .map(Method::getName)
                .anyMatch(n -> n.toLowerCase().contains("import"));
        boolean existeEnService = Arrays.stream(CandidatoService.class.getDeclaredMethods())
                .map(Method::getName)
                .anyMatch(n -> n.toLowerCase().contains("import"));

        assertTrue(
                existeEnController && existeEnService,
                "CU06 PENDIENTE: Todavía no existe el método/endpoint de importación CSV en CandidatoController / CandidatoService"
        );
    }

    @Test
    @DisplayName("06.Base1 - Crear candidato normaliza datos a MAYÚSCULAS y codifica contraseña")
    void crearCandidatoNormalizaAMayusculas() {
        CandidatoCrearRequest req = new CandidatoCrearRequest();
        req.setNumeroCandidato("1001");
        req.setNombre("ana");
        req.setApellido("gomez");
        req.setTipoDocumento(TipoDocumento.DNI);
        req.setNumeroDocumento("39888777");
        req.setContrasenia("clave123");
        req.setFechaNacimiento(LocalDate.of(1999, 5, 20));
        req.setGenero(Genero.M);
        req.setNacionalidad(Nacionalidad.AR);
        req.setEmail("ana@mail.com");
        req.setEscolaridad("universitario");

        when(candidatoRepository.existeNombreYApellido("ANA", "GOMEZ", null)).thenReturn(false);
        when(passwordEncoder.encode("clave123")).thenReturn("HASH_123");
        when(candidatoRepository.save(any(Candidato.class))).thenAnswer(inv -> {
            Candidato c = inv.getArgument(0);
            c.setId(1L);
            return c;
        });

        CandidatoCrearResponse resp = candidatoService.crearCandidato(req);

        assertEquals(1L, resp.getId());
        assertEquals("ANA", resp.getNombre());
        assertEquals("GOMEZ", resp.getApellido());
        assertEquals("ANA@MAIL.COM", resp.getEmail());
        assertEquals("UNIVERSITARIO", resp.getEscolaridad());
    }

    @Test
    @DisplayName("06.Base2 - Modificar candidato existente actualiza sus campos")
    void modificarCandidatoExistenteActualizaCampos() {
        Candidato existente = new Candidato();
        existente.setId(5L);
        existente.setEstaActivo(true);

        CandidatoModificarRequest req = new CandidatoModificarRequest();
        req.setNumeroCandidato("1005");
        req.setNombre("lucas");
        req.setApellido("diaz");
        req.setTipoDocumento(TipoDocumento.DNI);
        req.setNumeroDocumento("41222333");

        when(candidatoRepository.findById(5L)).thenReturn(Optional.of(existente));
        when(candidatoRepository.existeNombreYApellido("LUCAS", "DIAZ", 5L)).thenReturn(false);
        when(candidatoRepository.save(any(Candidato.class))).thenAnswer(inv -> inv.getArgument(0));

        Candidato actualizado = candidatoService.modificarCandidato(5L, req);

        assertEquals("LUCAS", actualizado.getNombre());
        assertEquals("DIAZ", actualizado.getApellido());
        assertEquals("1005", actualizado.getNumeroCandidato());
    }

    @Test
    @DisplayName("06.3 - Baja lógica de candidato marca estaActivo = false")
    void darBajaCandidatoMarcaInactivo() {
        Candidato existente = new Candidato();
        existente.setId(7L);
        existente.setEstaActivo(true);

        when(candidatoRepository.findById(7L)).thenReturn(Optional.of(existente));

        candidatoService.darBajaCandidato(7L);

        assertFalse(existente.getEstaActivo());
        verify(candidatoRepository).save(existente);
    }

    @Test
    @DisplayName("06.Base3 - Rechaza candidato duplicado por nombre y apellido con 409 CONFLICT")
    void crearCandidatoDuplicadoLanzaConflicto() {
        CandidatoCrearRequest req = new CandidatoCrearRequest();
        req.setNumeroCandidato("1002");
        req.setNombre("ana");
        req.setApellido("gomez");
        req.setContrasenia("clave123");

        when(candidatoRepository.existeNombreYApellido("ANA", "GOMEZ", null)).thenReturn(true);

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> candidatoService.crearCandidato(req)
        );
        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    }

    @Test
    @DisplayName("06.Base4 - Buscar candidatos sin criterios lanza 400 y con criterio invoca Specification")
    @SuppressWarnings("unchecked")
    void buscarCandidatosValidaCriterios() {
        assertThrows(ResponseStatusException.class,
                () -> candidatoService.buscarCandidatos(null, " ", ""));

        when(candidatoRepository.findAll(any(Specification.class))).thenReturn(List.of(new Candidato()));
        List<Candidato> resultado = candidatoService.buscarCandidatos("1001", "ana", null);
        assertEquals(1, resultado.size());
    }
}
