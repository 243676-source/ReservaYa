package com.reservaya.backend.dto;

import com.reservaya.backend.entity.Servicio;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;

@Schema(description = "Datos de un servicio")
public record ServicioResponse(
        Long id,
        @Schema(description = "Id del negocio al que pertenece") Long negocioId,
        String nombre,
        String descripcion,
        @Schema(description = "Duración en minutos") Integer duracionMinutos,
        BigDecimal precio
) {
    public static ServicioResponse de(Servicio s) {
        return new ServicioResponse(
                s.getId(),
                s.getNegocio().getId(),
                s.getNombre(),
                s.getDescripcion(),
                s.getDuracionMinutos(),
                s.getPrecio());
    }
}