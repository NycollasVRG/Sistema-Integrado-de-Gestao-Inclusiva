-- =============================================================================
-- SIGI / CLAI - Sistema Integrado de Gestão Inclusiva
-- Flyway Migration V16: Vínculo de Estudantes a Professores e Outros Cargos
-- Banco de Dados: PostgreSQL 14+ (Schema: sigi)
-- =============================================================================

CREATE TABLE IF NOT EXISTS sigi.vinculo_estudante_profissional (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    usuario_id UUID NOT NULL REFERENCES sigi.usuario(id),
    aluno_id UUID NOT NULL REFERENCES sigi.aluno(id),
    cargo_id UUID REFERENCES sigi.cargo(id),
    observacao TEXT,
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    criado_em TIMESTAMP WITHOUT TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    atualizado_em TIMESTAMP WITHOUT TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    criado_por UUID,
    atualizado_por UUID
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_vinculo_usuario_aluno_nao_deletado
    ON sigi.vinculo_estudante_profissional (usuario_id, aluno_id)
    WHERE deleted = FALSE;

CREATE INDEX IF NOT EXISTS idx_vinculo_usuario_id
    ON sigi.vinculo_estudante_profissional (usuario_id);

CREATE INDEX IF NOT EXISTS idx_vinculo_aluno_id
    ON sigi.vinculo_estudante_profissional (aluno_id);

CREATE INDEX IF NOT EXISTS idx_vinculo_cargo_id
    ON sigi.vinculo_estudante_profissional (cargo_id);

COMMENT ON TABLE sigi.vinculo_estudante_profissional IS 'Vínculos de responsabilidade entre profissionais (professores e demais cargos) e estudantes específicos, geridos exclusivamente pela Coordenação da CLAI';
COMMENT ON COLUMN sigi.vinculo_estudante_profissional.cargo_id IS 'Referência opcional ao cargo do catálogo sigi.cargo em que o profissional atua junto ao estudante';
