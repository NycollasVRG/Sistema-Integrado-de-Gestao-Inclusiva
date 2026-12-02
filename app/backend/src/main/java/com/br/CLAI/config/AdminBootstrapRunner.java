package com.br.CLAI.config;

import com.br.CLAI.domain.Usuario;
import com.br.CLAI.domain.enums.NivelRestricao;
import com.br.CLAI.domain.enums.Role;
import com.br.CLAI.repository.UsuarioRepository;
import com.br.CLAI.util.CpfUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Provisiona de forma idempotente e fail-fast o usuário ADMIN inicial quando o banco
 * ainda não possui nenhum administrador cadastrado (cenário típico de primeiro deploy em produção).
 */
@Component
@Order(10)
public class AdminBootstrapRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminBootstrapRunner.class);

    private static final int MIN_USERNAME_LENGTH = 6;
    private static final int MAX_USERNAME_LENGTH = 100;
    private static final int MIN_PASSWORD_LENGTH = 12;
    private static final int MAX_PASSWORD_LENGTH = 100;
    private static final Pattern USERNAME_PATTERN = Pattern.compile("^[a-z0-9._-]+$");

    private static final Set<String> USERNAMES_PROIBIDOS = Set.of(
            "admin", "admin123", "administrator", "administrador",
            "root", "superuser", "sysadmin", "user", "usuario", "teste", "test"
    );

    private static final Set<String> SENHAS_FRACAS = Set.of(
            "admin123", "admin1234", "admin@123", "senha123", "senha1234",
            "password", "password123", "changeme", "123456789012", "qwerty123456"
    );

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final Environment environment;
    private final String bootstrapUsername;
    private final String bootstrapPassword;
    private final String bootstrapNome;
    private final String bootstrapCpf;

    public AdminBootstrapRunner(
            UsuarioRepository usuarioRepository,
            PasswordEncoder passwordEncoder,
            Environment environment,
            @Value("${sigi.bootstrap.admin.username:}") String bootstrapUsername,
            @Value("${sigi.bootstrap.admin.password:}") String bootstrapPassword,
            @Value("${sigi.bootstrap.admin.nome:Administrador do Sistema}") String bootstrapNome,
            @Value("${sigi.bootstrap.admin.cpf:}") String bootstrapCpf
    ) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.environment = environment;
        this.bootstrapUsername = bootstrapUsername;
        this.bootstrapPassword = bootstrapPassword;
        this.bootstrapNome = bootstrapNome;
        this.bootstrapCpf = bootstrapCpf;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (usuarioRepository.existsByRole(Role.ADMIN)) {
            return;
        }

        boolean isPrd = environment != null && environment.acceptsProfiles(Profiles.of("prd"));
        boolean usernameVazio = bootstrapUsername == null || bootstrapUsername.isBlank();
        boolean passwordVazio = bootstrapPassword == null || bootstrapPassword.isBlank();

        if (usernameVazio || passwordVazio) {
            if (isPrd) {
                throw new IllegalStateException(
                        "Nenhum usuário ADMIN existe no banco e BOOTSTRAP_ADMIN_USERNAME / BOOTSTRAP_ADMIN_PASSWORD "
                                + "não foram configurados para o perfil 'prd'."
                );
            }
            return;
        }

        String username = validarUsername(bootstrapUsername);
        String password = validarSenhaForte(bootstrapPassword, username);
        String nome = (bootstrapNome == null || bootstrapNome.isBlank())
                ? "Administrador do Sistema"
                : bootstrapNome.trim();
        String cpf = validarCpfOpcional(bootstrapCpf);

        if (usuarioRepository.existsByUsernameIgnoreCase(username)) {
            throw new IllegalStateException(
                    "Já existe um usuário não-ADMIN utilizando o username configurado para bootstrap: " + username
            );
        }

        Usuario admin = new Usuario(
                nome,
                username,
                passwordEncoder.encode(password),
                Role.ADMIN,
                NivelRestricao.SUPER_RESTRICAO,
                Boolean.TRUE
        );
        admin.setCpf(cpf);
        admin.setAcessoAtivo(Boolean.TRUE);
        admin.setSistema(Boolean.TRUE);

        usuarioRepository.save(admin);
        log.info("Usuário ADMIN inicial '{}' provisionado com sucesso via bootstrap.", username);
    }

    private String validarUsername(String rawUsername) {
        String normalized = rawUsername.trim().toLowerCase(Locale.ROOT);
        if (normalized.length() < MIN_USERNAME_LENGTH || normalized.length() > MAX_USERNAME_LENGTH) {
            throw new IllegalArgumentException(
                    "BOOTSTRAP_ADMIN_USERNAME deve ter entre " + MIN_USERNAME_LENGTH
                            + " e " + MAX_USERNAME_LENGTH + " caracteres."
            );
        }
        if (!USERNAME_PATTERN.matcher(normalized).matches()) {
            throw new IllegalArgumentException(
                    "BOOTSTRAP_ADMIN_USERNAME deve conter apenas letras minúsculas, números, '.', '_' ou '-'."
            );
        }
        if (USERNAMES_PROIBIDOS.contains(normalized)) {
            throw new IllegalArgumentException(
                    "BOOTSTRAP_ADMIN_USERNAME não pode utilizar um identificador genérico ou previsível."
            );
        }
        return normalized;
    }

    private String validarSenhaForte(String rawPassword, String username) {
        String senha = rawPassword.trim();
        if (senha.length() < MIN_PASSWORD_LENGTH || senha.length() > MAX_PASSWORD_LENGTH) {
            throw new IllegalArgumentException(
                    "BOOTSTRAP_ADMIN_PASSWORD deve possuir entre " + MIN_PASSWORD_LENGTH
                            + " e " + MAX_PASSWORD_LENGTH + " caracteres."
            );
        }

        String lower = senha.toLowerCase(Locale.ROOT);
        if (SENHAS_FRACAS.contains(lower) || lower.contains(username)) {
            throw new IllegalArgumentException(
                    "BOOTSTRAP_ADMIN_PASSWORD é fraca ou contém o username do administrador."
            );
        }

        boolean temMaiuscula = false;
        boolean temMinuscula = false;
        boolean temDigito = false;
        boolean temEspecial = false;

        for (int i = 0; i < senha.length(); i++) {
            char c = senha.charAt(i);
            if (Character.isUpperCase(c)) {
                temMaiuscula = true;
            } else if (Character.isLowerCase(c)) {
                temMinuscula = true;
            } else if (Character.isDigit(c)) {
                temDigito = true;
            } else if (!Character.isWhitespace(c)) {
                temEspecial = true;
            }
        }

        if (!temMaiuscula || !temMinuscula || !temDigito || !temEspecial) {
            throw new IllegalArgumentException(
                    "BOOTSTRAP_ADMIN_PASSWORD deve conter letras maiúsculas, minúsculas, números e caracteres especiais."
            );
        }

        return senha;
    }

    private String validarCpfOpcional(String rawCpf) {
        String cpfNormalizado = CpfUtils.normalizar(rawCpf);
        if (cpfNormalizado == null) {
            return null;
        }
        if (!CpfUtils.isValido(cpfNormalizado)) {
            throw new IllegalArgumentException("BOOTSTRAP_ADMIN_CPF informado é inválido.");
        }
        if (usuarioRepository.existsByCpf(cpfNormalizado)) {
            throw new IllegalStateException("Já existe um usuário cadastrado com BOOTSTRAP_ADMIN_CPF.");
        }
        return cpfNormalizado;
    }
}
