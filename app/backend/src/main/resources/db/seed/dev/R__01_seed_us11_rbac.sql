-- =============================================================================
-- SEED 01 (DEV): AUTENTICAÇÃO JWT, PERFIS RBAC E MATRIZ GRANULAR - SIGI / CLAI (US 11)
-- =============================================================================
-- Este script é executado automaticamente pelo Flyway apenas no perfil "dev".
-- Insere os usuários base de teste com credenciais e UUIDs fixos para validação
-- das Tasks #50, #51 e #52 (Autenticação JWT, Perfis RBAC, Revogação de Sessão
-- TA11.4, Criptografia AES-256 TA11.1/TA11.2 e Matriz TA11.3).
--
-- Senha padrão para todos os usuários abaixo: "senha123"
-- Hash BCrypt: $2a$10$P.HQ81At.XE1IE7ekR9tDOqLhit.7kAiWoqOgFRI2J2t0K6QksLeC
-- Script idempotente (ON CONFLICT DO NOTHING).
-- =============================================================================

INSERT INTO sigi.usuario (
    id, nome, username, cpf, senha, role, nivel_restricao, autorizacao_saude, acesso_ativo, token_version, sistema, deleted, criado_em, atualizado_em
) VALUES
    (
        'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa',
        'Administrador do Sistema',
        'administrador.do.sistema.admin',
        '52998224725',
        '$2a$10$P.HQ81At.XE1IE7ekR9tDOqLhit.7kAiWoqOgFRI2J2t0K6QksLeC',
        'ADMIN',
        'SUPER_RESTRICAO',
        TRUE,
        TRUE,
        1,
        TRUE,
        FALSE,
        CURRENT_TIMESTAMP,
        CURRENT_TIMESTAMP
    ),
    (
        'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb',
        'Aluno Apoiador Teste',
        'aluno.apoiador.teste.aluno_apoiador',
        '11144477735',
        '$2a$10$P.HQ81At.XE1IE7ekR9tDOqLhit.7kAiWoqOgFRI2J2t0K6QksLeC',
        'ALUNO_APOIADOR',
        'ACESSO_FUNCIONAL',
        FALSE,
        TRUE,
        1,
        TRUE,
        FALSE,
        CURRENT_TIMESTAMP,
        CURRENT_TIMESTAMP
    ),
    (
        'cccccccc-cccc-cccc-cccc-cccccccccccc',
        'Coordenador Geral CLAI',
        'coordenador.geral.clai.coordenador',
        '22255588846',
        '$2a$10$P.HQ81At.XE1IE7ekR9tDOqLhit.7kAiWoqOgFRI2J2t0K6QksLeC',
        'COORDENADOR',
        'SUPER_RESTRICAO',
        FALSE,
        TRUE,
        1,
        TRUE,
        FALSE,
        CURRENT_TIMESTAMP,
        CURRENT_TIMESTAMP
    ),
    (
        'dddddddd-dddd-dddd-dddd-dddddddddddd',
        'Psicopedagoga Médica Especialista',
        'psicopedagoga.medica.especialista.clai_psicopedagogo',
        '33366699957',
        '$2a$10$P.HQ81At.XE1IE7ekR9tDOqLhit.7kAiWoqOgFRI2J2t0K6QksLeC',
        'CLAI_PSICOPEDAGOGO',
        'RESTRICAO_MODERADA',
        TRUE,
        TRUE,
        1,
        TRUE,
        FALSE,
        CURRENT_TIMESTAMP,
        CURRENT_TIMESTAMP
    ),
    (
        'eeeeeeee-eeee-eeee-eeee-eeeeeeeeeeee',
        'Professor Titular',
        'professor.titular.professor',
        '44477700083',
        '$2a$10$P.HQ81At.XE1IE7ekR9tDOqLhit.7kAiWoqOgFRI2J2t0K6QksLeC',
        'PROFESSOR',
        'ACESSO_FUNCIONAL',
        FALSE,
        TRUE,
        1,
        TRUE,
        FALSE,
        CURRENT_TIMESTAMP,
        CURRENT_TIMESTAMP
    )
ON CONFLICT DO NOTHING;

-- Bancos já semeados antes da V18/V19/V20 permanecem idempotentes: sincroniza username,
-- CPF e marca os usuários base como estruturais pelos UUIDs fixos.
UPDATE sigi.usuario AS u
SET username = v.username,
    cpf = COALESCE(u.cpf, v.cpf),
    sistema = TRUE,
    atualizado_em = CURRENT_TIMESTAMP
FROM (VALUES
    ('aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa'::uuid, 'administrador.do.sistema.admin', '52998224725'),
    ('bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb'::uuid, 'aluno.apoiador.teste.aluno_apoiador', '11144477735'),
    ('cccccccc-cccc-cccc-cccc-cccccccccccc'::uuid, 'coordenador.geral.clai.coordenador', '22255588846'),
    ('dddddddd-dddd-dddd-dddd-dddddddddddd'::uuid, 'psicopedagoga.medica.especialista.clai_psicopedagogo', '33366699957'),
    ('eeeeeeee-eeee-eeee-eeee-eeeeeeeeeeee'::uuid, 'professor.titular.professor', '44477700083')
) AS v(id, username, cpf)
WHERE u.id = v.id
  AND u.deleted = FALSE
  AND (u.username IS DISTINCT FROM v.username OR u.sistema IS DISTINCT FROM TRUE OR u.cpf IS NULL);
