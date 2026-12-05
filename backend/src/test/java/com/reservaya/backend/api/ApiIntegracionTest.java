package com.reservaya.backend.api;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Pruebas de integración de la API REST: levantan la aplicación completa (seguridad, JPA con H2,
 * validaciones) y llaman a los endpoints por HTTP simulado. Usan las cuentas demo que crea DatosDemo.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ApiIntegracionTest {

    private static final String CLIENTE = "cliente.demo@reservaya.com";
    private static final String PASSWORD_DEMO = "DemoPassword123!";

    @Autowired
    private MockMvc mvc;

    private MvcResult login(String correo, String password) throws Exception {
        return mvc.perform(post("/api/v1/sesiones")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correoElectronico\":\"" + correo + "\",\"password\":\"" + password + "\"}"))
                .andReturn();
    }

    private static String campo(MvcResult r, String nombre) throws Exception {
        Matcher m = Pattern.compile("\"" + nombre + "\"\\s*:\\s*\"([^\"]+)\"")
                .matcher(r.getResponse().getContentAsString());
        if (!m.find()) {
            throw new AssertionError("No viene el campo " + nombre);
        }
        return m.group(1);
    }

    @Test
    void laDocumentacionOpenApiEsPublica() throws Exception {
        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/v1/negocios']").exists());
    }

    @Test
    void sinTokenLosEndpointsProtegidosResponden401() throws Exception {
        mvc.perform(get("/api/v1/negocios"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void elRegistroValidaLosDatos() throws Exception {
        mvc.perform(post("/api/v1/usuarios")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombreCompleto\":\"\",\"correoElectronico\":\"no-es-correo\","
                                + "\"password\":\"123\",\"rol\":\"cliente\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void credencialesIncorrectasResponden401() throws Exception {
        mvc.perform(post("/api/v1/sesiones")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correoElectronico\":\"" + CLIENTE + "\",\"password\":\"Incorrecta123!\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void flujoCompletoLoginConsultaRenovacionYCierre() throws Exception {
        MvcResult sesion = login(CLIENTE, PASSWORD_DEMO);
        org.assertj.core.api.Assertions.assertThat(sesion.getResponse().getStatus()).isEqualTo(200);
        String access = campo(sesion, "accessToken");
        String refresh = campo(sesion, "refreshToken");

        // Con token se pueden listar los negocios demo.
        mvc.perform(get("/api/v1/negocios").header("Authorization", "Bearer " + access))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data").isArray());

        // El refresh token da un access token nuevo (rotación).
        MvcResult renovado = mvc.perform(post("/api/v1/tokens/renovacion")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"" + refresh + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        String accessNuevo = campo(renovado, "accessToken");

        // Reusar el refresh token viejo se rechaza.
        mvc.perform(post("/api/v1/tokens/renovacion")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"" + refresh + "\"}"))
                .andExpect(status().isUnauthorized());

        // Cerrar sesión invalida el access token.
        mvc.perform(delete("/api/v1/sesiones/actual").header("Authorization", "Bearer " + accessNuevo))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/negocios").header("Authorization", "Bearer " + accessNuevo))
                .andExpect(status().isUnauthorized());
    }
}
