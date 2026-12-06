package com.reservaya.backend.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.reservaya.backend.entity.Negocio;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalTime;

@Schema(description = "Datos de un negocio")
public record NegocioResponse(
        Long id,
        String nombre,
        @Schema(description = "Identificador del link público del negocio: /b/{slug}", example = "barberia-la-marimba")
        String slug,
        String descripcion,
        String categoria,
        String direccion,
        Double latitud,
        Double longitud,
        String telefono,
        @Schema(type = "string", example = "09:00:00") LocalTime horaApertura,
        @Schema(type = "string", example = "19:00:00") LocalTime horaCierre,
        @Schema(description = "Id del usuario proveedor dueño del negocio") Long propietarioId,
        @JsonInclude(JsonInclude.Include.NON_NULL)
        @Schema(description = "Distancia en km al punto buscado (solo en /negocios/cercanos)", example = "1.25")
        Double distanciaKm
) {
    public static NegocioResponse de(Negocio n) {
        return conDistancia(n, null);
    }

    public static NegocioResponse conDistancia(Negocio n, Double distanciaKm) {
        Double distancia = distanciaKm == null ? null : Math.round(distanciaKm * 100.0) / 100.0;
        return new NegocioResponse(
                n.getId(),
                n.getNombre(),
                n.getSlug(),
                n.getDescripcion(),
                n.getCategoria(),
                n.getDireccion(),
                n.getLatitud(),
                n.getLongitud(),
                n.getTelefono(),
                n.getHoraApertura(),
                n.getHoraCierre(),
                n.getPropietario().getId(),
                distancia);
    }
}