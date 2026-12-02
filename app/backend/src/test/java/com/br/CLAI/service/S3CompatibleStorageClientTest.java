package com.br.CLAI.service;

import com.br.CLAI.exception.NaoEncontradoException;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.net.InetSocketAddress;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Armazenamento remoto compatível com S3 / Cloudflare R2")
class S3CompatibleStorageClientTest {

    @Test
    @DisplayName("Deve exigir credenciais obrigatórias quando instanciado")
    void deveExigirCredenciaisObrigatorias() {
        assertThrows(IllegalStateException.class, () ->
                new S3CompatibleStorageClient("", "bucket", "auto", "key", "secret", "prefix"));
        assertThrows(IllegalStateException.class, () ->
                new S3CompatibleStorageClient("https://r2.example.com", "", "auto", "key", "secret", "prefix"));
        assertThrows(IllegalStateException.class, () ->
                new S3CompatibleStorageClient("https://r2.example.com", "bucket", "auto", "", "secret", "prefix"));
        assertThrows(IllegalStateException.class, () ->
                new S3CompatibleStorageClient("https://r2.example.com", "bucket", "auto", "key", "", "prefix"));
    }

    @Test
    @DisplayName("Deve bloquear tentativas de Path Traversal antes de enviar requisição")
    void deveBloquearPathTraversal() {
        S3CompatibleStorageClient client = new S3CompatibleStorageClient(
                "http://127.0.0.1:9999", "sigi-bucket", "auto", "access", "secret", "sigi-anexos");

        assertThrows(SecurityException.class, () -> client.putObject("../../segredo.enc", new byte[]{1, 2}));
        assertThrows(SecurityException.class, () -> client.getObject("../outro/arquivo.enc"));
    }

    @Test
    @DisplayName("Deve assinar requisições SigV4 e integrar com CryptoStorageService (put, get, delete)")
    void devePersistirLerERemoverViaCryptoStorageService() throws Exception {
        Map<String, byte[]> objetos = new ConcurrentHashMap<>();
        Map<String, String> headersRecebidos = new ConcurrentHashMap<>();

        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            String path = exchange.getRequestURI().getPath();
            String method = exchange.getRequestMethod();
            String auth = exchange.getRequestHeaders().getFirst("Authorization");
            if (auth != null) {
                headersRecebidos.put(method + "_AUTH", auth);
            }
            if ("PUT".equals(method)) {
                byte[] body = exchange.getRequestBody().readAllBytes();
                objetos.put(path, body);
                exchange.sendResponseHeaders(200, -1);
            } else if ("GET".equals(method)) {
                byte[] body = objetos.get(path);
                if (body == null) {
                    exchange.sendResponseHeaders(404, -1);
                } else {
                    exchange.sendResponseHeaders(200, body.length);
                    exchange.getResponseBody().write(body);
                }
            } else if ("DELETE".equals(method)) {
                objetos.remove(path);
                exchange.sendResponseHeaders(204, -1);
            } else {
                exchange.sendResponseHeaders(405, -1);
            }
            exchange.close();
        });
        server.start();

        try {
            String endpoint = "http://127.0.0.1:" + server.getAddress().getPort();
            Clock fixedClock = Clock.fixed(Instant.parse("2026-12-02T12:00:00Z"), ZoneOffset.UTC);
            S3CompatibleStorageClient s3Client = new S3CompatibleStorageClient(
                    endpoint,
                    "sigi-prd",
                    "auto",
                    "test-access-key",
                    "test-secret-key",
                    "anexos",
                    HttpClient.newHttpClient(),
                    fixedClock
            );

            CryptoStorageService cryptoStorageService = new CryptoStorageService(
                    "0123456789abcdef0123456789abcdef",
                    "ignored-dir",
                    s3Client
            );

            byte[] original = "Laudo medico confidencial".getBytes(StandardCharsets.UTF_8);
            CryptoStorageService.EncryptedPayload payload = cryptoStorageService.encrypt(original);

            String caminhoSalvo = cryptoStorageService.salvarNoVolume("aluno-1/laudo.enc", payload.ciphertext());
            assertEquals("aluno-1/laudo.enc", caminhoSalvo);
            assertTrue(objetos.containsKey("/sigi-prd/anexos/aluno-1/laudo.enc"));
            assertTrue(headersRecebidos.get("PUT_AUTH").startsWith("AWS4-HMAC-SHA256 Credential=test-access-key/20261202/auto/s3/aws4_request,"));

            byte[] lido = cryptoStorageService.lerDoVolume(caminhoSalvo);
            assertArrayEquals(original, cryptoStorageService.decrypt(lido, payload.ivBase64()));

            cryptoStorageService.excluirSilenciosamente(caminhoSalvo);
            assertFalse(objetos.containsKey("/sigi-prd/anexos/aluno-1/laudo.enc"));
            assertThrows(NaoEncontradoException.class, () -> cryptoStorageService.lerDoVolume(caminhoSalvo));
        } finally {
            server.stop(0);
        }
    }
}
