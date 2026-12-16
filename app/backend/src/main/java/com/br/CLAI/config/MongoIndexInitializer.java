package com.br.CLAI.config;

import org.bson.Document;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.Index;
import org.springframework.data.mongodb.core.index.PartialIndexFilter;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Inicializador idempotente de coleções e índices do MongoDB (substitui DDL/índices do Flyway).
 * Executa antes dos runners de bootstrap/seed e antes de qualquer transação multi-documento.
 */
@Component
@Order(1)
public class MongoIndexInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(MongoIndexInitializer.class);

    public static final List<String> COLECOES_DOMINIO = List.of(
            "usuario",
            "cargo",
            "indicador_reutilizavel",
            "aluno",
            "vinculo_estudante_profissional",
            "acompanhamento",
            "estudo_de_caso",
            "plano_acao",
            "pei",
            "pea",
            "atendimento",
            "rai",
            "ata_reuniao",
            "anexo_estudante",
            "indicacao",
            "notificacao",
            "alerta_pedagogico",
            "audit_log"
    );

    private final MongoTemplate mongoTemplate;

    public MongoIndexInitializer(MongoTemplate mongoTemplate) {
        this.mongoTemplate = mongoTemplate;
    }

    @Override
    public void run(ApplicationArguments args) {
        garantirColecoes();
        garantirIndicesUsuario();
        garantirIndicesCargo();
        garantirIndicesIndicador();
        garantirIndicesAluno();
        garantirIndicesVinculo();
        garantirIndicesAcompanhamento();
        garantirIndicesEstudoDeCaso();
        garantirIndicesPlanejamento();
        garantirIndicesAtendimentoERai();
        garantirIndicesAtaReuniao();
        garantirIndicesAnexoEIndicacao();
        garantirIndicesNotificacaoEAlerta();
        garantirIndicesAuditLog();
        log.info("Coleções ({}) e índices MongoDB verificados/criados com sucesso.", COLECOES_DOMINIO.size());
    }

    private void garantirColecoes() {
        for (String colecao : COLECOES_DOMINIO) {
            if (!mongoTemplate.collectionExists(colecao)) {
                mongoTemplate.createCollection(colecao);
            }
        }
    }

    private void garantirIndicesUsuario() {
        var ops = mongoTemplate.indexOps("usuario");
        ops.createIndex(new Index()
                .named("uq_usuario_username_nao_deletado")
                .on("username_normalizado", Sort.Direction.ASC)
                .unique()
                .partial(PartialIndexFilter.of(Criteria.where("deleted").is(false))));
        ops.createIndex(new Index()
                .named("uq_usuario_cpf_nao_deletado")
                .on("cpf", Sort.Direction.ASC)
                .unique()
                .partial(PartialIndexFilter.of(new Document("deleted", false).append("cpf", new Document("$type", "string")))));
        ops.createIndex(new Index().named("idx_usuario_role").on("role", Sort.Direction.ASC));
        ops.createIndex(new Index().named("idx_usuario_cpf").on("cpf", Sort.Direction.ASC));
    }

    private void garantirIndicesCargo() {
        var ops = mongoTemplate.indexOps("cargo");
        ops.createIndex(new Index()
                .named("uq_cargo_codigo_nao_deletado")
                .on("codigo_normalizado", Sort.Direction.ASC)
                .unique()
                .partial(PartialIndexFilter.of(Criteria.where("deleted").is(false))));
        ops.createIndex(new Index().named("idx_cargo_ativo").on("ativo", Sort.Direction.ASC));
    }

    private void garantirIndicesIndicador() {
        var ops = mongoTemplate.indexOps("indicador_reutilizavel");
        ops.createIndex(new Index()
                .named("uq_indicador_nome_nao_deletado")
                .on("nome_normalizado", Sort.Direction.ASC)
                .unique()
                .partial(PartialIndexFilter.of(Criteria.where("deleted").is(false))));
    }

    private void garantirIndicesAluno() {
        var ops = mongoTemplate.indexOps("aluno");
        ops.createIndex(new Index()
                .named("uq_aluno_matricula_nao_deletado")
                .on("matricula", Sort.Direction.ASC)
                .unique()
                .partial(PartialIndexFilter.of(Criteria.where("deleted").is(false))));
        ops.createIndex(new Index()
                .named("uq_aluno_cpf_nao_deletado")
                .on("cpf", Sort.Direction.ASC)
                .unique()
                .partial(PartialIndexFilter.of(new Document("deleted", false).append("cpf", new Document("$type", "string")))));
        ops.createIndex(new Index().named("idx_aluno_ativo").on("ativo", Sort.Direction.ASC));
        ops.createIndex(new Index().named("idx_aluno_cpf").on("cpf", Sort.Direction.ASC));
        ops.createIndex(new Index().named("idx_aluno_nome_normalizado").on("nome_normalizado", Sort.Direction.ASC));
        ops.createIndex(new Index().named("idx_aluno_matricula_normalizada").on("matricula_normalizada", Sort.Direction.ASC));
        ops.createIndex(new Index().named("idx_aluno_tags_nomes_normalizados").on("tags_nomes_normalizados", Sort.Direction.ASC));
    }

    private void garantirIndicesVinculo() {
        var ops = mongoTemplate.indexOps("vinculo_estudante_profissional");
        ops.createIndex(new Index()
                .named("uq_vinculo_usuario_aluno_nao_deletado")
                .on("usuario_id", Sort.Direction.ASC)
                .on("aluno_id", Sort.Direction.ASC)
                .unique()
                .partial(PartialIndexFilter.of(Criteria.where("deleted").is(false))));
        ops.createIndex(new Index().named("idx_vinculo_usuario_id").on("usuario_id", Sort.Direction.ASC));
        ops.createIndex(new Index().named("idx_vinculo_aluno_id").on("aluno_id", Sort.Direction.ASC));
        ops.createIndex(new Index().named("idx_vinculo_cargo_id").on("cargo_id", Sort.Direction.ASC));
    }

    private void garantirIndicesAcompanhamento() {
        var ops = mongoTemplate.indexOps("acompanhamento");
        ops.createIndex(new Index()
                .named("uq_acompanhamento_aluno_nao_deletado")
                .on("aluno_id", Sort.Direction.ASC)
                .unique()
                .partial(PartialIndexFilter.of(Criteria.where("deleted").is(false))));
    }

    private void garantirIndicesEstudoDeCaso() {
        var ops = mongoTemplate.indexOps("estudo_de_caso");
        ops.createIndex(new Index()
                .named("uq_estudo_caso_aluno_versao")
                .on("aluno_id", Sort.Direction.ASC)
                .on("versao", Sort.Direction.ASC)
                .unique()
                .partial(PartialIndexFilter.of(Criteria.where("deleted").is(false))));
        ops.createIndex(new Index()
                .named("idx_estudo_caso_ativo")
                .on("aluno_id", Sort.Direction.ASC)
                .unique()
                .partial(PartialIndexFilter.of(Criteria.where("status").is("ATIVO").and("deleted").is(false))));
        ops.createIndex(new Index()
                .named("idx_estudo_caso_rascunho_unico")
                .on("aluno_id", Sort.Direction.ASC)
                .unique()
                .partial(PartialIndexFilter.of(Criteria.where("status").is("RASCUNHO").and("deleted").is(false))));
        ops.createIndex(new Index().named("idx_estudo_de_caso_aluno_id").on("aluno_id", Sort.Direction.ASC));
        ops.createIndex(new Index().named("idx_estudo_de_caso_origem_id").on("estudo_origem_id", Sort.Direction.ASC));
    }

    private void garantirIndicesPlanejamento() {
        mongoTemplate.indexOps("plano_acao").createIndex(
                new Index().named("idx_plano_acao_acompanhamento_id").on("acompanhamento_id", Sort.Direction.ASC));
        mongoTemplate.indexOps("plano_acao").createIndex(
                new Index().named("idx_plano_acao_aluno_id").on("aluno_id", Sort.Direction.ASC));

        mongoTemplate.indexOps("pei").createIndex(
                new Index().named("idx_pei_acompanhamento_id").on("acompanhamento_id", Sort.Direction.ASC));
        mongoTemplate.indexOps("pei").createIndex(
                new Index().named("idx_pei_aluno_id").on("aluno_id", Sort.Direction.ASC));

        mongoTemplate.indexOps("pea").createIndex(
                new Index().named("idx_pea_acompanhamento_id").on("acompanhamento_id", Sort.Direction.ASC));
        mongoTemplate.indexOps("pea").createIndex(
                new Index().named("idx_pea_aluno_id").on("aluno_id", Sort.Direction.ASC));
        mongoTemplate.indexOps("pea").createIndex(
                new Index().named("idx_pea_pei_id").on("pei_id", Sort.Direction.ASC));
    }

    private void garantirIndicesAtendimentoERai() {
        mongoTemplate.indexOps("atendimento").createIndex(
                new Index().named("idx_atendimento_aluno_criado_em")
                        .on("aluno_id", Sort.Direction.ASC)
                        .on("criado_em", Sort.Direction.DESC));

        var raiOps = mongoTemplate.indexOps("rai");
        raiOps.createIndex(new Index().named("idx_rai_aluno_criado_em")
                .on("aluno_id", Sort.Direction.ASC)
                .on("criado_em", Sort.Direction.DESC));
        raiOps.createIndex(new Index().named("idx_rai_pei_id").on("pei_id", Sort.Direction.ASC));
        raiOps.createIndex(new Index().named("idx_rai_acompanhamento_id").on("acompanhamento_id", Sort.Direction.ASC));
    }

    private void garantirIndicesAtaReuniao() {
        var ops = mongoTemplate.indexOps("ata_reuniao");
        ops.createIndex(new Index().named("idx_ata_reuniao_aluno_criado_em")
                .on("aluno_id", Sort.Direction.ASC)
                .on("criado_em", Sort.Direction.DESC));
        ops.createIndex(new Index().named("idx_ata_compromisso_lembrete_pendente")
                .on("status", Sort.Direction.ASC)
                .on("deleted", Sort.Direction.ASC)
                .on("compromissos.status", Sort.Direction.ASC)
                .on("compromissos.prazo", Sort.Direction.ASC));
    }

    private void garantirIndicesAnexoEIndicacao() {
        var anexoOps = mongoTemplate.indexOps("anexo_estudante");
        anexoOps.createIndex(new Index().named("idx_anexo_estudante_aluno_id").on("aluno_id", Sort.Direction.ASC));
        anexoOps.createIndex(new Index().named("idx_anexo_estudante_classificacao").on("classificacao", Sort.Direction.ASC));

        var indOps = mongoTemplate.indexOps("indicacao");
        indOps.createIndex(new Index().named("idx_indicacao_aluno_criado_em")
                .on("aluno_id", Sort.Direction.ASC)
                .on("criado_em", Sort.Direction.DESC));
        indOps.createIndex(new Index().named("idx_indicacao_status_criado_em")
                .on("status", Sort.Direction.ASC)
                .on("criado_em", Sort.Direction.DESC));
        indOps.createIndex(new Index().named("idx_indicacao_solicitante_id").on("solicitante_id", Sort.Direction.ASC));
        indOps.createIndex(new Index().named("idx_indicacao_estudo_de_caso_id").on("estudo_de_caso_id", Sort.Direction.ASC));
    }

    private void garantirIndicesNotificacaoEAlerta() {
        var notifOps = mongoTemplate.indexOps("notificacao");
        notifOps.createIndex(new Index().named("idx_notificacao_perfil_lida_criado_em")
                .on("perfil_destinatario", Sort.Direction.ASC)
                .on("lida", Sort.Direction.ASC)
                .on("criado_em", Sort.Direction.DESC));
        notifOps.createIndex(new Index().named("idx_notificacao_usuario_lida_criado_em")
                .on("usuario_destinatario_id", Sort.Direction.ASC)
                .on("lida", Sort.Direction.ASC)
                .on("criado_em", Sort.Direction.DESC));
        notifOps.createIndex(new Index().named("idx_notificacao_aluno_id")
                .on("aluno_id", Sort.Direction.ASC)
                .on("criado_em", Sort.Direction.DESC));

        var alertaOps = mongoTemplate.indexOps("alerta_pedagogico");
        alertaOps.createIndex(new Index()
                .named("uq_alerta_pedagogico_ativo_unico")
                .on("aluno_id", Sort.Direction.ASC)
                .on("tipo_alerta", Sort.Direction.ASC)
                .on("descricao_hash", Sort.Direction.ASC)
                .unique()
                .partial(PartialIndexFilter.of(Criteria.where("tratado").is(false).and("deleted").is(false))));
        alertaOps.createIndex(new Index().named("idx_alerta_pedagogico_tratado_criado_em")
                .on("tratado", Sort.Direction.ASC)
                .on("criado_em", Sort.Direction.DESC));
        alertaOps.createIndex(new Index().named("idx_alerta_pedagogico_aluno_id").on("aluno_id", Sort.Direction.ASC));
        alertaOps.createIndex(new Index().named("idx_alerta_pedagogico_severidade").on("severidade", Sort.Direction.ASC));
    }

    private void garantirIndicesAuditLog() {
        var ops = mongoTemplate.indexOps("audit_log");
        ops.createIndex(new Index().named("idx_audit_log_timestamp").on("timestamp", Sort.Direction.DESC));
        ops.createIndex(new Index().named("idx_audit_log_usuario_id").on("usuario_id", Sort.Direction.ASC));
        ops.createIndex(new Index().named("idx_audit_log_entidade").on("entidade", Sort.Direction.ASC));
        ops.createIndex(new Index().named("idx_audit_log_aluno_id")
                .on("aluno_id", Sort.Direction.ASC)
                .on("timestamp", Sort.Direction.DESC));
        ops.createIndex(new Index().named("idx_audit_log_entidade_id")
                .on("entidade_id", Sort.Direction.ASC)
                .on("timestamp", Sort.Direction.DESC));
    }
}
