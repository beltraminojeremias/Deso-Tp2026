<#
.SYNOPSIS
    Levanta la base de datos del TP: crea la base, las tablas y carga los datos de prueba.

.DESCRIPTION
    1. Crea la base (por defecto diseno_1) si no existe.
    2. Ejecuta crear_esquema.sql (tablas, índices y claves; no hace falta levantar el backend antes).
    3. Ejecuta datos_prueba.sql (empresas, competencias, puestos, candidatos, consultores...).

    La contraseña del usuario de PostgreSQL se toma, en este orden, de PGPASSWORD, de DB_PASSWORD
    (la misma variable que usa el backend) o de pgpass.conf; si no hay ninguna, se pide por consola.

.EXAMPLE
    .\levantar_bd.ps1
.EXAMPLE
    .\levantar_bd.ps1 -Recrear            # borra la base y la vuelve a crear desde cero
.EXAMPLE
    .\levantar_bd.ps1 -SinDatos           # solo crea las tablas, sin el seed
#>
param(
    [string]$Base = "diseno_1",
    [string]$Usuario = "postgres",
    [string]$Servidor = "localhost",
    [int]$Puerto = 5432,
    [switch]$Recrear,
    [switch]$SinDatos
)

$ErrorActionPreference = "Stop"
$carpeta = $PSScriptRoot

function Write-Paso([string]$texto) { Write-Host "==> $texto" -ForegroundColor Cyan }
function Stop-ConError([string]$texto) { Write-Host "ERROR: $texto" -ForegroundColor Red; exit 1 }

# --- psql -----------------------------------------------------------------------------------
$psql = (Get-Command psql -ErrorAction SilentlyContinue).Source
if (-not $psql) {
    $psql = Get-ChildItem "C:\Program Files\PostgreSQL\*\bin\psql.exe" -ErrorAction SilentlyContinue |
        Sort-Object FullName -Descending | Select-Object -First 1 -ExpandProperty FullName
}
if (-not $psql) {
    Stop-ConError "No se encontró psql. Agregá la carpeta bin de PostgreSQL al PATH (por ejemplo C:\Program Files\PostgreSQL\16\bin)."
}

# --- contraseña -----------------------------------------------------------------------------
$pgpass = Join-Path $env:APPDATA "postgresql\pgpass.conf"
if (-not $env:PGPASSWORD) {
    if ($env:DB_PASSWORD) {
        $env:PGPASSWORD = $env:DB_PASSWORD
    } elseif (-not (Test-Path $pgpass)) {
        $segura = Read-Host "Contraseña del usuario '$Usuario' de PostgreSQL" -AsSecureString
        $env:PGPASSWORD = [System.Net.NetworkCredential]::new("", $segura).Password
    }
}
# Los scripts .sql están en UTF-8 (acentos y eñes del seed).
$env:PGCLIENTENCODING = "UTF8"

$conexion = @("-h", $Servidor, "-p", "$Puerto", "-U", $Usuario, "-w", "-v", "ON_ERROR_STOP=1", "-q")

function Invoke-Psql([string]$baseDestino, [string[]]$argumentos) {
    $salida = & $psql @conexion -d $baseDestino @argumentos 2>&1
    if ($LASTEXITCODE -ne 0) {
        $salida | ForEach-Object { Write-Host $_ -ForegroundColor Red }
        Stop-ConError "psql terminó con error (base '$baseDestino')."
    }
    return $salida
}

# --- 1. base --------------------------------------------------------------------------------
Write-Paso "Conectando a PostgreSQL en ${Servidor}:$Puerto como '$Usuario'"
$existe = (Invoke-Psql "postgres" @("-tAc", "SELECT 1 FROM pg_database WHERE datname = '$Base'")) -join ""

if ($existe -eq "1" -and $Recrear) {
    Write-Paso "Borrando la base '$Base' (-Recrear)"
    Invoke-Psql "postgres" @("-c", "DROP DATABASE `"$Base`" WITH (FORCE)") | Out-Null
    $existe = ""
}

if ($existe -eq "1") {
    $tieneTablas = (Invoke-Psql $Base @("-tAc", "SELECT 1 FROM information_schema.tables WHERE table_schema = 'public' AND table_name = 'candidato'")) -join ""
    if ($tieneTablas -eq "1") {
        Stop-ConError "La base '$Base' ya tiene tablas. Para empezar de cero ejecutá: .\levantar_bd.ps1 -Recrear"
    }
    Write-Paso "La base '$Base' ya existe y está vacía"
} else {
    Write-Paso "Creando la base '$Base'"
    Invoke-Psql "postgres" @("-c", "CREATE DATABASE `"$Base`" ENCODING 'UTF8' TEMPLATE template0") | Out-Null
}

# --- 2. esquema -----------------------------------------------------------------------------
Write-Paso "Creando tablas, índices y claves (crear_esquema.sql)"
Invoke-Psql $Base @("-f", (Join-Path $carpeta "crear_esquema.sql")) | Out-Null

# --- 3. datos de prueba ---------------------------------------------------------------------
if ($SinDatos) {
    Write-Paso "Se omiten los datos de prueba (-SinDatos)"
} else {
    Write-Paso "Cargando datos de prueba (datos_prueba.sql)"
    Invoke-Psql $Base @("-f", (Join-Path $carpeta "datos_prueba.sql")) | Out-Null
}

Write-Host ""
Write-Host "Base '$Base' lista." -ForegroundColor Green
if (-not $SinDatos) {
    Write-Host "Consultor: ADMIN / Candidato123   ·   Candidatos: DNI 38123456 / Candidato123"
}
Write-Host "Siguiente paso: levantar el backend (ver README, sección 3)."
