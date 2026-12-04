package com.reservaya.backend.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@Schema(description = "Resultado de navigator.credentials.create(). Todos los binarios en base64url")
public record ConfirmarRegistroBiometricoRequest(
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

        @Schema(description = "response.getPublicKey(): clave pública SubjectPublicKeyInfo (DER)")
        @NotBlank(message = "La clave pública es obligatoria")
        @Size(max = 1024, message = "La clave pública es demasiado larga")
        @Pattern(regexp = Patrones.BASE64URL, message = "La clave pública debe estar en base64url")
        String clavePublica,

        @Schema(description = "response.getPublicKeyAlgorithm(): -7 (ES256), -257 (RS256) o -8 (EdDSA)", example = "-7")
        @NotNull(message = "El algoritmo es obligatorio")
        Integer algoritmo,

        @Schema(description = "Nombre para reconocer el dispositivo", example = "Laptop de Mariana")
        @Size(max = 100, message = "El nombre del dispositivo no puede pasar de 100 caracteres")
        @Pattern(regexp = Patrones.TEXTO_LIBRE, message = "El nombre no puede contener los signos < ni >")
        String nombreDispositivo
) {
}
