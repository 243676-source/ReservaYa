package com.reservaya.backend.dto;

public final class Patrones {

    public static final String NOMBRE_PERSONA = "^\\p{IsLatin}[\\p{IsLatin} .'\\-]*$";

    public static final String NOMBRE_NEGOCIO = "^[\\p{IsLatin}0-9][\\p{IsLatin}0-9 .,'&()#\\-]*$";

    public static final String CATEGORIA = "^\\p{IsLatin}[\\p{IsLatin} \\-]*$";

    public static final String DIRECCION = "^[\\p{IsLatin}0-9][\\p{IsLatin}0-9 .,#/\\-]*$";

    public static final String TELEFONO = "^[0-9]{10}$";

    public static final String PASSWORD = "^(?=.*[A-Z])(?=.*\\d)(?=.*[^A-Za-z0-9])\\S+$";

    public static final String CODIGO_OTP = "^[0-9]{6}$";

    public static final String BASE64URL = "^[A-Za-z0-9_\\-]+={0,2}$";

    public static final String TEXTO_LIBRE = "^[^<>]*$";

    public static final String CORREO = "^[A-Za-z0-9._%+\\-]+@[A-Za-z0-9.\\-]+\\.[A-Za-z]{2,}$";

    private Patrones() {
    }
}