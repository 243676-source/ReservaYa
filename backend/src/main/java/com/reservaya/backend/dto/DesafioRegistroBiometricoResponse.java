package com.reservaya.backend.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(description = "Datos para navigator.credentials.create() (WebAuthn)")
public record DesafioRegistroBiometricoResponse(
        @Schema(description = "Desafío aleatorio en base64url (expira en 2 minutos)") String challenge,
        @Schema(description = "Id del relying party (dominio)", example = "localhost") String rpId,
        @Schema(example = "ReservaYa") String rpNombre,
        @Schema(description = "Identificador opaco del usuario en base64url") String usuarioId,
        @Schema(example = "mariana@ejemplo.com") String nombreUsuario,
        @Schema(example = "Mariana López") String nombreVisible,
        @Schema(description = "Credenciales ya registradas (para no duplicarlas)") List<String> credencialesExcluidas,
        @Schema(example = "120000") long timeoutMs
) {
}
