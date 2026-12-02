package com.br.CLAI.controller;

import com.br.CLAI.domain.Usuario;
import com.br.CLAI.domain.enums.NivelRestricao;
import com.br.CLAI.domain.enums.Role;
import com.br.CLAI.repository.UsuarioRepository;
import com.br.CLAI.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static org.hamcrest.Matchers.hasItem;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
@DisplayName("CRUD de Usuários (/api/usuarios) - ADMIN e COORDENADOR podem criar e gerir")
class UsuarioControllerTest {

    @Autowired
    private WebApplicationContext context;
    @Autowired
    private JwtService jwtService;
    @Autowired
    private UsuarioRepository usuarioRepository;

    private static final AtomicInteger CPF_SEQ = new AtomicInteger(100_000_001);

    private MockMvc mockMvc;
    private String tokenAdmin;
    private String tokenCoordenador;
    private String tokenPsicopedagogo;
    private String tokenProfessor;
    private String tokenAlunoApoiador;
    private UUID idAdmin;
    private UUID idCoordenador;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(SecurityMockMvcConfigurers.springSecurity())
                .build();

        String sufixo = UUID.randomUUID().toString().substring(0, 8);
        Usuario admin = criarUsuario("admin.usuario." + sufixo + ".admin", Role.ADMIN, NivelRestricao.SUPER_RESTRICAO, true);
        Usuario coordenador = criarUsuario("coord.usuario." + sufixo + ".coordenador", Role.COORDENADOR, NivelRestricao.SUPER_RESTRICAO, false);
        criarUsuario("psico.usuario." + sufixo + ".clai_psicopedagogo", Role.CLAI_PSICOPEDAGOGO, NivelRestricao.RESTRICAO_MODERADA, true);
        criarUsuario("prof.usuario." + sufixo + ".professor", Role.PROFESSOR, NivelRestricao.ACESSO_FUNCIONAL, false);
        criarUsuario("apoiador.usuario." + sufixo + ".aluno_apoiador", Role.ALUNO_APOIADOR, NivelRestricao.ACESSO_FUNCIONAL, false);

        idAdmin = admin.getId();
        idCoordenador = coordenador.getId();
        tokenAdmin = jwtService.gerarToken(admin);
        tokenCoordenador = jwtService.gerarToken(coordenador);
        tokenPsicopedagogo = jwtService.gerarToken(usuarioRepository.findByUsername("psico.usuario." + sufixo + ".clai_psicopedagogo").orElseThrow());
        tokenProfessor = jwtService.gerarToken(usuarioRepository.findByUsername("prof.usuario." + sufixo + ".professor").orElseThrow());
        tokenAlunoApoiador = jwtService.gerarToken(usuarioRepository.findByUsername("apoiador.usuario." + sufixo + ".aluno_apoiador").orElseThrow());
    }

    private Usuario criarUsuario(String username, Role role, NivelRestricao nivel, boolean authSaude) {
        Usuario usuario = new Usuario("Usuario " + role.name(), username, "hash", role, nivel, authSaude);
        usuario.setAcessoAtivo(true);
        usuario.setTokenVersion(1);
        return usuarioRepository.saveAndFlush(usuario);
    }

    @Test
    @DisplayName("ADMIN e COORDENADOR executam CRUD completo com username nome.cargo sem expor a senha")
    void adminECoordenadorPodemExecutarCrudCompleto() throws Exception {
        String sufixo = UUID.randomUUID().toString().substring(0, 8);
        String nomeCoord = "Professor Novo " + sufixo;
        String usernameCoord = "professor.novo." + sufixo + ".professor";
        String nomeAdmin = "Apoiador Novo " + sufixo;
        String usernameAdmin = "apoiador.novo." + sufixo + ".aluno_apoiador";

        String cpfCoord = gerarCpfValidoUnico();
        String cpfAdmin = gerarCpfValidoUnico();
        String cpfFormatadoCoord = cpfCoord.substring(0, 3) + "." + cpfCoord.substring(3, 6) + "." + cpfCoord.substring(6, 9) + "-" + cpfCoord.substring(9);

        MvcResult criadoCoord = mockMvc.perform(post("/api/usuarios")
                        .header("Authorization", "Bearer " + tokenCoordenador)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nome": "%s",
                                  "cpf": "%s",
                                  "senha": "senha123",
                                  "role": "PROFESSOR",
                                  "nivelRestricao": "ACESSO_FUNCIONAL",
                                  "autorizacaoSaude": false
                                }
                                """.formatted(nomeCoord, cpfFormatadoCoord)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.username").value(usernameCoord))
                .andExpect(jsonPath("$.cpf").value(cpfCoord))
                .andExpect(jsonPath("$.role").value("PROFESSOR"))
                .andExpect(jsonPath("$.acessoAtivo").value(true))
                .andExpect(jsonPath("$.sistema").value(false))
                .andExpect(jsonPath("$.senha").doesNotExist())
                .andReturn();

        String idCoord = extrairId(criadoCoord.getResponse().getContentAsString());

        MvcResult criadoAdmin = mockMvc.perform(post("/api/usuarios")
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nome": "%s",
                                  "cpf": "%s",
                                  "senha": "senha123",
                                  "role": "ALUNO_APOIADOR",
                                  "nivelRestricao": "SUPER_RESTRICAO",
                                  "autorizacaoSaude": true
                                }
                                """.formatted(nomeAdmin, cpfAdmin)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.username").value(usernameAdmin))
                .andExpect(jsonPath("$.cpf").value(cpfAdmin))
                .andExpect(jsonPath("$.nivelRestricao").value("SUPER_RESTRICAO"))
                .andExpect(jsonPath("$.autorizacaoSaude").value(true))
                .andExpect(jsonPath("$.senha").doesNotExist())
                .andReturn();

        String idAdmin = extrairId(criadoAdmin.getResponse().getContentAsString());

        mockMvc.perform(get("/api/usuarios")
                        .header("Authorization", "Bearer " + tokenCoordenador)
                        .param("busca", cpfCoord))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].username", hasItem(usernameCoord)));

        mockMvc.perform(get("/api/usuarios/" + idAdmin)
                        .header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value(nomeAdmin))
                .andExpect(jsonPath("$.username").value(usernameAdmin));

        mockMvc.perform(put("/api/usuarios/" + idCoord)
                        .header("Authorization", "Bearer " + tokenCoordenador)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nome": "Professor Atualizado",
                                  "cpf": "%s",
                                  "role": "PROFESSOR",
                                  "nivelRestricao": "RESTRICAO_MODERADA",
                                  "autorizacaoSaude": false,
                                  "acessoAtivo": true
                                }
                                """.formatted(cpfCoord)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Professor Atualizado"))
                .andExpect(jsonPath("$.username").value(usernameCoord))
                .andExpect(jsonPath("$.cpf").value(cpfCoord))
                .andExpect(jsonPath("$.nivelRestricao").value("RESTRICAO_MODERADA"));

        mockMvc.perform(patch("/api/usuarios/" + idCoord + "/status")
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"acessoAtivo\": false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.acessoAtivo").value(false));

        mockMvc.perform(get("/api/usuarios")
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .param("apenasAtivos", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].username").value(org.hamcrest.Matchers.not(hasItem(usernameCoord))));

        mockMvc.perform(delete("/api/usuarios/" + idCoord)
                        .header("Authorization", "Bearer " + tokenCoordenador))
                .andExpect(status().isNoContent());

        assertFalse(usuarioRepository.findById(UUID.fromString(idCoord)).isPresent());
    }

    @Test
    @DisplayName("Anônimo e perfis sem permissão recebem 401/403 em todas as operações")
    void deveBloquearAcessoDePerfisSemPermissaoEAnonimo() throws Exception {
        String sufixo = UUID.randomUUID().toString().substring(0, 8);
        String username = "rbac.usuario." + sufixo + ".professor";
        Usuario alvo = criarUsuario(username, Role.PROFESSOR, NivelRestricao.ACESSO_FUNCIONAL, false);

        String payload = """
                {
                  "nome": "Novo Usuario %s",
                  "cpf": "%s",
                  "senha": "senha123",
                  "role": "PROFESSOR",
                  "nivelRestricao": "ACESSO_FUNCIONAL"
                }
                """.formatted(sufixo, gerarCpfValidoUnico());

        mockMvc.perform(get("/api/usuarios")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/usuarios")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isUnauthorized());

        for (String token : new String[]{tokenProfessor, tokenPsicopedagogo, tokenAlunoApoiador}) {
            mockMvc.perform(get("/api/usuarios")
                            .header("Authorization", "Bearer " + token))
                    .andExpect(status().isForbidden());
            mockMvc.perform(get("/api/usuarios/" + alvo.getId())
                            .header("Authorization", "Bearer " + token))
                    .andExpect(status().isForbidden());
            mockMvc.perform(post("/api/usuarios")
                            .header("Authorization", "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(payload))
                    .andExpect(status().isForbidden());
            mockMvc.perform(put("/api/usuarios/" + alvo.getId())
                            .header("Authorization", "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(payload))
                    .andExpect(status().isForbidden());
            mockMvc.perform(patch("/api/usuarios/" + alvo.getId() + "/status")
                            .header("Authorization", "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"acessoAtivo\": false}"))
                    .andExpect(status().isForbidden());
            mockMvc.perform(delete("/api/usuarios/" + alvo.getId())
                            .header("Authorization", "Bearer " + token))
                    .andExpect(status().isForbidden());
        }
    }

    @Test
    @DisplayName("Homônimos recebem sufixo sequencial no username e campos obrigatórios ausentes geram 400")
    void deveDeduplicarUsernameEValidarPayloadInvalido() throws Exception {
        String sufixo = UUID.randomUUID().toString().substring(0, 8);
        String nome = "Maria Duplicada " + sufixo;
        String baseUsername = "maria.duplicada." + sufixo + ".clai_psicopedagogo";

        String cpf1 = gerarCpfValidoUnico();
        String cpf2 = gerarCpfValidoUnico();

        mockMvc.perform(post("/api/usuarios")
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nome": "%s",
                                  "cpf": "%s",
                                  "senha": "senha123",
                                  "role": "CLAI_PSICOPEDAGOGO",
                                  "nivelRestricao": "RESTRICAO_MODERADA"
                                }
                                """.formatted(nome, cpf1)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.username").value(baseUsername));

        mockMvc.perform(post("/api/usuarios")
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nome": "%s",
                                  "cpf": "%s",
                                  "senha": "senha123",
                                  "role": "CLAI_PSICOPEDAGOGO",
                                  "nivelRestricao": "RESTRICAO_MODERADA"
                                }
                                """.formatted(nome, cpf2)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.username").value(baseUsername + ".2"));

        // CPF duplicado deve retornar 409 Conflict
        mockMvc.perform(post("/api/usuarios")
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nome": "Outro Usuario %s",
                                  "cpf": "%s",
                                  "senha": "senha123",
                                  "role": "PROFESSOR",
                                  "nivelRestricao": "ACESSO_FUNCIONAL"
                                }
                                """.formatted(sufixo, cpf1)))
                .andExpect(status().isConflict());

        // CPF inválido deve retornar 400 Bad Request
        mockMvc.perform(post("/api/usuarios")
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nome": "Usuario Cpf Invalido",
                                  "cpf": "111.111.111-11",
                                  "senha": "senha123",
                                  "role": "PROFESSOR",
                                  "nivelRestricao": "ACESSO_FUNCIONAL"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.cpf").exists());

        mockMvc.perform(post("/api/usuarios")
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\": \"\", \"role\": \"PROFESSOR\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.nome").exists())
                .andExpect(jsonPath("$.errors.cpf").exists())
                .andExpect(jsonPath("$.errors.senha").exists())
                .andExpect(jsonPath("$.errors.nivelRestricao").exists());
    }

    @Test
    @DisplayName("Usuários estruturais não podem ser desativados ou excluídos e preservam o username")
    void deveProtegerUsuariosEstruturais() throws Exception {
        String sufixo = UUID.randomUUID().toString().substring(0, 8);
        String username = "sistema." + sufixo + ".professor";
        Usuario sistema = criarUsuario(username, Role.PROFESSOR, NivelRestricao.ACESSO_FUNCIONAL, false);
        sistema.setSistema(true);
        sistema = usuarioRepository.saveAndFlush(sistema);

        mockMvc.perform(patch("/api/usuarios/" + sistema.getId() + "/status")
                        .header("Authorization", "Bearer " + tokenCoordenador)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"acessoAtivo\": false}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(delete("/api/usuarios/" + sistema.getId())
                        .header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isBadRequest());

        mockMvc.perform(put("/api/usuarios/" + sistema.getId())
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nome": "Usuario Sistema Renomeado",
                                  "cpf": "%s",
                                  "role": "PROFESSOR",
                                  "nivelRestricao": "ACESSO_FUNCIONAL"
                                }
                                """.formatted(gerarCpfValidoUnico())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Usuario Sistema Renomeado"))
                .andExpect(jsonPath("$.username").value(username));
    }

    @Test
    @DisplayName("Coordenador não cria ADMIN, não eleva privilégios e não gerencia administradores ou a si mesmo")
    void coordenadorNaoPodeElevarPrivilegios() throws Exception {
        mockMvc.perform(post("/api/usuarios")
                        .header("Authorization", "Bearer " + tokenCoordenador)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nome": "Novo Admin",
                                  "cpf": "%s",
                                  "senha": "senha123",
                                  "role": "ADMIN",
                                  "nivelRestricao": "ACESSO_FUNCIONAL"
                                }
                                """.formatted(gerarCpfValidoUnico())))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/usuarios")
                        .header("Authorization", "Bearer " + tokenCoordenador)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nome": "Novo Usuario",
                                  "cpf": "%s",
                                  "senha": "senha123",
                                  "role": "PROFESSOR",
                                  "nivelRestricao": "SUPER_RESTRICAO"
                                }
                                """.formatted(gerarCpfValidoUnico())))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/usuarios")
                        .header("Authorization", "Bearer " + tokenCoordenador)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nome": "Novo Usuario",
                                  "cpf": "%s",
                                  "senha": "senha123",
                                  "role": "PROFESSOR",
                                  "nivelRestricao": "ACESSO_FUNCIONAL",
                                  "autorizacaoSaude": true
                                }
                                """.formatted(gerarCpfValidoUnico())))
                .andExpect(status().isBadRequest());

        mockMvc.perform(put("/api/usuarios/" + idAdmin)
                        .header("Authorization", "Bearer " + tokenCoordenador)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nome": "Admin Alterado",
                                  "cpf": "%s",
                                  "role": "ADMIN",
                                  "nivelRestricao": "SUPER_RESTRICAO"
                                }
                                """.formatted(gerarCpfValidoUnico())))
                .andExpect(status().isBadRequest());

        mockMvc.perform(patch("/api/usuarios/" + idAdmin + "/status")
                        .header("Authorization", "Bearer " + tokenCoordenador)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"acessoAtivo\": false}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(delete("/api/usuarios/" + idAdmin)
                        .header("Authorization", "Bearer " + tokenCoordenador))
                .andExpect(status().isBadRequest());

        mockMvc.perform(patch("/api/usuarios/" + idCoordenador + "/status")
                        .header("Authorization", "Bearer " + tokenCoordenador)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"acessoAtivo\": false}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(delete("/api/usuarios/" + idCoordenador)
                        .header("Authorization", "Bearer " + tokenCoordenador))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Alterar a senha incrementa tokenVersion e invalida sessões antigas")
    void alterarSenhaDeveIncrementarTokenVersion() throws Exception {
        String sufixo = UUID.randomUUID().toString().substring(0, 8);
        String username = "senha." + sufixo + ".professor";
        Usuario alvo = criarUsuario(username, Role.PROFESSOR, NivelRestricao.ACESSO_FUNCIONAL, false);
        Integer antes = alvo.getTokenVersion();

        mockMvc.perform(put("/api/usuarios/" + alvo.getId())
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nome": "Usuario Senha Nova",
                                  "cpf": "%s",
                                  "senha": "senha123456",
                                  "role": "PROFESSOR",
                                  "nivelRestricao": "ACESSO_FUNCIONAL"
                                }
                                """.formatted(gerarCpfValidoUnico())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tokenVersion").value(antes + 1))
                .andExpect(jsonPath("$.username").value(username))
                .andExpect(jsonPath("$.senha").doesNotExist());
    }

    private static String gerarCpfValidoUnico() {
        String base = String.format("%09d", CPF_SEQ.getAndIncrement());
        int d1 = calcularDigitoCpf(base, 10);
        int d2 = calcularDigitoCpf(base + d1, 11);
        return base + d1 + d2;
    }

    private static int calcularDigitoCpf(String parcial, int pesoInicial) {
        int soma = 0;
        for (int i = 0; i < parcial.length(); i++) {
            soma += (parcial.charAt(i) - '0') * (pesoInicial - i);
        }
        int resto = soma % 11;
        return resto < 2 ? 0 : 11 - resto;
    }

    private String extrairId(String json) {
        int idx = json.indexOf("\"id\":\"");
        int start = idx + 6;
        int end = json.indexOf("\"", start);
        return json.substring(start, end);
    }
}
