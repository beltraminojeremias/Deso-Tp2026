package com.diseno.miApp.autenticador;

public record AutenticarConsultorResponse(
        String token,
        Long idConsultor,
        String nombreConsultor) {
}
