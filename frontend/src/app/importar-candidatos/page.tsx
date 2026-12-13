"use client";

import { useState, type FormEvent } from "react";
import { useRouter } from "next/navigation";
import { importCandidates } from "@/features/candidates/service";
import type { CandidateImportResult } from "@/features/candidates/types";
import { useAction } from "@/shared/hooks/use-action";
import { Button, ErrorMessage, Notice, PageHeader, Panel, ValidationSummary } from "@/shared/ui";

const columns = [
  "Nro candidato",
  "Apellido",
  "Nombre",
  "Nro documento",
  "Tipo documento (DNI, LE, LC, PP)",
  "Fecha de nacimiento (aaaa-mm-dd)",
  "Género (H/M)",
  "Nacionalidad (código ISO, p. ej. AR, o nombre del país)",
  "Email",
  "Escolaridad",
  "Eliminado (True/False)",
];

const MAX_SIZE_BYTES = 5 * 1024 * 1024;

export default function CandidateImportPage() {
  const router = useRouter();
  const [file, setFile] = useState<File | null>(null);
  const [errors, setErrors] = useState<string[]>([]);
  const [result, setResult] = useState<CandidateImportResult | null>(null);
  const { isPending, error, run, clear } = useAction();

  function selectFile(selected: File | null) {
    clear();
    setResult(null);
    setFile(selected);
    setErrors([]);
  }

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!file) {
      setErrors(["Seleccioná el archivo CSV a importar."]);
      return;
    }
    if (!file.name.toLowerCase().endsWith(".csv")) {
      setErrors(["El archivo debe tener extensión .csv."]);
      return;
    }
    if (file.size > MAX_SIZE_BYTES) {
      setErrors(["El archivo supera el tamaño máximo de 5 MB."]);
      return;
    }
    setErrors([]);
    const response = await run(() => importCandidates(file));
    if (response) setResult(response);
  }

  if (result) {
    return <>
      <PageHeader eyebrow="Consultor · CU006" title="Importación realizada con éxito" description={file ? `Archivo: ${file.name}` : undefined} />
      <Panel title="Estadística de la importación">
        <dl className="grid gap-4 sm:grid-cols-3">
          <Stat label="Candidatos creados" value={result.creados} />
          <Stat label="Candidatos actualizados" value={result.actualizados} />
          <Stat label="Candidatos eliminados" value={result.eliminados} />
        </dl>
        {result.omitidos > 0 && <Notice tone="info">{result.omitidos} {result.omitidos === 1 ? "fila marcada" : "filas marcadas"} como eliminada no {result.omitidos === 1 ? "tuvo" : "tuvieron"} efecto porque el candidato no existía o ya estaba dado de baja.</Notice>}
        <div className="mt-5"><Button onClick={() => router.push("/consultor")}>Aceptar</Button></div>
      </Panel>
    </>;
  }

  return <>
    <PageHeader eyebrow="Consultor · CU006" title="Importar candidatos" description="Seleccioná el archivo CSV exportado del sistema de gestión de candidatos y CV." />
    <Panel title="Archivo a importar">
      <form onSubmit={submit} className="grid gap-4">
        <label className="block text-sm font-medium text-slate-700">
          Archivo CSV
          <input
            type="file"
            accept=".csv,text/csv"
            disabled={isPending}
            onChange={(event) => selectFile(event.target.files?.[0] ?? null)}
            className="mt-1 block w-full rounded-lg border border-[var(--color-border)] bg-white px-3 py-2 text-sm file:mr-4 file:rounded-md file:border-0 file:bg-[var(--color-brand-soft)] file:px-3 file:py-1.5 file:font-semibold file:text-[var(--color-brand)]"
          />
        </label>
        <ValidationSummary errors={errors} />
        <ErrorMessage error={error} />
        {isPending && <div role="status" className="flex items-center gap-3 rounded-lg border border-blue-200 bg-blue-50 p-4 text-sm text-blue-900">
          <span className="h-5 w-5 animate-spin rounded-full border-2 border-blue-300 border-t-blue-700" aria-hidden />
          Importando candidatos… esto puede tardar algunos segundos.
        </div>}
        <div className="flex flex-wrap gap-2">
          <Button type="submit" disabled={isPending || !file}>{isPending ? "Importando…" : "Importar"}</Button>
          <Button type="button" variant="secondary" disabled={isPending} onClick={() => router.push("/consultor")}>Cancelar</Button>
        </div>
      </form>
    </Panel>
    <Panel title="Formato del archivo" className="mt-6" description="La primera fila contiene los nombres de las columnas, separadas por punto y coma (;). El nro de candidato es la clave única de cada fila.">
      <ol className="list-inside list-decimal space-y-1 text-sm text-slate-700">{columns.map((column) => <li key={column}>{column}</li>)}</ol>
      <p className="mt-4 text-sm leading-6 text-slate-600">Si el nro de candidato no existe se crea el candidato (su contraseña provisoria es el nro de documento); si existe se actualizan sus datos; si <strong>Eliminado</strong> es True se da de baja. Si alguna fila tiene errores no se importa ninguna y se informa el detalle por fila.</p>
    </Panel>
  </>;
}

function Stat({ label, value }: { label: string; value: number }) {
  return <div className="rounded-lg border border-[var(--color-border)] bg-slate-50 p-4"><dt className="text-sm text-slate-600">{label}</dt><dd className="mt-1 text-3xl font-bold tracking-tight">{value}</dd></div>;
}
