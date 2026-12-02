package com.br.CLAI.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.time.LocalDateTime;

public class DataAnoValidoLocalDateTimeValidator implements ConstraintValidator<DataAnoValido, LocalDateTime> {

    private int anoMinimo;
    private int anoMaximo;

    @Override
    public void initialize(DataAnoValido constraintAnnotation) {
        this.anoMinimo = constraintAnnotation.anoMinimo();
        this.anoMaximo = constraintAnnotation.anoMaximo();
    }

    @Override
    public boolean isValid(LocalDateTime value, ConstraintValidatorContext context) {
        if (value == null) {
            return true;
        }
        int ano = value.getYear();
        return ano >= anoMinimo && ano <= anoMaximo;
    }
}
