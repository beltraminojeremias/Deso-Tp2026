package com.diseno.miApp.Consultor;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import static com.diseno.miApp.helpers.ManejoErroresHelper.errorNoEncontrado;
import static com.diseno.miApp.helpers.ManejoErroresHelper.errorSolicitud;
import static com.diseno.miApp.helpers.ValidacionesHelper.normalizarMayusculasObligatorio;

@Service
public class ConsultorService {

    private static final String CREDENCIALES_INVALIDAS =
            "El usuario o la contraseña no son válidos";

    private final ConsultorRepository repository;
    private final PasswordEncoder passwordEncoder;

    public ConsultorService(
            ConsultorRepository repository,
            PasswordEncoder passwordEncoder) {
        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public ConsultorSesionResponse autenticar(
            String usuarioIngresado,
            String contrasenia) {
        if (contrasenia == null || contrasenia.isBlank()) {
            throw errorSolicitud("Ingresá tu contraseña");
        }
        // El identificador se compara SIEMPRE en mayúsculas (CU01).
        String usuario = normalizarMayusculasObligatorio(
                usuarioIngresado,
                "Ingresá tu usuario",
                15
        );

        // Mismo mensaje para usuario inexistente y contraseña incorrecta (CU01 5.A).
        Consultor consultor = repository.findByUsuario(usuario)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        CREDENCIALES_INVALIDAS));

        if (consultor.getContrasenia() == null
                || !passwordEncoder.matches(
                        contrasenia, consultor.getContrasenia())) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    CREDENCIALES_INVALIDAS);
        }

        return respuesta(consultor);
    }

    @Transactional(readOnly = true)
    public ConsultorSesionResponse buscarParaSesion(Long idConsultor) {
        Consultor consultor = repository.findById(idConsultor)
                .orElseThrow(() -> errorNoEncontrado(
                        "No se encontró el consultor de la sesión"
                ));
        return respuesta(consultor);
    }

    private ConsultorSesionResponse respuesta(Consultor consultor) {
        return new ConsultorSesionResponse(
                consultor.getId(),
                consultor.getNombre()
        );
    }
public ConsultorRepository getRepository() {
        return repository;
    }
    public ConsultorSesionResponse getSesion(String nombre) {
      String mayusculas = normalizarMayusculas(nombre);
        Consultor consultor = repository.findByNombre(mayusculas)
                .orElseGet(() -> {
                    Consultor nuevoConsultor = new Consultor(mayusculas);
                    return repository.save(nuevoConsultor);
                });

        return respuesta(consultor);
    }
    String normalizarMayusculas(String nombre) {
        if (nombre == null || nombre.isBlank()) {
            throw errorSolicitud("Ingresá tu usuario");
        }
        String nombreNormalizado = nombre.trim().toUpperCase();
        if (nombreNormalizado.length() > 15) {
            throw errorSolicitud("El usuario no puede superar los 15 caracteres");
        }
        return nombreNormalizado;
    }
}
