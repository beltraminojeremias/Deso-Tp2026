import { FeatureUnavailableError } from "@/shared/api/errors";

export type CapabilityState = "available" | "partial" | "unavailable";

export const capabilities = {
  candidates: { state: "partial", reason: "La API existe; revisar validaciones y semántica del PUT." },
  companies: { state: "partial", reason: "La API existe; no ofrece listado general y la modificación necesita validar nombre." },
  competencies: { state: "partial", reason: "La API existe; reglas y auditoría requieren revisión con el enunciado." },
  factors: { state: "partial", reason: "La API existe; la validación de nroOrden requiere revisión." },
  questions: { state: "partial", reason: "La API existe; el contrato de búsqueda y algunas reglas necesitan revisión." },
  answerOptions: { state: "partial", reason: "La API existe; la edición no permite agregar o quitar detalles." },
  positions: { state: "partial", reason: "La API existe; el alta/modificación usa relaciones como objetos anidados." },
  evaluations: { state: "available", reason: "" },
  reports: { state: "partial", reason: "Hay resumen y orden de mérito; revisar fórmula y filtros." },
  consultantLogin: { state: "available", reason: "" },
  candidateLogin: { state: "available", reason: "" },
  questionnaires: { state: "available", reason: "" },
  csvImport: { state: "available", reason: "CU006 importa candidatos desde un CSV separado por punto y coma y devuelve la estadística de creados, actualizados y eliminados." },
  csvExport: { state: "available", reason: "CU007 permite buscar puestos y candidatos con evaluaciones completas y descargar sus resultados en CSV." },
  comparativeReport: { state: "available", reason: "" },
  questionnaireClosing: { state: "available", reason: "" },
  aiQuestionGeneration: { state: "available", reason: "" },
} as const satisfies Record<string, { state: CapabilityState; reason: string }>;

export type CapabilityId = keyof typeof capabilities;

export function assertCapabilityAvailable(id: CapabilityId): void {
  const capability: { state: CapabilityState; reason: string } = capabilities[id];
  if (capability.state === "unavailable") {
    throw new FeatureUnavailableError(id, capability.reason);
  }
}

export function getCapabilityMessage(id: CapabilityId): string | null {
  const capability: { state: CapabilityState; reason: string } = capabilities[id];
  return capability.state === "unavailable" ? capability.reason : null;
}
