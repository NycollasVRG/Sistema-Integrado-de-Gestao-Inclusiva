package com.br.CLAI.util;

/**
 * Utilitário para normalização e validação algorítmica de CPF (módulo 11).
 */
public final class CpfUtils {

    private CpfUtils() {
    }

    /**
     * Remove caracteres não numéricos. Retorna {@code null} se a entrada for nula ou não contiver dígitos.
     */
    public static String normalizar(String cpf) {
        if (cpf == null) {
            return null;
        }
        String digitos = cpf.replaceAll("\\D", "");
        return digitos.isEmpty() ? null : digitos;
    }

    /**
     * Valida se o CPF possui 11 dígitos, não é composto por dígitos repetidos
     * e satisfaz os dois dígitos verificadores.
     */
    public static boolean isValido(String cpf) {
        String digitos = normalizar(cpf);
        if (digitos == null || digitos.length() != 11) {
            return false;
        }
        if (todosDigitosIguais(digitos)) {
            return false;
        }

        int primeiroDigito = calcularDigito(digitos, 9, 10);
        if (primeiroDigito != Character.digit(digitos.charAt(9), 10)) {
            return false;
        }

        int segundoDigito = calcularDigito(digitos, 10, 11);
        return segundoDigito == Character.digit(digitos.charAt(10), 10);
    }

    private static boolean todosDigitosIguais(String digitos) {
        char primeiro = digitos.charAt(0);
        for (int i = 1; i < digitos.length(); i++) {
            if (digitos.charAt(i) != primeiro) {
                return false;
            }
        }
        return true;
    }

    private static int calcularDigito(String digitos, int tamanho, int pesoInicial) {
        int soma = 0;
        for (int i = 0; i < tamanho; i++) {
            soma += Character.digit(digitos.charAt(i), 10) * (pesoInicial - i);
        }
        int resto = soma % 11;
        return resto < 2 ? 0 : 11 - resto;
    }
}
