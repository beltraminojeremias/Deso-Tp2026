package com.diseno.miApp.casosDeUso;

import com.diseno.miApp.Candidato.Candidato;
import com.diseno.miApp.Candidato.CandidatoRepository;
import com.diseno.miApp.Consultor.Consultor;
import com.diseno.miApp.Consultor.ConsultorRepository;
import com.diseno.miApp.Consultor.ConsultorService;
import com.diseno.miApp.Consultor.ConsultorSesionResponse;
import com.diseno.miApp.JWT.JwtService;
import com.diseno.miApp.autenticador.AutenticarCandidatoRequest;
import com.diseno.miApp.autenticador.AutenticarResponse;
import com.diseno.miApp.autenticador.AutenticarService;
import com.diseno.miApp.tipoDocumento.TipoDocumento;
import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("CU01 - Autenticar usuario")
public class CU01_AutenticarUsuarioTest {

    private static final String SECRET_32_BYTES = "clave-secreta-de-prueba-con-32-bytes-exactos!";

    @Mock
    private CandidatoRepository candidatoRepository;
    @Mock
    private ConsultorRepository consultorRepository;
    @Mock
    private PasswordEncoder passwordEncoder;

    private JwtService jwtService;
    private AutenticarService autenticarService;
    private ConsultorService consultorService;

    @BeforeEach
    void setUp() {
        jwtService = new JwtService(SECRET_32_BYTES);
        autenticarService = new AutenticarService(candidatoRepository, jwtService, passwordEncoder);
        consultorService = new ConsultorService(consultorRepository);
    }

    @Test
    @DisplayName("01.2 / 01.4 - Consultor escrito en minúsculas se normaliza a MAYÚSCULAS e inicia sesión")
    void consultorEnMinusculasSeNormalizaAMayusculas() {
        when(consultorRepository.findByNombre("MARTIN")).thenReturn(Optional.empty());
        when(consultorRepository.save(any(Consultor.class))).thenAnswer(inv -> {
            Consultor c = inv.getArgument(0);
            ReflectionTestUtils.setField(c, "id", 10L);
            return c;
        });

        ConsultorSesionResponse sesion = consultorService.obtenerOCrear("  martin  ");

        assertEquals(10L, sesion.idConsultor());
        assertEquals("MARTIN", sesion.nombreConsultor());
        verify(consultorRepository).save(any(Consultor.class));
    }

    @Test
    @DisplayName("01.3 - Consultor sin nombre lanza error 400")
    void consultorVacioLanzaError() {
        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> consultorService.obtenerOCrear("   ")
        );
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    @DisplayName("01.7 - Candidato activo con documento y clave válidos recibe JWT con perfil CANDIDATO")
    void autenticarCandidatoValidoDevuelveTokenJwt() {
        Candidato candidato = new Candidato();
        candidato.setId(42L);
        candidato.setNombre("JUAN");
        candidato.setApellido("PEREZ");
        candidato.setTipoDocumento(TipoDocumento.DNI);
        candidato.setNumeroDocumento("40123456");
        candidato.setContrasenia("$2a$10$hash");
        candidato.setEstaActivo(true);

        when(candidatoRepository.findFirstByTipoDocumentoAndNumeroDocumentoAndEstaActivoTrue(
                TipoDocumento.DNI, "40123456"))
                .thenReturn(Optional.of(candidato));
        when(passwordEncoder.matches("AB12CD34", "$2a$10$hash")).thenReturn(true);

        AutenticarResponse resp = autenticarService.autenticarCandidato(
                new AutenticarCandidatoRequest(TipoDocumento.DNI, " 40123456 ", "AB12CD34")
        );

        assertNotNull(resp.token());
        assertEquals(42L, resp.idCandidato());
        assertEquals("JUAN PEREZ", resp.nombreCandidato());

        Claims claims = jwtService.validarToken(resp.token());
        assertEquals("42", claims.getSubject());
        assertEquals("CANDIDATO", claims.get("perfil"));
    }

    @Test
    @DisplayName("01.8 - Candidato inexistente o con clave incorrecta recibe 401 UNAUTHORIZED")
    void autenticarCandidatoClaveIncorrectaRechazaCon401() {
        Candidato candidato = new Candidato();
        candidato.setId(42L);
        candidato.setContrasenia("$2a$10$hash");

        when(candidatoRepository.findFirstByTipoDocumentoAndNumeroDocumentoAndEstaActivoTrue(
                TipoDocumento.DNI, "40123456"))
                .thenReturn(Optional.of(candidato));
        when(passwordEncoder.matches("CLAVE_MAL", "$2a$10$hash")).thenReturn(false);

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> autenticarService.autenticarCandidato(
                        new AutenticarCandidatoRequest(TipoDocumento.DNI, "40123456", "CLAVE_MAL"))
        );
        assertEquals(HttpStatus.UNAUTHORIZED, ex.getStatusCode());
    }

    @Test
    @DisplayName("01.8b - Candidato con campos vacíos recibe 400 BAD_REQUEST")
    void autenticarCandidatoCamposVaciosRechazaCon400() {
        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> autenticarService.autenticarCandidato(
                        new AutenticarCandidatoRequest(TipoDocumento.DNI, "", ""))
        );
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    @DisplayName("01.9 - JwtService rechaza secreto menor a 32 bytes")
    void jwtSecretCortoLanzaExcepcion() {
        assertThrows(IllegalArgumentException.class, () -> new JwtService("secreto-corto"));
    }
}
