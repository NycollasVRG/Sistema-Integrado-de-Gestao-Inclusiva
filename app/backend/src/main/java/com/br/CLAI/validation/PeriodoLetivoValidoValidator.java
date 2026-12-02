package com.br.CLAI.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.util.regex.Pattern;

public class PeriodoLetivoValidoValidator implements ConstraintValidator<PeriodoLetivoValido, String> {

    private static final Pattern PADRAO_PERIODO = Pattern.compile("^(\\d{4})\\.([12])$");

    private int anoMinimo;
    private int anoMaximo;

    @Override
    public void initialize(PeriodoLetivoValido constraintAnnotation) {
        this.anoMinimo = constraintAnnotation.anoMinimo();
        this.anoMaximo = constraintAnnotation.anoMaximo();
    }

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        if (value == null || value.isBlank()) {
            return true;
        }
        String limpo = value.trim();
        var matcher = PADRAO_PERIODO.matcher(limpo);
        if (!matcher.matches()) {
            return false;
        }
        int ano = Integer.parseInt(matcher.group(1));
        return ano >= anoMinimo && ano <= anoMaximo;
    }
}
