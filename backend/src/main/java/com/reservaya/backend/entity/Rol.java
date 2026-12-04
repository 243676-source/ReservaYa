package com.reservaya.backend.entity;

public enum Rol {
    ROLE_USER("cliente"),
    ROLE_ADMIN("proveedor");

    private final String etiqueta;

    Rol(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }

    public static Rol desdeEtiqueta(String etiqueta) {
        if (etiqueta == null || etiqueta.isBlank()) {
            return ROLE_USER;
        }
        for (Rol rol : values()) {
            if (rol.etiqueta.equalsIgnoreCase(etiqueta.trim())) {
                return rol;
            }
        }
        throw new IllegalArgumentException("Rol no válido: " + etiqueta);
    }
}