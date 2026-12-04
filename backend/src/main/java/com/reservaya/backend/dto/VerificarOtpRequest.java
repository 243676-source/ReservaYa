package com.reservaya.backend.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@Schema(description = "Código OTP para verificar la cuenta")
public record VerificarOtpRequest(
        @Schema(description = "Correo de la cuenta", example = "mariana@ejemplo.com")
        @NotBlank(message = "El correo es obligatorio")
        @Size(max = 150, message = "El correo no puede pasar de 150 caracteres")
        @Pattern(regexp = Patrones.CORREO, message = "El correo no tiene un formato válido")
        String correoElectronico,

        @Schema(description = "Código de 6 dígitos recibido por correo", example = "482913")
        @NotBlank(message = "El código es obligatorio")
        @Pattern(regexp = Patrones.CODIGO_OTP, message = "El código debe tener 6 dígitos")
        String codigo
) {
}
