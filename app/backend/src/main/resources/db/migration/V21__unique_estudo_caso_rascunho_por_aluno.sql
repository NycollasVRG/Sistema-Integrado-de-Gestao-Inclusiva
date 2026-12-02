-- =============================================================================
-- SIGI / CLAI - Sistema Integrado de Gestão Inclusiva
-- Flyway Migration V21: Unicidade de Estudo de Caso em RASCUNHO por estudante
-- Banco de Dados: PostgreSQL 14+ (Schema: sigi)
-- =============================================================================

-- 1. Saneamento idempotente de eventuais rascunhos duplicados em ambientes pré-existentes:
--    mantém apenas o rascunho mais recente (maior versão / última atualização) por aluno
--    e realiza exclusão lógica (deleted = TRUE) nos excedentes, desvinculando FKs antes.
WITH rascunhos_ordenados AS (
    SELECT
        id,
        ROW_NUMBER() OVER (
            PARTITION BY aluno_id
            ORDER BY versao DESC, atualizado_em DESC NULLS LAST, criado_em DESC NULLS LAST, id DESC
        ) AS ordem
    FROM sigi.estudo_de_caso
    WHERE status = 'RASCUNHO'
      AND deleted = FALSE
),
rascunhos_excedentes AS (
    SELECT id FROM rascunhos_ordenados WHERE ordem > 1
)
UPDATE sigi.indicacao
SET estudo_de_caso_id = NULL
WHERE estudo_de_caso_id IN (SELECT id FROM rascunhos_excedentes);

WITH rascunhos_ordenados AS (
    SELECT
        id,
        ROW_NUMBER() OVER (
            PARTITION BY aluno_id
            ORDER BY versao DESC, atualizado_em DESC NULLS LAST, criado_em DESC NULLS LAST, id DESC
        ) AS ordem
    FROM sigi.estudo_de_caso
    WHERE status = 'RASCUNHO'
      AND deleted = FALSE
),
rascunhos_excedentes AS (
    SELECT id FROM rascunhos_ordenados WHERE ordem > 1
)
UPDATE sigi.estudo_de_caso
SET estudo_origem_id = NULL
WHERE estudo_origem_id IN (SELECT id FROM rascunhos_excedentes);

WITH rascunhos_ordenados AS (
    SELECT
        id,
        ROW_NUMBER() OVER (
            PARTITION BY aluno_id
            ORDER BY versao DESC, atualizado_em DESC NULLS LAST, criado_em DESC NULLS LAST, id DESC
        ) AS ordem
    FROM sigi.estudo_de_caso
    WHERE status = 'RASCUNHO'
      AND deleted = FALSE
),
rascunhos_excedentes AS (
    SELECT id FROM rascunhos_ordenados WHERE ordem > 1
)
UPDATE sigi.estudo_de_caso
SET deleted = TRUE,
    atualizado_em = CURRENT_TIMESTAMP
WHERE id IN (SELECT id FROM rascunhos_excedentes);

-- 2. Garante no banco de dados no máximo 1 Estudo de Caso em RASCUNHO aberto por estudante
CREATE UNIQUE INDEX IF NOT EXISTS idx_estudo_caso_rascunho_unico
    ON sigi.estudo_de_caso (aluno_id)
    WHERE status = 'RASCUNHO' AND deleted = FALSE;
