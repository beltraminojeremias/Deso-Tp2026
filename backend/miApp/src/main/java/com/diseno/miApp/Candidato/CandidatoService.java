package com.diseno.miApp.Candidato;

import org.springframework.stereotype.Service;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.crypto.password.PasswordEncoder;
import jakarta.persistence.criteria.Predicate;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

import static com.diseno.miApp.helpers.ManejoErroresHelper.errorNoEncontrado;
import static com.diseno.miApp.helpers.ManejoErroresHelper.errorConflicto;
import static com.diseno.miApp.helpers.ManejoErroresHelper.errorSolicitud;
import static com.diseno.miApp.helpers.ValidacionesHelper.normalizarMayusculasObligatorio;
import static com.diseno.miApp.helpers.ValidacionesHelper.normalizarMayusculasOpcional;
import static com.diseno.miApp.helpers.ValidacionesHelper.validarIdPositivo;

@Service
public class CandidatoService {

    private final CandidatoRepository candidatoRepository;
    private final PasswordEncoder passwordEncoder;

    public CandidatoService(
            CandidatoRepository candidatoRepository,
            PasswordEncoder passwordEncoder) {
        this.candidatoRepository = candidatoRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public CandidatoCrearResponse crearCandidato(CandidatoCrearRequest request) {
        if (request == null || request.getNumeroCandidato() == null
                || request.getNumeroCandidato().isBlank()) {
            throw errorSolicitud("El número de candidato es obligatorio");
        }
        if (request.getContrasenia() == null
                || request.getContrasenia().isBlank()) {
            throw errorSolicitud("La contraseña provisoria es obligatoria");
        }

        Candidato candidato = new Candidato();
      //Validaciones
        candidato.setNumeroCandidato(normalizarMayusculasObligatorio(
                request.getNumeroCandidato(),
                "El número de candidato es obligatorio",
                50
        ));
        String nombre = normalizarMayusculasObligatorio(
                request.getNombre(), "El nombre es obligatorio");
        String apellido = normalizarMayusculasObligatorio(
                request.getApellido(), "El apellido es obligatorio");
        validarNombreYApellidoUnicos(nombre, apellido, null);
        candidato.setNombre(nombre);
        candidato.setApellido(apellido);
        candidato.setTipoDocumento(request.getTipoDocumento());
        candidato.setNumeroDocumento(request.getNumeroDocumento());
        candidato.setContrasenia(passwordEncoder.encode(request.getContrasenia()));
        candidato.setFechaNacimiento(request.getFechaNacimiento());
        candidato.setGenero(request.getGenero());
        candidato.setNacionalidad(request.getNacionalidad());
        candidato.setEmail(normalizarMayusculasOpcional(request.getEmail()));
        candidato.setEscolaridad(normalizarMayusculasOpcional(request.getEscolaridad()));
        candidato.setEstaActivo(true);
        candidato.setCreatedAt(LocalDateTime.now());

        Candidato candidatoGuardado = candidatoRepository.save(candidato);

        CandidatoCrearResponse response = new CandidatoCrearResponse(
                candidatoGuardado.getId(),
                candidatoGuardado.getNumeroCandidato(),
                candidatoGuardado.getNombre(),
                candidatoGuardado.getApellido(),
                candidatoGuardado.getFechaNacimiento(),
                candidatoGuardado.getTipoDocumento(),
                candidatoGuardado.getGenero(),
                candidatoGuardado.getNacionalidad(),
                candidatoGuardado.getEmail(),
                candidatoGuardado.getEscolaridad()
        );
        response.setNumeroDocumento(candidatoGuardado.getNumeroDocumento());
        return response;
    }
    public List<Candidato> buscarCandidatos(
            String numeroCandidato,
            String nombre,
            String apellido) {
        if ((numeroCandidato == null || numeroCandidato.isBlank()) &&
                (nombre == null || nombre.isBlank()) &&
                (apellido == null || apellido.isBlank())) {

            throw errorSolicitud(
                    "Debe ingresar al menos un criterio de búsqueda"
            );
        }

        String nombreBusqueda = normalizarMayusculasOpcional(nombre);
        String apellidoBusqueda = normalizarMayusculasOpcional(apellido);
        String numeroCandidatoBusqueda = normalizarMayusculasOpcional(numeroCandidato);

        Specification<Candidato> criterios = (root, query, cb) -> {
            List<Predicate> filtros = new ArrayList<>();

            if (numeroCandidatoBusqueda != null) {
                filtros.add(cb.equal(
                        root.<String>get("numeroCandidato"),
                        numeroCandidatoBusqueda
                ));
            }

            if (nombreBusqueda != null) {
                filtros.add(cb.like(
                        root.<String>get("nombre"),
                        "%" + nombreBusqueda + "%"
                ));
            }

            if (apellidoBusqueda != null) {
                filtros.add(cb.like(
                        root.<String>get("apellido"),
                        "%" + apellidoBusqueda + "%"
                ));
            }

            return cb.and(filtros.toArray(new Predicate[0]));
        };

        return candidatoRepository.findAll(criterios);
    }

    public Candidato modificarCandidato(
            Long id,
            CandidatoModificarRequest request) {
        validarIdPositivo(id, "El ID del candidato debe ser positivo");

        if (request == null) {
            throw errorSolicitud(
                    "Debe enviar los datos para modificar el candidato"
            );
        }

        Candidato candidato = candidatoRepository.findById(id)
                .orElseThrow(() -> errorNoEncontrado("Candidato no encontrado"));

        String nombre = normalizarMayusculasObligatorio(
                request.getNombre(), "El nombre es obligatorio");
        String apellido = normalizarMayusculasObligatorio(
                request.getApellido(), "El apellido es obligatorio");
        validarNombreYApellidoUnicos(nombre, apellido, id);
        candidato.setNombre(nombre);
        candidato.setApellido(apellido);
        candidato.setNumeroCandidato(normalizarMayusculasObligatorio(
                request.getNumeroCandidato(),
                "El número de candidato es obligatorio",
                50
        ));
        candidato.setTipoDocumento(request.getTipoDocumento());
        candidato.setNumeroDocumento(request.getNumeroDocumento());
        if (request.getContrasenia() != null
                && !request.getContrasenia().isBlank()) {
            candidato.setContrasenia(passwordEncoder.encode(request.getContrasenia()));
        }
        candidato.setFechaNacimiento(request.getFechaNacimiento());
        candidato.setGenero(request.getGenero());
        candidato.setNacionalidad(request.getNacionalidad());
        candidato.setEmail(normalizarMayusculasOpcional(request.getEmail()));
        candidato.setEscolaridad(normalizarMayusculasOpcional(request.getEscolaridad()));
        candidato.setUpdatedAt(LocalDateTime.now());

        return candidatoRepository.save(candidato);
    }

    public Candidato buscarPorId(Long id) {
        validarIdPositivo(id, "El ID del candidato debe ser positivo");

        return candidatoRepository.findById(id)
                .orElseThrow(() -> errorNoEncontrado("Candidato no encontrado"));
    }

    private void validarNombreYApellidoUnicos(
            String nombre,
            String apellido,
            Long idExcluido) {
        if (candidatoRepository.existeNombreYApellido(
                nombre,
                apellido,
                idExcluido)) {
            throw errorConflicto(
                    "Ya existe un candidato con ese nombre y apellido"
            );
        }
    }

    public void darBajaCandidato(Long id) {
        validarIdPositivo(id, "El ID del candidato debe ser positivo");

        Candidato candidato = candidatoRepository.findById(id)
                .orElseThrow(() -> errorNoEncontrado("Candidato no encontrado"));

        candidato.setEstaActivo(false);
        candidato.setUpdatedAt(LocalDateTime.now());

        candidatoRepository.save(candidato);
    }

    /**
     * CU006 – Importar Candidatos desde el CSV del sistema de candidatos y CV.
     * La clave única de cada fila es el nro de candidato:
     * si no existe se crea, si existe se actualiza y si la columna Eliminado
     * es True se da de baja lógica. Si alguna fila es inválida no se importa nada.
     */
    @Transactional
    public ImportacionCandidatosResponse importarCandidatos(byte[] contenidoCsv) {
        List<CandidatoCsvParser.FilaCandidatoCsv> filas = CandidatoCsvParser.leer(contenidoCsv);

        Map<String, Candidato> existentes = new HashMap<>();
        candidatoRepository.findByNumeroCandidatoIn(
                filas.stream().map(CandidatoCsvParser.FilaCandidatoCsv::numeroCandidato).toList()
        ).forEach(c -> existentes.put(c.getNumeroCandidato(), c));

        List<ImportacionCandidatosException.ErrorFila> errores = new ArrayList<>();
        for (CandidatoCsvParser.FilaCandidatoCsv fila : filas) {
            if (fila.eliminado()) {
                continue;
            }
            Candidato existente = existentes.get(fila.numeroCandidato());
            if (candidatoRepository.existeNombreYApellido(
                    fila.nombre(), fila.apellido(), existente == null ? null : existente.getId())) {
                errores.add(new ImportacionCandidatosException.ErrorFila(fila.fila(),
                        "Ya existe otro candidato llamado " + fila.nombre() + " " + fila.apellido()));
            }
        }
        if (!errores.isEmpty()) {
            throw new ImportacionCandidatosException(
                    "El archivo tiene errores. No se importó ningún candidato", errores);
        }

        int creados = 0;
        int actualizados = 0;
        int eliminados = 0;
        int omitidos = 0;
        LocalDateTime ahora = LocalDateTime.now();
        List<Candidato> aGuardar = new ArrayList<>();

        for (CandidatoCsvParser.FilaCandidatoCsv fila : filas) {
            Candidato candidato = existentes.get(fila.numeroCandidato());

            if (fila.eliminado()) {
                if (candidato == null || Boolean.FALSE.equals(candidato.getEstaActivo())) {
                    omitidos++;
                    continue;
                }
                candidato.setEstaActivo(false);
                candidato.setUpdatedAt(ahora);
                aGuardar.add(candidato);
                eliminados++;
                continue;
            }

            if (candidato == null) {
                candidato = new Candidato();
                candidato.setNumeroCandidato(fila.numeroCandidato());
                // Contraseña provisoria: el nro de documento. El consultor puede cambiarla.
                candidato.setContrasenia(passwordEncoder.encode(fila.numeroDocumento()));
                candidato.setCreatedAt(ahora);
                creados++;
            } else {
                candidato.setUpdatedAt(ahora);
                actualizados++;
            }
            candidato.setApellido(fila.apellido());
            candidato.setNombre(fila.nombre());
            candidato.setNumeroDocumento(fila.numeroDocumento());
            candidato.setTipoDocumento(fila.tipoDocumento());
            candidato.setFechaNacimiento(fila.fechaNacimiento());
            candidato.setGenero(fila.genero());
            candidato.setNacionalidad(fila.nacionalidad());
            candidato.setEmail(fila.email());
            candidato.setEscolaridad(fila.escolaridad());
            candidato.setEstaActivo(true);
            aGuardar.add(candidato);
        }

        candidatoRepository.saveAll(aGuardar);
        return new ImportacionCandidatosResponse(creados, actualizados, eliminados, omitidos);
    }
}
