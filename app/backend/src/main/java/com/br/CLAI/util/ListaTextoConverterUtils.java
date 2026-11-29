package com.br.CLAI.util;

import java.util.Arrays;
import java.util.List;

/**
 * Utilitário compartilhado e sem estado para serialização/desserialização de listas textuais curtas
 * persistidas em colunas VARCHAR/TEXT, evitando acoplamento entre mappers e services de domínio
 * e prevenindo corrupção caso um item contenha o delimitador literal {@code "||"}.
 */
public final class ListaTextoConverterUtils {

    private static final String SEPARADOR = "||";
    private static final String SEPARADOR_ESCAPADO = "&#124;&#124;";

    private ListaTextoConverterUtils() {
    }

    public static String serializar(List<String> opcoes) {
        if (opcoes == null || opcoes.isEmpty()) {
            return null;
        }
        List<String> limpas = opcoes.stream()
                .filter(s -> s != null && !s.isBlank())
                .map(String::trim)
                .distinct()
                .map(s -> s.replace(SEPARADOR, SEPARADOR_ESCAPADO))
                .toList();
        return limpas.isEmpty() ? null : String.join(SEPARADOR, limpas);
    }

    public static List<String> desserializar(String valor) {
        if (valor == null || valor.isBlank()) {
            return List.of();
        }
        return Arrays.stream(valor.split("\\|\\|"))
                .map(String::trim)
                .filter(s -> !s.isBlank())
                .map(s -> s.replace(SEPARADOR_ESCAPADO, SEPARADOR))
                .toList();
    }
}
