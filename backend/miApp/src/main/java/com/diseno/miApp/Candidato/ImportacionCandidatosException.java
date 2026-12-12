package com.diseno.miApp.Candidato;

import java.util.List;

/**
 * Se lanza cuando el archivo CSV del CU006 tiene filas inválidas.
 * La importación es "todo o nada": si hay errores no se importa ninguna fila.
 */
public class ImportacionCandidatosException extends RuntimeException {

    public record ErrorFila(int fila, String mensaje) {
    }

    private final transient List<ErrorFila> errores;

    public ImportacionCandidatosException(String mensaje, List<ErrorFila> errores) {
        super(mensaje);
        this.errores = List.copyOf(errores);
    }

    public List<ErrorFila> getErrores() {
        return errores;
    }
}
