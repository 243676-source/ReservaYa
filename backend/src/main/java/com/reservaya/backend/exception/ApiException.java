package com.reservaya.backend.exception;

import org.springframework.http.HttpStatus;

public class ApiException extends RuntimeException {

    private final HttpStatus status;
    private final String code;
    private final String title;

    public ApiException(HttpStatus status, String code, String title, String detail) {
        super(detail);
        this.status = status;
        this.code = code;
        this.title = title;
    }

    public HttpStatus getStatus() { return status; }
    public String getCode() { return code; }
    public String getTitle() { return title; }

    public static ApiException solicitudInvalida(String code, String detalle) {
        return new ApiException(HttpStatus.BAD_REQUEST, code, "Solicitud inválida", detalle);
    }

    public static ApiException noAutenticado(String code, String titulo, String detalle) {
        return new ApiException(HttpStatus.UNAUTHORIZED, code, titulo, detalle);
    }

    public static ApiException prohibido(String detalle) {
        return new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Acceso denegado", detalle);
    }

    public static ApiException noEncontrado(String code, String detalle) {
        return new ApiException(HttpStatus.NOT_FOUND, code, "Recurso no encontrado", detalle);
    }

    public static ApiException conflicto(String code, String titulo, String detalle) {
        return new ApiException(HttpStatus.CONFLICT, code, titulo, detalle);
    }

    public static ApiException servicioExterno(String code, String detalle) {
        return new ApiException(HttpStatus.BAD_GATEWAY, code, "Servicio externo no disponible", detalle);
    }  
}