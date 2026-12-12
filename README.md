# Deso-Tp2026 — Sistema de evaluación de candidatos

Trabajo práctico de **Desarrollo de Software 2026**. El sistema implementa los casos de uso definidos en el TP de Diseño de Sistemas: gestión de puestos, competencias, factores, preguntas y opciones de respuesta; evaluación de candidatos mediante cuestionarios; y emisión del orden de mérito.

| Capa | Tecnología | Carpeta |
|------|------------|---------|
| API REST | Java 21 · Spring Boot 4 · Spring Security (JWT) · Spring Data JPA | `backend/miApp` |
| Frontend | Next.js (App Router) · React · TypeScript · Tailwind CSS | `frontend` |
| Base de datos | PostgreSQL | `backend/miApp/database` y `backend/miApp/src/main/resources/schema.sql` |
| Tests | JUnit 5 · Mockito · JaCoCo | `backend/miApp/src/test` |

---

## 1. Requisitos previos

- **Java 21** (JDK). No hace falta instalar Maven: el proyecto incluye el wrapper `mvnw`.
- **Node.js 20.9** o superior, con npm.
- **PostgreSQL 14** o superior, con `psql` o pgAdmin.
- *(Opcional)* Una API key de OpenAI, solo para el CU33 (generar preguntas con IA).

---

## 2. Base de datos

### 2.1 Levantar la base con el script (recomendado)

Con PostgreSQL iniciado, un solo comando crea la base `diseno_1`, todas las tablas (con sus índices y claves) y carga los datos de prueba. **No hace falta levantar el backend antes.**

**Windows (PowerShell):**

```powershell
cd backend/miApp/database
.\levantar_bd.ps1
```

> Si PowerShell bloquea el script por la política de ejecución: `powershell -ExecutionPolicy Bypass -File .\levantar_bd.ps1`

**Linux / macOS / Git Bash:**

```bash
cd backend/miApp/database
./levantar_bd.sh
```

| Opción (PowerShell / Bash) | Qué hace |
|----------------------------|----------|
| `-Recrear` / `--recrear` | Borra la base y la vuelve a crear desde cero (pierde los datos) |
| `-SinDatos` / `--sin-datos` | Crea solo las tablas, sin el seed |
| `-Base`, `-Usuario`, `-Servidor`, `-Puerto` / `DB_NAME`, `DB_USER`, `DB_HOST`, `DB_PORT` | Cambian la conexión (por defecto `diseno_1`, `postgres`, `localhost`, `5432`) |

La contraseña de `postgres` se toma de `PGPASSWORD`, de `DB_PASSWORD` (la misma variable que usa el backend) o de `pgpass.conf`; si no hay ninguna, el script la pide. Necesita `psql` en el `PATH` (en Windows el script también lo busca en `C:\Program Files\PostgreSQL\*\bin`).

Si la base ya tiene tablas, el script no toca nada y avisa que se use `-Recrear`.

Archivos que usa (en `backend/miApp/database/`):

| Archivo | Contenido |
|---------|-----------|
| `crear_esquema.sql` | Esquema completo: tablas, identities, índices únicos, claves foráneas y `CHECK` de los enums |
| `datos_prueba.sql` | Seed (sección 2.3) |
| `levantar_bd.ps1` / `levantar_bd.sh` | Ejecutan los dos anteriores en orden |

> `crear_esquema.sql` se generó con `pg_dump --schema-only` sobre una base creada por el backend, así que coincide con las entidades JPA: al arrancar, Hibernate (`ddl-auto=update`) no necesita modificar nada. Si se cambian entidades, conviene regenerarlo de la misma forma.

### 2.2 Alternativa manual (sin el script)

```bash
psql -U postgres -c "CREATE DATABASE diseno_1;"
```

Después hay dos caminos para crear las tablas:

- **Con el archivo:** `psql -U postgres -d diseno_1 -f backend/miApp/database/crear_esquema.sql`
- **Con el backend:** las tablas se crean **al ejecutar el backend**, no al compilarlo (`mvn compile`, `mvn package` o "Build" en el IDE **no crean tablas**). Al arrancar, Hibernate (`spring.jpa.hibernate.ddl-auto=update`) crea las tablas a partir de las entidades y luego se ejecuta `src/main/resources/schema.sql` (`spring.sql.init.mode=always`), que crea las tablas `consultor` y `registro_auditoria` y los índices únicos de negocio.

> Si alguna vez una columna enum quedó con otro tipo, ejecutar una sola vez `backend/miApp/database/fix_candidato_enums.sql`.

### 2.3 Cargar los datos de prueba (seed)

El script de la sección 2.1 ya lo carga. Para hacerlo a mano, con las tablas creadas:

```bash
psql -U postgres -d diseno_1 -f backend/miApp/database/datos_prueba.sql
```

También se puede pegar el archivo en pgAdmin, en *Query Tool*.

El seed carga:

| Entidad | Datos |
|---------|-------|
| Empresas | `TECNOSUR S.A.`, `BANCO DEL LITORAL` |
| Competencias | `COMP-JAVA`, `COMP-GP`, `COMP-LEAL` |
| Factores | 6 factores, 2 por competencia |
| Opciones de respuesta | `VERDADERO FALSO`, `ESCALA DE FRECUENCIA` (con sus detalles) |
| Preguntas | 12 preguntas, con ponderaciones que suman 10 |
| Puestos | `PUE-JAVA-JR`, `PUE-PM`, `PUE-ANAL` (con sus competencias y puntajes mínimos) |
| Candidatos | `C-001` LUCIA FERNANDEZ (DNI 38123456), `C-002` MARTIN GOMEZ (DNI 40234567), `C-003` CAMILA ROSSI (PP AA1234567) |

**Contraseña de los candidatos:** `Candidato123`

### 2.4 Usuario consultor

El seed crea dos consultores. La contraseña se guarda con hash BCrypt.

| Usuario | Contraseña |
|---------|------------|
| `ADMIN` | `Candidato123` |
| `JMARTINEZ` | `Candidato123` |

> El usuario se compara siempre en MAYÚSCULAS.

---

## 3. Backend (API REST)

### 3.1 Variables de entorno

`application.properties` toma los secretos de variables de entorno:

| Variable | Obligatoria | Descripción |
|----------|-------------|-------------|
| `DB_PASSWORD` | Sí | Contraseña del usuario `postgres` |
| `JWT_SECRET` | Sí | Secreto HMAC para firmar los JWT (**mínimo 32 caracteres**) |
| `OPENAI_API_KEY` | No | Solo para el CU33. Sin ella la app arranca igual |
| `OPENAI_MODEL` | No | Modelo de OpenAI a usar en el CU33 |

La conexión por defecto es `jdbc:postgresql://localhost:5432/diseno_1` con el usuario `postgres`. Se puede cambiar en `backend/miApp/src/main/resources/application.properties`.

### 3.2 Ejecutar

**Windows (PowerShell):**

```powershell
cd backend/miApp
$env:DB_PASSWORD = "tu_password"
$env:JWT_SECRET  = "un-secreto-de-al-menos-32-caracteres-123456"
.\mvnw.cmd spring-boot:run
```

**Linux / macOS / Git Bash:**

```bash
cd backend/miApp
export DB_PASSWORD=tu_password
export JWT_SECRET=un-secreto-de-al-menos-32-caracteres-123456
./mvnw spring-boot:run
```

Las variables se definen en **la misma terminal** donde se ejecuta `mvnw`. Si se cierra la terminal, hay que volver a definirlas.

**Desde el IDE:** ejecutar la clase `MiAppApplication` y cargar las variables en la configuración de ejecución:
- **IntelliJ:** *Run → Edit Configurations… → Environment variables* → `DB_PASSWORD=...;JWT_SECRET=...`
- **VS Code:** en `.vscode/launch.json`, dentro de la configuración Java: `"env": { "DB_PASSWORD": "...", "JWT_SECRET": "..." }`

Si arrancó bien, la consola muestra `Started MiAppApplication in X seconds` y la API queda en **http://localhost:8080**. Las tablas aparecen en pgAdmin en *diseno_1 → Schemas → public → Tables* (refrescar).

### 3.3 Problemas frecuentes

| Síntoma en la consola | Causa | Solución |
|-----------------------|-------|----------|
| `password authentication failed for user "postgres"` | `DB_PASSWORD` no está definida o es incorrecta | Definirla (ver 3.2) |
| `database "diseno_1" does not exist` | No se creó la base | Sección 2.1 |
| `Connection refused` en el puerto 5432 | PostgreSQL no está corriendo | Iniciar el servicio `postgresql-x64-XX` en *Servicios* de Windows |
| Error con `seguridad.jwt.secret` / `JWT_SECRET` | Falta el secreto o tiene menos de 32 caracteres | Definir `JWT_SECRET` (ver 3.2) |
| `Port 8080 was already in use` | Ya hay otra instancia corriendo | Cerrar la otra instancia |
| Compila pero no aparecen tablas | Se compiló pero no se ejecutó | `mvnw spring-boot:run` o Run en el IDE |

---

## 4. Frontend (Next.js)

```bash
cd frontend
cp .env.example .env.local      # BACKEND_URL=http://localhost:8080
npm install
npm run dev
```

Abrir **http://localhost:3000** en el navegador.

El navegador llama a `/api/backend/...` y un Route Handler de Next.js reenvía esas solicitudes al backend (`BACKEND_URL`), así no hace falta configurar CORS.

Otros comandos útiles:

```bash
npm run typecheck   # chequeo de tipos
npm run build       # build de producción
npm start           # servir el build
```

---

## 5. Tests unitarios y cobertura

Los tests unitarios de la capa de servicio están organizados por caso de uso en `backend/miApp/src/test/java/com/diseno/miApp/casosDeUso/`. Usan JUnit 5 y Mockito, y no necesitan base de datos.

```bash
cd backend/miApp

# Todos los tests de casos de uso
./mvnw test -Dtest='CU*Test'

# La suite que agrupa todos los CU
./mvnw test -Dtest=EjecutarTodosLosCasosDeUsoSuite

# Un caso de uso puntual
./mvnw test -Dtest=CU25_EvaluarCandidatosTest
```

En Windows, usar `.\mvnw.cmd` en lugar de `./mvnw`.

**Reporte de cobertura (JaCoCo):** se genera solo en la fase `test` y queda en `backend/miApp/target/site/jacoco/index.html`.

Servicios con más del 80 % de cobertura de líneas, entre otros:

| Servicio | Cobertura |
|----------|-----------|
| `AutenticarService` | 100 % |
| `GestionPreguntaService` | 90,7 % |
| `CompetenciaService` | 90,5 % |
| `CompletarCuestionarioService` | 90,4 % |
| `PreguntaIAService` | 89,9 % |
| `GestionOpcionRespuestaService` | 86,9 % |
| `GestionPuestoService` | 82,9 % |
| `CandidatoService` | 88,1 % |
| `CandidatoCsvParser` | 92,3 % |

> `MiAppApplicationTests` levanta el contexto completo de Spring, así que necesita la base de datos y las variables de entorno configuradas.

---

## 6. Autenticación

- `POST /login/consultor` y `POST /login/candidato` son públicos y devuelven un **JWT**.
- Los demás endpoints requieren el header `Authorization: Bearer <token>`:
  - `/cuestionario/**` → token de **candidato** (`ROLE_CANDIDATO`).
  - Todo lo demás → token de **consultor** (`ROLE_CONSULTOR`).
- Sin token o con un token inválido se responde `401`. Con un token de otro perfil se responde `403`.

En los ejemplos de abajo, `$TOKEN` es el token del consultor y `$TOKEN_CAND` el del candidato.

---

## 7. Endpoints por caso de uso

Base URL: `http://localhost:8080`

### CU01 — Autenticar usuario

| Método | Ruta | Descripción |
|--------|------|-------------|
| POST | `/login/consultor` | Ingreso del consultor |
| POST | `/login/candidato` | Ingreso del candidato |
| GET | `/login/consultor/sesion` | Datos del consultor logueado |
| POST | `/login/consultor/salir` | Cierre de sesión |

```bash
curl -X POST http://localhost:8080/login/consultor \
  -H "Content-Type: application/json" \
  -d '{"usuario":"ADMIN","contrasenia":"Candidato123"}'

curl -X POST http://localhost:8080/login/candidato \
  -H "Content-Type: application/json" \
  -d '{"tipo":"DNI","documento":"38123456","contrasenia":"Candidato123"}'
```

### CU06 — Importar candidatos

`POST /candidatos/importar`, con `multipart/form-data` y el archivo en el campo `archivo` (máximo 5 MB).

**Formato del CSV** (requerimientos especiales del CU): la primera fila tiene los nombres de las columnas y el separador es punto y coma (`;`). Columnas, en este orden:

```text
Nro candidato;Apellido;Nombre;Nro documento;Tipo documento;Fecha de nacimiento;Género;Nacionalidad;Email;Escolaridad;Eliminado
```

| Columna | Valores | Obligatoria |
|---------|---------|-------------|
| Nro candidato | Hasta 50 caracteres. **Clave única** de cada fila | Sí |
| Apellido, Nombre | Texto | Sí |
| Nro documento | Letras y números, sin puntos | Sí |
| Tipo documento | `DNI`, `LE`, `LC`, `PP` | Sí |
| Fecha de nacimiento | `aaaa-mm-dd` | No |
| Género | `H` / `M` | No |
| Nacionalidad | Código ISO de dos letras (`AR`) o nombre del país (`Argentina`) | No |
| Email, Escolaridad | Texto | No |
| Eliminado | `True` / `False` | Sí |

Qué hace con cada fila, según el nro de candidato:

| Situación | Resultado | Se cuenta en |
|-----------|-----------|--------------|
| No existe y `Eliminado=False` | Se crea el candidato. Su **contraseña provisoria es el nro de documento** (el CSV no trae contraseña) | `creados` |
| Existe y `Eliminado=False` | Se actualizan sus datos (si estaba dado de baja, se reactiva) | `actualizados` |
| Existe, activo, y `Eliminado=True` | Baja lógica | `eliminados` |
| No existe o ya estaba de baja, y `Eliminado=True` | No se hace nada | `omitidos` |

- La importación es **todo o nada** (transaccional): si alguna fila es inválida (columna obligatoria vacía, tipo de documento, fecha o género incorrectos, nro de candidato repetido en el archivo, nombre y apellido que ya tiene otro candidato, etc.) no se importa ninguna y se responde `400` con el error de cada fila.
- Acepta archivos UTF-8 (con o sin BOM) y los que guarda Excel en Windows (Windows-1252), valores entre comillas y fin de línea CRLF.
- Los textos se guardan en MAYÚSCULAS, como en el alta manual.

Archivo de ejemplo: `backend/miApp/database/candidatos_importacion_ejemplo.csv` (actualiza `C-001`, crea `C-004` y `C-005`, y da de baja `C-002` del seed).

```bash
curl -X POST http://localhost:8080/candidatos/importar \
  -H "Authorization: Bearer $TOKEN" \
  -F "archivo=@backend/miApp/database/candidatos_importacion_ejemplo.csv"
# {"creados":2,"actualizados":1,"eliminados":1,"omitidos":0}
```

Respuesta con errores:

```json
{
  "status": 400,
  "mensaje": "El archivo tiene errores. No se importó ningún candidato",
  "errores": [
    { "campo": "Fila 3", "mensaje": "Tipo documento 'XX' no es válido (DNI, LE, LC o PP)" },
    { "campo": "Fila 3", "mensaje": "Fecha de nacimiento '15/01/1990' no tiene el formato aaaa-mm-dd" }
  ]
}
```

ABM individual de candidatos:

| Método | Ruta | Descripción |
|--------|------|-------------|
| POST | `/candidatos` | Alta de un candidato |
| POST | `/candidatos/buscar` | Búsqueda por nombre, apellido o número |
| PUT | `/candidatos/{id}` | Modificación |
| DELETE | `/candidatos/{id}` | Baja lógica |
| GET | `/candidatos/nacionalidades` | Lista de nacionalidades |

### CU09 — Dar de alta puesto

| Método | Ruta | Descripción |
|--------|------|-------------|
| POST | `/Puesto/crear` | Alta de puesto con sus competencias y puntajes |
| POST | `/Puesto/buscar` | Búsqueda por código, nombre o empresa |
| GET | `/Puesto` · `/Puesto/{idPuesto}` | Listado y detalle |
| GET | `/Puesto/{idPuesto}/caracteristicas` | Competencias requeridas |
| PATCH | `/Puesto/modificar/{id}` | Modificación |
| DELETE | `/Puesto/baja/{id}` | Baja lógica |
| PATCH | `/Puesto/{idPuesto}/reactivar` | Reactivación |

```bash
curl -X POST http://localhost:8080/Puesto/crear \
  -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{
        "codigo": "PUE-QA",
        "nombre": "TESTER QA",
        "descripcion": "PRUEBAS FUNCIONALES",
        "empresa": { "id": 1 },
        "caracteristicasPuesto": [
          { "ponderacion": 6, "competencia": { "id": 1 } },
          { "ponderacion": 4, "competencia": { "id": 3 } }
        ]
      }'
```

### CU13 — Dar de alta competencia

| Método | Ruta | Descripción |
|--------|------|-------------|
| POST | `/Competencia/crear` | Alta |
| POST | `/Competencia/buscar` | Búsqueda |
| GET | `/Competencia` · `/Competencia/{id}` | Listado y detalle |
| PATCH | `/Competencia/modificar/{id}` | Modificación |
| DELETE | `/Competencia/eliminar/{id}` | Baja lógica |
| PATCH | `/Competencia/{id}/reactivar` | Reactivación |

```bash
curl -X POST http://localhost:8080/Competencia/crear \
  -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{"codigo":"COMP-COM","nombre":"COMUNICACION","descripcion":"COMUNICACION EFECTIVA"}'
```

### CU17 — Dar de alta factor

| Método | Ruta | Descripción |
|--------|------|-------------|
| POST | `/factor` | Alta |
| POST | `/factor/buscar` | Búsqueda |
| GET | `/factor` · `/factor/{id}` | Listado y detalle |
| GET | `/factor/competencia/{idCompetencia}` | Factores de una competencia |
| PATCH | `/factor/{id}` | Modificación |
| DELETE | `/factor/{id}` | Baja lógica |
| PATCH | `/factor/{id}/reactivar` | Reactivación |

```bash
curl -X POST http://localhost:8080/factor \
  -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{"codigo":"FAC-ORAL","nombre":"COMUNICACION ORAL","descripcion":"EXPRESION VERBAL","nroOrden":1,"competencia_id":1}'
```

### CU20 — Gestionar preguntas

| Método | Ruta | Descripción |
|--------|------|-------------|
| GET | `/Pregunta` | Listado |
| POST | `/Pregunta/buscar` | Búsqueda por competencia, factor o nombre |
| GET | `/Pregunta/{id}` | Detalle |
| PATCH | `/Pregunta/{id}/reactivar` | Reactivación |

```bash
curl -X POST http://localhost:8080/Pregunta/buscar \
  -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{"nombreCompetencia":"JAVA"}'
```

### CU21 — Dar de alta pregunta

`POST /Pregunta/crear`. Las ponderaciones deben cubrir todos los detalles de la opción de respuesta elegida.

```bash
curl -X POST http://localhost:8080/Pregunta/crear \
  -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{
        "competenciaId": 1,
        "idFactor": 1,
        "nombre": "POO-INTERFACES",
        "textoPregunta": "¿UNA CLASE PUEDE IMPLEMENTAR VARIAS INTERFACES?",
        "descripcion": null,
        "idOpcionRespuesta": 1,
        "ponderaciones": [
          { "detalleOpcionRespuestaId": 1, "ponderacion": 10 },
          { "detalleOpcionRespuestaId": 2, "ponderacion": 0 }
        ]
      }'
```

### CU22 — Modificar pregunta

`PATCH /Pregunta/modificar/{id}`. Todos los campos son opcionales.

```bash
curl -X PATCH http://localhost:8080/Pregunta/modificar/1 \
  -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{"textoPregunta":"¿EL ENCAPSULAMIENTO OCULTA EL ESTADO INTERNO DE UN OBJETO?"}'
```

### CU23 — Dar de baja pregunta

`DELETE /Pregunta/eliminar/{id}`. Es una baja lógica y queda registrada en la auditoría.

```bash
curl -X DELETE http://localhost:8080/Pregunta/eliminar/1 -H "Authorization: Bearer $TOKEN"
```

### CU24 — Gestionar opciones de respuesta

| Método | Ruta | Descripción |
|--------|------|-------------|
| GET | `/opcion-respuesta` | Listado |
| POST | `/opcion-respuesta/buscar` | Búsqueda por nombre |
| GET | `/opcion-respuesta/{id}` | Detalle |
| PATCH | `/opcion-respuesta/{id}` | Modificación |
| DELETE | `/opcion-respuesta/{id}` | Baja lógica |

```bash
curl -X POST http://localhost:8080/opcion-respuesta/buscar \
  -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{"nombre":"ESCALA"}'
```

### CU29 — Dar de alta opción de respuesta

```bash
curl -X POST http://localhost:8080/opcion-respuesta \
  -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{
        "nombre": "ACUERDO",
        "descripcion": "ESCALA DE ACUERDO",
        "detalles": [
          { "ordenVisualizacion": 1, "descripcion": "EN DESACUERDO" },
          { "ordenVisualizacion": 2, "descripcion": "NEUTRAL" },
          { "ordenVisualizacion": 3, "descripcion": "DE ACUERDO" }
        ]
      }'
```

### CU25 — Evaluar candidatos

El flujo tiene 4 pasos. El último crea los cuestionarios y devuelve la **clave de ingreso** de cada candidato.

| Paso | Método | Ruta | Body |
|------|--------|------|------|
| 1 | POST | `/evaluar-candidato/candidatos/buscar` | `{"nombre":"LUCIA","apellido":null,"numeroCandidato":null}` |
| 2 | POST | `/evaluar-candidato/candidatos/seleccion` | `{"idsCandidatos":[1,2]}` |
| 3 | POST | `/evaluar-candidato/puesto/verificar` | `{"idPuesto":1}` |
| 4 | POST | `/evaluar-candidato/confirmar` | `{"idsCandidatos":[1,2],"idPuesto":1}` |

```bash
curl -X POST http://localhost:8080/evaluar-candidato/confirmar \
  -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{"idsCandidatos":[1,2],"idPuesto":1}'
```

### CU26 — Completar cuestionario

Primero el candidato ingresa con `POST /login/candidato` y obtiene `$TOKEN_CAND`. Después usa la clave de ingreso que devolvió el CU25.

| Método | Ruta | Descripción |
|--------|------|-------------|
| POST | `/cuestionario/acceder` | Acceso con la clave de ingreso; devuelve el bloque actual |
| PATCH | `/cuestionario/{idCuestionario}/respuestas` | Guardado parcial de respuestas |
| POST | `/cuestionario/{idCuestionario}/finalizar-bloque` | Cierra el bloque y pasa al siguiente o finaliza |

```bash
curl -X POST http://localhost:8080/cuestionario/acceder \
  -H "Authorization: Bearer $TOKEN_CAND" -H "Content-Type: application/json" \
  -d '{"claveIngreso":"<clave-del-CU25>"}'

curl -X POST http://localhost:8080/cuestionario/1/finalizar-bloque \
  -H "Authorization: Bearer $TOKEN_CAND" -H "Content-Type: application/json" \
  -d '{"respuestas":[{"idPreguntaModelo":1,"idOpcionModelo":1},{"idPreguntaModelo":2,"idOpcionModelo":4}]}'
```

### CU28 — Emitir orden de mérito

| Método | Ruta | Descripción |
|--------|------|-------------|
| POST | `/Reporte/puestos/buscar` | Búsqueda de puestos con evaluaciones (`{"codigo":"","nombre":"","empresa":""}`) |
| GET | `/Reporte/puestos/{idPuesto}/evaluaciones` | Evaluaciones del puesto |
| GET | `/Reporte/puestos/{idPuesto}/orden-merito?todas=true` | Orden de mérito de todas las evaluaciones |
| GET | `/Reporte/puestos/{idPuesto}/orden-merito?idsCuestionario=1,2` | Orden de mérito de algunos cuestionarios |

```bash
curl "http://localhost:8080/Reporte/puestos/1/orden-merito?todas=true" -H "Authorization: Bearer $TOKEN"
```

### CU33 — Generar pregunta con IA (opcional)

Requiere `OPENAI_API_KEY`.

| Método | Ruta | Body |
|--------|------|------|
| POST | `/Pregunta/ia/generar` | `{"idFactor":1,"indicaciones":"NIVEL INICIAL"}`; devuelve un borrador |
| POST | `/Pregunta/ia/confirmar` | `{"idFactor":1,"borrador":{...}}`; guarda el borrador revisado |

### Otros endpoints de soporte

| Recurso | Rutas |
|---------|-------|
| Empresas | `GET /Empresa`, `POST /Empresa/crear`, `PUT /Empresa/modificar/{id}`, `POST /Empresa/buscar` |
| Exportar resultados (CSV) | `POST /ExportacionResultados/puestos/buscar`, `GET /ExportacionResultados/puestos/{idPuesto}/candidatos`, `GET /ExportacionResultados/puestos/{idPuesto}/csv` |
| Reporte comparativo | `GET /Reporte/puestos/{idPuesto}/candidatos-completos`, `GET /Reporte/puestos/{idPuesto}/cuestionarios/{idCuestionario}/comparativo` |

---

## 8. Pantallas del frontend por caso de uso

| CU | Ruta en el frontend |
|----|---------------------|
| 01 | `/login/consultor`, `/login/candidato` |
| 06 | `/importar-candidatos` (selección del CSV, indicador de avance y estadística final) · ABM de candidatos en `/candidatos` |
| 09 | `/puestos`, `/puestos/nuevo` |
| 13 | `/administracion/competencias` |
| 17 | `/administracion/factores` |
| 20 – 23 | `/administracion/preguntas` (búsqueda, `/nueva`, `/[id]/modificar`, baja) |
| 24, 29 | `/administracion/opciones-respuesta`, `/administracion/opciones-respuesta/nueva` |
| 25 | `/evaluaciones/nueva` |
| 26 | `/cuestionario` |
| 28 | `/reportes/puestos` → orden de mérito |
| 33 | `/administracion/generar-preguntas` |

---

## 9. Arquitectura y patrones de diseño

El backend está organizado por módulo de dominio (`Candidato`, `Puesto`, `Pregunta`, …). Cada módulo separa sus capas:

- **Controller:** capa de presentación REST. Solo recibe y devuelve DTOs.
- **Service / Gestor:** lógica de negocio, independiente de la presentación.
- **Repository:** acceso a datos con el **patrón DAO**, implementado con interfaces de Spring Data JPA (`JpaRepository` y `JpaSpecificationExecutor`).
- **DTOs** (`*Request` / `*Response`): los controllers no exponen las entidades.

Patrones de diseño implementados (detalle en `documentacion/patrones-de-diseno.docx`):

| Patrón | Tipo | Dónde |
|--------|------|-------|
| **State** | Comportamiento | `EstadoCuestionario/`: estados Activo, En proceso, Completado, Incompleto y Sin contestar, con su máquina de estados |
| **Builder** | Creacional | `ModeloCuestionario/ModeloCuestionarioBuilder` y `ModeloCuestionarioEstandarBuilder` |
| **Factory** | Creacional | `ModeloCuestionario/ModeloCuestionarioBuilderFactory` |
| **Observer** | Comportamiento | `RegistroAuditoria/`: `BajaLogicaRealizada` (evento) y `RegistroAuditoriaObserver` |
| **DAO** | Acceso a datos | Interfaces `*Repository` |

El manejo de errores está centralizado en `ManejoErrores/ApiExceptionHandler`, que devuelve respuestas uniformes con los errores de cada campo.

---

## 10. Documentación

- `documentacion/patrones-de-diseno.docx`: patrones de diseño aplicados.
- `backend/miApp/docx/casos_de_uso_completos_IA.docx`: casos de uso.
- `backend/miApp/CONTRATO_API_FRONTEND.md`: contrato entre la API y el frontend.
- Diagramas de clases (PlantUML): `dao.txt` y `clases solas.txt`.
- `backend/miApp/database/`: script para levantar la base (`levantar_bd.ps1` / `levantar_bd.sh`), esquema (`crear_esquema.sql`), seed (`datos_prueba.sql`) y CSV de ejemplo del CU06.
