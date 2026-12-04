package com.reservaya.backend.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class RateLimitSettings {

    private final int login;
    private final int registro;
    private final int general;
    private final int otp;

    public RateLimitSettings(@Value("${app.rate-limit.login:5}") int login,
                             @Value("${app.rate-limit.registro:10}") int registro,
                             @Value("${app.rate-limit.general:100}") int general,
                             @Value("${app.rate-limit.otp:5}") int otp) {
        this.login = login;
        this.registro = registro;
        this.general = general;
        this.otp = otp;
    }

    public int getLogin() { return login; }
    public int getRegistro() { return registro; }
    public int getGeneral() { return general; }
    public int getOtp() { return otp; }
}