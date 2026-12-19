package com.br.CLAI.persistence;

import com.br.CLAI.config.MongoIndexInitializer;
import com.br.CLAI.config.MongoIntegrationTest;
import com.br.CLAI.domain.Acompanhamento;
import com.br.CLAI.domain.AlertaPedagogico;
import com.br.CLAI.domain.Aluno;
import com.br.CLAI.domain.AnexoEstudante;
import com.br.CLAI.domain.AtaAssinatura;
import com.br.CLAI.domain.AtaCompromisso;
import com.br.CLAI.domain.AtaReuniao;
import com.br.CLAI.domain.AtaTermoAditivo;
import com.br.CLAI.domain.Atendimento;
import com.br.CLAI.domain.AuditLog;
import com.br.CLAI.domain.Cargo;
import com.br.CLAI.domain.EstudoDeCaso;
import com.br.CLAI.domain.Indicacao;
import com.br.CLAI.domain.IndicadorReutilizavel;
import com.br.CLAI.domain.Notificacao;
import com.br.CLAI.domain.Pea;
import com.br.CLAI.domain.Pei;
import com.br.CLAI.domain.PlanoAcao;
import com.br.CLAI.domain.Rai;
import com.br.CLAI.domain.RaiHabilidade;
import com.br.CLAI.domain.Usuario;
import com.br.CLAI.domain.VinculoEstudanteProfissional;
import com.br.CLAI.domain.enums.NivelAprendizado;
import com.br.CLAI.domain.enums.NivelRestricao;
import com.br.CLAI.domain.enums.Role;
import com.br.CLAI.domain.enums.SeveridadeAlerta;
import com.br.CLAI.domain.enums.StatusAluno;
import com.br.CLAI.domain.enums.StatusAta;
import com.br.CLAI.domain.enums.StatusEstudoCaso;
import com.br.CLAI.domain.enums.TipoAlertaPedagogico;
import com.br.CLAI.domain.enums.TipoAtendimento;
import com.br.CLAI.domain.enums.TipoClassificacaoAnexo;
import com.br.CLAI.domain.enums.TipoRelatorio;
import com.br.CLAI.domain.enums.TipoReuniao;
import com.br.CLAI.dto.response.AcompanhamentoResponseDTO;
import com.br.CLAI.dto.response.AlunoResponseDTO;
import com.br.CLAI.repository.AcompanhamentoRepository;
import com.br.CLAI.repository.AlertaPedagogicoRepository;
import com.br.CLAI.repository.AlunoRepository;
import com.br.CLAI.repository.AnexoEstudanteRepository;
import com.br.CLAI.repository.AtaReuniaoRepository;
import com.br.CLAI.repository.AtendimentoRepository;
import com.br.CLAI.repository.AuditLogRepository;
import com.br.CLAI.repository.CargoRepository;
import com.br.CLAI.repository.EstudoDeCasoRepository;
import com.br.CLAI.repository.IndicacaoRepository;
import com.br.CLAI.repository.IndicadorReutilizavelRepository;
import com.br.CLAI.repository.NotificacaoRepository;
import com.br.CLAI.repository.PeaRepository;
import com.br.CLAI.repository.PeiRepository;
import com.br.CLAI.repository.PlanoAcaoRepository;
import com.br.CLAI.repository.RaiRepository;
import com.br.CLAI.repository.UsuarioRepository;
import com.br.CLAI.repository.VinculoEstudanteProfissionalRepository;
import com.br.CLAI.service.AlunoService;
import com.mongodb.client.model.Filters;
import org.bson.Document;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.mongodb.MongoTransactionManager;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@MongoIntegrationTest
@DisplayName("Vistoria de Persistência MongoDB 7: 18 coleções, BSON bruto, subdocumentos, soft delete, índices únicos e transações ACID")
class MongoPersistenciaCompletaIntegrationTest {

    @Autowired private MongoTemplate mongoTemplate;
    @Autowired private MongoTransactionManager transactionManager;
    @Autowired private AlunoService alunoService;

    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private CargoRepository cargoRepository;
    @Autowired private IndicadorReutilizavelRepository indicadorRepository;
    @Autowired private AlunoRepository alunoRepository;
    @Autowired private VinculoEstudanteProfissionalRepository vinculoRepository;
    @Autowired private AcompanhamentoRepository acompanhamentoRepository;
    @Autowired private EstudoDeCasoRepository estudoDeCasoRepository;
    @Autowired private PlanoAcaoRepository planoAcaoRepository;
    @Autowired private PeiRepository peiRepository;
    @Autowired private PeaRepository peaRepository;
    @Autowired private AtendimentoRepository atendimentoRepository;
    @Autowired private RaiRepository raiRepository;
    @Autowired private AtaReuniaoRepository ataReuniaoRepository;
    @Autowired private AnexoEstudanteRepository anexoEstudanteRepository;
    @Autowired private IndicacaoRepository indicacaoRepository;
    @Autowired private NotificacaoRepository notificacaoRepository;
    @Autowired private AlertaPedagogicoRepository alertaPedagogicoRepository;
    @Autowired private AuditLogRepository auditLogRepository;

    @Test
    @DisplayName("Deve persistir e recuperar documentos reais em todas as 18 coleções, validando BSON bruto, referências e subdocumentos")
    void devePersistirDocumentosEmTodasAs18ColecoesComBsonEReferenciasValidas() {
        String sufixo = UUID.randomUUID().toString().substring(0, 8);
        Map<String, UUID> idsPersistidosPorColecao = new LinkedHashMap<>();

        // 1. usuario
        Usuario usuario = new Usuario(
                "Prof. Persistência " + sufixo,
                "Prof.Persistencia." + sufixo,
                "$2a$10$hash",
                Role.PROFESSOR,
                NivelRestricao.ACESSO_FUNCIONAL,
                false
        );
        usuario.setCpf("123456789" + sufixo.replaceAll("[^0-9]", "0").substring(0, 2));
        usuario = usuarioRepository.save(usuario);
        idsPersistidosPorColecao.put("usuario", usuario.getId());

        // 2. cargo
        Cargo cargo = cargoRepository.save(new Cargo(
                "CARGO_PERSIST_" + sufixo.toUpperCase(),
                "Cargo Persistência " + sufixo,
                "Descrição cargo",
                NivelRestricao.ACESSO_FUNCIONAL,
                false,
                true,
                false
        ));
        idsPersistidosPorColecao.put("cargo", cargo.getId());

        // 3. indicador_reutilizavel
        IndicadorReutilizavel indicador = indicadorRepository.save(
                new IndicadorReutilizavel("Dislexia Persistência " + sufixo, "Tag para validação de persistência")
        );
        idsPersistidosPorColecao.put("indicador_reutilizavel", indicador.getId());

        // 4. aluno
        Aluno aluno = new Aluno("Álvaro Conceição " + sufixo, "MAT-PERS-" + sufixo);
        aluno.setCurso("Análise e Desenvolvimento de Sistemas");
        aluno.setTurma("P3-Manhã");
        aluno.setStatus(StatusAluno.ATIVO);
        aluno.setAtivo(true);
        aluno.setTagsDificuldade(new LinkedHashSet<>(Set.of(indicador)));
        aluno = alunoRepository.save(aluno);
        idsPersistidosPorColecao.put("aluno", aluno.getId());

        // 5. vinculo_estudante_profissional
        VinculoEstudanteProfissional vinculo = vinculoRepository.save(
                new VinculoEstudanteProfissional(usuario, aluno, cargo, "Vínculo de persistência")
        );
        idsPersistidosPorColecao.put("vinculo_estudante_profissional", vinculo.getId());

        // 6. acompanhamento
        Acompanhamento acompanhamento = acompanhamentoRepository.save(
                new Acompanhamento(aluno, LocalDate.of(2026, 3, 1))
        );
        idsPersistidosPorColecao.put("acompanhamento", acompanhamento.getId());

        // 7. estudo_de_caso
        EstudoDeCaso estudo = new EstudoDeCaso(aluno, StatusEstudoCaso.ATIVO, "Diagnóstico persistido no MongoDB");
        estudo.setHistorico("Histórico pedagógico completo");
        estudo.setIndicadores(List.of(indicador));
        estudo = estudoDeCasoRepository.save(estudo);
        idsPersistidosPorColecao.put("estudo_de_caso", estudo.getId());

        // 8. plano_acao
        PlanoAcao planoAcao = new PlanoAcao(acompanhamento, "Demandas identificadas", "Propostas de intervenção");
        planoAcao.setPeriodoLetivo("2026.1");
        planoAcao = planoAcaoRepository.save(planoAcao);
        idsPersistidosPorColecao.put("plano_acao", planoAcao.getId());

        // 9. pei
        Pei pei = new Pei(acompanhamento, "2026.1", "Histórico", "Necessidades", "Habilidades", "Dificuldades", "Adaptações");
        pei.setRolesPermitidasAnexos(Set.of(Role.PROFESSOR));
        pei = peiRepository.save(pei);
        idsPersistidosPorColecao.put("pei", pei.getId());

        // 10. pea
        Pea pea = new Pea(
                acompanhamento, pei, UUID.randomUUID(), "Banco de Dados", "2026.1",
                usuario.getNome(), "Objetivo geral", "Específicos", "Conteúdos",
                "Metodologia", "Avaliação", "Básica", "Complementar"
        );
        pea = peaRepository.save(pea);
        idsPersistidosPorColecao.put("pea", pea.getId());

        // 11. atendimento
        Atendimento atendimento = atendimentoRepository.save(new Atendimento(
                aluno, TipoAtendimento.PEDAGOGICO, LocalDate.of(2026, 4, 10),
                usuario.getNome(), "Relato de atendimento persistido", "Encaminhamento"
        ));
        idsPersistidosPorColecao.put("atendimento", atendimento.getId());

        // 12. rai (com subdocumento embutido RaiHabilidade)
        Rai rai = new Rai(aluno.getId(), pei.getId(), acompanhamento.getId(), TipoRelatorio.RAI, 1, false, "Relatório 1º bimestre");
        rai.substituirHabilidades(List.of(
                new RaiHabilidade(rai, 1, "Leitura orientada", NivelAprendizado.SATISFATORIO, "Boa evolução")
        ));
        rai = raiRepository.save(rai);
        idsPersistidosPorColecao.put("rai", rai.getId());

        // 13. ata_reuniao (com subdocumentos embutidos assinaturas, compromissos e termos_aditivos)
        AtaReuniao ata = new AtaReuniao(
                aluno, TipoReuniao.PEDAGOGICA, LocalDateTime.of(2026, 5, 15, 14, 0),
                "Sala CLAI", "Pauta de persistência", "Deliberação acordada"
        );
        ata.adicionarAssinatura(new AtaAssinatura(
                ata, usuario.getNome(), "Professor", usuario, LocalDateTime.now(), "127.0.0.1", "hash123"
        ));
        ata.adicionarCompromisso(new AtaCompromisso(
                ata, "Adaptar lista de exercícios", usuario, LocalDate.of(2026, 5, 25)
        ));
        ata.setStatus(StatusAta.FINALIZADA);
        ata.adicionarTermoAditivo(new AtaTermoAditivo(ata, "Aditivo explicativo persistido"));
        ata = ataReuniaoRepository.save(ata);
        idsPersistidosPorColecao.put("ata_reuniao", ata.getId());

        // 14. anexo_estudante
        AnexoEstudante anexo = new AnexoEstudante(
                aluno, "laudo_" + sufixo + ".pdf", "application/pdf", 2048L,
                TipoClassificacaoAnexo.LAUDO_MEDICO, true, aluno.getId() + "/laudo.pdf.enc", "ivBase64"
        );
        anexo.setRolesPermitidas(Set.of(Role.CLAI_PSICOPEDAGOGO));
        anexo = anexoEstudanteRepository.save(anexo);
        idsPersistidosPorColecao.put("anexo_estudante", anexo.getId());

        // 15. indicacao
        Indicacao indicacao = new Indicacao(
                aluno, usuario, "Justificativa pedagógica", List.of("Algoritmos", "Cálculo"), StatusAluno.ATIVO
        );
        indicacao.setEstudoDeCaso(estudo);
        indicacao = indicacaoRepository.save(indicacao);
        idsPersistidosPorColecao.put("indicacao", indicacao.getId());

        // 16. notificacao
        Notificacao notificacao = notificacaoRepository.save(new Notificacao(
                Role.COORDENADOR.name(), usuario.getId(), aluno.getId(),
                "Notificação Persistência", "Mensagem persistida", "/api/alunos/" + aluno.getId()
        ));
        idsPersistidosPorColecao.put("notificacao", notificacao.getId());

        // 17. alerta_pedagogico
        AlertaPedagogico alerta = alertaPedagogicoRepository.save(new AlertaPedagogico(
                aluno, TipoAlertaPedagogico.RETENCAO, SeveridadeAlerta.VERMELHO,
                "Campus João Pessoa", aluno.getCurso(), aluno.getTurma(),
                "Alerta persistido no MongoDB " + sufixo
        ));
        idsPersistidosPorColecao.put("alerta_pedagogico", alerta.getId());

        // 18. audit_log
        AuditLog auditLog = auditLogRepository.save(new AuditLog(
                usuario.getId(), "INSERCAO", "ALUNO", aluno.getId(), aluno.getId(),
                "/api/alunos", "POST", "vistoria=persistencia", LocalDateTime.now()
        ));
        idsPersistidosPorColecao.put("audit_log", auditLog.getId());

        // Confirma cobertura integral de todas as 18 coleções do domínio
        assertEquals(Set.copyOf(MongoIndexInitializer.COLECOES_DOMINIO), idsPersistidosPorColecao.keySet());

        // Valida existência física em BSON bruto diretamente via MongoCollection em cada uma das 18 coleções
        for (Map.Entry<String, UUID> entry : idsPersistidosPorColecao.entrySet()) {
            String colecao = entry.getKey();
            UUID id = entry.getValue();
            assertNotNull(id, "ID gerado não deve ser nulo na coleção " + colecao);

            Document raw = mongoTemplate.getCollection(colecao).find(Filters.eq("_id", id)).first();
            assertNotNull(raw, "Documento não foi persistido fisicamente na coleção " + colecao);
            assertEquals(id, raw.get("_id"), "_id BSON deve ser UUID padrão na coleção " + colecao);

            if (!"audit_log".equals(colecao)) {
                assertEquals(Boolean.FALSE, raw.getBoolean("deleted"), "deleted deve ser false em " + colecao);
                assertNotNull(raw.get("criado_em"), "criado_em deve estar persistido em " + colecao);
                assertNotNull(raw.get("atualizado_em"), "atualizado_em deve estar persistido em " + colecao);
            }
        }

        // Valida campos normalizados e desnormalizados diretamente no BSON
        Document rawUsuario = mongoTemplate.getCollection("usuario").find(Filters.eq("_id", usuario.getId())).first();
        assertEquals(("prof.persistencia." + sufixo).toLowerCase(), rawUsuario.getString("username_normalizado"));

        Document rawAluno = mongoTemplate.getCollection("aluno").find(Filters.eq("_id", aluno.getId())).first();
        assertEquals("alvaro conceicao " + sufixo, rawAluno.getString("nome_normalizado"));
        assertTrue(rawAluno.getList("tags_nomes_normalizados", String.class).contains("dislexia persistencia " + sufixo));

        Document rawPei = mongoTemplate.getCollection("pei").find(Filters.eq("_id", pei.getId())).first();
        assertEquals(aluno.getId(), rawPei.get("aluno_id"));
        assertEquals(List.of("PROFESSOR"), rawPei.getList("roles_permitidas_anexos", String.class));

        Document rawPea = mongoTemplate.getCollection("pea").find(Filters.eq("_id", pea.getId())).first();
        assertEquals(aluno.getId(), rawPea.get("aluno_id"));
        assertEquals(pei.getId(), rawPea.get("pei_id"));

        Document rawPlano = mongoTemplate.getCollection("plano_acao").find(Filters.eq("_id", planoAcao.getId())).first();
        assertEquals(aluno.getId(), rawPlano.get("aluno_id"));

        Document rawAlerta = mongoTemplate.getCollection("alerta_pedagogico").find(Filters.eq("_id", alerta.getId())).first();
        assertEquals("campus joao pessoa", rawAlerta.getString("unidade_normalizada"));
        assertNotNull(rawAlerta.getString("descricao_hash"));
        assertEquals(64, rawAlerta.getString("descricao_hash").length());

        // Valida subdocumentos embutidos no BSON e hidratação das back-references ao recarregar
        Document rawAta = mongoTemplate.getCollection("ata_reuniao").find(Filters.eq("_id", ata.getId())).first();
        assertEquals(1, rawAta.getList("assinaturas", Document.class).size());
        assertEquals(1, rawAta.getList("compromissos", Document.class).size());
        assertEquals(1, rawAta.getList("termos_aditivos", Document.class).size());

        AtaReuniao ataRecarregada = ataReuniaoRepository.findById(ata.getId()).orElseThrow();
        assertSame(ataRecarregada, ataRecarregada.getAssinaturas().getFirst().getAta());
        assertSame(ataRecarregada, ataRecarregada.getCompromissos().getFirst().getAta());
        assertSame(ataRecarregada, ataRecarregada.getTermosAditivos().getFirst().getAta());
        assertEquals(usuario.getId(), ataRecarregada.getCompromissos().getFirst().getResponsavel().getId());

        Rai raiRecarregado = raiRepository.findById(rai.getId()).orElseThrow();
        assertEquals(1, raiRecarregado.getHabilidadesDesenvolvidas().size());
        assertSame(raiRecarregado, raiRecarregado.getHabilidadesDesenvolvidas().getFirst().getRai());

        // Valida resolução de @DocumentReference nas consultas de domínio
        assertEquals(1, peiRepository.findByAcompanhamento_Aluno_Id(aluno.getId()).size());
        assertEquals(1, peaRepository.findByAcompanhamento_Aluno_Id(aluno.getId()).size());
        assertEquals(1, planoAcaoRepository.findByAcompanhamento_Aluno_Id(aluno.getId()).size());
        assertEquals(List.of(aluno.getId()), vinculoRepository.findAlunoIdsByUsuarioId(usuario.getId()));
    }

    @Test
    @DisplayName("Soft delete deve preservar o documento fisicamente (deleted=true), ocultá-lo das queries e liberar o índice único parcial")
    void deveExecutarSoftDeletePreservandoDocumentoFisicoELiberandoIndiceUnicoParcial() {
        String sufixo = UUID.randomUUID().toString().substring(0, 8);
        String matricula = "MAT-SD-" + sufixo;
        String codigoCargo = "CARGO_SD_" + sufixo.toUpperCase();

        Aluno alunoOriginal = new Aluno("Estudante Soft Delete " + sufixo, matricula);
        alunoOriginal.setCurso("Informática");
        alunoOriginal.setTurma("1A");
        alunoOriginal.setStatus(StatusAluno.ATIVO);
        alunoOriginal.setAtivo(true);
        alunoOriginal = alunoRepository.save(alunoOriginal);

        Cargo cargoOriginal = cargoRepository.save(new Cargo(
                codigoCargo, "Cargo SD", "Desc", NivelRestricao.ACESSO_FUNCIONAL, false, true, false
        ));

        // Executa soft delete
        alunoRepository.delete(alunoOriginal);
        cargoRepository.deleteById(cargoOriginal.getId());

        // Invisível nos repositórios
        assertTrue(alunoRepository.findById(alunoOriginal.getId()).isEmpty());
        assertFalse(alunoRepository.existsById(alunoOriginal.getId()));
        assertFalse(alunoRepository.existsByMatricula(matricula));
        assertTrue(cargoRepository.findById(cargoOriginal.getId()).isEmpty());
        assertFalse(cargoRepository.existsByCodigoIgnoreCase(codigoCargo));

        // Ainda existe fisicamente no MongoDB com deleted = true
        Document rawAlunoDeletado = mongoTemplate.getCollection("aluno")
                .find(Filters.eq("_id", alunoOriginal.getId())).first();
        assertNotNull(rawAlunoDeletado);
        assertEquals(Boolean.TRUE, rawAlunoDeletado.getBoolean("deleted"));

        Document rawCargoDeletado = mongoTemplate.getCollection("cargo")
                .find(Filters.eq("_id", cargoOriginal.getId())).first();
        assertNotNull(rawCargoDeletado);
        assertEquals(Boolean.TRUE, rawCargoDeletado.getBoolean("deleted"));

        // Reutilização da mesma chave única é permitida pelos índices parciais (deleted: false)
        Aluno alunoNovo = new Aluno("Estudante Recriado " + sufixo, matricula);
        alunoNovo.setCurso("Informática");
        alunoNovo.setTurma("1B");
        alunoNovo.setStatus(StatusAluno.ATIVO);
        alunoNovo.setAtivo(true);
        Aluno alunoRecriado = alunoRepository.save(alunoNovo);
        assertNotEquals(alunoOriginal.getId(), alunoRecriado.getId());
        assertTrue(alunoRepository.findByMatricula(matricula).isPresent());

        Cargo cargoRecriado = cargoRepository.save(new Cargo(
                codigoCargo, "Cargo SD Recriado", "Desc", NivelRestricao.ACESSO_FUNCIONAL, false, true, false
        ));
        assertNotEquals(cargoOriginal.getId(), cargoRecriado.getId());
    }

    @Test
    @DisplayName("Índices parciais únicos devem bloquear duplicidade real e permitir múltiplos documentos com CPF nulo")
    void deveEnforcarIndicesParciaisUnicosEPermitirMultiplosCpfsNulos() {
        String sufixo = UUID.randomUUID().toString().substring(0, 8);

        // Múltiplos alunos e usuários com CPF null devem ser permitidos ($type: "string")
        Aluno alunoSemCpf1 = alunoRepository.save(new Aluno("Sem CPF 1 " + sufixo, "MAT-NULL1-" + sufixo));
        Aluno alunoSemCpf2 = alunoRepository.save(new Aluno("Sem CPF 2 " + sufixo, "MAT-NULL2-" + sufixo));
        assertNull(alunoSemCpf1.getCpf());
        assertNull(alunoSemCpf2.getCpf());

        Usuario userSemCpf1 = usuarioRepository.save(new Usuario(
                "User Null 1", "user.null1." + sufixo, "hash", Role.PROFESSOR, NivelRestricao.ACESSO_FUNCIONAL, false));
        Usuario userSemCpf2 = usuarioRepository.save(new Usuario(
                "User Null 2", "user.null2." + sufixo, "hash", Role.PROFESSOR, NivelRestricao.ACESSO_FUNCIONAL, false));
        assertNull(userSemCpf1.getCpf());
        assertNull(userSemCpf2.getCpf());

        // Duplicidade de matrícula -> DuplicateKeyException no MongoDB
        assertThrows(DuplicateKeyException.class, () ->
                alunoRepository.save(new Aluno("Duplicado", "MAT-NULL1-" + sufixo)));

        // Duplicidade de username (case-insensitive via username_normalizado) -> DuplicateKeyException
        assertThrows(DuplicateKeyException.class, () ->
                usuarioRepository.save(new Usuario(
                        "Dup", "USER.NULL1." + sufixo.toUpperCase(), "hash",
                        Role.PROFESSOR, NivelRestricao.ACESSO_FUNCIONAL, false)));

        // Duplicidade de acompanhamento ativo para mesmo aluno -> DuplicateKeyException
        acompanhamentoRepository.save(new Acompanhamento(alunoSemCpf1, LocalDate.now()));
        assertThrows(DuplicateKeyException.class, () ->
                acompanhamentoRepository.save(new Acompanhamento(alunoSemCpf1, LocalDate.now())));

        // Duplicidade de estudo de caso RASCUNHO e ATIVO -> DuplicateKeyException
        estudoDeCasoRepository.save(new EstudoDeCaso(alunoSemCpf1, StatusEstudoCaso.RASCUNHO, "Rascunho 1"));
        EstudoDeCaso segundoRascunho = new EstudoDeCaso(alunoSemCpf1, StatusEstudoCaso.RASCUNHO, "Rascunho 2");
        segundoRascunho.setVersao(2);
        assertThrows(DuplicateKeyException.class, () -> estudoDeCasoRepository.save(segundoRascunho));

        // Duplicidade de alerta pedagógico não tratado com mesma descrição -> DuplicateKeyException
        String descAlerta = "Alerta duplicado " + sufixo;
        alertaPedagogicoRepository.save(new AlertaPedagogico(
                alunoSemCpf1, TipoAlertaPedagogico.RETENCAO, SeveridadeAlerta.VERMELHO,
                "Campus JP", "ADS", "P1", descAlerta));
        assertThrows(DuplicateKeyException.class, () ->
                alertaPedagogicoRepository.save(new AlertaPedagogico(
                        alunoSemCpf1, TipoAlertaPedagogico.RETENCAO, SeveridadeAlerta.VERMELHO,
                        "Campus JP", "ADS", "P1", descAlerta)));
    }

    @Test
    @DisplayName("Transação ACID multi-documento no Replica Set deve reverter todas as coleções em caso de exceção")
    void deveReverterTransacaoMultiDocumentoNoMongoEmCasoDeFalha() {
        String sufixo = UUID.randomUUID().toString().substring(0, 8);
        UUID alunoRollbackId = UUID.randomUUID();
        UUID acompRollbackId = UUID.randomUUID();

        TransactionTemplate tx = new TransactionTemplate(transactionManager);

        assertThrows(IllegalStateException.class, () -> tx.executeWithoutResult(status -> {
            Aluno aluno = new Aluno("Rollback ACID " + sufixo, "MAT-RB-" + sufixo);
            aluno.setId(alunoRollbackId);
            alunoRepository.save(aluno);

            Acompanhamento acompanhamento = new Acompanhamento(aluno, LocalDate.now());
            acompanhamento.setId(acompRollbackId);
            acompanhamentoRepository.save(acompanhamento);

            throw new IllegalStateException("Falha simulada para validar rollback ACID no MongoDB");
        }));

        // Nenhum dos dois documentos deve existir fisicamente no MongoDB após o rollback
        assertNull(mongoTemplate.getCollection("aluno").find(Filters.eq("_id", alunoRollbackId)).first());
        assertNull(mongoTemplate.getCollection("acompanhamento").find(Filters.eq("_id", acompRollbackId)).first());
    }

    @Test
    @DisplayName("Deve buscar aluno por CPF formatado ou apenas dígitos e garantir idempotência de buscarOuCriarAcompanhamento")
    void deveBuscarAlunoPorCpfFormatadoEGarantirIdempotenciaAcompanhamento() {
        String sufixo = UUID.randomUUID().toString().substring(0, 8);
        String cpfDigits = gerarCpfValidoUnico();
        String cpfFormatado = cpfDigits.substring(0, 3) + "." + cpfDigits.substring(3, 6)
                + "." + cpfDigits.substring(6, 9) + "-" + cpfDigits.substring(9);

        Aluno aluno = new Aluno("Estudante CPF " + sufixo, "MAT-CPF-" + sufixo);
        aluno.setCpf(cpfDigits);
        aluno.setCurso("Redes");
        aluno.setTurma("P2");
        aluno.setStatus(StatusAluno.ATIVO);
        aluno.setAtivo(true);
        aluno = alunoRepository.save(aluno);

        Page<AlunoResponseDTO> porCpfFormatado = alunoService.listar(
                cpfFormatado, null, null, null, true, PageRequest.of(0, 10));
        assertEquals(1, porCpfFormatado.getTotalElements());
        assertEquals(aluno.getId(), porCpfFormatado.getContent().getFirst().id());

        Page<AlunoResponseDTO> porCpfPuro = alunoService.listar(
                cpfDigits, null, null, null, true, PageRequest.of(0, 10));
        assertEquals(1, porCpfPuro.getTotalElements());
        assertEquals(aluno.getId(), porCpfPuro.getContent().getFirst().id());

        // Idempotência de buscarOuCriarAcompanhamento fora de transação abortável
        AcompanhamentoResponseDTO primeiro = alunoService.buscarOuCriarAcompanhamento(aluno.getId());
        AcompanhamentoResponseDTO segundo = alunoService.buscarOuCriarAcompanhamento(aluno.getId());
        assertNotNull(primeiro.id());
        assertEquals(primeiro.id(), segundo.id());
        assertEquals(1, acompanhamentoRepository.findByAlunoId(aluno.getId()).size());
    }

    private static String gerarCpfValidoUnico() {
        long seed = Math.abs(UUID.randomUUID().getMostSignificantBits()) % 899_999_999L + 100_000_000L;
        String base = String.format("%09d", seed);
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
}
