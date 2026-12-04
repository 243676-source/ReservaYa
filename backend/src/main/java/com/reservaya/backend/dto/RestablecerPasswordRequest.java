package com.reservaya.backend.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@Schema(description = "Datos para restablecer la contraseña con el código recibido por correo")
public record RestablecerPasswordRequest(
        @Schema(description = "Correo de la cuenta", example = "mariana@ejemplo.com")
        @NotBlank(message = "El correo es obligatorio")
        @Size(max = 150, message = "El correo no puede pasar de 150 caracteres")
        @Pattern(regexp = Patrones.CORREO, message = "El correo no tiene un formato válido")
        String correoElectronico,

        @Schema(description = "Código de 6 dígitos recibido por correo", example = "482913")
        @NotBlank(message = "El código es obligatorio")
        @Pattern(regexp = Patrones.CODIGO_OTP, message = "El código debe tener 6 dígitos")
        String codigo,

        @Schema(description = "Nueva contraseña: de 12 a 72 caracteres, con una mayúscula, un número y un carácter especial",
                example = "NuevaPassword123!", format = "password")
        @NotBlank(message = "La nueva contraseña es obligatoria")
        @Size(min = 12, max = 72, message = "La contraseña debe tener entre 12 y 72 caracteres")
        @Pattern(regexp = Patrones.PASSWORD,
                message = "La contraseña debe incluir una mayúscula, un número y un carácter especial, y no puede tener espacios")
        String nuevaPassword
) {
}
