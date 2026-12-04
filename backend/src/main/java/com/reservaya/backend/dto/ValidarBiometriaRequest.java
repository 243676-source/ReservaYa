package com.reservaya.backend.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@Schema(description = "Resultado de navigator.credentials.get(). Todos los binarios en base64url")
public record ValidarBiometriaRequest(
        @Schema(description = "credential.rawId")
        @NotBlank(message = "El id de la credencial es obligatorio")
        @Size(max = 512, message = "El id de la credencial es demasiado largo")
        @Pattern(regexp = Patrones.BASE64URL, message = "El id de la credencial debe estar en base64url")
        String credencialId,

        @Schema(description = "response.clientDataJSON")
        @NotBlank(message = "clientDataJSON es obligatorio")
        @Size(max = 4096, message = "clientDataJSON es demasiado largo")
        @Pattern(regexp = Patrones.BASE64URL, message = "clientDataJSON debe estar en base64url")
        String clientDataJSON,

        @Schema(description = "response.authenticatorData")
        @NotBlank(message = "authenticatorData es obligatorio")
        @Size(max = 4096, message = "authenticatorData es demasiado largo")
        @Pattern(regexp = Patrones.BASE64URL, message = "authenticatorData debe estar en base64url")
        String authenticatorData,

        @Schema(description = "response.signature")
        @NotBlank(message = "La firma es obligatoria")
        @Size(max = 1024, message = "La firma es demasiado larga")
        @Pattern(regexp = Patrones.BASE64URL, message = "La firma debe estar en base64url")
        String firma
) {
}
