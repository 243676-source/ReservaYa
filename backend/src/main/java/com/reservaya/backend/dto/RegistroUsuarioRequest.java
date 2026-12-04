package com.reservaya.backend.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@Schema(description = "Datos para registrar una cuenta nueva")
public record RegistroUsuarioRequest(

        @Schema(description = "Nombre completo (solo letras, espacios, puntos, apóstrofes y guiones)",
                example = "Mariana López", requiredMode = Schema.RequiredMode.REQUIRED,
                minLength = 2, maxLength = 100)
        @NotBlank(message = "El nombre es obligatorio")
        @Size(min = 2, max = 100, message = "El nombre debe tener entre 2 y 100 caracteres")
        @Pattern(regexp = Patrones.NOMBRE_PERSONA,
                message = "El nombre solo puede contener letras, espacios, puntos, apóstrofes y guiones")
        String nombreCompleto,

        @Schema(description = "Correo electrónico (único en el sistema)", example = "mariana@ejemplo.com",
                requiredMode = Schema.RequiredMode.REQUIRED, maxLength = 150)
        @NotBlank(message = "El correo es obligatorio")
        @Size(max = 150, message = "El correo no puede pasar de 150 caracteres")
        @Pattern(regexp = Patrones.CORREO, message = "El correo no tiene un formato válido")
        @DominioCorreoValido
        String correoElectronico,

        @Schema(description = "Contraseña: de 12 a 72 caracteres, con una mayúscula, un número y un carácter especial, sin espacios",
                example = "PasswordSegura123!", requiredMode = Schema.RequiredMode.REQUIRED,
                format = "password", minLength = 12, maxLength = 72)
        @NotBlank(message = "La contraseña es obligatoria")
        @Size(min = 12, max = 72, message = "La contraseña debe tener entre 12 y 72 caracteres")
        @Pattern(regexp = Patrones.PASSWORD,
                message = "La contraseña debe incluir una mayúscula, un número y un carácter especial, y no puede tener espacios")
        String password,

        @Schema(description = "Rol de la cuenta. Si no se envía, será cliente", example = "cliente",
                requiredMode = Schema.RequiredMode.NOT_REQUIRED,
                allowableValues = {"cliente", "proveedor"}, defaultValue = "cliente")
        @Pattern(regexp = "^(cliente|proveedor)$", message = "El rol debe ser 'cliente' o 'proveedor'")
        String rol
) {
}