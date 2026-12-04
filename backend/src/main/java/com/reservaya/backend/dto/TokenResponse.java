package com.reservaya.backend.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Tokens devueltos al iniciar sesión, verificar la cuenta o renovar el acceso")
public record TokenResponse(

        @Schema(description = "JWT que se manda en cada petición protegida: Authorization: Bearer <token>",
                example = "eyJhbGciOiJIUzM4NCJ9.eyJzdWIiOi...")
        String accessToken,

        @Schema(description = "Tipo de token", example = "Bearer")
        String tokenType,

        @Schema(description = "Segundos que faltan para que el access token expire", example = "900")
        long expiraEn,

        @Schema(description = "Token opaco para pedir un access token nuevo en POST /api/v1/tokens/renovacion. "
                + "Es de un solo uso: cada renovación devuelve uno nuevo.",
                example = "u2C1yX0q...")
        String refreshToken,

        @Schema(description = "Rol de la cuenta", example = "cliente", allowableValues = {"cliente", "proveedor"})
        String rol
) {
}
