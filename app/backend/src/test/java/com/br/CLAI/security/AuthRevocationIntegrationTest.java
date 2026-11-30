package com.br.CLAI.security;

import com.br.CLAI.domain.Usuario;
import com.br.CLAI.domain.enums.NivelRestricao;
import com.br.CLAI.domain.enums.Role;
import com.br.CLAI.dto.request.LoginRequestDTO;
import com.br.CLAI.dto.response.LoginResponseDTO;
import com.br.CLAI.repository.UsuarioRepository;
import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
public class AuthRevocationIntegrationTest {

    @Autowired
    private WebApplicationContext context;

    private MockMvc mockMvc;

    @Autowired(required = false)
    private ObjectMapper objectMapper = new ObjectMapper();

    @MockitoBean
    private UsuarioRepository usuarioRepository;

    @MockitoBean
    private org.springframework.transaction.PlatformTransactionManager transactionManager;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private org.springframework.security.oauth2.jwt.JwtDecoder jwtDecoder;

    private final java.util.Map<UUID, Usuario> bancoUsuarios = new java.util.concurrent.ConcurrentHashMap<>();

    private Usuario adminUser;
    private Usuario alunoApoiadorUser;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .webAppContextSetup(context)
                .apply(SecurityMockMvcConfigurers.springSecurity())
                .build();

        bancoUsuarios.clear();

        org.mockito.Mockito.lenient().when(usuarioRepository.save(org.mockito.ArgumentMatchers.any(Usuario.class)))
                .thenAnswer(inv -> {
                    Usuario u = inv.getArgument(0);
                    if (u.getId() == null) {
                        u.setId(UUID.randomUUID());
                    }
                    bancoUsuarios.put(u.getId(), u);
                    return u;
                });

        org.mockito.Mockito.lenient().when(usuarioRepository.findById(org.mockito.ArgumentMatchers.any(UUID.class)))
                .thenAnswer(inv -> {
                    UUID id = inv.getArgument(0);
                    return java.util.Optional.ofNullable(bancoUsuarios.get(id));
                });

        org.mockito.Mockito.lenient().when(usuarioRepository.findByUsername(org.mockito.ArgumentMatchers.anyString()))
                .thenAnswer(inv -> {
                    String username = inv.getArgument(0);
                    return bancoUsuarios.values().stream()
                            .filter(u -> username.equals(u.getUsername()))
                            .findFirst();
                });

        org.mockito.Mockito.lenient().when(usuarioRepository.findAll())
                .thenAnswer(inv -> new java.util.ArrayList<>(bancoUsuarios.values()));


        adminUser = new Usuario(
                "Admin Teste",
                "admin.teste.admin",
                passwordEncoder.encode("senha123"),
                Role.ADMIN,
                NivelRestricao.SUPER_RESTRICAO,
                true
        );
        adminUser.setId(UUID.randomUUID());
        adminUser.setAcessoAtivo(true);
        adminUser.setTokenVersion(1);
        usuarioRepository.save(adminUser);

        alunoApoiadorUser = new Usuario(
                "Aluno Apoiador Teste",
                "aluno.apoiador.teste.aluno_apoiador",
                passwordEncoder.encode("senha123"),
                Role.ALUNO_APOIADOR,
                NivelRestricao.ACESSO_FUNCIONAL,
                false
        );
        alunoApoiadorUser.setId(UUID.randomUUID());
        alunoApoiadorUser.setAcessoAtivo(true);
        alunoApoiadorUser.setTokenVersion(1);
        usuarioRepository.save(alunoApoiadorUser);
    }

    @Test
    @DisplayName("CA 2: Deve autenticar com sucesso e emitir JWT com todas as claims (role, nivelRestricao, autorizacaoSaude, tokenVersion)")
    void deveEmitirTokenComClaimsObrigatoriasEPopularContexto() throws Exception {
        LoginRequestDTO loginRequest = new LoginRequestDTO("admin.teste.admin", "senha123");

        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.role").value("ADMIN"))
                .andExpect(jsonPath("$.nivelRestricao").value("SUPER_RESTRICAO"))
                .andExpect(jsonPath("$.autorizacaoSaude").value(true))
                .andExpect(jsonPath("$.tokenVersion").value(1))
                .andReturn();

        LoginResponseDTO loginResponse = objectMapper.readValue(
                loginResult.getResponse().getContentAsString(),
                LoginResponseDTO.class
        );

        String token = loginResponse.token();

        // Validar claims no payload do token JWT via JwtDecoder do OAuth2 Resource Server
        org.springframework.security.oauth2.jwt.Jwt jwt = jwtDecoder.decode(token);
        assertEquals("ADMIN", jwt.getClaimAsString("role"));
        assertEquals("SUPER_RESTRICAO", jwt.getClaimAsString("nivelRestricao"));
        assertTrue(jwt.getClaimAsBoolean("autorizacaoSaude"));
        assertEquals(1, ((Number) jwt.getClaim("tokenVersion")).intValue());
        assertEquals("admin.teste.admin", jwt.getSubject());

        // Validar que o SecurityContextHolder carrega o usuário e as authorities correspondentes
        mockMvc.perform(get("/api/auth/me")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("ADMIN"))
                .andExpect(jsonPath("$.authorities").isArray())
                .andExpect(jsonPath("$.authorities[0]").value("ROLE_ADMIN"))
                .andExpect(jsonPath("$.authorities[1]").value("REST_SUPER_RESTRICAO"))
                .andExpect(jsonPath("$.authorities[2]").value("AUTH_SAUDE"));
    }

    @Test
    @DisplayName("RBAC: Usuário com perfil não-ADMIN deve ser bloqueado ao tentar revogar acesso (403 Forbidden)")
    void alunoNaoPodeAcessarEndpointDeRevogacao() throws Exception {
        // Login como ALUNO_APOIADOR
        LoginRequestDTO loginAluno = new LoginRequestDTO("aluno.apoiador.teste.aluno_apoiador", "senha123");
        MvcResult loginAlunoResult = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginAluno)))
                .andExpect(status().isOk())
                .andReturn();

        LoginResponseDTO alunoResponse = objectMapper.readValue(
                loginAlunoResult.getResponse().getContentAsString(),
                LoginResponseDTO.class
        );

        // Tentativa de chamar endpoint admin de revogação
        mockMvc.perform(patch("/api/admin/usuarios/" + alunoApoiadorUser.getId() + "/revogar-acesso")
                        .header("Authorization", "Bearer " + alunoResponse.token()))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("CA 1 [TA11.4]: Revogação Imediata — Token anterior deve ser sumariamente bloqueado após revogação pelo ADMIN")
    void deveRevogarAcessoImediatamenteEBloquearTokenAnterior() throws Exception {
        // 1. Aluno Apoiador faz login e recebe token
        LoginRequestDTO loginAluno = new LoginRequestDTO("aluno.apoiador.teste.aluno_apoiador", "senha123");
        MvcResult loginAlunoResult = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginAluno)))
                .andExpect(status().isOk())
                .andReturn();

        LoginResponseDTO alunoResponse = objectMapper.readValue(
                loginAlunoResult.getResponse().getContentAsString(),
                LoginResponseDTO.class
        );
        String tokenAluno = alunoResponse.token();

        // 2. Aluno Apoiador usa seu token com sucesso
        mockMvc.perform(get("/api/auth/me")
                        .header("Authorization", "Bearer " + tokenAluno))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("aluno.apoiador.teste.aluno_apoiador"));

        // 3. Administrador faz login
        LoginRequestDTO loginAdmin = new LoginRequestDTO("admin.teste.admin", "senha123");
        MvcResult loginAdminResult = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginAdmin)))
                .andExpect(status().isOk())
                .andReturn();

        LoginResponseDTO adminResponse = objectMapper.readValue(
                loginAdminResult.getResponse().getContentAsString(),
                LoginResponseDTO.class
        );
        String tokenAdmin = adminResponse.token();

        // 4. Administrador aciona o endpoint de revogação contra o Aluno Apoiador
        mockMvc.perform(patch("/api/admin/usuarios/" + alunoApoiadorUser.getId() + "/revogar-acesso")
                        .header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.acessoAtivo").value(false))
                .andExpect(jsonPath("$.tokenVersion").value(2));

        // 5. [CRITÉRIO DE ACEITE TA11.4]: O token emitido ANTES da revogação deve ser BLOQUEADO imediatamente (401)
        mockMvc.perform(get("/api/auth/me")
                        .header("Authorization", "Bearer " + tokenAluno))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Acesso revogado: o vínculo do usuário está desativado."));

        // 6. Tentativa de novo login do aluno revogado também deve ser rejeitada
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginAluno)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Sessão Ativa: Token com tokenVersion defasada deve ser rejeitado mesmo com usuário ativo")
    void deveRejeitarTokenComVersaoDefasada() throws Exception {
        // Gerar um token artificial com version 1 para o usuário
        String tokenV1 = jwtService.gerarToken(adminUser);

        // Simular incremento de tokenVersion no banco (ex: logout de todos os dispositivos)
        adminUser.setTokenVersion(2);
        usuarioRepository.save(adminUser);

        // O token antigo (v1) deve falhar imediatamente na validação
        mockMvc.perform(get("/api/auth/me")
                        .header("Authorization", "Bearer " + tokenV1))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Sessão revogada ou versão do token inválida."));
    }

    @Test
    @DisplayName("Admin: Deve listar todos os usuários com dados de RBAC com sucesso (200 OK)")
    void deveListarUsuariosComSucessoParaAdmin() throws Exception {
        LoginRequestDTO loginAdmin = new LoginRequestDTO("admin.teste.admin", "senha123");
        MvcResult loginAdminResult = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginAdmin)))
                .andExpect(status().isOk())
                .andReturn();

        LoginResponseDTO adminResponse = objectMapper.readValue(
                loginAdminResult.getResponse().getContentAsString(),
                LoginResponseDTO.class
        );

        mockMvc.perform(get("/api/admin/usuarios")
                        .header("Authorization", "Bearer " + adminResponse.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[?(@.username == 'admin.teste.admin')].role").value("ADMIN"))
                .andExpect(jsonPath("$[?(@.username == 'admin.teste.admin')].nivelRestricao").value("SUPER_RESTRICAO"))
                .andExpect(jsonPath("$[?(@.username == 'admin.teste.admin')].acessoAtivo").value(true))
                .andExpect(jsonPath("$[?(@.username == 'aluno.apoiador.teste.aluno_apoiador')].role").value("ALUNO_APOIADOR"))
                .andExpect(jsonPath("$[?(@.username == 'aluno.apoiador.teste.aluno_apoiador')].nivelRestricao").value("ACESSO_FUNCIONAL"));
    }

    @Test
    @DisplayName("Segurança: Usuário não-admin (ALUNO_APOIADOR) deve receber 403 Forbidden ao tentar listar usuários")
    void deveNegarListagemDeUsuariosParaNaoAdmin() throws Exception {
        LoginRequestDTO loginAluno = new LoginRequestDTO("aluno.apoiador.teste.aluno_apoiador", "senha123");
        MvcResult loginAlunoResult = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginAluno)))
                .andExpect(status().isOk())
                .andReturn();

        LoginResponseDTO alunoResponse = objectMapper.readValue(
                loginAlunoResult.getResponse().getContentAsString(),
                LoginResponseDTO.class
        );

        mockMvc.perform(get("/api/admin/usuarios")
                        .header("Authorization", "Bearer " + alunoResponse.token()))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Segurança: Requisição não autenticada para listar usuários deve receber 401 Unauthorized")
    void deveRejeitarListagemDeUsuariosSemAutenticacao() throws Exception {
        mockMvc.perform(get("/api/admin/usuarios"))
                .andExpect(status().isUnauthorized());
    }
}

