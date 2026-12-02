package com.br.CLAI.service;

import com.br.CLAI.exception.ArmazenamentoException;
import com.br.CLAI.exception.NaoEncontradoException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.HexFormat;

/**
 * Cliente leve S3/Cloudflare R2 via HTTP + AWS Signature V4 (sem SDKs pesados),
 * habilitado quando {@code sigi.storage.provider=s3} para persistir anexos cifrados
 * em ambientes efêmeros como o plano gratuito do Render.
 */
@Component
@ConditionalOnProperty(name = "sigi.storage.provider", havingValue = "s3")
public class S3CompatibleStorageClient {

    private static final Logger log = LoggerFactory.getLogger(S3CompatibleStorageClient.class);

    private static final String EMPTY_SHA256 =
            "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855";
    private static final DateTimeFormatter AMZ_DATE_FORMAT =
            DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'").withZone(ZoneOffset.UTC);
    private static final DateTimeFormatter DATE_STAMP_FORMAT =
            DateTimeFormatter.ofPattern("yyyyMMdd").withZone(ZoneOffset.UTC);

    private final URI baseEndpointUri;
    private final String bucket;
    private final String region;
    private final String accessKeyId;
    private final String secretAccessKey;
    private final String keyPrefix;
    private final HttpClient httpClient;
    private final Clock clock;

    @Autowired
    public S3CompatibleStorageClient(
            @Value("${sigi.storage.s3.endpoint:}") String endpoint,
            @Value("${sigi.storage.s3.bucket:}") String bucket,
            @Value("${sigi.storage.s3.region:auto}") String region,
            @Value("${sigi.storage.s3.access-key-id:}") String accessKeyId,
            @Value("${sigi.storage.s3.secret-access-key:}") String secretAccessKey,
            @Value("${sigi.storage.s3.prefix:sigi-anexos}") String keyPrefix
    ) {
        this(
                endpoint,
                bucket,
                region,
                accessKeyId,
                secretAccessKey,
                keyPrefix,
                HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build(),
                Clock.systemUTC()
        );
    }

    S3CompatibleStorageClient(
            String endpoint,
            String bucket,
            String region,
            String accessKeyId,
            String secretAccessKey,
            String keyPrefix,
            HttpClient httpClient,
            Clock clock
    ) {
        if (endpoint == null || endpoint.isBlank()) {
            throw new IllegalStateException("S3_ENDPOINT é obrigatório quando STORAGE_PROVIDER=s3.");
        }
        if (bucket == null || bucket.isBlank()) {
            throw new IllegalStateException("S3_BUCKET é obrigatório quando STORAGE_PROVIDER=s3.");
        }
        if (accessKeyId == null || accessKeyId.isBlank()) {
            throw new IllegalStateException("S3_ACCESS_KEY_ID é obrigatório quando STORAGE_PROVIDER=s3.");
        }
        if (secretAccessKey == null || secretAccessKey.isBlank()) {
            throw new IllegalStateException("S3_SECRET_ACCESS_KEY é obrigatório quando STORAGE_PROVIDER=s3.");
        }

        String normalizedEndpoint = endpoint.trim().replaceAll("/+$", "");
        this.baseEndpointUri = URI.create(normalizedEndpoint);
        this.bucket = bucket.trim().replaceAll("^/+|/+$", "");
        this.region = (region == null || region.isBlank()) ? "auto" : region.trim();
        this.accessKeyId = accessKeyId.trim();
        this.secretAccessKey = secretAccessKey.trim();
        this.keyPrefix = normalizarPrefixo(keyPrefix);
        this.httpClient = httpClient;
        this.clock = clock;
    }

    public String putObject(String caminhoRelativo, byte[] conteudo) {
        if (conteudo == null || conteudo.length == 0) {
            throw new IllegalArgumentException("O conteúdo para gravação no storage S3/R2 não pode ser vazio.");
        }

        String normalizedRelative = normalizarChaveRelativa(caminhoRelativo);
        String objectKey = construirObjectKey(normalizedRelative);
        String payloadHash = sha256Hex(conteudo);

        HttpRequest request = buildSignedRequest(
                "PUT",
                objectKey,
                payloadHash,
                HttpRequest.BodyPublishers.ofByteArray(conteudo),
                "application/octet-stream"
        );

        try {
            HttpResponse<byte[]> response = httpClient.send(request, HttpResponse.BodyHandlers.ofByteArray());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                log.error("Erro HTTP {} ao gravar objeto '{}' no bucket S3/R2.", response.statusCode(), objectKey);
                throw new ArmazenamentoException("Falha ao persistir o anexo no storage remoto S3/R2.", null);
            }
            return normalizedRelative;
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new ArmazenamentoException("Operação interrompida ao persistir o anexo no storage remoto.", ex);
        } catch (IOException ex) {
            log.error("Erro de rede ao gravar objeto '{}' no bucket S3/R2: {}", objectKey, ex.getMessage(), ex);
            throw new ArmazenamentoException("Erro de comunicação ao persistir o anexo no storage remoto.", ex);
        }
    }

    public byte[] getObject(String caminhoArmazenamento) {
        String normalizedRelative = normalizarChaveRelativa(caminhoArmazenamento);
        String objectKey = construirObjectKey(normalizedRelative);

        HttpRequest request = buildSignedRequest(
                "GET",
                objectKey,
                EMPTY_SHA256,
                HttpRequest.BodyPublishers.noBody(),
                null
        );

        try {
            HttpResponse<byte[]> response = httpClient.send(request, HttpResponse.BodyHandlers.ofByteArray());
            if (response.statusCode() == 404) {
                throw new NaoEncontradoException("Arquivo físico do anexo não encontrado no storage remoto.");
            }
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                log.error("Erro HTTP {} ao ler objeto '{}' do bucket S3/R2.", response.statusCode(), objectKey);
                throw new ArmazenamentoException("Falha ao ler o anexo do storage remoto S3/R2.", null);
            }
            return response.body();
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new ArmazenamentoException("Operação interrompida ao ler o anexo do storage remoto.", ex);
        } catch (IOException ex) {
            log.error("Erro de rede ao ler objeto '{}' do bucket S3/R2: {}", objectKey, ex.getMessage(), ex);
            throw new ArmazenamentoException("Erro de comunicação ao ler o anexo do storage remoto.", ex);
        }
    }

    public void deleteObjectQuietly(String caminhoArmazenamento) {
        if (caminhoArmazenamento == null || caminhoArmazenamento.isBlank()) {
            return;
        }
        try {
            String normalizedRelative = normalizarChaveRelativa(caminhoArmazenamento);
            String objectKey = construirObjectKey(normalizedRelative);

            HttpRequest request = buildSignedRequest(
                    "DELETE",
                    objectKey,
                    EMPTY_SHA256,
                    HttpRequest.BodyPublishers.noBody(),
                    null
            );

            HttpResponse<Void> response = httpClient.send(request, HttpResponse.BodyHandlers.discarding());
            if (response.statusCode() != 404 && (response.statusCode() < 200 || response.statusCode() >= 300)) {
                log.warn("Resposta HTTP {} ao remover objeto '{}' do bucket S3/R2.", response.statusCode(), objectKey);
            }
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            log.warn("Remoção do objeto '{}' interrompida.", caminhoArmazenamento);
        } catch (Exception ex) {
            log.warn("Não foi possível remover objeto '{}' do storage remoto: {}", caminhoArmazenamento, ex.getMessage());
        }
    }

    static String normalizarChaveRelativa(String caminhoRelativo) {
        if (caminhoRelativo == null || caminhoRelativo.isBlank()) {
            throw new IllegalArgumentException("O caminho de armazenamento não pode ser vazio.");
        }
        String clean = caminhoRelativo.trim().replace('\\', '/');
        while (clean.startsWith("/")) {
            clean = clean.substring(1);
        }
        if (clean.isEmpty()) {
            throw new IllegalArgumentException("O caminho de armazenamento não pode ser vazio.");
        }
        for (String segment : clean.split("/")) {
            if (segment.isEmpty() || ".".equals(segment) || "..".equals(segment)) {
                throw new SecurityException("Tentativa de Path Traversal bloqueada ao acessar o storage remoto.");
            }
        }
        return clean;
    }

    private String normalizarPrefixo(String prefix) {
        if (prefix == null || prefix.isBlank()) {
            return "";
        }
        String clean = prefix.trim().replace('\\', '/').replaceAll("^/+|/+$", "");
        return clean;
    }

    private String construirObjectKey(String normalizedRelative) {
        return keyPrefix.isEmpty() ? normalizedRelative : keyPrefix + "/" + normalizedRelative;
    }

    private HttpRequest buildSignedRequest(
            String method,
            String objectKey,
            String payloadHash,
            HttpRequest.BodyPublisher bodyPublisher,
            String contentType
    ) {
        Instant now = Instant.now(clock);
        String amzDate = AMZ_DATE_FORMAT.format(now);
        String dateStamp = DATE_STAMP_FORMAT.format(now);

        String basePath = baseEndpointUri.getPath() == null ? "" : baseEndpointUri.getPath().replaceAll("/+$", "");
        String canonicalUri = encodeUriPath(basePath + "/" + bucket + "/" + objectKey);
        String hostHeader = formatHostHeader(baseEndpointUri);
        URI targetUri = URI.create(
                baseEndpointUri.getScheme() + "://" + hostHeader + canonicalUri
        );

        String canonicalHeaders = "host:" + hostHeader + "\n"
                + "x-amz-content-sha256:" + payloadHash + "\n"
                + "x-amz-date:" + amzDate + "\n";
        String signedHeaders = "host;x-amz-content-sha256;x-amz-date";

        String canonicalRequest = method + "\n"
                + canonicalUri + "\n"
                + "\n"
                + canonicalHeaders + "\n"
                + signedHeaders + "\n"
                + payloadHash;

        String scope = dateStamp + "/" + region + "/s3/aws4_request";
        String stringToSign = "AWS4-HMAC-SHA256\n"
                + amzDate + "\n"
                + scope + "\n"
                + sha256Hex(canonicalRequest.getBytes(StandardCharsets.UTF_8));

        byte[] signingKey = getSignatureKey(secretAccessKey, dateStamp, region, "s3");
        String signature = HexFormat.of().formatHex(hmacSha256(signingKey, stringToSign));

        String authorization = "AWS4-HMAC-SHA256 Credential=" + accessKeyId + "/" + scope
                + ", SignedHeaders=" + signedHeaders
                + ", Signature=" + signature;

        HttpRequest.Builder builder = HttpRequest.newBuilder(targetUri)
                .timeout(Duration.ofSeconds(30))
                .header("x-amz-date", amzDate)
                .header("x-amz-content-sha256", payloadHash)
                .header("Authorization", authorization);

        if (contentType != null) {
            builder.header("Content-Type", contentType);
        }

        return builder.method(method, bodyPublisher).build();
    }

    private static String formatHostHeader(URI uri) {
        int port = uri.getPort();
        if (port == -1
                || ("http".equalsIgnoreCase(uri.getScheme()) && port == 80)
                || ("https".equalsIgnoreCase(uri.getScheme()) && port == 443)) {
            return uri.getHost();
        }
        return uri.getHost() + ":" + port;
    }

    private static String encodeUriPath(String path) {
        StringBuilder out = new StringBuilder();
        byte[] bytes = path.getBytes(StandardCharsets.UTF_8);
        for (byte b : bytes) {
            int ch = b & 0xFF;
            if ((ch >= 'A' && ch <= 'Z')
                    || (ch >= 'a' && ch <= 'z')
                    || (ch >= '0' && ch <= '9')
                    || ch == '-' || ch == '_' || ch == '.' || ch == '~' || ch == '/') {
                out.append((char) ch);
            } else {
                out.append('%');
                out.append(Character.toUpperCase(Character.forDigit((ch >> 4) & 0xF, 16)));
                out.append(Character.toUpperCase(Character.forDigit(ch & 0xF, 16)));
            }
        }
        return out.toString();
    }

    private static String sha256Hex(byte[] data) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(data));
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("SHA-256 indisponível na JVM.", ex);
        }
    }

    private static byte[] hmacSha256(byte[] key, String data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(key, "HmacSHA256"));
            return mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("HmacSHA256 indisponível na JVM.", ex);
        }
    }

    private static byte[] getSignatureKey(String secretKey, String dateStamp, String regionName, String serviceName) {
        byte[] kSecret = ("AWS4" + secretKey).getBytes(StandardCharsets.UTF_8);
        byte[] kDate = hmacSha256(kSecret, dateStamp);
        byte[] kRegion = hmacSha256(kDate, regionName);
        byte[] kService = hmacSha256(kRegion, serviceName);
        return hmacSha256(kService, "aws4_request");
    }
}
