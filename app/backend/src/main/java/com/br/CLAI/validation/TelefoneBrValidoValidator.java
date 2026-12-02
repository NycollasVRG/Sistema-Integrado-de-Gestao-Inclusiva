package com.br.CLAI.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.util.regex.Pattern;

public class TelefoneBrValidoValidator implements ConstraintValidator<TelefoneBrValido, String> {

    private static final Pattern CARACTERES_PERMITIDOS = Pattern.compile("^[0-9()\\s-]+$");
    private static final Pattern TODOS_IGUAIS = Pattern.compile("^(\\d)\\1+$");

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        if (value == null || value.isBlank()) {
            return true;
        }
        String limpo = value.trim();
        if (!CARACTERES_PERMITIDOS.matcher(limpo).matches()) {
            return false;
        }

        String digitos = limpo.replaceAll("\\D", "");
        if (digitos.length() != 10 && digitos.length() != 11) {
            return false;
        }
        if (TODOS_IGUAIS.matcher(digitos).matches()) {
            return false;
        }

        int ddd = Integer.parseInt(digitos.substring(0, 2));
        if (ddd < 11 || ddd > 99) {
            return false;
        }

        String assinante = digitos.substring(2);
        if (TODOS_IGUAIS.matcher(assinante).matches()) {
            return false;
        }

        char primeiroDigitoAssinante = assinante.charAt(0);
        if (digitos.length() == 11) {
            return primeiroDigitoAssinante == '9';
        }
        return primeiroDigitoAssinante >= '2' && primeiroDigitoAssinante <= '5';
    }
}
