package com.br.CLAI.controller;

import com.br.CLAI.domain.Aluno;
import com.br.CLAI.domain.Cargo;
import com.br.CLAI.domain.Usuario;
import com.br.CLAI.domain.enums.NivelRestricao;
import com.br.CLAI.domain.enums.Role;
import com.br.CLAI.domain.enums.StatusAluno;
import com.br.CLAI.repository.AlunoRepository;
import com.br.CLAI.repository.CargoRepository;
import com.br.CLAI.repository.UsuarioRepository;
import com.br.CLAI.repository.VinculoEstudanteProfissionalRepository;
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
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import java.util.UUID;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
@DisplayName("Vínculo de Estudantes a Professores e Outros Cargos (/api/vinculos) - Exclusivo COORDENADOR CLAI")
class VinculoEstudanteControllerTest {

    @Autowired
    private WebApplicationContext context;
    @Autowired
    private JwtService jwtService;
    @Autowired
    private UsuarioRepository usuarioRepository;
    @Autowired
    private AlunoRepository alunoRepository;
    @Autowired
    private CargoRepository cargoRepository;
    @Autowired
    private VinculoEstudanteProfissionalRepository vinculoRepository;

    private MockMvc mockMvc;

    private Usuario coordenador;
    private Usuario admin;
    private Usuario psicopedagogo;
    private Usuario professor;
    private Usuario alunoApoiador;

    private String tokenCoordenador;
    private String tokenAdmin;
    private String tokenPsicopedagogo;
    private String tokenProfessor;
    private String tokenAlunoApoiador;

    private Aluno alunoA;
    private Aluno alunoB;
    private Cargo cargoPersonalizado;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(SecurityMockMvcConfigurers.springSecurity())
                .build();

        String sufixo = UUID.randomUUID().toString().substring(0, 8);
        coordenador = criarUsuario("Coordenador CLAI", "coord.vinc." + sufixo + "@sigi.ifpb.edu.br",
                Role.COORDENADOR, NivelRestricao.SUPER_RESTRICAO, false, true);
        admin = criarUsuario("Admin Sistema", "admin.vinc." + sufixo + "@sigi.ifpb.edu.br",
                Role.ADMIN, NivelRestricao.SUPER_RESTRICAO, true, true);
        psicopedagogo = criarUsuario("Psicopedagoga CLAI", "psico.vinc." + sufixo + "@sigi.ifpb.edu.br",
                Role.CLAI_PSICOPEDAGOGO, NivelRestricao.RESTRICAO_MODERADA, true, true);
        professor = criarUsuario("Professor Titular", "prof.vinc." + sufixo + "@sigi.ifpb.edu.br",
                Role.PROFESSOR, NivelRestricao.ACESSO_FUNCIONAL, false, true);
        alunoApoiador = criarUsuario("Aluno Apoiador", "apoiador.vinc." + sufixo + "@sigi.ifpb.edu.br",
                Role.ALUNO_APOIADOR, NivelRestricao.ACESSO_FUNCIONAL, false, true);

        tokenCoordenador = jwtService.gerarToken(coordenador);
        tokenAdmin = jwtService.gerarToken(admin);
        tokenPsicopedagogo = jwtService.gerarToken(psicopedagogo);
        tokenProfessor = jwtService.gerarToken(professor);
        tokenAlunoApoiador = jwtService.gerarToken(alunoApoiador);

        alunoA = criarAluno("Estudante Alfa " + sufixo, "MAT-A-" + sufixo);
        alunoB = criarAluno("Estudante Beta " + sufixo, "MAT-B-" + sufixo);

        cargoPersonalizado = cargoRepository.saveAndFlush(new Cargo(
                "INTERPRETE_LIBRAS_" + sufixo.toUpperCase(),
                "Intérprete de Libras",
                "Mediação em sala de aula",
                NivelRestricao.ACESSO_FUNCIONAL,
                false,
                true,
                false
        ));
    }

    private Usuario criarUsuario(
            String nome,
            String email,
            Role role,
            NivelRestricao nivel,
            boolean saude,
            boolean ativo
    ) {
        Usuario u = new Usuario(nome, email, "hash", role, nivel, saude);
        u.setAcessoAtivo(ativo);
        u.setTokenVersion(1);
        return usuarioRepository.saveAndFlush(u);
    }

    private Aluno criarAluno(String nome, String matricula) {
        Aluno a = new Aluno(nome, matricula);
        a.setCurso("Informática");
        a.setTurma("P4");
        a.setStatus(StatusAluno.ATIVO);
        a.setAtivo(true);
        return alunoRepository.saveAndFlush(a);
    }

    @Test
    @DisplayName("Apenas COORDENADOR pode gerenciar vínculos; ADMIN e demais perfis recebem 403 e anônimo 401")
    void somenteCoordenadorPodeGerenciarVinculos() throws Exception {
        String payload = """
                {
                  "usuarioId": "%s",
                  "alunoId": "%s"
                }
                """.formatted(professor.getId(), alunoA.getId());

        // Sem autenticação -> 401
        mockMvc.perform(get("/api/vinculos/profissionais")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/vinculos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isUnauthorized());

        // ADMIN, CLAI_PSICOPEDAGOGO, PROFESSOR, ALUNO_APOIADOR -> 403 Forbidden
        for (String token : new String[]{tokenAdmin, tokenPsicopedagogo, tokenProfessor, tokenAlunoApoiador}) {
            mockMvc.perform(get("/api/vinculos/profissionais")
                            .header("Authorization", "Bearer " + token))
                    .andExpect(status().isForbidden());

            mockMvc.perform(get("/api/vinculos")
                            .header("Authorization", "Bearer " + token))
                    .andExpect(status().isForbidden());

            mockMvc.perform(post("/api/vinculos")
                            .header("Authorization", "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(payload))
                    .andExpect(status().isForbidden());

            mockMvc.perform(put("/api/vinculos/profissionais/" + professor.getId() + "/estudantes")
                            .header("Authorization", "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"alunosIds\": [\"" + alunoA.getId() + "\"]}"))
                    .andExpect(status().isForbidden());
        }

        // COORDENADOR -> 201 Created e 200 OK
        mockMvc.perform(post("/api/vinculos")
                        .header("Authorization", "Bearer " + tokenCoordenador)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.usuarioId").value(professor.getId().toString()))
                .andExpect(jsonPath("$.alunoId").value(alunoA.getId().toString()));
    }

    @Test
    @DisplayName("Retorna 404 Not Found quando o professor/profissional, estudante ou cargo não existir e 400 Bad Request quando estiver inativo")
    void deveRetornarNotFoundQuandoEntidadeNaoExistirEBadRequestQuandoInativo() throws Exception {
        UUID professorInexistente = UUID.randomUUID();
        UUID alunoInexistente = UUID.randomUUID();
        UUID cargoInexistente = UUID.randomUUID();

        // POST com professor inexistente -> 404 Not Found
        mockMvc.perform(post("/api/vinculos")
                        .header("Authorization", "Bearer " + tokenCoordenador)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "usuarioId": "%s",
                                  "alunoId": "%s"
                                }
                                """.formatted(professorInexistente, alunoA.getId())))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));

        // PUT sincronizar com professor inexistente -> 404 Not Found
        mockMvc.perform(put("/api/vinculos/profissionais/" + professorInexistente + "/estudantes")
                        .header("Authorization", "Bearer " + tokenCoordenador)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"alunosIds\": [\"" + alunoA.getId() + "\"]}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));

        // GET vínculos de professor inexistente -> 404 Not Found
        mockMvc.perform(get("/api/vinculos/profissionais/" + professorInexistente)
                        .header("Authorization", "Bearer " + tokenCoordenador))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));

        // POST com profissional inativo -> 400 Bad Request
        Usuario professorInativo = criarUsuario(
                "Prof Inativo",
                "prof.inativo." + UUID.randomUUID().toString().substring(0, 6) + "@sigi.ifpb.edu.br",
                Role.PROFESSOR, NivelRestricao.ACESSO_FUNCIONAL, false, false
        );
        mockMvc.perform(post("/api/vinculos")
                        .header("Authorization", "Bearer " + tokenCoordenador)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "usuarioId": "%s",
                                  "alunoId": "%s"
                                }
                                """.formatted(professorInativo.getId(), alunoA.getId())))
                .andExpect(status().isBadRequest());

        // POST com estudante inexistente -> 404 Not Found
        mockMvc.perform(post("/api/vinculos")
                        .header("Authorization", "Bearer " + tokenCoordenador)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "usuarioId": "%s",
                                  "alunoId": "%s"
                                }
                                """.formatted(professor.getId(), alunoInexistente)))
                .andExpect(status().isNotFound());

        // POST com cargo inexistente -> 404 Not Found
        mockMvc.perform(post("/api/vinculos")
                        .header("Authorization", "Bearer " + tokenCoordenador)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "usuarioId": "%s",
                                  "alunoId": "%s",
                                  "cargoId": "%s"
                                }
                                """.formatted(professor.getId(), alunoA.getId(), cargoInexistente)))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Professor e Aluno Apoiador veem e acessam exclusivamente os estudantes vinculados pelo Coordenador")
    void professorEApoiadorDevemTerAcessoEstritoAosEstudantesVinculados() throws Exception {
        // 1. Sem vínculos: Professor vê 0 estudantes e recebe 403 no acesso direto
        mockMvc.perform(get("/api/alunos")
                        .header("Authorization", "Bearer " + tokenProfessor))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)));

        mockMvc.perform(get("/api/alunos/" + alunoA.getId())
                        .header("Authorization", "Bearer " + tokenProfessor))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/alunos/" + alunoA.getId() + "/prontuario")
                        .header("Authorization", "Bearer " + tokenProfessor))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/alunos/" + alunoA.getId() + "/timeline")
                        .header("Authorization", "Bearer " + tokenProfessor))
                .andExpect(status().isForbidden());

        // 2. Coordenador vincula apenas alunoA ao Professor (com cargo personalizado do CRUD de cargos)
        MvcResult criado = mockMvc.perform(post("/api/vinculos")
                        .header("Authorization", "Bearer " + tokenCoordenador)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "usuarioId": "%s",
                                  "alunoId": "%s",
                                  "cargoId": "%s",
                                  "observacao": "Responsável pela turma P4"
                                }
                                """.formatted(professor.getId(), alunoA.getId(), cargoPersonalizado.getId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.cargoId").value(cargoPersonalizado.getId().toString()))
                .andExpect(jsonPath("$.cargoNome").value("Intérprete de Libras"))
                .andReturn();

        // Duplicidade -> 409 Conflict
        mockMvc.perform(post("/api/vinculos")
                        .header("Authorization", "Bearer " + tokenCoordenador)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "usuarioId": "%s",
                                  "alunoId": "%s"
                                }
                                """.formatted(professor.getId(), alunoA.getId())))
                .andExpect(status().isConflict());

        // 3. Professor agora vê APENAS alunoA e acessa alunoA (200), mas continua bloqueado em alunoB (403)
        mockMvc.perform(get("/api/alunos")
                        .header("Authorization", "Bearer " + tokenProfessor))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].id").value(alunoA.getId().toString()));

        mockMvc.perform(get("/api/alunos/" + alunoA.getId())
                        .header("Authorization", "Bearer " + tokenProfessor))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(alunoA.getId().toString()));

        mockMvc.perform(get("/api/alunos/" + alunoA.getId() + "/prontuario")
                        .header("Authorization", "Bearer " + tokenProfessor))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/alunos/" + alunoB.getId())
                        .header("Authorization", "Bearer " + tokenProfessor))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/alunos/" + alunoB.getId() + "/prontuario")
                        .header("Authorization", "Bearer " + tokenProfessor))
                .andExpect(status().isForbidden());

        // 4. Mesmo isolamento para ALUNO_APOIADOR usando sincronização em lote (PUT)
        mockMvc.perform(put("/api/vinculos/profissionais/" + alunoApoiador.getId() + "/estudantes")
                        .header("Authorization", "Bearer " + tokenCoordenador)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "alunosIds": ["%s"],
                                  "observacao": "Apoio em laboratório"
                                }
                                """.formatted(alunoB.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].alunoId").value(alunoB.getId().toString()));

        mockMvc.perform(get("/api/alunos")
                        .header("Authorization", "Bearer " + tokenAlunoApoiador))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].id").value(alunoB.getId().toString()));

        mockMvc.perform(get("/api/alunos/" + alunoA.getId())
                        .header("Authorization", "Bearer " + tokenAlunoApoiador))
                .andExpect(status().isForbidden());

        // 5. Após desvincular, Professor volta a não enxergar alunoA
        String vinculoId = extrairId(criado.getResponse().getContentAsString());
        mockMvc.perform(delete("/api/vinculos/" + vinculoId)
                        .header("Authorization", "Bearer " + tokenCoordenador))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/alunos/" + alunoA.getId())
                        .header("Authorization", "Bearer " + tokenProfessor))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Psicopedagogo sem vínculos vê todos os alunos; quando vinculado a alguns, fica restrito apenas a eles")
    void psicopedagogoDeveTerRestricaoCondicionalQuandoPossuirVinculos() throws Exception {
        // Sem vínculos -> vê alunoA e alunoB
        mockMvc.perform(get("/api/alunos")
                        .header("Authorization", "Bearer " + tokenPsicopedagogo))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].id", hasItem(alunoA.getId().toString())))
                .andExpect(jsonPath("$.content[*].id", hasItem(alunoB.getId().toString())));

        // Coordenador vincula apenas alunoA ao Psicopedagogo
        mockMvc.perform(put("/api/vinculos/profissionais/" + psicopedagogo.getId() + "/estudantes")
                        .header("Authorization", "Bearer " + tokenCoordenador)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"alunosIds\": [\"" + alunoA.getId() + "\"]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        // Agora Psicopedagogo vê apenas alunoA e recebe 403 em alunoB
        mockMvc.perform(get("/api/alunos")
                        .header("Authorization", "Bearer " + tokenPsicopedagogo))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].id", hasItem(alunoA.getId().toString())))
                .andExpect(jsonPath("$.content[*].id", not(hasItem(alunoB.getId().toString()))));

        mockMvc.perform(get("/api/alunos/" + alunoB.getId())
                        .header("Authorization", "Bearer " + tokenPsicopedagogo))
                .andExpect(status().isForbidden());

        // Coordenador e Admin continuam vendo ambos
        mockMvc.perform(get("/api/alunos")
                        .header("Authorization", "Bearer " + tokenCoordenador))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].id", hasItem(alunoA.getId().toString())))
                .andExpect(jsonPath("$.content[*].id", hasItem(alunoB.getId().toString())));

        mockMvc.perform(get("/api/alunos")
                        .header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].id", hasItem(alunoA.getId().toString())))
                .andExpect(jsonPath("$.content[*].id", hasItem(alunoB.getId().toString())));

        // Ao limpar vínculos do Psicopedagogo, volta a ter acesso amplo
        mockMvc.perform(put("/api/vinculos/profissionais/" + psicopedagogo.getId() + "/estudantes")
                        .header("Authorization", "Bearer " + tokenCoordenador)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"alunosIds\": []}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        mockMvc.perform(get("/api/alunos/" + alunoB.getId())
                        .header("Authorization", "Bearer " + tokenPsicopedagogo))
                .andExpect(status().isOk());
    }

    private String extrairId(String json) {
        int idx = json.indexOf("\"id\":\"");
        int start = idx + 6;
        int end = json.indexOf("\"", start);
        return json.substring(start, end);
    }
}
