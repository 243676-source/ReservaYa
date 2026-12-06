package com.reservaya.backend.controller;

import com.reservaya.backend.dto.NegocioPublicoResponse;
import com.reservaya.backend.dto.NegocioRequest;
import com.reservaya.backend.dto.NegocioResponse;
import com.reservaya.backend.dto.PageResponse;
import com.reservaya.backend.dto.RespuestaApi;
import com.reservaya.backend.service.NegocioService;
import com.reservaya.backend.service.ServicioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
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
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import com.reservaya.backend.dto.HorarioOcupadoResponse;
import com.reservaya.backend.service.CitaService;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/negocios")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Negocios", description = "Consulta de negocios (clientes y proveedores) y administración (solo proveedores)")
public class NegocioController {

    private final NegocioService negocioService;
    private final CitaService citaService;
    private final ServicioService servicioService;

    public NegocioController(NegocioService negocioService, CitaService citaService, ServicioService servicioService) {
        this.negocioService = negocioService;
        this.citaService = citaService;
        this.servicioService = servicioService;
    }

    @GetMapping
    @Operation(summary = "Listar negocios (paginado, la página empieza en 1)")
    public PageResponse<NegocioResponse> listar(@RequestParam(defaultValue = "1") int page,
                                                @RequestParam(defaultValue = "20") int limit) {
        int p = PageResponse.pagina(page);
        int l = PageResponse.limite(limit);
        return PageResponse.de(negocioService.listar(p, l), p, l, "/api/v1/negocios");
    }

    @GetMapping("/mis-negocios")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Listar los negocios del proveedor autenticado (solo ROLE_ADMIN)")
    public PageResponse<NegocioResponse> misNegocios(Authentication authentication,
                                                     @RequestParam(defaultValue = "1") int page,
                                                     @RequestParam(defaultValue = "20") int limit) {
        int p = PageResponse.pagina(page);
        int l = PageResponse.limite(limit);
        return PageResponse.de(negocioService.listarMios(authentication.getName(), p, l), p, l,
                "/api/v1/negocios/mis-negocios");
    }

    @GetMapping("/cercanos")
    @Operation(summary = "Buscar negocios cercanos a unas coordenadas",
            description = "Devuelve los negocios dentro del radio indicado (en km, máximo 100), del más cercano al más lejano.")
    public RespuestaApi<List<NegocioResponse>> cercanos(@RequestParam double latitud,
                                                        @RequestParam double longitud,
                                                        @RequestParam(defaultValue = "5") double radioKm) {
        return RespuestaApi.ok(negocioService.cercanos(latitud, longitud, radioKm));
    }

    @GetMapping("/publicos/{slug}")
    @SecurityRequirements // público: no requiere token
    @Operation(summary = "Página pública de un negocio (sin iniciar sesión)",
            description = "Es la información que se muestra al abrir el link o QR que comparte el dueño (/b/{slug}): "
                    + "datos del negocio y sus servicios. Para agendar, el cliente debe iniciar sesión.")
    public RespuestaApi<NegocioPublicoResponse> publico(@PathVariable String slug) {
        NegocioResponse negocio = negocioService.obtenerPorSlug(slug);
        return RespuestaApi.ok(new NegocioPublicoResponse(negocio, servicioService.listarPorNegocio(negocio.id())));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Ver el detalle de un negocio")
    public RespuestaApi<NegocioResponse> obtener(@PathVariable Long id) {
        return RespuestaApi.ok(negocioService.obtener(id));
    }

    @GetMapping("/{id}/horarios-ocupados")
    @Operation(summary = "Horarios ya ocupados de un negocio en una fecha",
            description = "Sirve para mostrar al cliente qué horarios no están disponibles. No incluye datos de los clientes.")
    public RespuestaApi<List<HorarioOcupadoResponse>> horariosOcupados(
            @PathVariable Long id,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha) {
        return RespuestaApi.ok(citaService.horariosOcupados(id, fecha));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Crear un negocio (solo ROLE_ADMIN)",
            description = "El dueño del negocio es el proveedor autenticado.")
    public RespuestaApi<NegocioResponse> crear(Authentication authentication,
                                               @Valid @RequestBody NegocioRequest req) {
        return RespuestaApi.ok(negocioService.crear(authentication.getName(), req));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Actualizar un negocio propio (solo ROLE_ADMIN)")
    public RespuestaApi<NegocioResponse> actualizar(@PathVariable Long id,
                                                    Authentication authentication,
                                                    @Valid @RequestBody NegocioRequest req) {
        return RespuestaApi.ok(negocioService.actualizar(id, authentication.getName(), req));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Eliminar un negocio propio (solo ROLE_ADMIN)")
    public void eliminar(@PathVariable Long id, Authentication authentication) {
        negocioService.eliminar(id, authentication.getName());
    }
}