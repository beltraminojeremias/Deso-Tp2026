-- =====================================================================
-- Datos de prueba para la base diseno_1 (pegar en pgAdmin > Query Tool)
-- ---------------------------------------------------------------------
-- * Necesita las tablas creadas: lo más simple es usar levantar_bd.ps1 /
--   levantar_bd.sh, que crean la base, ejecutan crear_esquema.sql y
--   después este archivo. También sirve haber levantado el backend una
--   vez (Hibernate crea las tablas y schema.sql los índices únicos).
-- * No fija IDs: las columnas identity generan su valor solo y las
--   relaciones se resuelven buscando por código/nombre. Así no hay que
--   tocar secuencias y funciona aunque ya existan otros registros.
-- * Los textos van en MAYÚSCULAS porque el backend guarda así y las
--   búsquedas usan LIKE (distingue mayúsculas de minúsculas).
-- * No se crean cuestionarios: se generan desde la app con CU25
--   (Evaluar candidatos), que también arma el modelo y las claves.
-- * Contraseña de los 3 candidatos: Candidato123
--   (guardada como hash BCrypt, igual que lo hace CandidatoService).
-- =====================================================================

BEGIN;

-- ---------------------------------------------------------------------
-- 1. Empresas
-- ---------------------------------------------------------------------
INSERT INTO empresa (nombre) VALUES
  ('TECNOSUR S.A.'),
  ('BANCO DEL LITORAL');

-- ---------------------------------------------------------------------
-- 2. Competencias (2 técnicas + 1 actitudinal)
-- ---------------------------------------------------------------------
INSERT INTO competencia (codigo, nombre, descripcion, esta_activo) VALUES
  ('COMP-JAVA', 'PROGRAMACION JAVA',
   'CONOCIMIENTOS DEL LENGUAJE JAVA Y DE PROGRAMACION ORIENTADA A OBJETOS', true),
  ('COMP-GP',   'GESTION DE PROYECTOS',
   'CONOCIMIENTOS DE PLANIFICACION Y CONTROL DE PROYECTOS', true),
  ('COMP-LEAL', 'LEALTAD',
   'COMPROMISO Y CREDIBILIDAD DEL CANDIDATO CON LA ORGANIZACION', true);

-- ---------------------------------------------------------------------
-- 3. Factores (2 por competencia, nro_orden 1 y 2)
-- ---------------------------------------------------------------------
INSERT INTO factor (codigo, nombre, descripcion, nro_orden, esta_actvivo, compentencia_id)
SELECT f.codigo, f.nombre, f.descripcion, f.orden, true, c.id
FROM (VALUES
  ('FAC-POO',   'PROGRAMACION ORIENTADA A OBJETOS', 'ENCAPSULAMIENTO, HERENCIA Y POLIMORFISMO', 1, 'COMP-JAVA'),
  ('FAC-COL',   'COLECCIONES Y STREAMS',            'USO DE LA API DE COLECCIONES Y STREAMS',  2, 'COMP-JAVA'),
  ('FAC-ALC',   'GESTION DEL ALCANCE',              'DEFINICION Y CONTROL DEL ALCANCE',        1, 'COMP-GP'),
  ('FAC-TIE',   'GESTION DEL TIEMPO',               'CRONOGRAMA Y SEGUIMIENTO DE AVANCE',      2, 'COMP-GP'),
  ('FAC-CRED',  'CREDIBILIDAD',                     'CONFIANZA QUE GENERA EN EL EQUIPO',       1, 'COMP-LEAL'),
  ('FAC-COMPR', 'COMPROMISO',                       'COMPROMISO CON LOS OBJETIVOS COMUNES',    2, 'COMP-LEAL')
) AS f(codigo, nombre, descripcion, orden, comp)
JOIN competencia c ON c.codigo = f.comp;

-- ---------------------------------------------------------------------
-- 4. Opciones de respuesta y sus detalles (orden consecutivo desde 1)
-- ---------------------------------------------------------------------
INSERT INTO opcion_respuesta (nombre, descripcion, esta_activo) VALUES
  ('VERDADERO FALSO',     'RESPUESTA DE DOS VALORES',        true),
  ('ESCALA DE FRECUENCIA', 'NUNCA, A VECES, CASI SIEMPRE, SIEMPRE', true);

INSERT INTO detalle_opcion_respuesta (descrpicion, orden_visualizacion, opcion_respuesta_id)
SELECT d.descr, d.orden, o.id
FROM (VALUES
  ('VERDADERO',    1, 'VERDADERO FALSO'),
  ('FALSO',        2, 'VERDADERO FALSO'),
  ('NUNCA',        1, 'ESCALA DE FRECUENCIA'),
  ('A VECES',      2, 'ESCALA DE FRECUENCIA'),
  ('CASI SIEMPRE', 3, 'ESCALA DE FRECUENCIA'),
  ('SIEMPRE',      4, 'ESCALA DE FRECUENCIA')
) AS d(descr, orden, opcion)
JOIN opcion_respuesta o ON o.nombre = d.opcion;

-- ---------------------------------------------------------------------
-- 5. Preguntas (2 por factor = 12). Técnicas: verdadero/falso.
--    Actitudinales: escala de frecuencia.
-- ---------------------------------------------------------------------
INSERT INTO pregunta (name, texto_pregunta, descripcion, esta_activo, factor_id, opcion_respuesta_id)
SELECT p.nombre, p.texto, p.descr, true, f.id, o.id
FROM (VALUES
  ('POO-ENCAPSULAMIENTO', '¿EL ENCAPSULAMIENTO PERMITE OCULTAR EL ESTADO INTERNO DE UN OBJETO?', NULL, 'FAC-POO', 'VERDADERO FALSO'),
  ('POO-HERENCIA-MULT',   '¿JAVA PERMITE HERENCIA MULTIPLE DE CLASES?',                          NULL, 'FAC-POO', 'VERDADERO FALSO'),
  ('COL-SET-DUPLICADOS',  '¿UN SET PUEDE CONTENER ELEMENTOS DUPLICADOS?',                        NULL, 'FAC-COL', 'VERDADERO FALSO'),
  ('COL-STREAM-FILTER',   '¿EL METODO FILTER DE UN STREAM RECIBE UN PREDICATE?',                 NULL, 'FAC-COL', 'VERDADERO FALSO'),
  ('ALC-WBS',             '¿LA DESCOMPOSICION DE LA ESTRUCTURA DE TRABAJO (WBS) FORMA PARTE DE LA DEFINICION DEL ALCANCE?', NULL, 'FAC-ALC', 'VERDADERO FALSO'),
  ('ALC-LINEA-BASE',      '¿AL DEFINIR EL ALCANCE SE DEBE ESTABLECER UNA LINEA BASE DE LOS REQUERIMIENTOS?', NULL, 'FAC-ALC', 'VERDADERO FALSO'),
  ('TIE-FIN-COMIENZO',    '¿UNA ACTIVIDAD FIN A COMIENZO PUEDE EMPEZAR ANTES DE QUE TERMINE SU PREDECESORA?', NULL, 'FAC-TIE', 'VERDADERO FALSO'),
  ('TIE-VALOR-GANADO',    '¿EL VALOR GANADO PERMITE PREDECIR EL COSTO FINAL DE UN PROYECTO SEGUN SU AVANCE?', NULL, 'FAC-TIE', 'VERDADERO FALSO'),
  ('CRED-CUMPLIMIENTO',   'CUMPLO DE MANERA INTEGRA CON LO QUE SE ME PIDE EN EL TRABAJO',        NULL, 'FAC-CRED',  'ESCALA DE FRECUENCIA'),
  ('CRED-CONFIANZA',      'MIS COMPAÑEROS PUEDEN CONFIAR EN QUE CUMPLIRE LO QUE PROMETO',        NULL, 'FAC-CRED',  'ESCALA DE FRECUENCIA'),
  ('COMPR-PROYECTOS',     'ME HAGO CARGO TOTALMENTE DE LOS PROYECTOS QUE ME ASIGNAN',            NULL, 'FAC-COMPR', 'ESCALA DE FRECUENCIA'),
  ('COMPR-AYUDA',         'AYUDO A MIS COMPAÑEROS CUANDO ESO BENEFICIA LOS OBJETIVOS DEL EQUIPO', NULL, 'FAC-COMPR', 'ESCALA DE FRECUENCIA')
) AS p(nombre, texto, descr, fac, opcion)
JOIN factor f ON f.codigo = p.fac
JOIN opcion_respuesta o ON o.nombre = p.opcion;

-- ---------------------------------------------------------------------
-- 6. Ponderaciones por pregunta y opción (cada pregunta suma 10, >= 0)
--    V/F: la respuesta correcta vale 10, la incorrecta 0.
--    Escala: NUNCA 0, A VECES 1, CASI SIEMPRE 3, SIEMPRE 6.
-- ---------------------------------------------------------------------
INSERT INTO pregunta_opcion_ponderacion (ponderacion, pregunta_id, detalle_opcion_respuesta_id)
SELECT w.ponderacion, p.id, d.id
FROM (VALUES
  ('POO-ENCAPSULAMIENTO', 'VERDADERO', 10), ('POO-ENCAPSULAMIENTO', 'FALSO', 0),
  ('POO-HERENCIA-MULT',   'VERDADERO', 0),  ('POO-HERENCIA-MULT',   'FALSO', 10),
  ('COL-SET-DUPLICADOS',  'VERDADERO', 0),  ('COL-SET-DUPLICADOS',  'FALSO', 10),
  ('COL-STREAM-FILTER',   'VERDADERO', 10), ('COL-STREAM-FILTER',   'FALSO', 0),
  ('ALC-WBS',             'VERDADERO', 10), ('ALC-WBS',             'FALSO', 0),
  ('ALC-LINEA-BASE',      'VERDADERO', 10), ('ALC-LINEA-BASE',      'FALSO', 0),
  ('TIE-FIN-COMIENZO',    'VERDADERO', 0),  ('TIE-FIN-COMIENZO',    'FALSO', 10),
  ('TIE-VALOR-GANADO',    'VERDADERO', 10), ('TIE-VALOR-GANADO',    'FALSO', 0)
) AS w(pregunta, detalle, ponderacion)
JOIN pregunta p ON p.name = w.pregunta
JOIN detalle_opcion_respuesta d ON d.descrpicion = w.detalle
JOIN opcion_respuesta o ON o.id = d.opcion_respuesta_id AND o.nombre = 'VERDADERO FALSO';

INSERT INTO pregunta_opcion_ponderacion (ponderacion, pregunta_id, detalle_opcion_respuesta_id)
SELECT e.ponderacion, p.id, d.id
FROM pregunta p
JOIN opcion_respuesta o ON o.id = p.opcion_respuesta_id AND o.nombre = 'ESCALA DE FRECUENCIA'
JOIN detalle_opcion_respuesta d ON d.opcion_respuesta_id = o.id
JOIN (VALUES ('NUNCA', 0), ('A VECES', 1), ('CASI SIEMPRE', 3), ('SIEMPRE', 6))
     AS e(detalle, ponderacion) ON e.detalle = d.descrpicion;

-- ---------------------------------------------------------------------
-- 7. Puestos y sus competencias con ponderación mínima (0 a 10)
-- ---------------------------------------------------------------------
INSERT INTO puesto (codigo, nombre, descripcion, esta_activa, empresa_id)
SELECT p.codigo, p.nombre, p.descr, true, e.id
FROM (VALUES
  ('PUE-JAVA-JR', 'DESARROLLADOR JAVA JUNIOR', 'DESARROLLO DE SERVICIOS BACKEND CON SPRING BOOT', 'TECNOSUR S.A.'),
  ('PUE-PM',      'LIDER DE PROYECTO',          'COORDINACION DE PROYECTOS DE SOFTWARE',          'BANCO DEL LITORAL'),
  ('PUE-ANAL',    'ANALISTA FUNCIONAL',         'RELEVAMIENTO Y ESPECIFICACION DE REQUERIMIENTOS', 'BANCO DEL LITORAL')
) AS p(codigo, nombre, descr, empresa)
JOIN empresa e ON e.nombre = p.empresa;

INSERT INTO caracteristicas_puesto (ponderacion, puesto_id, competencia_id)
SELECT c.minimo, p.id, comp.id
FROM (VALUES
  ('PUE-JAVA-JR', 'COMP-JAVA', 6),
  ('PUE-JAVA-JR', 'COMP-LEAL', 4),
  ('PUE-PM',      'COMP-GP',   7),
  ('PUE-PM',      'COMP-LEAL', 4),
  ('PUE-ANAL',    'COMP-GP',   5)
) AS c(puesto, competencia, minimo)
JOIN puesto p ON p.codigo = c.puesto
JOIN competencia comp ON comp.codigo = c.competencia;

-- ---------------------------------------------------------------------
-- 8. Candidatos (contraseña: Candidato123, hash BCrypt $2a$10$)
-- ---------------------------------------------------------------------
INSERT INTO candidato (numero_candidato, nombre, apellido, tipo_documento, numero_documento,
                       fecha_nacimiento, genero, nacionalidad, email, escolaridad,
                       contrasenia, esta_activo, created_at, updated_at)
VALUES
  ('C-001', 'LUCIA',  'FERNANDEZ', 'DNI', '38123456', '1995-04-12', 'M', 'AR',
   'LUCIA.FERNANDEZ@MAIL.COM', 'UNIVERSITARIO COMPLETO',
   '$2a$10$SWyifn6RPgPWCF7LT/F05eJDrDP4SjwBs5bVf0p1he8Tw4u3COf66', true, now(), now()),
  ('C-002', 'MARTIN', 'GOMEZ',     'DNI', '40234567', '1998-09-30', 'H', 'AR',
   'MARTIN.GOMEZ@MAIL.COM', 'UNIVERSITARIO INCOMPLETO',
   '$2a$10$SWyifn6RPgPWCF7LT/F05eJDrDP4SjwBs5bVf0p1he8Tw4u3COf66', true, now(), now()),
  ('C-003', 'CAMILA', 'ROSSI',     'PP',  'AA1234567', '1993-01-25', 'M', 'UY',
   'CAMILA.ROSSI@MAIL.COM', 'TERCIARIO COMPLETO',
   '$2a$10$SWyifn6RPgPWCF7LT/F05eJDrDP4SjwBs5bVf0p1he8Tw4u3COf66', true, now(), now());

COMMIT;

-- ---------------------------------------------------------------------
-- 9. Consultores (fuera de la transacción)
--    Usuario: ADMIN / JMARTINEZ  ·  Contraseña: Candidato123 (hash BCrypt)
--    El usuario se compara en MAYÚSCULAS. Si ya existen, no se duplican.
-- ---------------------------------------------------------------------
INSERT INTO consultor (nombre, usuario, contrasenia)
SELECT v.nombre, v.usuario, v.contrasenia
FROM (VALUES
  ('ADMINISTRADOR', 'ADMIN',
   '$2a$10$SWyifn6RPgPWCF7LT/F05eJDrDP4SjwBs5bVf0p1he8Tw4u3COf66'),
  ('JUAN MARTINEZ', 'JMARTINEZ',
   '$2a$10$SWyifn6RPgPWCF7LT/F05eJDrDP4SjwBs5bVf0p1he8Tw4u3COf66')
) AS v(nombre, usuario, contrasenia)
WHERE NOT EXISTS (SELECT 1 FROM consultor c WHERE c.usuario = v.usuario);

-- Verificación rápida: cada pregunta debe sumar 10
-- SELECT p.name, SUM(w.ponderacion) FROM pregunta p
-- JOIN pregunta_opcion_ponderacion w ON w.pregunta_id = p.id GROUP BY p.name;
