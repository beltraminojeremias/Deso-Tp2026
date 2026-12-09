"use client";

import { useState, type FormEvent } from "react";
import { useRouter } from "next/navigation";
import { useConsultantLogin } from "@/features/auth/hooks";
import {
  Button,
  ErrorMessage,
  Field,
  PageHeader,
  Panel,
  ValidationSummary,
} from "@/shared/ui";

// Límites del LDAP según el CU01.
const MAX_USUARIO = 15;
const MAX_CONTRASENIA = 20;

export default function ConsultantLoginPage() {
  const router = useRouter();
  const login = useConsultantLogin();
  const [usuario, setUsuario] = useState("");
  const [contrasenia, setContrasenia] = useState("");
  const [errors, setErrors] = useState<string[]>([]);

  async function submit(event: FormEvent) {
    event.preventDefault();
    const usuarioIngresado = usuario.trim();
    const nextErrors: string[] = [];
    if (!usuarioIngresado) nextErrors.push("Ingresá tu usuario.");
    if (!contrasenia) nextErrors.push("Ingresá tu contraseña.");
    setErrors(nextErrors);
    if (nextErrors.length) return;

    const session = await login.execute({ usuario: usuarioIngresado, contrasenia });
    if (!session) {
      // CU01 5.A.3: ante credenciales inválidas se blanquean los campos.
      setUsuario("");
      setContrasenia("");
      return;
    }

    sessionStorage.setItem("consultant-session", JSON.stringify({ token: session.token, nombreConsultor: session.nombreConsultor }));
    sessionStorage.setItem("consultant-name", session.nombreConsultor);
    router.push("/consultor");
  }

  return (
    <>
      <PageHeader
        eyebrow="Ingreso de consultor"
        title="Iniciá sesión"
        description="Ingresá tu usuario y contraseña de la organización."
      />
      <Panel title="Datos de acceso">
        <form noValidate onSubmit={submit} className="grid max-w-xl gap-4">
          <Field
            label="Usuario *"
            autoComplete="username"
            autoCapitalize="characters"
            spellCheck={false}
            maxLength={MAX_USUARIO}
            value={usuario}
            onChange={(event) => {
              // El identificador se ingresa SIEMPRE en mayúsculas (CU01).
              setUsuario(event.target.value.toUpperCase());
              setErrors([]);
              login.clear();
            }}
            placeholder="Ingresá tu usuario"
          />
          <Field
            label="Contraseña *"
            type="password"
            autoComplete="current-password"
            maxLength={MAX_CONTRASENIA}
            value={contrasenia}
            onChange={(event) => {
              setContrasenia(event.target.value);
              setErrors([]);
              login.clear();
            }}
          />
          <ValidationSummary errors={errors} />
          <ErrorMessage error={login.error} />
          <Button disabled={login.isPending}>
            {login.isPending ? "Verificando…" : "Ingresar"}
          </Button>
        </form>
      </Panel>
    </>
  );
}
