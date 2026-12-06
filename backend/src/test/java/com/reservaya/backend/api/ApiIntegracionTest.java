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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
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
    void elLinkPublicoDelNegocioSeVeSinIniciarSesion() throws Exception {
        // "Barbería La Marimba" la crea DatosDemo; al arrancar recibe su slug.
        mvc.perform(get("/api/v1/negocios/publicos/barberia-la-marimba"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.negocio.nombre").value("Barbería La Marimba"))
                .andExpect(jsonPath("$.data.negocio.slug").value("barberia-la-marimba"))
                .andExpect(jsonPath("$.data.servicios").isArray());

        mvc.perform(get("/api/v1/negocios/publicos/no-existe-este-negocio"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("BUSINESS_NOT_FOUND"));

        // Solo la página pública es abierta: el resto de los datos del negocio sigue pidiendo token.
        mvc.perform(get("/api/v1/negocios/1/horarios-ocupados").param("fecha", "2030-01-10"))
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

    @Test
    void losErroresDelFrameworkUsanElFormatoDeLaApi() throws Exception {
        // Hallazgos de QA (CP-08, CP-09, CP-10, CP-21): antes salían en inglés y sin "code".
        String access = campo(login(CLIENTE, PASSWORD_DEMO), "accessToken");
        String bearer = "Bearer " + access;

        mvc.perform(get("/api/v1/negocios/abc").header("Authorization", bearer))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_PARAMETER"));
        mvc.perform(get("/api/v1/negocios/1/horarios-ocupados").header("Authorization", bearer))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("MISSING_PARAMETER"));
        mvc.perform(get("/api/v1/negocios/cercanos?latitud=NaN&longitud=NaN&radioKm=5").header("Authorization", bearer))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_COORDINATES"));
        mvc.perform(patch("/api/v1/negocios").header("Authorization", bearer))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.code").value("METHOD_NOT_ALLOWED"));
        mvc.perform(get("/api/v1/no-existe").header("Authorization", bearer))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ROUTE_NOT_FOUND"));
    }
}
