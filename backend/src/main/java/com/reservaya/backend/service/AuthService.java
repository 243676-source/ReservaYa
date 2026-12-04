package com.reservaya.backend.service;

import com.reservaya.backend.dto.LoginRequest;
import com.reservaya.backend.dto.MensajeResponse;
import com.reservaya.backend.dto.RestablecerPasswordRequest;
import com.reservaya.backend.dto.SolicitarOtpRequest;
import com.reservaya.backend.dto.TokenResponse;
import com.reservaya.backend.dto.VerificarOtpRequest;
import com.reservaya.backend.entity.EstadoUsuario;
import com.reservaya.backend.entity.PropositoOtp;
import com.reservaya.backend.entity.RefreshToken;
import com.reservaya.backend.entity.Usuario;
import com.reservaya.backend.exception.ApiException;
import com.reservaya.backend.repository.RefreshTokenRepository;
import com.reservaya.backend.repository.UsuarioRepository;
import com.reservaya.backend.security.JwtService;
import io.jsonwebtoken.JwtException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;

@Service
public class AuthService {

    private static final String MENSAJE_GENERICO_OTP =
            "Si el correo está registrado y el código aplica, te enviamos un código de 6 dígitos.";

    private final SecureRandom random = new SecureRandom();
    private final UsuarioRepository usuarioRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final OtpService otpService;
    private final long diasRefresh;

    public AuthService(UsuarioRepository usuarioRepository,
                       RefreshTokenRepository refreshTokenRepository,
                       PasswordEncoder passwordEncoder,
                       JwtService jwtService,
                       OtpService otpService,
                       @Value("${app.jwt.refresh-expiration-days:7}") long diasRefresh) {
        this.usuarioRepository = usuarioRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.otpService = otpService;
        this.diasRefresh = diasRefresh;
    }

    // ---------- Sesiones ----------

    @Transactional
    public TokenResponse login(LoginRequest req) {
        Usuario usuario = usuarioRepository.findByCorreoElectronico(normalizar(req.correoElectronico()))
                .filter(u -> passwordEncoder.matches(req.password(), u.getPasswordHash()))
                .orElseThrow(() -> ApiException.noAutenticado("INVALID_CREDENTIALS", "Credenciales inválidas",
                        "El correo o la contraseña son incorrectos."));

        validarCuentaActiva(usuario);
        return emitirTokens(usuario);
    }

    /** Emite un access token y un refresh token nuevos para el usuario. */
    @Transactional
    public TokenResponse emitirTokens(Usuario usuario) {
        String refreshPlano = generarTokenOpaco();
        RefreshToken refresh = new RefreshToken();
        refresh.setUsuario(usuario);
        refresh.setToken(sha256(refreshPlano));
        refresh.setExpiraEn(Instant.now().plus(diasRefresh, ChronoUnit.DAYS));
        refresh.setRevocado(false);
        refreshTokenRepository.save(refresh);

        return new TokenResponse(jwtService.generarToken(usuario), "Bearer",
                jwtService.getSegundosExpiracion(), refreshPlano, usuario.getRol().getEtiqueta());
    }

    /** Rotación: el refresh token usado se revoca y se entrega uno nuevo. */
    @Transactional
    public TokenResponse renovar(String refreshPlano) {
        RefreshToken refresh = refreshTokenRepository.findByToken(sha256(refreshPlano))
                .orElseThrow(AuthService::refreshInvalido);

        if (refresh.isRevocado()) {
            // Reutilizar un token ya revocado indica que pudo ser robado: se cierran todas las sesiones.
            refreshTokenRepository.revocarTodos(refresh.getUsuario());
            throw refreshInvalido();
        }
        if (refresh.getExpiraEn().isBefore(Instant.now())) {
            refresh.setRevocado(true);
            throw refreshInvalido();
        }
        Usuario usuario = refresh.getUsuario();
        validarCuentaActiva(usuario);

        refresh.setRevocado(true);
        refreshTokenRepository.save(refresh);
        return emitirTokens(usuario);
    }

    /** Cierra sesión: revoca todos los refresh tokens del usuario y el access token actual. */
    @Transactional
    public void cerrarSesion(String correo, String accessToken) {
        usuarioRepository.findByCorreoElectronico(correo).ifPresent(refreshTokenRepository::revocarTodos);
        if (accessToken != null) {
            try {
                jwtService.revocar(accessToken);
            } catch (JwtException | IllegalArgumentException ignorado) {
                // El token ya no es válido: no hay nada que invalidar.
            }
        }
    }

    // ---------- Códigos OTP y verificación ----------

    @Transactional
    public MensajeResponse solicitarOtp(SolicitarOtpRequest req) {
        PropositoOtp proposito = "recuperacion".equals(req.proposito())
                ? PropositoOtp.RECUPERACION_CONTRASENA
                : PropositoOtp.VERIFICACION_CUENTA;

        buscarOpcional(req.correoElectronico())
                .filter(u -> proposito == PropositoOtp.RECUPERACION_CONTRASENA
                        ? u.getEstado() != EstadoUsuario.INACTIVO
                        : u.getEstado() == EstadoUsuario.PENDIENTE_VERIFICACION)
                .ifPresent(u -> otpService.generarYEnviar(u, proposito));
        return new MensajeResponse(MENSAJE_GENERICO_OTP);
    }

    /** Verifica la cuenta con el OTP; si es correcto la activa y devuelve tokens (inicia sesión). */
    @Transactional
    public TokenResponse verificarCuenta(VerificarOtpRequest req) {
        Usuario usuario = buscarOpcional(req.correoElectronico())
                .filter(u -> u.getEstado() == EstadoUsuario.PENDIENTE_VERIFICACION)
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "OTP_INVALID", "Código inválido",
                        "El código es incorrecto o la cuenta ya está verificada."));

        otpService.verificar(usuario, PropositoOtp.VERIFICACION_CUENTA, req.codigo());
        usuario.setEstado(EstadoUsuario.ACTIVO);
        usuarioRepository.save(usuario);
        return emitirTokens(usuario);
    }

    // ---------- Recuperación de contraseña ----------

    @Transactional
    public MensajeResponse solicitarRecuperacion(String correo) {
        buscarOpcional(correo)
                .filter(u -> u.getEstado() != EstadoUsuario.INACTIVO)
                .ifPresent(u -> otpService.generarYEnviar(u, PropositoOtp.RECUPERACION_CONTRASENA));
        return new MensajeResponse(MENSAJE_GENERICO_OTP);
    }

    @Transactional
    public MensajeResponse restablecer(RestablecerPasswordRequest req) {
        Usuario usuario = buscarOpcional(req.correoElectronico())
                .filter(u -> u.getEstado() != EstadoUsuario.INACTIVO)
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "OTP_INVALID", "Código inválido",
                        "El código es incorrecto o ya no es válido."));

        otpService.verificar(usuario, PropositoOtp.RECUPERACION_CONTRASENA, req.codigo());
        usuario.setPasswordHash(passwordEncoder.encode(req.nuevaPassword()));
        // Demostrar acceso al correo también verifica la cuenta.
        if (usuario.getEstado() == EstadoUsuario.PENDIENTE_VERIFICACION) {
            usuario.setEstado(EstadoUsuario.ACTIVO);
        }
        usuarioRepository.save(usuario);
        refreshTokenRepository.revocarTodos(usuario);
        return new MensajeResponse("Tu contraseña se actualizó. Ya puedes iniciar sesión.");
    }

    // ---------- Utilidades ----------

    public void validarCuentaActiva(Usuario usuario) {
        if (usuario.getEstado() == EstadoUsuario.PENDIENTE_VERIFICACION) {
            throw new ApiException(HttpStatus.FORBIDDEN, "ACCOUNT_NOT_VERIFIED", "Cuenta sin verificar",
                    "Verifica tu cuenta con el código que enviamos a tu correo.");
        }
        if (usuario.getEstado() != EstadoUsuario.ACTIVO) {
            throw ApiException.prohibido("La cuenta no está activa.");
        }
    }

    private Optional<Usuario> buscarOpcional(String correo) {
        return usuarioRepository.findByCorreoElectronico(normalizar(correo));
    }

    private static String normalizar(String correo) {
        return correo.trim().toLowerCase();
    }

    private String generarTokenOpaco() {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    static String sha256(String texto) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(md.digest(texto.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static ApiException refreshInvalido() {
        return ApiException.noAutenticado("INVALID_REFRESH_TOKEN", "Refresh token inválido",
                "El refresh token no es válido, ya se usó o expiró. Inicia sesión de nuevo.");
    }
}
