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

import org.mockito.ArgumentCaptor;

import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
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

    private static final String ENCABEZADO =
            "Nro candidato;Apellido;Nombre;Nro documento;Tipo documento;"
                    + "Fecha de nacimiento;Género;Nacionalidad;Email;Escolaridad;Eliminado\n";

    private static byte[] csv(String... filas) {
        return (ENCABEZADO + String.join("\n", filas)).getBytes(StandardCharsets.UTF_8);
    }

    private static Candidato existente(Long id, String numero, boolean activo) {
        Candidato c = new Candidato();
        c.setId(id);
        c.setNumeroCandidato(numero);
        c.setNombre("VIEJO");
        c.setApellido("NOMBRE");
        c.setEstaActivo(activo);
        return c;
    }

    @Test
    @DisplayName("06.1 - El endpoint y el método de importación CSV existen")
    void existeImportacionCsvEnBackend() {
        boolean existeEnController = Arrays.stream(CandidatoController.class.getDeclaredMethods())
                .map(Method::getName)
                .anyMatch(n -> n.toLowerCase().contains("import"));
        boolean existeEnService = Arrays.stream(CandidatoService.class.getDeclaredMethods())
                .map(Method::getName)
                .anyMatch(n -> n.toLowerCase().contains("import"));

        assertTrue(existeEnController && existeEnService);
    }

    @Test
    @DisplayName("06.2 - Importa: crea, actualiza, elimina y omite según el nro de candidato")
    @SuppressWarnings("unchecked")
    void importarCreaActualizaEliminaYOmite() {
        Candidato aActualizar = existente(10L, "C-010", false);
        Candidato aEliminar = existente(11L, "C-011", true);

        when(candidatoRepository.findByNumeroCandidatoIn(anyCollection()))
                .thenReturn(List.of(aActualizar, aEliminar));
        when(candidatoRepository.existeNombreYApellido(anyString(), anyString(), any()))
                .thenReturn(false);
        when(passwordEncoder.encode("30111222")).thenReturn("HASH");

        ImportacionCandidatosResponse resp = candidatoService.importarCandidatos(csv(
                "c-001;perez;juan;30111222;DNI;1990-01-15;H;AR;juan@mail.com;universitario;False",
                "C-010;Gomez;Ana;40111222;PP;1995-03-02;M;Argentina;;;false",
                "C-011;Lopez;Rita;35111222;LE;;;;;;True",
                "C-999;Nadie;Nadie;1;DNI;;;;;;TRUE"
        ));

        assertEquals(new ImportacionCandidatosResponse(1, 1, 1, 1), resp);

        ArgumentCaptor<List<Candidato>> captor = ArgumentCaptor.forClass(List.class);
        verify(candidatoRepository).saveAll(captor.capture());
        List<Candidato> guardados = captor.getValue();
        assertEquals(3, guardados.size());

        Candidato nuevo = guardados.get(0);
        assertEquals("C-001", nuevo.getNumeroCandidato());
        assertEquals("PEREZ", nuevo.getApellido());
        assertEquals(TipoDocumento.DNI, nuevo.getTipoDocumento());
        assertEquals(LocalDate.of(1990, 1, 15), nuevo.getFechaNacimiento());
        assertEquals(Genero.H, nuevo.getGenero());
        assertEquals(Nacionalidad.AR, nuevo.getNacionalidad());
        assertEquals("HASH", nuevo.getContrasenia());
        assertTrue(nuevo.getEstaActivo());

        assertEquals("GOMEZ", aActualizar.getApellido());
        assertEquals(Nacionalidad.AR, aActualizar.getNacionalidad());
        assertTrue(aActualizar.getEstaActivo(), "Un candidato inactivo con Eliminado=False se reactiva");

        assertFalse(aEliminar.getEstaActivo());
    }

    @Test
    @DisplayName("06.3 - Si hay filas inválidas no se importa nada y se informa cada fila")
    void importarConErroresNoGuardaNada() {
        ImportacionCandidatosException ex = assertThrows(ImportacionCandidatosException.class,
                () -> candidatoService.importarCandidatos(csv(
                        "C-001;PEREZ;JUAN;30111222;DNI;1990-01-15;H;AR;;;False",
                        "C-002;;ANA;30111223;XX;15/01/1990;Z;Marte;sin-arroba;;quizas",
                        "C-001;OTRO;APELLIDO;30111224;DNI;;;;;;False",
                        "C-003;solo tres columnas"
                )));

        List<Integer> filasConError = ex.getErrores().stream()
                .map(ImportacionCandidatosException.ErrorFila::fila)
                .distinct()
                .toList();
        assertEquals(List.of(3, 4, 5), filasConError);
        assertTrue(ex.getErrores().stream().anyMatch(e -> e.mensaje().contains("Apellido es obligatorio")));
        assertTrue(ex.getErrores().stream().anyMatch(e -> e.mensaje().contains("Tipo documento")));
        assertTrue(ex.getErrores().stream().anyMatch(e -> e.mensaje().contains("aaaa-mm-dd")));
        assertTrue(ex.getErrores().stream().anyMatch(e -> e.mensaje().contains("ya aparece en la fila 2")));
        verify(candidatoRepository, never()).saveAll(any());
    }

    @Test
    @DisplayName("06.4 - Encabezado incorrecto o archivo vacío se rechazan")
    void importarEncabezadoInvalidoOVacio() {
        assertThrows(ImportacionCandidatosException.class,
                () -> candidatoService.importarCandidatos(
                        "a;b;c\n1;2;3".getBytes(StandardCharsets.UTF_8)));
        assertThrows(ImportacionCandidatosException.class,
                () -> candidatoService.importarCandidatos(new byte[0]));
        assertThrows(ImportacionCandidatosException.class,
                () -> candidatoService.importarCandidatos(ENCABEZADO.getBytes(StandardCharsets.UTF_8)));
        verifyNoInteractions(candidatoRepository);
    }

    @Test
    @DisplayName("06.5 - Rechaza nombre y apellido que ya tiene otro candidato")
    void importarNombreDuplicadoEnBaseLanzaError() {
        when(candidatoRepository.findByNumeroCandidatoIn(anyCollection())).thenReturn(List.of());
        when(candidatoRepository.existeNombreYApellido("JUAN", "PEREZ", null)).thenReturn(true);

        ImportacionCandidatosException ex = assertThrows(ImportacionCandidatosException.class,
                () -> candidatoService.importarCandidatos(csv(
                        "C-001;PEREZ;JUAN;30111222;DNI;;;;;;False")));

        assertEquals(2, ex.getErrores().get(0).fila());
        verify(candidatoRepository, never()).saveAll(any());
    }

    @Test
    @DisplayName("06.6 - Acepta BOM, comillas, CRLF y archivos de Excel en Windows-1252")
    void importarToleraFormatosComunes() {
        when(candidatoRepository.findByNumeroCandidatoIn(anyCollection())).thenReturn(List.of());
        when(candidatoRepository.existeNombreYApellido(anyString(), anyString(), any())).thenReturn(false);

        String contenido = ENCABEZADO.replace("\n", "\r\n")
                + "C-001;\"MUÑOZ; JR\";JOSÉ;30111222;dni;2000-12-31;m;españa;;\"SECUNDARIO \"\"COMPLETO\"\"\";False\r\n\r\n";
        byte[] utf8ConBom = ("﻿" + contenido).getBytes(StandardCharsets.UTF_8);
        byte[] windows1252 = contenido.getBytes(java.nio.charset.Charset.forName("windows-1252"));

        assertEquals(new ImportacionCandidatosResponse(1, 0, 0, 0), candidatoService.importarCandidatos(utf8ConBom));
        assertEquals(new ImportacionCandidatosResponse(1, 0, 0, 0), candidatoService.importarCandidatos(windows1252));

        List<CandidatoCsvParser.FilaCandidatoCsv> filas = CandidatoCsvParser.leer(windows1252);
        CandidatoCsvParser.FilaCandidatoCsv fila = filas.get(0);
        assertEquals("MUÑOZ; JR", fila.apellido());
        assertEquals("JOSÉ", fila.nombre());
        assertEquals(Nacionalidad.ES, fila.nacionalidad());
        assertEquals("SECUNDARIO \"COMPLETO\"", fila.escolaridad());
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
    @DisplayName("06.Base5 - Baja lógica de candidato marca estaActivo = false")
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
