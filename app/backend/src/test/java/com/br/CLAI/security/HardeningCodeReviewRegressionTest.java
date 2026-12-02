package com.br.CLAI.security;

import com.br.CLAI.domain.Acompanhamento;
import com.br.CLAI.domain.Aluno;
import com.br.CLAI.domain.IndicadorReutilizavel;
import com.br.CLAI.domain.Pea;
import com.br.CLAI.domain.Pei;
import com.br.CLAI.domain.Usuario;
import com.br.CLAI.domain.VinculoEstudanteProfissional;
import com.br.CLAI.domain.enums.NivelRestricao;
import com.br.CLAI.domain.enums.Role;
import com.br.CLAI.domain.enums.StatusAluno;
import com.br.CLAI.repository.AcompanhamentoRepository;
import com.br.CLAI.repository.AlunoRepository;
import com.br.CLAI.repository.IndicadorReutilizavelRepository;
import com.br.CLAI.repository.PeaRepository;
import com.br.CLAI.repository.PeiRepository;
import com.br.CLAI.repository.UsuarioRepository;
import com.br.CLAI.repository.VinculoEstudanteProfissionalRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
@DisplayName("Suíte de Regressão do Code Review Backend — RBAC, Fluxos de Negócio, Segurança e @SoftDelete")
class HardeningCodeReviewRegressionTest {

    private static final Pattern JSON_ID_PATTERN = Pattern.compile("\"id\"\\s*:\\s*\"([0-9a-fA-F-]{36})\"");

    @Autowired
    private WebApplicationContext context;
    @Autowired
    private JwtService jwtService;
    @Autowired
    private PasswordEncoder passwordEncoder;
    @Autowired
    private UsuarioRepository usuarioRepository;
    @Autowired
    private AlunoRepository alunoRepository;
    @Autowired
    private AcompanhamentoRepository acompanhamentoRepository;
    @Autowired
    private IndicadorReutilizavelRepository indicadorRepository;
    @Autowired
    private PeiRepository peiRepository;
    @Autowired
    private PeaRepository peaRepository;
    @Autowired
    private VinculoEstudanteProfissionalRepository vinculoRepository;

    private MockMvc mockMvc;
    private Usuario admin;
    private Usuario coordenador;
    private Usuario psicopedagoga;
    private Usuario professor;
    private Aluno aluno;
    private Acompanhamento acompanhamento;
    private IndicadorReutilizavel indicador;

    private String tokenAdmin;
    private String tokenCoordenador;
    private String tokenPsicopedagoga;
    private String tokenProfessor;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(SecurityMockMvcConfigurers.springSecurity())
                .build();

        String sufixo = UUID.randomUUID().toString().substring(0, 8);

        admin = criarUsuario("Admin Hardening", "admin.hard." + sufixo,
                Role.ADMIN, NivelRestricao.SUPER_RESTRICAO, true);
        coordenador = criarUsuario("Coord Hardening", "coord.hard." + sufixo,
                Role.COORDENADOR, NivelRestricao.SUPER_RESTRICAO, true);
        psicopedagoga = criarUsuario("Psico Hardening", "psico.hard." + sufixo,
                Role.CLAI_PSICOPEDAGOGO, NivelRestricao.RESTRICAO_MODERADA, false);
        professor = criarUsuario("Prof Hardening", "prof.hard." + sufixo,
                Role.PROFESSOR, NivelRestricao.ACESSO_FUNCIONAL, false);

        tokenAdmin = jwtService.gerarToken(admin);
        tokenCoordenador = jwtService.gerarToken(coordenador);
        tokenPsicopedagoga = jwtService.gerarToken(psicopedagoga);
        tokenProfessor = jwtService.gerarToken(professor);

        indicador = indicadorRepository.saveAndFlush(
                new IndicadorReutilizavel("TAG_HARD_" + sufixo, "Tag para regressão")
        );

        aluno = new Aluno("Estudante Hardening " + sufixo, "MAT-HARD-" + sufixo);
        aluno.setCurso("Engenharia de Computação");
        aluno.setTurma("P6");
        aluno.setStatus(StatusAluno.ATIVO);
        aluno.setAtivo(true);
        aluno = alunoRepository.saveAndFlush(aluno);

        acompanhamento = new Acompanhamento(aluno, LocalDate.now());
        acompanhamento.setCriadoPor(coordenador.getId());
        acompanhamento.setAtualizadoPor(coordenador.getId());
        acompanhamento = acompanhamentoRepository.saveAndFlush(acompanhamento);

        vinculoRepository.saveAndFlush(new VinculoEstudanteProfissional(professor, aluno, null, "Docente vinculado"));
    }

    private Usuario criarUsuario(String nome, String username, Role role, NivelRestricao nivel, boolean saude) {
        Usuario u = new Usuario(nome, username, passwordEncoder.encode("SenhaForte@2026"), role, nivel, saude);
        u.setAcessoAtivo(true);
        u.setTokenVersion(1);
        return usuarioRepository.saveAndFlush(u);
    }

    @Test
    @DisplayName("Regra 1: Professor só visualiza PEI (sem editar/excluir) e só vê anexos do PEI após liberação do Coordenador")
    void professorSoVisualizaPeiESoAcessaAnexosComLiberacaoDoCoordenador() throws Exception {
        Pei pei = new Pei(acompanhamento, "2026.1", "Histórico", "Necessidades", "Habilidades", "Dificuldades", "Adaptações");
        pei.setCriadoPor(psicopedagoga.getId());
        pei.setAtualizadoPor(psicopedagoga.getId());
        pei = peiRepository.saveAndFlush(pei);

        Pea pea = new Pea(acompanhamento, pei, professor.getId(), "Algoritmos", "2026.1", professor.getNome(),
                "Objetivo Geral", "Específicos", "Conteúdos", "Metodologia", "Avaliação", "Básica", "Complementar");
        pea.setCriadoPor(professor.getId());
        pea.setAtualizadoPor(professor.getId());
        peaRepository.saveAndFlush(pea);

        // 1. Professor pode visualizar o PEI (200 OK)
        mockMvc.perform(get("/api/peis/{id}", pei.getId())
                        .header("Authorization", "Bearer " + tokenProfessor))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(pei.getId().toString()))
                .andExpect(jsonPath("$.rolesPermitidasAnexos").doesNotExist());

        // 2. Professor NÃO pode criar, editar nem excluir PEI (403 Forbidden)
        mockMvc.perform(post("/api/peis")
                        .header("Authorization", "Bearer " + tokenProfessor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"acompanhamentoId\":\"" + acompanhamento.getId() + "\",\"habilidadesInteresses\":\"H\",\"propostasAdaptacoes\":\"A\"}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/peis/{id}", pei.getId())
                        .header("Authorization", "Bearer " + tokenProfessor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"propostasAdaptacoes\":\"Tentativa de edição por professor\"}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/peis/{id}", pei.getId())
                        .header("Authorization", "Bearer " + tokenProfessor))
                .andExpect(status().isForbidden());

        // 3. Por padrão, Professor está bloqueado de ver os anexos do PEI em ambas as rotas (403 Forbidden)
        mockMvc.perform(get("/api/peis/{id}/anexos-sensiveis", pei.getId())
                        .header("Authorization", "Bearer " + tokenProfessor))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/peas/pei/{peiId}", pei.getId())
                        .header("Authorization", "Bearer " + tokenProfessor))
                .andExpect(status().isForbidden());

        // 4. Psicopedagoga não pode liberar anexos do PEI (exclusivo Coordenador -> 403 Forbidden)
        mockMvc.perform(put("/api/peis/{id}/permissoes-anexos", pei.getId())
                        .header("Authorization", "Bearer " + tokenPsicopedagoga)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"rolesPermitidas\":[\"PROFESSOR\"]}"))
                .andExpect(status().isForbidden());

        // 5. Coordenador libera explicitamente PROFESSOR para os anexos daquele PEI -> 200 OK
        mockMvc.perform(put("/api/peis/{id}/permissoes-anexos", pei.getId())
                        .header("Authorization", "Bearer " + tokenCoordenador)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"rolesPermitidas\":[\"PROFESSOR\"]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rolesPermitidasAnexos[0]").value("PROFESSOR"));

        // 6. Agora Professor consegue visualizar os anexos do PEI em ambas as rotas (200 OK)
        mockMvc.perform(get("/api/peis/{id}/anexos-sensiveis", pei.getId())
                        .header("Authorization", "Bearer " + tokenProfessor))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        mockMvc.perform(get("/api/peas/pei/{peiId}", pei.getId())
                        .header("Authorization", "Bearer " + tokenProfessor))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        // 7. Coordenador revoga a permissão -> Professor volta a ser bloqueado (403 Forbidden)
        mockMvc.perform(put("/api/peis/{id}/permissoes-anexos", pei.getId())
                        .header("Authorization", "Bearer " + tokenCoordenador)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"rolesPermitidas\":[]}"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/peis/{id}/anexos-sensiveis", pei.getId())
                        .header("Authorization", "Bearer " + tokenProfessor))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Regra 2: Estudo de Caso concluído é imutável no PUT, gera nova versão no reabrir e pode ser removido limpando FKs de @SoftDelete")
    void estudoDeCasoConcluidoImutavelReabreEmNovaVersaoEPodeSerExcluidoSemQuebrarReferencias() throws Exception {
        // 1. Professor cria indicação e Psicopedagoga aprova -> gera Estudo de Caso v1 em RASCUNHO vinculado à indicação
        MvcResult indResult = mockMvc.perform(post("/api/indicacoes")
                        .header("Authorization", "Bearer " + tokenProfessor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "alunoId": "%s",
                                  "justificativaPedagogica": "Dificuldade acentuada em interpretação de enunciados.",
                                  "disciplinasObservadas": ["Estrutura de Dados"]
                                }
                                """.formatted(aluno.getId())))
                .andExpect(status().isCreated())
                .andReturn();
        String indicacaoId = extrairId(indResult.getResponse().getContentAsString());

        MvcResult aprovResult = mockMvc.perform(patch("/api/indicacoes/{id}/aprovar", indicacaoId)
                        .header("Authorization", "Bearer " + tokenPsicopedagoga)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"justificativaDecisao\":\"Triagem aceita\"}"))
                .andExpect(status().isOk())
                .andReturn();
        String jsonAprov = aprovResult.getResponse().getContentAsString();
        Matcher mEstudo = Pattern.compile("\"estudoDeCasoId\"\\s*:\\s*\"([0-9a-fA-F-]{36})\"").matcher(jsonAprov);
        org.junit.jupiter.api.Assertions.assertTrue(mEstudo.find());
        String estudoV1Id = mEstudo.group(1);

        // 2. Conclui v1 como ATIVO
        mockMvc.perform(put("/api/estudos-de-caso/{id}", estudoV1Id)
                        .header("Authorization", "Bearer " + tokenPsicopedagoga)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "status": "ATIVO",
                                  "diagnosticoInicial": "Diagnóstico consolidado v1",
                                  "historico": "Histórico acadêmico detalhado v1",
                                  "indicadoresIds": ["%s"]
                                }
                                """.formatted(indicador.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ATIVO"))
                .andExpect(jsonPath("$.versao").value(1));

        // 3. Concluído é imutável no PUT (400 Bad Request)
        mockMvc.perform(put("/api/estudos-de-caso/{id}", estudoV1Id)
                        .header("Authorization", "Bearer " + tokenPsicopedagoga)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "status": "ATIVO",
                                  "diagnosticoInicial": "Tentativa de alterar concluído",
                                  "historico": "Histórico alterado",
                                  "indicadoresIds": ["%s"]
                                }
                                """.formatted(indicador.getId())))
                .andExpect(status().isBadRequest());

        // 4. Reabrir preserva v1 ATIVO intacto e cria v2 em RASCUNHO
        MvcResult reabrirResult = mockMvc.perform(patch("/api/estudos-de-caso/{id}/reabrir", estudoV1Id)
                        .header("Authorization", "Bearer " + tokenCoordenador))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RASCUNHO"))
                .andExpect(jsonPath("$.versao").value(2))
                .andExpect(jsonPath("$.estudoOrigemId").value(estudoV1Id))
                .andReturn();
        String estudoV2Id = extrairId(reabrirResult.getResponse().getContentAsString());
        assertNotEquals(estudoV1Id, estudoV2Id);

        mockMvc.perform(get("/api/estudos-de-caso/{id}", estudoV1Id)
                        .header("Authorization", "Bearer " + tokenCoordenador))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ATIVO"))
                .andExpect(jsonPath("$.diagnosticoInicial").value("Diagnóstico consolidado v1"));

        // 5. Excluir o estudo concluído v1 (204 No Content) não quebra leitura de Indicação nem de v2 (@SoftDelete FK cleanup)
        mockMvc.perform(delete("/api/estudos-de-caso/{id}", estudoV1Id)
                        .header("Authorization", "Bearer " + tokenCoordenador))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/indicacoes/{id}", indicacaoId)
                        .header("Authorization", "Bearer " + tokenPsicopedagoga))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estudoDeCasoId").doesNotExist());

        mockMvc.perform(get("/api/estudos-de-caso/{id}", estudoV2Id)
                        .header("Authorization", "Bearer " + tokenPsicopedagoga))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.versao").value(2));
    }

    @Test
    @DisplayName("Regra 2b: Rascunho de Estudo de Caso é único por aluno, some da listagem/timeline/prontuário ao descartar e permite novo rascunho")
    void rascunhoEstudoDeCasoUnicoDescartaCompletamenteEPermiteNovo() throws Exception {
        // 1. Cria rascunho v1
        MvcResult rascunhoRes = mockMvc.perform(post("/api/estudos-de-caso")
                        .header("Authorization", "Bearer " + tokenPsicopedagoga)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "alunoId": "%s",
                                  "status": "RASCUNHO",
                                  "diagnosticoInicial": "Rascunho inicial para teste de descarte"
                                }
                                """.formatted(aluno.getId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("RASCUNHO"))
                .andReturn();
        String rascunhoId = extrairId(rascunhoRes.getResponse().getContentAsString());

        // 2. Tentativa de abrir um segundo rascunho simultâneo deve ser bloqueada (400 Bad Request)
        mockMvc.perform(post("/api/estudos-de-caso")
                        .header("Authorization", "Bearer " + tokenPsicopedagoga)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "alunoId": "%s",
                                  "status": "RASCUNHO",
                                  "diagnosticoInicial": "Segundo rascunho indevido"
                                }
                                """.formatted(aluno.getId())))
                .andExpect(status().isBadRequest());

        // 3. Descartar o rascunho (DELETE -> 204) deve removê-lo da listagem, da timeline e do prontuário
        mockMvc.perform(delete("/api/estudos-de-caso/{id}", rascunhoId)
                        .header("Authorization", "Bearer " + tokenPsicopedagoga))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/estudos-de-caso/aluno/{alunoId}", aluno.getId())
                        .header("Authorization", "Bearer " + tokenPsicopedagoga))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        mockMvc.perform(get("/api/alunos/{alunoId}/timeline", aluno.getId())
                        .header("Authorization", "Bearer " + tokenPsicopedagoga))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.tipo == 'ESTUDO_DE_CASO')]", hasSize(0)));

        mockMvc.perform(get("/api/alunos/{alunoId}/prontuario", aluno.getId())
                        .header("Authorization", "Bearer " + tokenPsicopedagoga))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estudoDeCasoId").doesNotExist());

        // 4. Após descartar, é possível iniciar um novo rascunho normalmente
        mockMvc.perform(post("/api/estudos-de-caso")
                        .header("Authorization", "Bearer " + tokenPsicopedagoga)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "alunoId": "%s",
                                  "status": "RASCUNHO",
                                  "diagnosticoInicial": "Novo rascunho após descarte"
                                }
                                """.formatted(aluno.getId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("RASCUNHO"));
    }

    @Test
    @DisplayName("Fluxo Ata de Reunião: rascunho pode ser descartado (204) e some da listagem/timeline; ata finalizada rejeita exclusão (409)")
    void ataEmRascunhoPodeSerDescartadaEFinalizadaRejeitaExclusao() throws Exception {
        MvcResult ataRascunhoRes = mockMvc.perform(post("/api/atas")
                        .header("Authorization", "Bearer " + tokenPsicopedagoga)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "alunoId": "%s",
                                  "tipoReuniao": "PEDAGOGICA",
                                  "dataReuniao": "2026-11-26T10:00:00",
                                  "pauta": "Rascunho temporário de ata"
                                }
                                """.formatted(aluno.getId())))
                .andExpect(status().isCreated())
                .andReturn();
        String ataRascunhoId = extrairId(ataRascunhoRes.getResponse().getContentAsString());

        // Descartar rascunho de ata -> 204 e desaparece da listagem e da timeline
        mockMvc.perform(delete("/api/atas/{id}", ataRascunhoId)
                        .header("Authorization", "Bearer " + tokenPsicopedagoga))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/atas/aluno/{alunoId}", aluno.getId())
                        .header("Authorization", "Bearer " + tokenPsicopedagoga))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        mockMvc.perform(get("/api/alunos/{alunoId}/timeline", aluno.getId())
                        .header("Authorization", "Bearer " + tokenPsicopedagoga))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.tipo == 'ATA')]", hasSize(0)));

        // Criar, assinar e finalizar outra ata -> tentativa de DELETE deve retornar 409 Conflict
        MvcResult ataFinalRes = mockMvc.perform(post("/api/atas")
                        .header("Authorization", "Bearer " + tokenPsicopedagoga)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "alunoId": "%s",
                                  "tipoReuniao": "PEDAGOGICA",
                                  "dataReuniao": "2026-11-26T15:00:00",
                                  "pauta": "Ata oficial finalizada"
                                }
                                """.formatted(aluno.getId())))
                .andExpect(status().isCreated())
                .andReturn();
        String ataFinalId = extrairId(ataFinalRes.getResponse().getContentAsString());

        mockMvc.perform(post("/api/atas/{id}/assinaturas", ataFinalId)
                        .header("Authorization", "Bearer " + tokenCoordenador)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "assinaturas": [
                                    {
                                      "nomeParticipante": "%s",
                                      "papelParticipante": "Coordenador CLAI",
                                      "usuarioId": "%s"
                                    }
                                  ]
                                }
                                """.formatted(coordenador.getNome(), coordenador.getId())))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/atas/{id}/finalizar", ataFinalId)
                        .header("Authorization", "Bearer " + tokenCoordenador))
                .andExpect(status().isOk());

        mockMvc.perform(delete("/api/atas/{id}", ataFinalId)
                        .header("Authorization", "Bearer " + tokenCoordenador))
                .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("Fluxo Ata de Reunião: editar ata após assinatura invalida hash antigo e permite re-assinar e finalizar sem deadlock")
    void editarAtaAposAssinaturaPermiteReassinarEFinalizarSemDeadlock() throws Exception {
        MvcResult ataResult = mockMvc.perform(post("/api/atas")
                        .header("Authorization", "Bearer " + tokenPsicopedagoga)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "alunoId": "%s",
                                  "tipoReuniao": "PEDAGOGICA",
                                  "dataReuniao": "2026-11-25T14:00:00",
                                  "pauta": "Pauta versão inicial"
                                }
                                """.formatted(aluno.getId())))
                .andExpect(status().isCreated())
                .andReturn();
        String ataId = extrairId(ataResult.getResponse().getContentAsString());

        // Assina conteúdo inicial
        mockMvc.perform(post("/api/atas/{id}/assinaturas", ataId)
                        .header("Authorization", "Bearer " + tokenPsicopedagoga)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "assinaturas": [
                                    {
                                      "nomeParticipante": "%s",
                                      "papelParticipante": "Psicopedagoga",
                                      "usuarioId": "%s"
                                    }
                                  ]
                                }
                                """.formatted(psicopedagoga.getNome(), psicopedagoga.getId())))
                .andExpect(status().isCreated());

        // Edita a pauta -> deve invalidar assinaturas obsoletas automaticamente
        mockMvc.perform(put("/api/atas/{id}", ataId)
                        .header("Authorization", "Bearer " + tokenPsicopedagoga)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "tipoReuniao": "PEDAGOGICA",
                                  "dataReuniao": "2026-11-25T14:00:00",
                                  "pauta": "Pauta retificada após revisão",
                                  "deliberacoes": "Deliberação final"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.assinaturas", hasSize(0)));

        // Coleta nova assinatura para o conteúdo retificado e finaliza com sucesso!
        mockMvc.perform(post("/api/atas/{id}/assinaturas", ataId)
                        .header("Authorization", "Bearer " + tokenCoordenador)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "assinaturas": [
                                    {
                                      "nomeParticipante": "%s",
                                      "papelParticipante": "Coordenador CLAI",
                                      "usuarioId": "%s"
                                    }
                                  ]
                                }
                                """.formatted(coordenador.getNome(), coordenador.getId())))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/atas/{id}/finalizar", ataId)
                        .header("Authorization", "Bearer " + tokenCoordenador))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FINALIZADA"));
    }

    @Test
    @DisplayName("Segurança: Magic-bytes bloqueiam executável disfarçado de PDF, Professor não envia LAUDO_MEDICO, Rate Limit 429 e Auto-Revogação")
    void validacoesDeSegurancaUploadRateLimitENotificacoes() throws Exception {
        // 1. Executável MZ disfarçado de application/pdf -> 400 Bad Request
        MockMultipartFile exeFalso = new MockMultipartFile(
                "arquivo", "malware.pdf", MediaType.APPLICATION_PDF_VALUE,
                new byte[]{0x4D, 0x5A, (byte) 0x90, 0x00, 0x03, 0x00}
        );
        mockMvc.perform(multipart("/api/alunos/{id}/anexos", aluno.getId())
                        .file(exeFalso)
                        .param("classificacao", "DOCUMENTO_PEDAGOGICO")
                        .header("Authorization", "Bearer " + tokenCoordenador))
                .andExpect(status().isBadRequest());

        // 2. Professor tentando fazer upload de LAUDO_MEDICO (mesmo com magic bytes PDF válidos) -> 403 Forbidden
        MockMultipartFile pdfValido = new MockMultipartFile(
                "arquivo", "laudo.pdf", MediaType.APPLICATION_PDF_VALUE,
                "%PDF-1.7 Conteudo valido".getBytes(StandardCharsets.UTF_8)
        );
        mockMvc.perform(multipart("/api/alunos/{id}/anexos", aluno.getId())
                        .file(pdfValido)
                        .param("classificacao", "LAUDO_MEDICO")
                        .header("Authorization", "Bearer " + tokenProfessor))
                .andExpect(status().isForbidden());

        // 3. Professor bloqueado ao tentar consultar notificações destinadas ao COORDENADOR -> 403 Forbidden
        mockMvc.perform(get("/api/notificacoes")
                        .param("perfil", "COORDENADOR")
                        .header("Authorization", "Bearer " + tokenProfessor))
                .andExpect(status().isForbidden());

        // 4. Admin impedido de revogar o próprio acesso (anti-lockout) -> 400 Bad Request
        mockMvc.perform(patch("/api/admin/usuarios/{id}/revogar-acesso", admin.getId())
                        .header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isBadRequest());

        // 5. Rate Limiter de Login: após 5 falhas consecutivas para o mesmo IP+username, a 6ª retorna 429 Too Many Requests
        String usernameAlvo = "bruteforce." + UUID.randomUUID();
        String loginInvalido = "{\"username\":\"" + usernameAlvo + "\",\"senha\":\"errada123\"}";
        for (int i = 0; i < 5; i++) {
            mockMvc.perform(post("/api/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(loginInvalido))
                    .andExpect(status().isUnauthorized());
        }
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginInvalido))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists(HttpHeaders.RETRY_AFTER))
                .andExpect(jsonPath("$.status").value(429));
    }

    private String extrairId(String json) {
        Matcher m = JSON_ID_PATTERN.matcher(json);
        org.junit.jupiter.api.Assertions.assertTrue(m.find(), "JSON não contém id: " + json);
        return m.group(1);
    }
}
