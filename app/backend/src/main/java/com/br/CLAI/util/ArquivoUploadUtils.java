package com.br.CLAI.util;

import com.br.CLAI.exception.RegraDeNegocioException;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Set;

/**
 * Utilitário centralizado para sanitização de nomes de arquivos, validação estrita de MIME + magic bytes
 * (PDF, PNG, JPEG) e construção padronizada de respostas HTTP seguras de download binário.
 */
public final class ArquivoUploadUtils {

    private static final Set<String> CONTENT_TYPES_PERMITIDOS = Set.of(
            "application/pdf",
            "image/png",
            "image/jpeg",
            "image/jpg"
    );

    private ArquivoUploadUtils() {
    }

    public static String sanitizarNomeArquivo(String nomeBruto, String nomePadrao) {
        String fallback = (nomePadrao != null && !nomePadrao.isBlank()) ? nomePadrao : "documento.pdf";
        if (nomeBruto == null || nomeBruto.isBlank()) {
            return fallback;
        }
        String apenasNome = nomeBruto.replace('\\', '/');
        int ultimaBarra = apenasNome.lastIndexOf('/');
        if (ultimaBarra >= 0) {
            apenasNome = apenasNome.substring(ultimaBarra + 1);
        }
        String limpo = apenasNome.replaceAll("[^a-zA-Z0-9._-]", "_");
        return limpo.isBlank() ? fallback : limpo;
    }

    public static String validarEResolverContentTypeSeguro(MultipartFile arquivo, byte[] bytesConteudo) {
        if (bytesConteudo == null || bytesConteudo.length < 4) {
            throw new RegraDeNegocioException(
                    "Arquivo inválido ou corrompido. Envie um documento válido em formato PDF, PNG ou JPEG."
            );
        }

        String mimeDetectadoPorAssinatura = detectarMimePorMagicBytes(bytesConteudo);
        if (mimeDetectadoPorAssinatura == null) {
            throw new RegraDeNegocioException(
                    "Tipo de arquivo não permitido ou assinatura binária inválida. Envie um arquivo PDF, PNG ou JPEG válido."
            );
        }

        String contentTypeDeclarado = arquivo != null ? arquivo.getContentType() : null;
        if (contentTypeDeclarado != null && !contentTypeDeclarado.isBlank()) {
            String normalizado = contentTypeDeclarado.trim().toLowerCase(Locale.ROOT);
            int pontoVirgula = normalizado.indexOf(';');
            if (pontoVirgula >= 0) {
                normalizado = normalizado.substring(0, pontoVirgula).trim();
            }
            if ("image/jpg".equals(normalizado)) {
                normalizado = "image/jpeg";
            }
            if (!"application/octet-stream".equals(normalizado)) {
                if (!CONTENT_TYPES_PERMITIDOS.contains(normalizado) || !normalizado.equals(mimeDetectadoPorAssinatura)) {
                    throw new RegraDeNegocioException(
                            "O tipo declarado do arquivo não corresponde ao conteúdo real ou não é permitido. Envie PDF, PNG ou JPEG."
                    );
                }
            }
        }

        return mimeDetectadoPorAssinatura;
    }

    public static String detectarMimePorMagicBytes(byte[] bytes) {
        if (bytes == null || bytes.length < 4) {
            return null;
        }
        // PDF: %PDF- (25 50 44 46 2D)
        if (bytes.length >= 5
                && bytes[0] == 0x25
                && bytes[1] == 0x50
                && bytes[2] == 0x44
                && bytes[3] == 0x46
                && bytes[4] == 0x2D) {
            return "application/pdf";
        }
        // PNG: 89 50 4E 47 0D 0A 1A 0A
        if (bytes.length >= 8
                && (bytes[0] & 0xFF) == 0x89
                && bytes[1] == 0x50
                && bytes[2] == 0x4E
                && bytes[3] == 0x47
                && bytes[4] == 0x0D
                && bytes[5] == 0x0A
                && bytes[6] == 0x1A
                && bytes[7] == 0x0A) {
            return "image/png";
        }
        // JPEG: FF D8 FF
        if ((bytes[0] & 0xFF) == 0xFF
                && (bytes[1] & 0xFF) == 0xD8
                && (bytes[2] & 0xFF) == 0xFF) {
            return "image/jpeg";
        }
        return null;
    }

    public static ResponseEntity<byte[]> construirRespostaDownload(
            String nomeOriginal,
            String contentType,
            byte[] conteudo
    ) {
        MediaType mediaType;
        try {
            mediaType = (contentType != null && !contentType.isBlank())
                    ? MediaType.parseMediaType(contentType)
                    : MediaType.APPLICATION_OCTET_STREAM;
        } catch (Exception ex) {
            mediaType = MediaType.APPLICATION_OCTET_STREAM;
        }

        ContentDisposition contentDisposition = ContentDisposition.attachment()
                .filename(sanitizarNomeArquivo(nomeOriginal, "documento.pdf"), StandardCharsets.UTF_8)
                .build();

        byte[] payload = conteudo != null ? conteudo : new byte[0];
        return ResponseEntity.ok()
                .contentType(mediaType)
                .contentLength(payload.length)
                .cacheControl(CacheControl.noStore().mustRevalidate())
                .header(HttpHeaders.CONTENT_DISPOSITION, contentDisposition.toString())
                .header("X-Content-Type-Options", "nosniff")
                .body(payload);
    }
}
