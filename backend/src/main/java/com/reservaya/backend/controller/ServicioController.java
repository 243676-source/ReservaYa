package com.reservaya.backend.controller;

import com.reservaya.backend.dto.RespuestaApi;
import com.reservaya.backend.dto.ServicioRequest;
import com.reservaya.backend.dto.ServicioResponse;
import com.reservaya.backend.service.ServicioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Servicios", description = "Servicios que ofrece cada negocio (nombre, duración y precio)")
public class ServicioController {

    private final ServicioService servicioService;

    public ServicioController(ServicioService servicioService) {
        this.servicioService = servicioService;
    }

    @GetMapping("/api/v1/negocios/{negocioId}/servicios")
    @Operation(summary = "Listar los servicios de un negocio")
    public RespuestaApi<List<ServicioResponse>> listar(@PathVariable Long negocioId) {
        return RespuestaApi.ok(servicioService.listarPorNegocio(negocioId));
    }

    @PostMapping("/api/v1/negocios/{negocioId}/servicios")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Crear un servicio en un negocio propio (solo ROLE_ADMIN)")
    public RespuestaApi<ServicioResponse> crear(@PathVariable Long negocioId,
                                                Authentication authentication,
                                                @Valid @RequestBody ServicioRequest req) {
        return RespuestaApi.ok(servicioService.crear(negocioId, authentication.getName(), req));
    }

    @PutMapping("/api/v1/servicios/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Actualizar un servicio propio (solo ROLE_ADMIN)")
    public RespuestaApi<ServicioResponse> actualizar(@PathVariable Long id,
                                                     Authentication authentication,
                                                     @Valid @RequestBody ServicioRequest req) {
        return RespuestaApi.ok(servicioService.actualizar(id, authentication.getName(), req));
    }

    @DeleteMapping("/api/v1/servicios/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Eliminar un servicio propio (solo ROLE_ADMIN)")
    public void eliminar(@PathVariable Long id, Authentication authentication) {
        servicioService.eliminar(id, authentication.getName());
    }
}