-- =============================================================================
-- MIGRAÇÃO V18: USUÁRIOS ESTRUTURAIS DO SISTEMA - SIGI / CLAI
-- =============================================================================
-- Espelha a proteção aplicada aos cargos estruturais (V15): usuários base não
-- podem ser desativados, excluídos ou ter seu e-mail identificador alterado.
-- =============================================================================

ALTER TABLE sigi.usuario
    ADD COLUMN IF NOT EXISTS sistema BOOLEAN NOT NULL DEFAULT FALSE;

COMMENT ON COLUMN sigi.usuario.sistema IS
    'Indica usuário estrutural do sistema (não pode ser desativado, excluído ou ter o e-mail alterado).';
