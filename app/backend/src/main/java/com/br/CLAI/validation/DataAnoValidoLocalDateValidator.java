package com.br.CLAI.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.time.LocalDate;

public class DataAnoValidoLocalDateValidator implements ConstraintValidator<DataAnoValido, LocalDate> {

    private int anoMinimo;
    private int anoMaximo;

    @Override
    public void initialize(DataAnoValido constraintAnnotation) {
        this.anoMinimo = constraintAnnotation.anoMinimo();
        this.anoMaximo = constraintAnnotation.anoMaximo();
    }

    @Override
    public boolean isValid(LocalDate value, ConstraintValidatorContext context) {
        if (value == null) {
            return true;
        }
        int ano = value.getYear();
        return ano >= anoMinimo && ano <= anoMaximo;
    }
}
