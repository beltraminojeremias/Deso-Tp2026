package com.diseno.miApp.autenticador;

import com.diseno.miApp.Consultor.ConsultorSesionResponse;
import com.diseno.miApp.Consultor.ConsultorService;
import com.diseno.miApp.JWT.JwtService;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/login")
public class AutenticarController {
    private final AutenticarService autenticarService;
    private final ConsultorService consultorService;
    private final JwtService jwtService;

    public AutenticarController(
            AutenticarService service,
            ConsultorService consultorService,
            JwtService jwtService) {
        this.autenticarService=service;
        this.consultorService = consultorService;
        this.jwtService = jwtService;
    }
  @PostMapping("/candidato")
    public AutenticarResponse autenticarCandidato(
            @Valid @RequestBody AutenticarCandidatoRequest request
  ){
      return autenticarService.autenticarCandidato(request);
  }
  @PostMapping("/consultor")
    public AutenticarConsultorResponse ingresarConsultor(
            @Valid @RequestBody AutenticarConsultorRequest request
  ){
        ConsultorSesionResponse consultor =
                consultorService.autenticar(
                        request.usuario(), request.contrasenia());
        return new AutenticarConsultorResponse(
                jwtService.generarTokenConsultor(consultor.idConsultor()),
                consultor.idConsultor(),
                consultor.nombreConsultor());
  }

  @GetMapping("/consultor/sesion")
  public ConsultorSesionResponse obtenerSesionConsultor(
          Authentication authentication) {
      return consultorService.buscarParaSesion(
              Long.valueOf(authentication.getName()));
  }

  // Con JWT la sesión se cierra en el frontend descartando el token.
  @PostMapping("/consultor/salir")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void cerrarSesionConsultor() {
  }
}
