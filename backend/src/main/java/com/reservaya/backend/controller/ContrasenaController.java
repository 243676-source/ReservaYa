package com.reservaya.backend.controller;

import com.reservaya.backend.dto.MensajeResponse;
import com.reservaya.backend.dto.RecuperacionPasswordRequest;
import com.reservaya.backend.dto.RespuestaApi;
import com.reservaya.backend.dto.RestablecerPasswordRequest;
import com.reservaya.backend.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/contrasenas")
@Tag(name = "Contraseñas", description = "Recuperación y restablecimiento de la contraseña")
public class ContrasenaController {

    private final AuthService authService;

    public ContrasenaController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/recuperacion")
    @ResponseStatus(HttpStatus.ACCEPTED)
    @Operation(summary = "Solicitar la recuperación de la contraseña",
            description = "Envía un código OTP al correo. Siempre responde lo mismo, exista o no la cuenta.")
    public RespuestaApi<MensajeResponse> recuperar(@Valid @RequestBody RecuperacionPasswordRequest req) {
        return RespuestaApi.ok(authService.solicitarRecuperacion(req.correoElectronico()));
    }

    @PatchMapping("/restablecimiento")
    @Operation(summary = "Restablecer la contraseña con el código OTP",
            description = "Cambia la contraseña y cierra todas las sesiones abiertas de la cuenta.")
    public RespuestaApi<MensajeResponse> restablecer(@Valid @RequestBody RestablecerPasswordRequest req) {
        return RespuestaApi.ok(authService.restablecer(req));
    }
}
