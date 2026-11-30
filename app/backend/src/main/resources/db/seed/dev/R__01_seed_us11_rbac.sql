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
    id, nome, email, senha, role, nivel_restricao, autorizacao_saude, acesso_ativo, token_version, sistema, deleted, criado_em, atualizado_em
) VALUES
    (
        'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa',
        'Administrador do Sistema',
        'admin@sigi.ifpb.edu.br',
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
        'aluno.apoiador@sigi.ifpb.edu.br',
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
        'coordenador@sigi.ifpb.edu.br',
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
        'psicopedagogo@sigi.ifpb.edu.br',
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
        'professor@sigi.ifpb.edu.br',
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

-- Bancos já semeados antes da V18 permanecem idempotentes: marca os usuários base
-- como estruturais mesmo quando o INSERT anterior foi ignorado pelo ON CONFLICT.
UPDATE sigi.usuario
SET sistema = TRUE
WHERE deleted = FALSE
  AND LOWER(email) IN (
      'admin@sigi.ifpb.edu.br',
      'aluno.apoiador@sigi.ifpb.edu.br',
      'coordenador@sigi.ifpb.edu.br',
      'psicopedagogo@sigi.ifpb.edu.br',
      'professor@sigi.ifpb.edu.br'
  );
