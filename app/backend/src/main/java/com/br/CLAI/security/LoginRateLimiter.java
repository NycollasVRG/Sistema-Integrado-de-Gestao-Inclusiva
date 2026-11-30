package com.br.CLAI.security;

import com.br.CLAI.exception.MuitasTentativasLoginException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Limitador de tentativas falhas de autenticação por chave (IP + username) em janela deslizante,
 * prevenindo ataques de força bruta e credential stuffing em {@code POST /api/auth/login}.
 */
@Component
public class LoginRateLimiter {

    private static final int MAX_CHAVES_MONITORADAS = 10_000;

    private final int maxTentativasFalhas;
    private final Duration janela;
    private final Clock clock;
    private final Map<String, Deque<Instant>> falhasPorChave = new ConcurrentHashMap<>();

    public LoginRateLimiter() {
        this(5, 60L, Clock.systemUTC());
    }

    @Autowired
    public LoginRateLimiter(
            @Value("${sigi.security.login-max-failed-attempts:5}") int maxTentativasFalhas,
            @Value("${sigi.security.login-window-seconds:60}") long janelaSegundos,
            Clock clock
    ) {
        this.maxTentativasFalhas = Math.max(1, maxTentativasFalhas);
        this.janela = Duration.ofSeconds(Math.max(1L, janelaSegundos));
        this.clock = clock != null ? clock : Clock.systemUTC();
    }

    public void verificarPermissaoTentativa(String username, String ipOrigem) {
        String chave = construirChave(username, ipOrigem);
        Instant agora = Instant.now(clock);
        Instant corte = agora.minus(janela);

        Deque<Instant> tentativas = falhasPorChave.get(chave);
        if (tentativas == null) {
            return;
        }

        synchronized (tentativas) {
            expirarAntigas(tentativas, corte);
            if (tentativas.size() >= maxTentativasFalhas) {
                Instant maisAntiga = tentativas.peekFirst();
                long espera = maisAntiga != null
                        ? Math.max(1L, Duration.between(agora, maisAntiga.plus(janela)).toSeconds())
                        : janela.toSeconds();
                throw new MuitasTentativasLoginException(
                        "Muitas tentativas falhas de login. Aguarde " + espera + " segundos antes de tentar novamente.",
                        espera
                );
            }
        }
    }

    public void registrarFalha(String username, String ipOrigem) {
        if (falhasPorChave.size() >= MAX_CHAVES_MONITORADAS) {
            limparChavesExpiradas();
        }
        String chave = construirChave(username, ipOrigem);
        Instant agora = Instant.now(clock);
        Instant corte = agora.minus(janela);

        Deque<Instant> tentativas = falhasPorChave.computeIfAbsent(chave, k -> new ArrayDeque<>());
        synchronized (tentativas) {
            expirarAntigas(tentativas, corte);
            tentativas.addLast(agora);
        }
    }

    public void limparFalhas(String username, String ipOrigem) {
        falhasPorChave.remove(construirChave(username, ipOrigem));
    }

    private void limparChavesExpiradas() {
        Instant corte = Instant.now(clock).minus(janela);
        falhasPorChave.entrySet().removeIf(entry -> {
            Deque<Instant> d = entry.getValue();
            synchronized (d) {
                expirarAntigas(d, corte);
                return d.isEmpty();
            }
        });
    }

    private void expirarAntigas(Deque<Instant> tentativas, Instant corte) {
        while (!tentativas.isEmpty() && tentativas.peekFirst().isBefore(corte)) {
            tentativas.pollFirst();
        }
    }

    private String construirChave(String username, String ipOrigem) {
        String usernameNorm = username != null ? username.trim().toLowerCase(Locale.ROOT) : "anon";
        String ipNorm = (ipOrigem != null && !ipOrigem.isBlank()) ? ipOrigem.trim() : "unknown";
        return ipNorm + "|" + usernameNorm;
    }
}
