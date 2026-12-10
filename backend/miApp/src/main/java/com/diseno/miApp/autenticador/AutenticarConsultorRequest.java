package com.diseno.miApp.autenticador;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AutenticarConsultorRequest(
        @NotBlank(message = "Ingresá tu usuario")
        @Size(max = 15, message = "El usuario no puede superar 15 caracteres")
        String usuario,
        @NotBlank(message = "Ingresá tu contraseña")
        @Size(max = 20, message = "La contraseña no puede superar 20 caracteres")
        String contrasenia) {
}
