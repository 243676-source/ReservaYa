package com.reservaya.backend.security;

import com.reservaya.backend.exception.ProblemaJson;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
public class RestAuthenticationEntryPoint implements AuthenticationEntryPoint {

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response,
                         AuthenticationException authException) throws IOException {
        ProblemaJson.escribir(request, response, HttpStatus.UNAUTHORIZED, "No autenticado",
                "Se requiere un token válido en el encabezado Authorization: Bearer <token>.",
                "UNAUTHORIZED");
    }
}