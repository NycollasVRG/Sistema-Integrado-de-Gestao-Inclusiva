package com.br.CLAI.persistence;

import com.br.CLAI.config.MongoIndexInitializer;
import com.br.CLAI.config.MongoIntegrationTest;
import com.br.CLAI.domain.AuditLog;
import com.br.CLAI.repository.AuditLogRepository;
import com.br.CLAI.repository.CargoRepository;
import com.br.CLAI.repository.IndicadorReutilizavelRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.IndexInfo;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;

import java.time.LocalDateTime;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

@MongoIntegrationTest
@DisplayName("Integração MongoDB 7: coleções, índices parciais únicos, catálogo do sistema e imutabilidade de audit_log")
class MongoSchemaAndIndexesIntegrationTest {

    @Autowired
    private MongoTemplate mongoTemplate;

    @Autowired
    private CargoRepository cargoRepository;

    @Autowired
    private IndicadorReutilizavelRepository indicadorRepository;

    @Autowired
    private AuditLogRepository auditLogRepository;

    @Test
    @DisplayName("Todas as 18 coleções de domínio e os índices únicos parciais devem existir no MongoDB")
    void deveCriarTodasColecoesEIndicesParciaisUnicos() {
        for (String colecao : MongoIndexInitializer.COLECOES_DOMINIO) {
            assertTrue(mongoTemplate.collectionExists(colecao),
                    "Coleção esperada não existe no MongoDB: " + colecao);
        }

        assertIndiceUnico("usuario", "uq_usuario_username_nao_deletado");
        assertIndiceUnico("usuario", "uq_usuario_cpf_nao_deletado");
        assertIndiceUnico("cargo", "uq_cargo_codigo_nao_deletado");
        assertIndiceUnico("aluno", "uq_aluno_matricula_nao_deletado");
        assertIndiceUnico("aluno", "uq_aluno_cpf_nao_deletado");
        assertIndiceUnico("indicador_reutilizavel", "uq_indicador_nome_nao_deletado");
        assertIndiceUnico("acompanhamento", "uq_acompanhamento_aluno_nao_deletado");
        assertIndiceUnico("estudo_de_caso", "uq_estudo_caso_aluno_versao");
        assertIndiceUnico("estudo_de_caso", "idx_estudo_caso_ativo");
        assertIndiceUnico("estudo_de_caso", "idx_estudo_caso_rascunho_unico");
        assertIndiceUnico("vinculo_estudante_profissional", "uq_vinculo_usuario_aluno_nao_deletado");
        assertIndiceUnico("alerta_pedagogico", "uq_alerta_pedagogico_ativo_unico");
    }

    @Test
    @DisplayName("Catálogo estrutural do sistema (5 cargos RBAC e 5 tags oficiais) deve ser provisionado automaticamente")
    void deveProvisionarCatalogoEstruturalDoSistema() {
        assertTrue(cargoRepository.existsByCodigoIgnoreCase("ADMIN"));
        assertTrue(cargoRepository.existsByCodigoIgnoreCase("COORDENADOR"));
        assertTrue(cargoRepository.existsByCodigoIgnoreCase("CLAI_PSICOPEDAGOGO"));
        assertTrue(cargoRepository.existsByCodigoIgnoreCase("PROFESSOR"));
        assertTrue(cargoRepository.existsByCodigoIgnoreCase("ALUNO_APOIADOR"));
        assertTrue(indicadorRepository.count() >= 5);
    }

    @Test
    @DisplayName("TA6.3: audit_log deve bloquear atualização e exclusão física via listeners MongoDB")
    void deveBloquearMutacaoEExclusaoEmAuditLog() {
        AuditLog salvo = auditLogRepository.save(new AuditLog(
                UUID.randomUUID(),
                "TESTE_IMUTABILIDADE",
                "ALUNO",
                UUID.randomUUID(),
                "/api/alunos",
                "POST",
                "teste=ok",
                LocalDateTime.now()
        ));
        assertNotNull(salvo.getId());

        assertThrows(UnsupportedOperationException.class, () -> auditLogRepository.save(salvo));
        assertThrows(UnsupportedOperationException.class, () ->
                mongoTemplate.remove(Query.query(Criteria.where("_id").is(salvo.getId())), AuditLog.class)
        );
    }

    private void assertIndiceUnico(String colecao, String nomeIndice) {
        Set<String> nomesUnicos = mongoTemplate.indexOps(colecao).getIndexInfo().stream()
                .filter(IndexInfo::isUnique)
                .map(IndexInfo::getName)
                .collect(Collectors.toSet());
        assertTrue(nomesUnicos.contains(nomeIndice),
                "Índice único '" + nomeIndice + "' não encontrado na coleção '" + colecao + "'. Encontrados: " + nomesUnicos);
    }
}
