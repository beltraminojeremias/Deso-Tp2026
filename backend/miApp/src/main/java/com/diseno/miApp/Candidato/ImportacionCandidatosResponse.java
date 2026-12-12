package com.diseno.miApp.Candidato;

/**
 * Estadística que muestra el CU006 al terminar la importación.
 *
 * @param creados       candidatos nuevos dados de alta.
 * @param actualizados  candidatos existentes (por nro de candidato) actualizados.
 * @param eliminados    candidatos dados de baja lógica (columna Eliminado = True).
 * @param omitidos      filas marcadas como eliminadas de candidatos que no
 *                      existen o que ya estaban dados de baja.
 */
public record ImportacionCandidatosResponse(
        int creados,
        int actualizados,
        int eliminados,
        int omitidos
) {
}
