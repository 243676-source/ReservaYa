package com.reservaya.backend.dto;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** El dominio del correo debe existir en DNS y poder recibir correo. */
@Target({ElementType.FIELD, ElementType.RECORD_COMPONENT, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = DominioCorreoValidoValidator.class)
public @interface DominioCorreoValido {
    String message() default "El dominio del correo no existe o no puede recibir correos";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}
