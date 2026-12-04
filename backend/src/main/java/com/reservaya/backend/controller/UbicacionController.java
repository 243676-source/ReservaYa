package com.reservaya.backend.controller;

import com.reservaya.backend.dto.RespuestaApi;
import com.reservaya.backend.dto.UbicacionResponse;
import com.reservaya.backend.service.UbicacionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/ubicaciones")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Ubicaciones",
        description = "Geocodificación de direcciones con la API de terceros Nominatim (datos de los colaboradores de OpenStreetMap)")
public class UbicacionController {

    private final UbicacionService ubicacionService;

    public UbicacionController(UbicacionService ubicacionService) {
        this.ubicacionService = ubicacionService;
    }

    @GetMapping("/busqueda")
    @Operation(summary = "Convertir una dirección en latitud y longitud (Nominatim)")
    public RespuestaApi<UbicacionResponse> buscar(@RequestParam String direccion) {
        return RespuestaApi.ok(ubicacionService.geocodificar(direccion));
    }

    @GetMapping("/sugerencias")
    @Operation(summary = "Hasta 5 coincidencias de una dirección (Nominatim) para elegir la correcta")
    public RespuestaApi<List<UbicacionResponse>> sugerencias(@RequestParam String direccion) {
        return RespuestaApi.ok(ubicacionService.sugerencias(direccion));
    }
}