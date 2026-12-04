package com.reservaya.backend.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import org.springframework.security.access.AccessDeniedException;
import com.reservaya.backend.dto.ErrorEstandar;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.springframework.web.bind.annotation.ResponseStatus;

import java.net.URI;
import java.time.Instant;
import java.util.List;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ProblemDetail> manejarApi(ApiException ex) {
        return ResponseEntity.status(ex.getStatus())
                .body(problema(ex.getStatus(), ex.getTitle(), ex.getMessage(), ex.getCode()));
    }

    @ExceptionHandler(AccessDeniedException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    @ApiResponse(responseCode = "403", description = "El rol del usuario no permite la acción",
            content = @Content(mediaType = "application/problem+json",
                    schema = @Schema(implementation = ErrorEstandar.class)))
    public ResponseEntity<ProblemDetail> manejarAccesoDenegado(AccessDeniedException ex) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(problema(HttpStatus.FORBIDDEN, "Acceso denegado",
                        "No tienes permisos para realizar esta acción.", "FORBIDDEN"));
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    @ApiResponse(responseCode = "409", description = "La operación entra en conflicto con datos existentes",
            content = @Content(mediaType = "application/problem+json",
                    schema = @Schema(implementation = ErrorEstandar.class)))
    public ResponseEntity<ProblemDetail> manejarIntegridad(DataIntegrityViolationException ex) {
        log.warn("Violación de integridad de datos", ex);
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(problema(HttpStatus.CONFLICT, "Conflicto de datos",
                        "La operación entra en conflicto con datos existentes.", "DATA_INTEGRITY_VIOLATION"));
    }

    @ExceptionHandler(Exception.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    @ApiResponse(responseCode = "500", description = "Error interno del servidor",
            content = @Content(mediaType = "application/problem+json",
                    schema = @Schema(implementation = ErrorEstandar.class)))
    public ResponseEntity<ProblemDetail> manejarGenerico(Exception ex) {
        log.error("Error inesperado", ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(problema(HttpStatus.INTERNAL_SERVER_ERROR, "Error interno del servidor",
                        "Ocurrió un error inesperado. Intenta de nuevo más tarde.", "INTERNAL_ERROR"));
    }      

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
                                                                  HttpHeaders headers,
                                                                  HttpStatusCode status,
                                                                  WebRequest request) {
        List<Map<String, String>> errores = ex.getBindingResult().getFieldErrors().stream()
                .map(fe -> Map.of(
                        "campo", fe.getField(),
                        "mensaje", fe.getDefaultMessage() == null ? "Valor no válido" : fe.getDefaultMessage()))
                .toList();

        ProblemDetail pd = problema(HttpStatus.BAD_REQUEST, "Parámetros de entrada no válidos",
                "Uno o más campos no cumplen las reglas de validación.", "VALIDATION_ERROR");
        pd.setProperty("errors", errores);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(pd);
    }

    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(HttpMessageNotReadableException ex,
                                                                  HttpHeaders headers,
                                                                  HttpStatusCode status,
                                                                  WebRequest request) {
        ProblemDetail pd = problema(HttpStatus.BAD_REQUEST, "Cuerpo de la petición no válido",
                "El JSON enviado está mal formado o contiene valores con formato incorrecto.",
                "INVALID_REQUEST_BODY");
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(pd);
    }

    private ProblemDetail problema(HttpStatus status, String titulo, String detalle, String code) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(status, detalle);
        pd.setType(URI.create("https://api.reservaya.com/errors/" + code.toLowerCase().replace('_', '-')));
        pd.setTitle(titulo);
        pd.setProperty("code", code);
        pd.setProperty("timestamp", Instant.now().toString());
        return pd;
    }
}