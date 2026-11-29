-- =============================================================================
-- SIGI / CLAI - Sistema Integrado de Gestão Inclusiva
-- Flyway Migration V17: Hardening de Constraints (@SoftDelete), Índices de
-- Performance, Imutabilidade Física de Auditoria e Permissões de Anexos do PEI
-- Banco de Dados: PostgreSQL 14+ (Schema: sigi)
-- =============================================================================

-- 1. Extensão pg_trgm para suportar buscas textuais incrementais (ILIKE / LIKE '%termo%')
CREATE EXTENSION IF NOT EXISTS pg_trgm;

-- 2. Substituição de constraints UNIQUE globais por índices parciais compatíveis com @SoftDelete
ALTER TABLE sigi.usuario
    DROP CONSTRAINT IF EXISTS usuario_email_key;

CREATE UNIQUE INDEX IF NOT EXISTS uq_usuario_email_nao_deletado
    ON sigi.usuario (LOWER(email))
    WHERE deleted = FALSE;

ALTER TABLE sigi.aluno
    DROP CONSTRAINT IF EXISTS aluno_matricula_key;

CREATE UNIQUE INDEX IF NOT EXISTS uq_aluno_matricula_nao_deletado
    ON sigi.aluno (matricula)
    WHERE deleted = FALSE;

ALTER TABLE sigi.indicador_reutilizavel
    DROP CONSTRAINT IF EXISTS indicador_reutilizavel_nome_key;

CREATE UNIQUE INDEX IF NOT EXISTS uq_indicador_nome_nao_deletado
    ON sigi.indicador_reutilizavel (LOWER(nome))
    WHERE deleted = FALSE;

-- 3. Unicidade de Acompanhamento por estudante ativo, versionamento de Estudo de Caso e deduplicação de Alertas
CREATE UNIQUE INDEX IF NOT EXISTS uq_acompanhamento_aluno_nao_deletado
    ON sigi.acompanhamento (aluno_id)
    WHERE deleted = FALSE;

CREATE UNIQUE INDEX IF NOT EXISTS uq_estudo_caso_aluno_versao
    ON sigi.estudo_de_caso (aluno_id, versao)
    WHERE deleted = FALSE;

CREATE UNIQUE INDEX IF NOT EXISTS uq_alerta_pedagogico_ativo_unico
    ON sigi.alerta_pedagogico (aluno_id, tipo_alerta, md5(descricao))
    WHERE tratado = FALSE AND deleted = FALSE;

-- 4. Liberação dinâmica pelo Coordenador para visualização de anexos do PEI (ex.: PROFESSOR)
CREATE TABLE IF NOT EXISTS sigi.pei_anexo_role_permitida (
    pei_id UUID NOT NULL REFERENCES sigi.pei(id) ON DELETE CASCADE,
    role VARCHAR(50) NOT NULL,
    PRIMARY KEY (pei_id, role)
);

CREATE INDEX IF NOT EXISTS idx_pei_anexo_role_permitida_pei_id
    ON sigi.pei_anexo_role_permitida (pei_id);

COMMENT ON TABLE sigi.pei_anexo_role_permitida IS
    'Cargos (Role) expressamente liberados pela Coordenação da CLAI para visualizar os anexos vinculados ao PEI.';

-- 5. Vínculo explícito de aluno_id em Notificação e AuditLog + Índices de Performance
ALTER TABLE sigi.notificacao
    ADD COLUMN IF NOT EXISTS aluno_id UUID REFERENCES sigi.aluno(id);

CREATE INDEX IF NOT EXISTS idx_notificacao_aluno_id
    ON sigi.notificacao (aluno_id, criado_em DESC);

ALTER TABLE sigi.audit_log
    ADD COLUMN IF NOT EXISTS aluno_id UUID;

CREATE INDEX IF NOT EXISTS idx_audit_log_aluno_id
    ON sigi.audit_log (aluno_id, timestamp DESC);

CREATE INDEX IF NOT EXISTS idx_audit_log_entidade_id
    ON sigi.audit_log (entidade_id, timestamp DESC);

-- Índices ausentes em chaves estrangeiras de RAI e busca trigram em Aluno
CREATE INDEX IF NOT EXISTS idx_rai_pei_id
    ON sigi.rai (pei_id);

CREATE INDEX IF NOT EXISTS idx_rai_acompanhamento_id
    ON sigi.rai (acompanhamento_id);

CREATE INDEX IF NOT EXISTS idx_aluno_nome_trgm
    ON sigi.aluno USING gin (LOWER(nome) gin_trgm_ops);

CREATE INDEX IF NOT EXISTS idx_aluno_matricula_trgm
    ON sigi.aluno USING gin (LOWER(matricula) gin_trgm_ops);

-- 6. Imutabilidade estrita no banco para sigi.audit_log (TA6.3 - Defesa em profundidade)
CREATE OR REPLACE FUNCTION sigi.fn_impedir_mutacao_audit_log()
RETURNS TRIGGER AS $$
BEGIN
    RAISE EXCEPTION 'Registros da tabela sigi.audit_log sao estritamente imutaveis e nao permitem % (TA6.3).', TG_OP;
END;
$$ LANGUAGE plpgsql;

DROP TRIGGER IF EXISTS trg_audit_log_imutavel ON sigi.audit_log;

CREATE TRIGGER trg_audit_log_imutavel
    BEFORE UPDATE OR DELETE ON sigi.audit_log
    FOR EACH ROW
    EXECUTE FUNCTION sigi.fn_impedir_mutacao_audit_log();
