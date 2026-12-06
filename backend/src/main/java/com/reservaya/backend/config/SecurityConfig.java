package com.reservaya.backend.config;

import com.reservaya.backend.security.JwtAuthenticationFilter;
import com.reservaya.backend.security.JwtService;
import com.reservaya.backend.security.RateLimitFilter;
import com.reservaya.backend.security.RateLimitSettings;
import com.reservaya.backend.security.RestAccessDeniedHandler;
import com.reservaya.backend.security.RestAuthenticationEntryPoint;
import com.reservaya.backend.security.UserDetailsServiceImpl;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    private final JwtService jwtService;
    private final UserDetailsServiceImpl userDetailsService;
    private final RestAuthenticationEntryPoint entryPoint;
    private final RestAccessDeniedHandler accessDeniedHandler;
    private final RateLimitSettings rateLimitSettings;

    public SecurityConfig(JwtService jwtService,
                          UserDetailsServiceImpl userDetailsService,
                          RestAuthenticationEntryPoint entryPoint,
                          RestAccessDeniedHandler accessDeniedHandler,
                          RateLimitSettings rateLimitSettings) {
        this.jwtService = jwtService;
        this.userDetailsService = userDetailsService;
        this.entryPoint = entryPoint;
        this.accessDeniedHandler = accessDeniedHandler;
        this.rateLimitSettings = rateLimitSettings;
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .cors(Customizer.withDefaults())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(e -> e
                        .authenticationEntryPoint(entryPoint)
                        .accessDeniedHandler(accessDeniedHandler))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/error").permitAll()
                        .requestMatchers("/v3/api-docs", "/v3/api-docs/**", "/v3/api-docs.yaml",
                                "/swagger-ui/**", "/swagger-ui.html").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/usuarios", "/api/v1/sesiones",
                                "/api/v1/codigos-otp", "/api/v1/codigos-otp/verificacion",
                                "/api/v1/tokens/renovacion", "/api/v1/contrasenas/recuperacion",
                                "/api/v1/biometria/autenticacion/desafio",
                                "/api/v1/biometria/autenticacion/validacion").permitAll()
                        .requestMatchers(HttpMethod.PATCH, "/api/v1/contrasenas/restablecimiento").permitAll()
                        // Link público del negocio: cualquiera puede ver sus datos y servicios; agendar sí pide sesión.
                        .requestMatchers(HttpMethod.GET, "/api/v1/negocios/publicos/*").permitAll()
                        .anyRequest().authenticated())
                .addFilterBefore(new JwtAuthenticationFilter(jwtService, userDetailsService),
                        UsernamePasswordAuthenticationFilter.class)
                .addFilterBefore(new RateLimitFilter(rateLimitSettings), JwtAuthenticationFilter.class);

        return http.build();
    }
}