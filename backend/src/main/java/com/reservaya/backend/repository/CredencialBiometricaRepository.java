package com.reservaya.backend.repository;

import com.reservaya.backend.entity.CredencialBiometrica;
import com.reservaya.backend.entity.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CredencialBiometricaRepository extends JpaRepository<CredencialBiometrica, Long> {

    List<CredencialBiometrica> findByUsuario(Usuario usuario);

    Optional<CredencialBiometrica> findByCredencialId(String credencialId);

    boolean existsByCredencialId(String credencialId);
}
