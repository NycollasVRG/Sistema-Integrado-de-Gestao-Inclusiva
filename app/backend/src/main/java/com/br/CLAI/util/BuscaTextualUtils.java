package com.br.CLAI.util;

import java.text.Normalizer;
import java.util.Locale;

/**
 * Utilitário compartilhado de normalização textual (remoção de acentos NFD e escape de curingas LIKE).
 */
public final class BuscaTextualUtils {

    private BuscaTextualUtils() {
    }

    public static String normalizarParaLike(String valor) {
        if (valor == null) {
            return "";
        }
        String trimmed = valor.trim();
        if (trimmed.isEmpty()) {
            return "";
        }
        String semAcentos = Normalizer.normalize(trimmed, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "")
                .toLowerCase(Locale.ROOT);
        return semAcentos
                .replace("!", "!!")
                .replace("%", "!%")
                .replace("_", "!_");
    }

    public static String normalizarChaveComparacao(String valor) {
        if (valor == null || valor.isBlank()) {
            return "";
        }
        return Normalizer.normalize(valor.trim(), Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("[-_]+", " ")
                .replaceAll("\\s+", " ")
                .trim();
    }
}
