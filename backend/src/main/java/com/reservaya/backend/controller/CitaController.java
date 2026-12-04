package com.reservaya.backend.controller;

import com.reservaya.backend.dto.CambioEstadoRequest;
import com.reservaya.backend.dto.CitaRequest;
import com.reservaya.backend.dto.CitaResponse;
import com.reservaya.backend.dto.PageResponse;
import com.reservaya.backend.dto.ReprogramarCitaRequest;
import com.reservaya.backend.dto.RespuestaApi;
import com.reservaya.backend.service.CitaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/citas")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Citas", description = "Agendar, consultar, reprogramar y cambiar el estado de las citas")
public class CitaController {

    private final CitaService citaService;

    public CitaController(CitaService citaService) {
        this.citaService = citaService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('USER')")
    @Operation(summary = "Agendar una cita (solo ROLE_USER)",
            description = "Valida que la fecha no sea pasada, que esté dentro del horario del negocio y que no se empalme con otra cita.")
    public RespuestaApi<CitaResponse> crear(Authentication authentication,
                                            @Valid @RequestBody CitaRequest req) {
        return RespuestaApi.ok(citaService.crear(authentication.getName(), req));
    }

    @GetMapping
    @Operation(summary = "Listar citas: el cliente ve las suyas, el proveedor las de sus negocios")
    public PageResponse<CitaResponse> listar(Authentication authentication,
                                             @RequestParam(defaultValue = "1") int page,
                                             @RequestParam(defaultValue = "20") int limit) {
        int p = PageResponse.pagina(page);
        int l = PageResponse.limite(limit);
        return PageResponse.de(citaService.listar(authentication.getName(), p, l), p, l, "/api/v1/citas");
    }

    @GetMapping("/{id}")
    @Operation(summary = "Ver el detalle de una cita (el cliente o el dueño del negocio)")
    public RespuestaApi<CitaResponse> obtener(@PathVariable Long id, Authentication authentication) {
        return RespuestaApi.ok(citaService.obtener(id, authentication.getName()));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('USER')")
    @Operation(summary = "Reprogramar una cita propia (solo ROLE_USER)",
            description = "La cita vuelve al estado PENDIENTE.")
    public RespuestaApi<CitaResponse> reprogramar(@PathVariable Long id,
                                                  Authentication authentication,
                                                  @Valid @RequestBody ReprogramarCitaRequest req) {
        return RespuestaApi.ok(citaService.reprogramar(id, authentication.getName(), req));
    }

    @PatchMapping("/{id}/estado")
    @Operation(summary = "Confirmar o rechazar (dueño) o cancelar (cliente o dueño) una cita")
    public RespuestaApi<CitaResponse> cambiarEstado(@PathVariable Long id,
                                                    Authentication authentication,
                                                    @Valid @RequestBody CambioEstadoRequest req) {
        return RespuestaApi.ok(citaService.cambiarEstado(id, authentication.getName(), req.estado()));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('USER')")
    @Operation(summary = "Eliminar una cita propia que no esté confirmada (solo ROLE_USER)")
    public void eliminar(@PathVariable Long id, Authentication authentication) {
        citaService.eliminar(id, authentication.getName());
    }
}