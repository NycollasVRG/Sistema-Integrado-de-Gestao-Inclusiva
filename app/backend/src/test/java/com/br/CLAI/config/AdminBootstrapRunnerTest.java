package com.br.CLAI.config;

import com.br.CLAI.domain.Usuario;
import com.br.CLAI.domain.enums.NivelRestricao;
import com.br.CLAI.domain.enums.Role;
import com.br.CLAI.repository.UsuarioRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@DisplayName("Bootstrap seguro do Administrador inicial")
class AdminBootstrapRunnerTest {

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @Test
    @DisplayName("Não deve fazer nada se já existir um usuário ADMIN cadastrado")
    void deveIgnorarQuandoAdminJaExiste() {
        UsuarioRepository repo = mock(UsuarioRepository.class);
        when(repo.existsByRole(Role.ADMIN)).thenReturn(true);

        MockEnvironment env = new MockEnvironment().withProperty("spring.profiles.active", "prd");
        env.setActiveProfiles("prd");

        AdminBootstrapRunner runner = new AdminBootstrapRunner(
                repo, passwordEncoder, env, "", "", "Admin", ""
        );
        runner.run(new DefaultApplicationArguments());

        verify(repo, never()).save(any());
    }

    @Test
    @DisplayName("Em PRD sem ADMIN, deve falhar se BOOTSTRAP_ADMIN_USERNAME ou PASSWORD estiverem vazios")
    void deveFalharEmPrdSemCredenciaisBootstrap() {
        UsuarioRepository repo = mock(UsuarioRepository.class);
        when(repo.existsByRole(Role.ADMIN)).thenReturn(false);

        MockEnvironment env = new MockEnvironment();
        env.setActiveProfiles("prd");

        AdminBootstrapRunner runner = new AdminBootstrapRunner(
                repo, passwordEncoder, env, "", "", "Admin", ""
        );

        assertThrows(IllegalStateException.class, () -> runner.run(new DefaultApplicationArguments()));
        verify(repo, never()).save(any());
    }

    @Test
    @DisplayName("Deve rejeitar username previsível ou senha fraca (como admin123)")
    void deveRejeitarCredenciaisFracas() {
        UsuarioRepository repo = mock(UsuarioRepository.class);
        when(repo.existsByRole(Role.ADMIN)).thenReturn(false);

        MockEnvironment env = new MockEnvironment();
        env.setActiveProfiles("prd");

        AdminBootstrapRunner usernameTrivial = new AdminBootstrapRunner(
                repo, passwordEncoder, env, "admin", "Sigi#Clai2026!Prd", "Admin", ""
        );
        assertThrows(IllegalArgumentException.class, () -> usernameTrivial.run(new DefaultApplicationArguments()));

        AdminBootstrapRunner senhaBasica = new AdminBootstrapRunner(
                repo, passwordEncoder, env, "gestor.clai.ifpb", "admin123", "Admin", ""
        );
        assertThrows(IllegalArgumentException.class, () -> senhaBasica.run(new DefaultApplicationArguments()));

        AdminBootstrapRunner senhaSemComplexidade = new AdminBootstrapRunner(
                repo, passwordEncoder, env, "gestor.clai.ifpb", "senhalongasemnumero", "Admin", ""
        );
        assertThrows(IllegalArgumentException.class, () -> senhaSemComplexidade.run(new DefaultApplicationArguments()));

        verify(repo, never()).save(any());
    }

    @Test
    @DisplayName("Deve provisionar ADMIN estrutural com hash BCrypt quando banco não tem ADMIN e credenciais são fortes")
    void deveProvisionarAdminComCredenciaisFortes() {
        UsuarioRepository repo = mock(UsuarioRepository.class);
        when(repo.existsByRole(Role.ADMIN)).thenReturn(false);
        when(repo.existsByUsernameIgnoreCase("gestor.clai.ifpb")).thenReturn(false);

        MockEnvironment env = new MockEnvironment();
        env.setActiveProfiles("prd");

        AdminBootstrapRunner runner = new AdminBootstrapRunner(
                repo, passwordEncoder, env,
                "Gestor.CLAI.IFPB",
                "K9#mP2!xQ7vL4@nR8",
                "Gestor Principal CLAI",
                ""
        );

        runner.run(new DefaultApplicationArguments());

        ArgumentCaptor<Usuario> captor = ArgumentCaptor.forClass(Usuario.class);
        verify(repo).save(captor.capture());

        Usuario salvo = captor.getValue();
        assertEquals("gestor.clai.ifpb", salvo.getUsername());
        assertEquals("Gestor Principal CLAI", salvo.getNome());
        assertEquals(Role.ADMIN, salvo.getRole());
        assertEquals(NivelRestricao.SUPER_RESTRICAO, salvo.getNivelRestricao());
        assertTrue(Boolean.TRUE.equals(salvo.getAutorizacaoSaude()));
        assertTrue(Boolean.TRUE.equals(salvo.getAcessoAtivo()));
        assertTrue(Boolean.TRUE.equals(salvo.getSistema()));
        assertTrue(passwordEncoder.matches("K9#mP2!xQ7vL4@nR8", salvo.getSenha()));
    }
}
