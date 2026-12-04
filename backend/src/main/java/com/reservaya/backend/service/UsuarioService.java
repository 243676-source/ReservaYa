package com.reservaya.backend.service;

import com.reservaya.backend.dto.ActualizarPerfilRequest;
import com.reservaya.backend.dto.RegistroUsuarioRequest;
import com.reservaya.backend.dto.UsuarioResponse;
import com.reservaya.backend.entity.EstadoUsuario;
import com.reservaya.backend.entity.Rol;
import com.reservaya.backend.entity.Usuario;
import com.reservaya.backend.exception.ApiException;
import com.reservaya.backend.repository.UsuarioRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final OtpService otpService;
    private final com.reservaya.backend.repository.RefreshTokenRepository refreshTokenRepository;

    public UsuarioService(UsuarioRepository usuarioRepository,
                          PasswordEncoder passwordEncoder,
                          OtpService otpService,
                          com.reservaya.backend.repository.RefreshTokenRepository refreshTokenRepository) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.otpService = otpService;
        this.refreshTokenRepository = refreshTokenRepository;
    }

    @Transactional
    public UsuarioResponse registrar(RegistroUsuarioRequest req) {
        String correo = req.correoElectronico().trim().toLowerCase();

        if (usuarioRepository.existsByCorreoElectronico(correo)) {
            throw ApiException.conflicto("USER_ALREADY_EXISTS", "Recurso duplicado",
                    "El correo electrónico ya está registrado.");
        }

        Usuario usuario = new Usuario();
        usuario.setNombreCompleto(req.nombreCompleto().trim());
        usuario.setCorreoElectronico(correo);
        usuario.setPasswordHash(passwordEncoder.encode(req.password()));
        usuario.setRol(Rol.desdeEtiqueta(req.rol()));
        // La cuenta queda pendiente hasta que se verifique con el código OTP enviado al correo.
        usuario.setEstado(EstadoUsuario.PENDIENTE_VERIFICACION);
        Usuario guardado = usuarioRepository.save(usuario);
        otpService.generarYEnviar(guardado, com.reservaya.backend.entity.PropositoOtp.VERIFICACION_CUENTA);
        return UsuarioResponse.de(guardado);
    }

        @Transactional(readOnly = true)
    public UsuarioResponse obtenerPerfil(String correo) {
        return UsuarioResponse.de(buscarPorCorreo(correo));
    }

    @Transactional
    public UsuarioResponse actualizarPerfil(String correo, ActualizarPerfilRequest req) {
        Usuario usuario = buscarPorCorreo(correo);
        usuario.setNombreCompleto(req.nombreCompleto().trim());
        return UsuarioResponse.de(usuarioRepository.save(usuario));
    }

    @Transactional
    public void eliminarCuenta(String correo) {
        Usuario usuario = buscarPorCorreo(correo);
        usuario.setEstado(EstadoUsuario.INACTIVO);
        usuarioRepository.save(usuario);
        refreshTokenRepository.revocarTodos(usuario);
    }

    private Usuario buscarPorCorreo(String correo) {
        return usuarioRepository.findByCorreoElectronico(correo)
                .orElseThrow(() -> ApiException.noEncontrado("USER_NOT_FOUND", "El usuario no existe."));
    }
}