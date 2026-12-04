package com.reservaya.backend.service;

import com.reservaya.backend.dto.ConfirmarRegistroBiometricoRequest;
import com.reservaya.backend.dto.CredencialBiometricaResponse;
import com.reservaya.backend.dto.DesafioAutenticacionBiometricaResponse;
import com.reservaya.backend.dto.DesafioRegistroBiometricoResponse;
import com.reservaya.backend.dto.TokenResponse;
import com.reservaya.backend.dto.ValidarBiometriaRequest;
import com.reservaya.backend.entity.CredencialBiometrica;
import com.reservaya.backend.entity.Usuario;
import com.reservaya.backend.exception.ApiException;
import com.reservaya.backend.repository.CredencialBiometricaRepository;
import com.reservaya.backend.repository.UsuarioRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.MessageDigest;
import java.security.PublicKey;
import java.security.SecureRandom;
import java.security.Signature;
import java.security.spec.X509EncodedKeySpec;
import java.time.Instant;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * Inicio de sesión biométrico con WebAuthn (passkeys). El navegador usa la huella, el rostro o el PIN
 * del dispositivo para firmar un desafío con una clave privada que nunca sale del dispositivo; el backend
 * solo guarda la clave pública y verifica la firma. Nunca se recibe ni se guarda un dato biométrico.
 */
@Service
public class BiometriaService {

    private static final long TIMEOUT_MS = 120_000;
    private static final int ES256 = -7;
    private static final int RS256 = -257;
    private static final int EDDSA = -8;

    private enum Tipo { REGISTRO, AUTENTICACION }

    private record Desafio(Tipo tipo, Long usuarioId, Instant expira) {
    }

    private final Map<String, Desafio> desafios = new ConcurrentHashMap<>();
    private final SecureRandom random = new SecureRandom();

    private final CredencialBiometricaRepository credencialRepository;
    private final UsuarioRepository usuarioRepository;
    private final AuthService authService;
    private final JsonMapper jsonMapper;
    private final String rpId;
    private final String rpNombre;
    private final Set<String> origenesPermitidos;

    public BiometriaService(CredencialBiometricaRepository credencialRepository,
                            UsuarioRepository usuarioRepository,
                            AuthService authService,
                            JsonMapper jsonMapper,
                            @Value("${app.webauthn.rp-id:localhost}") String rpId,
                            @Value("${app.webauthn.rp-name:ReservaYa}") String rpNombre,
                            @Value("${app.cors.allowed-origins}") String origenes) {
        this.credencialRepository = credencialRepository;
        this.usuarioRepository = usuarioRepository;
        this.authService = authService;
        this.jsonMapper = jsonMapper;
        this.rpId = rpId;
        this.rpNombre = rpNombre;
        this.origenesPermitidos = Arrays.stream(origenes.split(","))
                .map(String::trim).filter(o -> !o.isEmpty()).collect(Collectors.toSet());
    }

    // ---------- Registro (usuario autenticado) ----------

    @Transactional(readOnly = true)
    public DesafioRegistroBiometricoResponse desafioRegistro(String correo) {
        Usuario usuario = buscarUsuario(correo);
        String challenge = nuevoDesafio(Tipo.REGISTRO, usuario.getId());
        List<String> existentes = credencialRepository.findByUsuario(usuario).stream()
                .map(CredencialBiometrica::getCredencialId).toList();
        String usuarioIdOpaco = b64(("reservaya-" + usuario.getId()).getBytes(StandardCharsets.UTF_8));
        return new DesafioRegistroBiometricoResponse(challenge, rpId, rpNombre, usuarioIdOpaco,
                usuario.getCorreoElectronico(), usuario.getNombreCompleto(), existentes, TIMEOUT_MS);
    }

    @Transactional
    public CredencialBiometricaResponse confirmarRegistro(String correo, ConfirmarRegistroBiometricoRequest req) {
        Usuario usuario = buscarUsuario(correo);
        Desafio desafio = validarClientData(req.clientDataJSON(), "webauthn.create", Tipo.REGISTRO);
        if (!usuario.getId().equals(desafio.usuarioId())) {
            throw biometriaInvalida("El desafío no corresponde a este usuario.");
        }
        if (credencialRepository.existsByCredencialId(req.credencialId())) {
            throw ApiException.conflicto("CREDENTIAL_ALREADY_REGISTERED", "Credencial duplicada",
                    "Esta credencial ya está registrada.");
        }
        // Se comprueba que la clave pública sea válida para el algoritmo antes de guardarla.
        cargarClavePublica(req.clavePublica(), req.algoritmo());

        CredencialBiometrica credencial = new CredencialBiometrica();
        credencial.setUsuario(usuario);
        credencial.setCredencialId(req.credencialId());
        credencial.setClavePublica(req.clavePublica());
        credencial.setAlgoritmo(req.algoritmo());
        credencial.setContadorFirmas(0);
        credencial.setNombreDispositivo(req.nombreDispositivo() == null || req.nombreDispositivo().isBlank()
                ? "Dispositivo" : req.nombreDispositivo().trim());
        return CredencialBiometricaResponse.de(credencialRepository.save(credencial));
    }

    @Transactional(readOnly = true)
    public List<CredencialBiometricaResponse> listar(String correo) {
        return credencialRepository.findByUsuario(buscarUsuario(correo)).stream()
                .map(CredencialBiometricaResponse::de).toList();
    }

    @Transactional
    public void eliminar(String correo, Long id) {
        CredencialBiometrica c = credencialRepository.findById(id)
                .orElseThrow(() -> ApiException.noEncontrado("CREDENTIAL_NOT_FOUND", "La credencial no existe."));
        if (!c.getUsuario().getCorreoElectronico().equals(correo)) {
            throw ApiException.prohibido("La credencial no te pertenece.");
        }
        credencialRepository.delete(c);
    }

    // ---------- Autenticación (público) ----------

    @Transactional(readOnly = true)
    public DesafioAutenticacionBiometricaResponse desafioAutenticacion(String correo) {
        List<String> permitidas = List.of();
        if (correo != null && !correo.isBlank()) {
            permitidas = usuarioRepository.findByCorreoElectronico(correo.trim().toLowerCase())
                    .map(u -> credencialRepository.findByUsuario(u).stream()
                            .map(CredencialBiometrica::getCredencialId).toList())
                    .orElse(List.of());
        }
        return new DesafioAutenticacionBiometricaResponse(nuevoDesafio(Tipo.AUTENTICACION, null),
                rpId, permitidas, TIMEOUT_MS);
    }

    @Transactional
    public TokenResponse validar(ValidarBiometriaRequest req) {
        validarClientData(req.clientDataJSON(), "webauthn.get", Tipo.AUTENTICACION);

        CredencialBiometrica credencial = credencialRepository.findByCredencialId(req.credencialId())
                .orElseThrow(() -> biometriaInvalida("La credencial no está registrada."));

        byte[] authData = decodificar(req.authenticatorData());
        if (authData.length < 37) {
            throw biometriaInvalida("authenticatorData no es válido.");
        }
        if (!MessageDigest.isEqual(Arrays.copyOfRange(authData, 0, 32), sha256(rpId.getBytes(StandardCharsets.UTF_8)))) {
            throw biometriaInvalida("La credencial no pertenece a este sitio.");
        }
        if ((authData[32] & 0x01) == 0) {
            throw biometriaInvalida("El usuario no confirmó la operación en el dispositivo.");
        }
        long contador = Integer.toUnsignedLong(ByteBuffer.wrap(authData, 33, 4).getInt());

        byte[] firmado = ByteBuffer.allocate(authData.length + 32)
                .put(authData)
                .put(sha256(decodificar(req.clientDataJSON())))
                .array();
        if (!firmaValida(credencial, firmado, decodificar(req.firma()))) {
            throw biometriaInvalida("La firma no es válida.");
        }
        if ((contador != 0 || credencial.getContadorFirmas() != 0) && contador <= credencial.getContadorFirmas()) {
            throw biometriaInvalida("El contador de firmas no avanzó: la credencial pudo haber sido clonada.");
        }
        credencial.setContadorFirmas(contador);
        credencialRepository.save(credencial);

        Usuario usuario = credencial.getUsuario();
        authService.validarCuentaActiva(usuario);
        return authService.emitirTokens(usuario);
    }

    // ---------- Utilidades ----------

    private String nuevoDesafio(Tipo tipo, Long usuarioId) {
        Instant ahora = Instant.now();
        desafios.entrySet().removeIf(e -> e.getValue().expira().isBefore(ahora));
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String challenge = b64(bytes);
        desafios.put(challenge, new Desafio(tipo, usuarioId, ahora.plusMillis(TIMEOUT_MS)));
        return challenge;
    }

    private Desafio validarClientData(String clientDataB64, String tipoEsperado, Tipo tipo) {
        JsonNode clientData;
        try {
            clientData = jsonMapper.readTree(decodificar(clientDataB64));
        } catch (RuntimeException e) {
            throw biometriaInvalida("clientDataJSON no es un JSON válido.");
        }
        if (!tipoEsperado.equals(clientData.path("type").asString(""))) {
            throw biometriaInvalida("El tipo de operación WebAuthn no es el esperado.");
        }
        if (!origenesPermitidos.contains(clientData.path("origin").asString(""))) {
            throw biometriaInvalida("El origen de la petición no está permitido.");
        }
        String challenge = clientData.path("challenge").asString("");
        Desafio desafio = desafios.remove(challenge);
        if (desafio == null || desafio.tipo() != tipo || desafio.expira().isBefore(Instant.now())) {
            throw biometriaInvalida("El desafío no es válido o ya expiró. Inténtalo de nuevo.");
        }
        return desafio;
    }

    private boolean firmaValida(CredencialBiometrica credencial, byte[] datos, byte[] firma) {
        try {
            PublicKey clave = cargarClavePublica(credencial.getClavePublica(), credencial.getAlgoritmo());
            Signature verificador = Signature.getInstance(switch (credencial.getAlgoritmo()) {
                case ES256 -> "SHA256withECDSA";
                case RS256 -> "SHA256withRSA";
                default -> "Ed25519";
            });
            verificador.initVerify(clave);
            verificador.update(datos);
            return verificador.verify(firma);
        } catch (GeneralSecurityException e) {
            return false;
        }
    }

    private PublicKey cargarClavePublica(String claveB64, int algoritmo) {
        String tipoClave = switch (algoritmo) {
            case ES256 -> "EC";
            case RS256 -> "RSA";
            case EDDSA -> "Ed25519";
            default -> throw new ApiException(HttpStatus.BAD_REQUEST, "UNSUPPORTED_ALGORITHM",
                    "Algoritmo no soportado", "Solo se aceptan los algoritmos ES256, RS256 y EdDSA.");
        };
        try {
            return KeyFactory.getInstance(tipoClave).generatePublic(new X509EncodedKeySpec(decodificar(claveB64)));
        } catch (GeneralSecurityException e) {
            throw biometriaInvalida("La clave pública no es válida.");
        }
    }

    private Usuario buscarUsuario(String correo) {
        return usuarioRepository.findByCorreoElectronico(correo)
                .orElseThrow(() -> ApiException.noEncontrado("USER_NOT_FOUND", "El usuario no existe."));
    }

    private static byte[] decodificar(String base64url) {
        try {
            return Base64.getUrlDecoder().decode(base64url.replace("=", ""));
        } catch (IllegalArgumentException e) {
            throw biometriaInvalida("Un campo no está en base64url válido.");
        }
    }

    private static String b64(byte[] bytes) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static byte[] sha256(byte[] datos) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(datos);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }

    private static ApiException biometriaInvalida(String detalle) {
        return ApiException.noAutenticado("BIOMETRIC_VALIDATION_FAILED", "Validación biométrica fallida", detalle);
    }
}
