package com.reservaya.backend.dto;

import com.reservaya.backend.entity.Usuario;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

@Schema(description = "Datos de un usuario. Nunca incluye la contraseña")
public record UsuarioResponse(

        @Schema(description = "Identificador único", example = "1")
        Long id,

        @Schema(description = "Nombre completo", example = "Mariana López")
        String nombreCompleto,

        @Schema(description = "Correo electrónico", example = "mariana@ejemplo.com")
        String correoElectronico,

        @Schema(description = "Rol de la cuenta", example = "cliente", allowableValues = {"cliente", "proveedor"})
        String rol,

        @Schema(description = "Estado de la cuenta", example = "activo",
                allowableValues = {"pendiente_verificacion", "activo", "inactivo"})
        String estado,

        @Schema(description = "Fecha de creación (UTC)", example = "2026-11-20T01:12:08.557916Z")
        Instant creadoEn
) {
    public static UsuarioResponse de(Usuario u) {
        return new UsuarioResponse(
                u.getId(),
                u.getNombreCompleto(),
                u.getCorreoElectronico(),
                u.getRol().getEtiqueta(),
                u.getEstado().name().toLowerCase(),
                u.getCreadoEn());
    }
}