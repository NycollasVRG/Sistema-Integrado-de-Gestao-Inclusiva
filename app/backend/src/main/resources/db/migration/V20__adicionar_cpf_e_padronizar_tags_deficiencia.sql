-- =============================================================================
-- V20: ADICIONA COLUNA CPF EM USUARIO E ALUNO + PADRONIZA CATALOGO DE TAGS
-- =============================================================================

-- 1. Coluna CPF (somente 11 digitos, nullable para compatibilidade com registros legados)
ALTER TABLE sigi.usuario
    ADD COLUMN IF NOT EXISTS cpf VARCHAR(11);

ALTER TABLE sigi.aluno
    ADD COLUMN IF NOT EXISTS cpf VARCHAR(11);

COMMENT ON COLUMN sigi.usuario.cpf IS 'CPF do usuario armazenado apenas com 11 digitos numericos (sem pontuacao)';
COMMENT ON COLUMN sigi.aluno.cpf IS 'CPF do aluno armazenado apenas com 11 digitos numericos (sem pontuacao)';

-- 2. Indices de busca e unicidade parcial (somente registros ativos/nao deletados com CPF preenchido)
CREATE INDEX IF NOT EXISTS idx_usuario_cpf
    ON sigi.usuario (cpf);

CREATE UNIQUE INDEX IF NOT EXISTS uq_usuario_cpf_nao_deletado
    ON sigi.usuario (cpf)
    WHERE deleted = FALSE AND cpf IS NOT NULL;

CREATE INDEX IF NOT EXISTS idx_aluno_cpf
    ON sigi.aluno (cpf);

CREATE UNIQUE INDEX IF NOT EXISTS uq_aluno_cpf_nao_deletado
    ON sigi.aluno (cpf)
    WHERE deleted = FALSE AND cpf IS NOT NULL;

-- 3. Padronizacao do catalogo oficial de tags de deficiencia (removendo dificuldades antigas)
UPDATE sigi.indicador_reutilizavel
SET deleted = TRUE,
    atualizado_em = CURRENT_TIMESTAMP
WHERE deleted = FALSE
  AND LOWER(nome) IN ('dificuldade de leitura', 'tdah', 'discalculia')
  AND id NOT IN (
      'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa'::uuid,
      'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb'::uuid,
      'cccccccc-cccc-cccc-cccc-cccccccccccc'::uuid,
      'dddddddd-dddd-dddd-dddd-dddddddddddd'::uuid,
      'eeeeeeee-eeee-eeee-eeee-eeeeeeeeeeee'::uuid
  );

INSERT INTO sigi.indicador_reutilizavel (id, nome, descricao, deleted, criado_em, atualizado_em)
VALUES
    ('aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 'Deficiência Visual', 'Cegueira ou baixa visão que demanda recursos de acessibilidade visual e tecnologia assistiva.', FALSE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb', 'Deficiência Auditiva', 'Perda bilateral, parcial ou total da audição, podendo demandar Libras ou recursos visuais.', FALSE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('cccccccc-cccc-cccc-cccc-cccccccccccc', 'Deficiência Física', 'Alteração completa ou parcial de um ou mais segmentos do corpo humano, acarretando comprometimento motor.', FALSE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('dddddddd-dddd-dddd-dddd-dddddddddddd', 'Deficiência Intelectual', 'Funcionamento intelectual significativamente inferior à média, com limitações adaptativas.', FALSE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('eeeeeeee-eeee-eeee-eeee-eeeeeeeeeeee', 'Transtorno do Espectro Autista (TEA)', 'Condição do neurodesenvolvimento caracterizada por desafios na comunicação social e comportamentos repetitivos.', FALSE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
ON CONFLICT (id) DO UPDATE SET
    nome = EXCLUDED.nome,
    descricao = EXCLUDED.descricao,
    deleted = FALSE,
    atualizado_em = CURRENT_TIMESTAMP;
