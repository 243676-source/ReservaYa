package com.reservaya.backend.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * Credencial WebAuthn (passkey / huella / rostro) de un dispositivo.
 * Solo se guarda el identificador de la credencial y la clave pública: nunca el dato biométrico.
 */
@Entity
@Table(name = "credenciales_biometricas")
public class CredencialBiometrica {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    /** Id de la credencial en base64url. */
    @Column(nullable = false, unique = true, length = 512)
    private String credencialId;

    /** Clave pública en formato SubjectPublicKeyInfo (DER), codificada en base64url. */
    @Column(nullable = false, length = 1024)
    private String clavePublica;

    /** Algoritmo COSE: -7 (ES256), -257 (RS256) o -8 (EdDSA). */
    @Column(nullable = false)
    private int algoritmo;

    @Column(nullable = false)
    private long contadorFirmas;

    @Column(length = 100)
    private String nombreDispositivo;

    @Column(nullable = false, updatable = false)
    private Instant creadoEn;

    @PrePersist
    void antesDeGuardar() {
        if (creadoEn == null) {
            creadoEn = Instant.now();
        }
    }

    public Long getId() { return id; }
    public Usuario getUsuario() { return usuario; }
    public void setUsuario(Usuario usuario) { this.usuario = usuario; }
    public String getCredencialId() { return credencialId; }
    public void setCredencialId(String credencialId) { this.credencialId = credencialId; }
    public String getClavePublica() { return clavePublica; }
    public void setClavePublica(String clavePublica) { this.clavePublica = clavePublica; }
    public int getAlgoritmo() { return algoritmo; }
    public void setAlgoritmo(int algoritmo) { this.algoritmo = algoritmo; }
    public long getContadorFirmas() { return contadorFirmas; }
    public void setContadorFirmas(long contadorFirmas) { this.contadorFirmas = contadorFirmas; }
    public String getNombreDispositivo() { return nombreDispositivo; }
    public void setNombreDispositivo(String nombreDispositivo) { this.nombreDispositivo = nombreDispositivo; }
    public Instant getCreadoEn() { return creadoEn; }
}
