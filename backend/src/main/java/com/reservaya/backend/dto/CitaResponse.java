package com.reservaya.backend.dto;

import com.reservaya.backend.entity.Cita;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

@Schema(description = "Datos de una cita")
public record CitaResponse(
        Long id,
        @Schema(description = "Id del cliente que agendó la cita") Long usuarioId,
        @Schema(description = "Nombre del cliente que agendó la cita") String clienteNombre,
        Long servicioId,
        String servicioNombre,
        Long negocioId,
        String negocioNombre,
        @Schema(description = "Dirección del negocio") String negocioDireccion,
        @Schema(description = "Precio del servicio") java.math.BigDecimal precio,
        @Schema(type = "string", example = "2026-12-01T10:00:00") LocalDateTime fechaHoraInicio,
        @Schema(type = "string", example = "2026-12-01T10:30:00") LocalDateTime fechaHoraFin,
        @Schema(description = "PENDIENTE, CONFIRMADA, RECHAZADA o CANCELADA", example = "PENDIENTE") String estado,
        String notas
) {
    public static CitaResponse de(Cita c) {
        return new CitaResponse(
                c.getId(),
                c.getUsuario().getId(),
                c.getUsuario().getNombreCompleto(),
                c.getServicio().getId(),
                c.getServicio().getNombre(),
                c.getServicio().getNegocio().getId(),
                c.getServicio().getNegocio().getNombre(),
                c.getServicio().getNegocio().getDireccion(),
                c.getServicio().getPrecio(),
                c.getFechaHoraInicio(),
                c.getFechaHoraFin(),
                c.getEstado().name(),
                c.getNotas());
    }
}