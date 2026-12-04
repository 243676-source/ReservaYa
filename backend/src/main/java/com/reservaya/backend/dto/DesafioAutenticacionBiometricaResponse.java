package com.reservaya.backend.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(description = "Datos para navigator.credentials.get() (WebAuthn)")
public record DesafioAutenticacionBiometricaResponse(
        @Schema(description = "Desafío aleatorio en base64url (expira en 2 minutos)") String challenge,
        @Schema(example = "localhost") String rpId,
        @Schema(description = "Ids de credenciales permitidas (vacío = cualquiera guardada en el dispositivo)")
        List<String> credencialesPermitidas,
        @Schema(example = "120000") long timeoutMs
) {
}
