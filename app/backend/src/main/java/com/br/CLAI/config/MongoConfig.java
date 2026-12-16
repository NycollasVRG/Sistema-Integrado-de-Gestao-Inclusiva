package com.br.CLAI.config;

import com.br.CLAI.domain.AlertaPedagogico;
import com.br.CLAI.domain.Aluno;
import com.br.CLAI.domain.AtaAssinatura;
import com.br.CLAI.domain.AtaCompromisso;
import com.br.CLAI.domain.AtaReuniao;
import com.br.CLAI.domain.AtaTermoAditivo;
import com.br.CLAI.domain.AuditLog;
import com.br.CLAI.domain.BaseEntity;
import com.br.CLAI.domain.Cargo;
import com.br.CLAI.domain.IndicadorReutilizavel;
import com.br.CLAI.domain.Pea;
import com.br.CLAI.domain.Pei;
import com.br.CLAI.domain.PlanoAcao;
import com.br.CLAI.domain.Rai;
import com.br.CLAI.domain.RaiHabilidade;
import com.br.CLAI.domain.Usuario;
import com.br.CLAI.util.BuscaTextualUtils;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.mongodb.MongoDatabaseFactory;
import org.springframework.data.mongodb.MongoTransactionManager;
import org.springframework.data.mongodb.core.MongoOperations;
import org.springframework.data.mongodb.core.mapping.event.AbstractMongoEventListener;
import org.springframework.data.mongodb.core.mapping.event.AfterConvertCallback;
import org.springframework.data.mongodb.core.mapping.event.BeforeConvertCallback;
import org.springframework.data.mongodb.core.mapping.event.BeforeDeleteEvent;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

/**
 * Configuração central de persistência MongoDB:
 * <ul>
 *     <li>{@link MongoTransactionManager} para transações ACID em Replica Set;</li>
 *     <li>Geração automática de {@link UUID} e campos normalizados de busca acento-insensível;</li>
 *     <li>Imutabilidade estrita (append-only) para {@link AuditLog} (TA6.3).</li>
 * </ul>
 */
@Configuration
public class MongoConfig {

    @Bean
    public MongoTransactionManager transactionManager(MongoDatabaseFactory dbFactory) {
        return new MongoTransactionManager(dbFactory);
    }

    @Bean
    public BeforeConvertCallback<BaseEntity> baseEntityBeforeConvertCallback() {
        return (entity, collection) -> {
            LocalDateTime agora = LocalDateTime.now();
            if (entity.getId() == null) {
                entity.setId(UUID.randomUUID());
            }
            if (entity.getCriadoEm() == null) {
                entity.setCriadoEm(agora);
            }
            if (entity.getAtualizadoEm() == null) {
                entity.setAtualizadoEm(agora);
            }

            if (entity instanceof Usuario usuario) {
                usuario.sincronizarCamposNormalizados();
            } else if (entity instanceof Cargo cargo) {
                cargo.sincronizarCamposNormalizados();
            } else if (entity instanceof IndicadorReutilizavel indicador) {
                indicador.sincronizarCamposNormalizados();
            } else if (entity instanceof Aluno aluno) {
                aluno.sincronizarCamposNormalizados();
            } else if (entity instanceof AlertaPedagogico alerta) {
                alerta.sincronizarCamposNormalizados();
            } else if (entity instanceof Pei pei) {
                pei.sincronizarAlunoId();
            } else if (entity instanceof Pea pea) {
                pea.sincronizarAlunoId();
            } else if (entity instanceof PlanoAcao plano) {
                plano.sincronizarAlunoId();
            } else if (entity instanceof Rai rai) {
                prepararSubdocumentosRai(rai, agora);
            } else if (entity instanceof AtaReuniao ata) {
                prepararSubdocumentosAta(ata, agora);
            }
            return entity;
        };
    }

    @Bean
    public AfterConvertCallback<BaseEntity> baseEntityAfterConvertCallback() {
        return (entity, document, collection) -> {
            if (entity instanceof AtaReuniao ata) {
                ata.hidratarReferenciasInternas();
            } else if (entity instanceof Rai rai) {
                rai.hidratarReferenciasInternas();
            }
            return entity;
        };
    }

    @Bean
    public BeforeConvertCallback<AuditLog> auditLogBeforeConvertCallback(ObjectProvider<MongoOperations> mongoOpsProvider) {
        return (auditLog, collection) -> {
            if (auditLog.getId() != null) {
                MongoOperations mongoOps = mongoOpsProvider.getIfAvailable();
                if (mongoOps != null && mongoOps.exists(
                        Query.query(Criteria.where("_id").is(auditLog.getId())),
                        AuditLog.class,
                        collection
                )) {
                    auditLog.impedirAtualizacao();
                }
            } else {
                auditLog.setId(UUID.randomUUID());
            }
            return auditLog;
        };
    }

    @Bean
    public AbstractMongoEventListener<AuditLog> auditLogDeletePreventionListener() {
        return new AbstractMongoEventListener<>() {
            @Override
            public void onBeforeDelete(BeforeDeleteEvent<AuditLog> event) {
                throw new UnsupportedOperationException(
                        "Registros da coleção audit_log são estritamente imutáveis e não permitem deleção (TA6.3)."
                );
            }
        };
    }

    private void prepararSubdocumentosRai(Rai rai, LocalDateTime agora) {
        List<RaiHabilidade> habilidades = rai.getHabilidadesDesenvolvidas();
        if (habilidades == null) {
            return;
        }
        for (RaiHabilidade h : habilidades) {
            if (h == null) {
                continue;
            }
            if (h.getId() == null) {
                h.setId(UUID.randomUUID());
            }
            if (h.getCriadoEm() == null) {
                h.setCriadoEm(agora);
            }
            if (h.getAtualizadoEm() == null) {
                h.setAtualizadoEm(agora);
            }
        }
    }

    private void prepararSubdocumentosAta(AtaReuniao ata, LocalDateTime agora) {
        if (ata.getAssinaturas() != null) {
            for (AtaAssinatura a : ata.getAssinaturas()) {
                if (a != null) {
                    if (a.getId() == null) a.setId(UUID.randomUUID());
                    if (a.getCriadoEm() == null) a.setCriadoEm(agora);
                    if (a.getAtualizadoEm() == null) a.setAtualizadoEm(agora);
                }
            }
        }
        if (ata.getCompromissos() != null) {
            for (AtaCompromisso c : ata.getCompromissos()) {
                if (c != null) {
                    if (c.getId() == null) c.setId(UUID.randomUUID());
                    if (c.getCriadoEm() == null) c.setCriadoEm(agora);
                    if (c.getAtualizadoEm() == null) c.setAtualizadoEm(agora);
                }
            }
        }
        if (ata.getTermosAditivos() != null) {
            for (AtaTermoAditivo t : ata.getTermosAditivos()) {
                if (t != null) {
                    if (t.getId() == null) t.setId(UUID.randomUUID());
                    if (t.getCriadoEm() == null) t.setCriadoEm(agora);
                    if (t.getAtualizadoEm() == null) t.setAtualizadoEm(agora);
                }
            }
        }
    }
}
