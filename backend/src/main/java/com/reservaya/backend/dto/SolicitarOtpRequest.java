package com.reservaya.backend.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@Schema(description = "Solicitud de un código OTP que se envía al correo")
public record SolicitarOtpRequest(
        @Schema(description = "Correo de la cuenta", example = "mariana@ejemplo.com")
        @NotBlank(message = "El correo es obligatorio")
        @Size(max = 150, message = "El correo no puede pasar de 150 caracteres")
        @Pattern(regexp = Patrones.CORREO, message = "El correo no tiene un formato válido")
        String correoElectronico,

        @Schema(description = "Para qué se usará el código. Por defecto: verificacion",
                example = "verificacion", allowableValues = {"verificacion", "recuperacion"})
        @Pattern(regexp = "^(verificacion|recuperacion)$", message = "El propósito debe ser 'verificacion' o 'recuperacion'")
        String proposito
) {
}
