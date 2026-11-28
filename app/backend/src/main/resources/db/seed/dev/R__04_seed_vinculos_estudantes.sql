-- =============================================================================
-- SEED 04 (DEV): VÍNCULOS INICIAIS DE ESTUDANTES A PROFISSIONAIS - SIGI / CLAI
-- =============================================================================
-- Executado automaticamente pelo Flyway apenas no perfil "dev".
-- Vincula o Professor Titular e o Aluno Apoiador Teste ao primeiro estudante de teste,
-- mantendo o segundo estudante sem vínculo para validação do isolamento de acesso.
-- Script idempotente (ON CONFLICT DO NOTHING).
-- =============================================================================

INSERT INTO sigi.vinculo_estudante_profissional (
    id, usuario_id, aluno_id, cargo_id, observacao, deleted, criado_em, atualizado_em, criado_por, atualizado_por
) VALUES
    (
        '44444444-4444-4444-4444-444444444401',
        'eeeeeeee-eeee-eeee-eeee-eeeeeeeeeeee',
        '11111111-1111-1111-1111-111111111111',
        '11111111-1111-1111-1111-111111111104',
        'Professor responsável pelo acompanhamento pedagógico em sala.',
        FALSE,
        CURRENT_TIMESTAMP,
        CURRENT_TIMESTAMP,
        'cccccccc-cccc-cccc-cccc-cccccccccccc',
        'cccccccc-cccc-cccc-cccc-cccccccccccc'
    ),
    (
        '44444444-4444-4444-4444-444444444402',
        'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb',
        '11111111-1111-1111-1111-111111111111',
        '11111111-1111-1111-1111-111111111105',
        'Aluno apoiador vinculado para mediação nas atividades acadêmicas.',
        FALSE,
        CURRENT_TIMESTAMP,
        CURRENT_TIMESTAMP,
        'cccccccc-cccc-cccc-cccc-cccccccccccc',
        'cccccccc-cccc-cccc-cccc-cccccccccccc'
    )
ON CONFLICT DO NOTHING;
