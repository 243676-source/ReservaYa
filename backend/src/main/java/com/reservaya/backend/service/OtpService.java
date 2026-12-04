package com.reservaya.backend.service;

import com.reservaya.backend.entity.CodigoOtp;
import com.reservaya.backend.entity.PropositoOtp;
import com.reservaya.backend.entity.Usuario;
import com.reservaya.backend.exception.ApiException;
import com.reservaya.backend.repository.CodigoOtpRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Service
public class OtpService {

    static final int MINUTOS_VIGENCIA = 10;
    static final int INTENTOS_MAXIMOS = 5;

    private final SecureRandom random = new SecureRandom();
    private final CodigoOtpRepository codigoOtpRepository;
    private final PasswordEncoder passwordEncoder;
    private final CorreoService correoService;

    public OtpService(CodigoOtpRepository codigoOtpRepository,
                      PasswordEncoder passwordEncoder,
                      CorreoService correoService) {
        this.codigoOtpRepository = codigoOtpRepository;
        this.passwordEncoder = passwordEncoder;
        this.correoService = correoService;
    }

    /** Genera un código nuevo (invalida los anteriores del mismo propósito) y lo envía por correo. */
    @Transactional
    public void generarYEnviar(Usuario usuario, PropositoOtp proposito) {
        codigoOtpRepository.invalidarPendientes(usuario, proposito);

        String codigo = String.format("%06d", random.nextInt(1_000_000));
        CodigoOtp otp = new CodigoOtp();
        otp.setUsuario(usuario);
        otp.setCodigoHash(passwordEncoder.encode(codigo));
        otp.setProposito(proposito);
        otp.setExpiraEn(Instant.now().plus(MINUTOS_VIGENCIA, ChronoUnit.MINUTES));
        otp.setIntentos(0);
        otp.setUsado(false);
        codigoOtpRepository.save(otp);

        String accion = proposito == PropositoOtp.VERIFICACION_CUENTA
                ? "verificar tu cuenta"
                : "restablecer tu contraseña";
        correoService.enviar(usuario.getCorreoElectronico(),
                "ReservaYa - Tu código de verificación",
                "Hola " + usuario.getNombreCompleto() + ",\n\n"
                        + "Tu código para " + accion + " es: " + codigo + "\n\n"
                        + "Vence en " + MINUTOS_VIGENCIA + " minutos. Si no lo pediste, ignora este correo.");
    }

    /**
     * Valida el código y lo marca como usado. Cada intento fallido cuenta aunque la transacción
     * de quien llama falle después, por eso se guarda en una transacción propia.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW, noRollbackFor = ApiException.class)
    public void verificar(Usuario usuario, PropositoOtp proposito, String codigo) {
        CodigoOtp otp = codigoOtpRepository
                .findFirstByUsuarioAndPropositoAndUsadoFalseOrderByIdDesc(usuario, proposito)
                .orElseThrow(OtpService::codigoInvalido);

        if (otp.getExpiraEn().isBefore(Instant.now())) {
            otp.setUsado(true);
            codigoOtpRepository.save(otp);
            throw new ApiException(HttpStatus.BAD_REQUEST, "OTP_EXPIRED", "Código vencido",
                    "El código ya venció. Solicita uno nuevo.");
        }
        if (otp.getIntentos() >= INTENTOS_MAXIMOS) {
            otp.setUsado(true);
            codigoOtpRepository.save(otp);
            throw new ApiException(HttpStatus.BAD_REQUEST, "OTP_TOO_MANY_ATTEMPTS", "Demasiados intentos",
                    "Superaste el número de intentos. Solicita un código nuevo.");
        }
        if (!passwordEncoder.matches(codigo, otp.getCodigoHash())) {
            otp.setIntentos(otp.getIntentos() + 1);
            codigoOtpRepository.save(otp);
            throw codigoInvalido();
        }
        otp.setUsado(true);
        codigoOtpRepository.save(otp);
    }

    private static ApiException codigoInvalido() {
        return new ApiException(HttpStatus.BAD_REQUEST, "OTP_INVALID", "Código inválido",
                "El código es incorrecto o ya no es válido.");
    }
}
