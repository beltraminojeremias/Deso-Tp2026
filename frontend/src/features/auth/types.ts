import type { TipoDocumento } from "@/shared/types/enums";

export type CandidateLoginRequest = { tipo: TipoDocumento; documento: string; contrasenia: string };
export type ConsultantLoginRequest = { usuario: string; contrasenia: string };
export type LoginResponse = { token: string; idCandidato: number; nombreCandidato: string };
export type ConsultantSession = { idConsultor: number; nombreConsultor: string };
export type ConsultantLoginResponse = ConsultantSession & { token: string };
