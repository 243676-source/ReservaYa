package com.reservaya.backend.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(description = "Página pública de un negocio: sus datos y los servicios que ofrece")
public record NegocioPublicoResponse(
        NegocioResponse negocio,
        List<ServicioResponse> servicios
) {
}
