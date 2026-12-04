package com.reservaya.backend.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Refresh token para obtener un access token nuevo")
public record RenovarTokenRequest(
        @Schema(description = "Refresh token recibido al iniciar sesión", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank(message = "El refresh token es obligatorio")
        @Size(max = 200, message = "El refresh token no es válido")
        String refreshToken
) {
}
