package com.diseno.miApp.Candidato;

import com.diseno.miApp.Candidato.ImportacionCandidatosException.ErrorFila;
import com.diseno.miApp.Nacionalidad.Nacionalidad;
import com.diseno.miApp.genero.Genero;
import com.diseno.miApp.tipoDocumento.TipoDocumento;

import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Lee el archivo CSV del CU006 – Importar Candidatos.
 *
 * Formato (Requerimientos especiales del CU):
 * primera fila con los nombres de las columnas y separador punto y coma (;).
 * Columnas, en este orden: Nro candidato; Apellido; Nombre; Nro documento;
 * Tipo documento (DNI, LE, LC, PP); Fecha de nacimiento (aaaa-mm-dd);
 * Género (H/M); Nacionalidad; Email; Escolaridad; Eliminado (True/False).
 */
public final class CandidatoCsvParser {

    public static final char SEPARADOR = ';';

    /** Nombres de columna normalizados aceptados, en el orden del CU. */
    private static final List<Set<String>> COLUMNAS = List.of(
            Set.of("nrocandidato", "numerocandidato", "nrodecandidato", "numerodecandidato"),
            Set.of("apellido"),
            Set.of("nombre"),
            Set.of("nrodocumento", "numerodocumento", "nrodedocumento", "numerodedocumento"),
            Set.of("tipodocumento", "tipodedocumento"),
            Set.of("fechadenacimiento", "fechanacimiento"),
            Set.of("genero", "sexo"),
            Set.of("nacionalidad"),
            Set.of("email", "correo", "mail"),
            Set.of("escolaridad"),
            Set.of("eliminado")
    );

    public static final String ENCABEZADO_ESPERADO =
            "Nro candidato;Apellido;Nombre;Nro documento;Tipo documento;"
                    + "Fecha de nacimiento;Género;Nacionalidad;Email;Escolaridad;Eliminado";

    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final int LONGITUD_MAXIMA_NRO_CANDIDATO = 50;
    private static final int LONGITUD_MAXIMA_TEXTO = 255;

    private static final Map<String, Nacionalidad> NACIONALIDADES_POR_NOMBRE = new HashMap<>();

    static {
        for (Nacionalidad nacionalidad : Nacionalidad.values()) {
            NACIONALIDADES_POR_NOMBRE.put(clave(nacionalidad.getNombre()), nacionalidad);
        }
    }

    private CandidatoCsvParser() {
    }

    /** Una fila válida del archivo. {@code fila} es el número de línea (el encabezado es la 1). */
    public record FilaCandidatoCsv(
            int fila,
            String numeroCandidato,
            String apellido,
            String nombre,
            String numeroDocumento,
            TipoDocumento tipoDocumento,
            LocalDate fechaNacimiento,
            Genero genero,
            Nacionalidad nacionalidad,
            String email,
            String escolaridad,
            boolean eliminado
    ) {
    }

    /**
     * Interpreta el contenido del archivo. Acepta UTF-8 (con o sin BOM) y, si
     * no es UTF-8 válido, Windows-1252 (el formato que suele generar Excel).
     *
     * @throws ImportacionCandidatosException con el detalle por fila si hay errores.
     */
    public static List<FilaCandidatoCsv> leer(byte[] contenido) {
        if (contenido == null || contenido.length == 0) {
            throw new ImportacionCandidatosException(
                    "El archivo está vacío",
                    List.of(new ErrorFila(1, "El archivo no tiene contenido")));
        }

        String texto = decodificar(contenido);
        String[] lineas = texto.split("\\r\\n|\\n|\\r", -1);

        int indiceEncabezado = 0;
        while (indiceEncabezado < lineas.length && lineas[indiceEncabezado].isBlank()) {
            indiceEncabezado++;
        }
        if (indiceEncabezado == lineas.length) {
            throw new ImportacionCandidatosException(
                    "El archivo está vacío",
                    List.of(new ErrorFila(1, "El archivo no tiene contenido")));
        }

        validarEncabezado(lineas[indiceEncabezado], indiceEncabezado + 1);

        List<FilaCandidatoCsv> filas = new ArrayList<>();
        List<ErrorFila> errores = new ArrayList<>();
        Map<String, Integer> filaPorNroCandidato = new HashMap<>();
        Map<String, Integer> filaPorNombreApellido = new HashMap<>();

        for (int i = indiceEncabezado + 1; i < lineas.length; i++) {
            String linea = lineas[i];
            if (linea.isBlank()) {
                continue;
            }
            int numeroFila = i + 1;
            List<String> erroresFila = new ArrayList<>();
            FilaCandidatoCsv fila = leerFila(linea, numeroFila, erroresFila);

            if (fila != null) {
                Integer repetida = filaPorNroCandidato.putIfAbsent(fila.numeroCandidato(), numeroFila);
                if (repetida != null) {
                    erroresFila.add("El nro de candidato " + fila.numeroCandidato()
                            + " ya aparece en la fila " + repetida);
                }
                if (!fila.eliminado()) {
                    String nombreCompleto = fila.nombre() + "|" + fila.apellido();
                    Integer mismaPersona = filaPorNombreApellido.putIfAbsent(nombreCompleto, numeroFila);
                    if (mismaPersona != null) {
                        erroresFila.add("El candidato " + fila.nombre() + " " + fila.apellido()
                                + " ya aparece en la fila " + mismaPersona);
                    }
                }
            }

            if (erroresFila.isEmpty()) {
                filas.add(fila);
            } else {
                erroresFila.forEach(mensaje -> errores.add(new ErrorFila(numeroFila, mensaje)));
            }
        }

        if (!errores.isEmpty()) {
            throw new ImportacionCandidatosException(
                    "El archivo tiene errores. No se importó ningún candidato", errores);
        }
        if (filas.isEmpty()) {
            throw new ImportacionCandidatosException(
                    "El archivo no tiene candidatos para importar",
                    List.of(new ErrorFila(indiceEncabezado + 1,
                            "Solo se encontró la fila de encabezado")));
        }
        return filas;
    }

    private static void validarEncabezado(String linea, int numeroFila) {
        List<String> columnas = separar(linea);
        boolean valido = columnas.size() == COLUMNAS.size();
        for (int i = 0; valido && i < columnas.size(); i++) {
            valido = COLUMNAS.get(i).contains(clave(columnas.get(i)));
        }
        if (!valido) {
            throw new ImportacionCandidatosException(
                    "El encabezado del archivo no es válido",
                    List.of(new ErrorFila(numeroFila,
                            "La primera fila debe ser: " + ENCABEZADO_ESPERADO)));
        }
    }

    private static FilaCandidatoCsv leerFila(String linea, int numeroFila, List<String> errores) {
        List<String> valores = separar(linea);
        if (valores.size() != COLUMNAS.size()) {
            errores.add("Se esperaban " + COLUMNAS.size() + " columnas separadas por ';' y hay "
                    + valores.size());
            return null;
        }

        String numeroCandidato = obligatorio(valores.get(0), "Nro candidato",
                LONGITUD_MAXIMA_NRO_CANDIDATO, errores);
        String apellido = obligatorio(valores.get(1), "Apellido", LONGITUD_MAXIMA_TEXTO, errores);
        String nombre = obligatorio(valores.get(2), "Nombre", LONGITUD_MAXIMA_TEXTO, errores);
        String numeroDocumento = obligatorio(valores.get(3), "Nro documento", LONGITUD_MAXIMA_TEXTO, errores);
        if (numeroDocumento != null && !numeroDocumento.matches("[A-Z0-9]+")) {
            errores.add("Nro documento solo admite letras y números (sin puntos ni espacios)");
        }
        TipoDocumento tipoDocumento = tipoDocumento(valores.get(4), errores);
        LocalDate fechaNacimiento = fecha(valores.get(5), errores);
        Genero genero = genero(valores.get(6), errores);
        Nacionalidad nacionalidad = nacionalidad(valores.get(7), errores);
        String email = opcional(valores.get(8), "Email", errores);
        if (email != null && !EMAIL.matcher(email).matches()) {
            errores.add("Email no tiene un formato válido: " + valores.get(8).trim());
        }
        String escolaridad = opcional(valores.get(9), "Escolaridad", errores);
        Boolean eliminado = eliminado(valores.get(10), errores);

        if (!errores.isEmpty()) {
            return null;
        }
        return new FilaCandidatoCsv(numeroFila, numeroCandidato, apellido, nombre, numeroDocumento,
                tipoDocumento, fechaNacimiento, genero, nacionalidad, email, escolaridad, eliminado);
    }

    private static String obligatorio(String valor, String columna, int longitudMaxima, List<String> errores) {
        String normalizado = mayusculas(valor);
        if (normalizado == null) {
            errores.add(columna + " es obligatorio");
            return null;
        }
        if (normalizado.length() > longitudMaxima) {
            errores.add(columna + " supera los " + longitudMaxima + " caracteres");
            return null;
        }
        return normalizado;
    }

    private static String opcional(String valor, String columna, List<String> errores) {
        String normalizado = mayusculas(valor);
        if (normalizado != null && normalizado.length() > LONGITUD_MAXIMA_TEXTO) {
            errores.add(columna + " supera los " + LONGITUD_MAXIMA_TEXTO + " caracteres");
            return null;
        }
        return normalizado;
    }

    private static TipoDocumento tipoDocumento(String valor, List<String> errores) {
        String normalizado = mayusculas(valor);
        if (normalizado == null) {
            errores.add("Tipo documento es obligatorio (DNI, LE, LC o PP)");
            return null;
        }
        try {
            return TipoDocumento.valueOf(normalizado);
        } catch (IllegalArgumentException e) {
            errores.add("Tipo documento '" + valor.trim() + "' no es válido (DNI, LE, LC o PP)");
            return null;
        }
    }

    private static LocalDate fecha(String valor, List<String> errores) {
        String texto = valor == null ? "" : valor.trim();
        if (texto.isEmpty()) {
            return null;
        }
        try {
            LocalDate fecha = LocalDate.parse(texto);
            if (fecha.isAfter(LocalDate.now())) {
                errores.add("Fecha de nacimiento no puede ser futura: " + texto);
                return null;
            }
            return fecha;
        } catch (DateTimeParseException e) {
            errores.add("Fecha de nacimiento '" + texto + "' no tiene el formato aaaa-mm-dd");
            return null;
        }
    }

    private static Genero genero(String valor, List<String> errores) {
        String normalizado = mayusculas(valor);
        if (normalizado == null) {
            return null;
        }
        try {
            return Genero.valueOf(normalizado);
        } catch (IllegalArgumentException e) {
            errores.add("Género '" + valor.trim() + "' no es válido (H o M)");
            return null;
        }
    }

    /** Acepta el código ISO de dos letras (AR) o el nombre del país (Argentina). */
    private static Nacionalidad nacionalidad(String valor, List<String> errores) {
        String texto = valor == null ? "" : valor.trim();
        if (texto.isEmpty()) {
            return null;
        }
        if (texto.length() == 2) {
            try {
                return Nacionalidad.valueOf(texto.toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException ignored) {
                // Se intenta por nombre a continuación.
            }
        }
        Nacionalidad porNombre = NACIONALIDADES_POR_NOMBRE.get(clave(texto));
        if (porNombre == null) {
            errores.add("Nacionalidad '" + texto
                    + "' no es válida (usar el código ISO de dos letras, por ejemplo AR, o el nombre del país)");
        }
        return porNombre;
    }

    private static Boolean eliminado(String valor, List<String> errores) {
        String texto = valor == null ? "" : valor.trim().toLowerCase(Locale.ROOT);
        return switch (texto) {
            case "true" -> true;
            case "false" -> false;
            default -> {
                errores.add("Eliminado debe ser True o False");
                yield null;
            }
        };
    }

    /** Separa una línea por ';' respetando valores entre comillas dobles ("" escapa una comilla). */
    static List<String> separar(String linea) {
        List<String> valores = new ArrayList<>();
        StringBuilder actual = new StringBuilder();
        boolean entreComillas = false;
        for (int i = 0; i < linea.length(); i++) {
            char c = linea.charAt(i);
            if (entreComillas) {
                if (c == '"' && i + 1 < linea.length() && linea.charAt(i + 1) == '"') {
                    actual.append('"');
                    i++;
                } else if (c == '"') {
                    entreComillas = false;
                } else {
                    actual.append(c);
                }
            } else if (c == '"') {
                entreComillas = true;
            } else if (c == SEPARADOR) {
                valores.add(actual.toString());
                actual.setLength(0);
            } else {
                actual.append(c);
            }
        }
        valores.add(actual.toString());
        return valores;
    }

    private static String mayusculas(String valor) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        return valor.trim().toUpperCase(Locale.ROOT);
    }

    /** Minúsculas, sin acentos ni caracteres que no sean letras o números. */
    private static String clave(String texto) {
        String sinAcentos = Normalizer.normalize(texto.trim(), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        return sinAcentos.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
    }

    private static String decodificar(byte[] contenido) {
        int inicio = 0;
        if (contenido.length >= 3
                && (contenido[0] & 0xFF) == 0xEF
                && (contenido[1] & 0xFF) == 0xBB
                && (contenido[2] & 0xFF) == 0xBF) {
            inicio = 3;
        }
        ByteBuffer buffer = ByteBuffer.wrap(contenido, inicio, contenido.length - inicio);
        try {
            return StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(buffer)
                    .toString();
        } catch (CharacterCodingException e) {
            return new String(contenido, inicio, contenido.length - inicio, Charset.forName("windows-1252"));
        }
    }
}
