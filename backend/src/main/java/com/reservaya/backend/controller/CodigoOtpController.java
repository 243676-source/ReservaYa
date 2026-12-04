package com.reservaya.backend.controller;

import com.reservaya.backend.dto.MensajeResponse;
import com.reservaya.backend.dto.RespuestaApi;
import com.reservaya.backend.dto.SolicitarOtpRequest;
import com.reservaya.backend.dto.TokenResponse;
import com.reservaya.backend.dto.VerificarOtpRequest;
import com.reservaya.backend.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/codigos-otp")
@Tag(name = "Códigos OTP", description = "Verificación de la cuenta con un código enviado al correo")
public class CodigoOtpController {

    private final AuthService authService;

    public CodigoOtpController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    @Operation(summary = "Solicitar (o reenviar) un código OTP",
            description = "Envía un código de 6 dígitos que vence en 10 minutos. Siempre responde lo mismo, "
                    + "exista o no el correo, para no revelar qué cuentas están registradas.")
    public RespuestaApi<MensajeResponse> solicitar(@Valid @RequestBody SolicitarOtpRequest req) {
        return RespuestaApi.ok(authService.solicitarOtp(req));
    }

    @PostMapping("/verificacion")
    @Operation(summary = "Verificar la cuenta con el código OTP",
            description = "Activa la cuenta y devuelve los tokens de sesión. Máximo 5 intentos por código.")
    public RespuestaApi<TokenResponse> verificar(@Valid @RequestBody VerificarOtpRequest req) {
        return RespuestaApi.ok(authService.verificarCuenta(req));
    }
}
