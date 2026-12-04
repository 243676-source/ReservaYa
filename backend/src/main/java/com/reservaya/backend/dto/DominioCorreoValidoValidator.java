package com.reservaya.backend.dto;

import com.reservaya.backend.util.VerificadorDominioCorreo;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class DominioCorreoValidoValidator implements ConstraintValidator<DominioCorreoValido, String> {

    private final VerificadorDominioCorreo verificador;

    public DominioCorreoValidoValidator(VerificadorDominioCorreo verificador) {
        this.verificador = verificador;
    }

    @Override
    public boolean isValid(String correo, ConstraintValidatorContext context) {
        // Si el correo viene vacío o con mal formato, de eso se encargan @NotBlank y @Pattern.
        if (correo == null || !correo.trim().matches(Patrones.CORREO)) {
            return true;
        }
        return verificador.puedeRecibirCorreo(correo.trim());
    }
}
