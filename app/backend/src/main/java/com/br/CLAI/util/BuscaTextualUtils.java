package com.br.CLAI.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.text.Normalizer;
import java.util.HexFormat;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Utilitário compartilhado de normalização textual (remoção de acentos NFD,
 * escape seguro para regex MongoDB e hash SHA-256 para deduplicação).
 */
public final class BuscaTextualUtils {

    private BuscaTextualUtils() {
    }

    public static String normalizarTexto(String valor) {
        if (valor == null) {
            return "";
        }
        String trimmed = valor.trim();
        if (trimmed.isEmpty()) {
            return "";
        }
        return Normalizer.normalize(trimmed, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "")
                .toLowerCase(Locale.ROOT);
    }

    public static String normalizarParaRegex(String valor) {
        String norm = normalizarTexto(valor);
        return norm.isEmpty() ? "" : Pattern.quote(norm);
    }

    public static String normalizarParaLike(String valor) {
        String semAcentos = normalizarTexto(valor);
        if (semAcentos.isEmpty()) {
            return "";
        }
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

    public static String sha256Hex(String valor) {
        String texto = valor != null ? valor : "";
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(texto.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("Algoritmo SHA-256 indisponível na JVM.", ex);
        }
    }
}
