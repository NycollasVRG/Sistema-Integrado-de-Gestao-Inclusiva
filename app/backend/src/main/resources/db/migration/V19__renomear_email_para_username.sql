CREATE EXTENSION IF NOT EXISTS unaccent;

ALTER TABLE sigi.usuario RENAME COLUMN email TO username;

ALTER TABLE sigi.usuario DROP CONSTRAINT IF EXISTS usuario_email_key;

DROP INDEX IF EXISTS sigi.idx_usuario_email;

DROP INDEX IF EXISTS sigi.uq_usuario_email_nao_deletado;

WITH bases AS (
    SELECT u.id,
           COALESCE(
                   NULLIF(
                           btrim(
                                   regexp_replace(
                                           regexp_replace(lower(unaccent(u.nome)), '[^a-z0-9]+', '.', 'g'),
                                           '\.+', '.', 'g'
                                   ),
                                   '.'
                           ),
                           ''
                   ),
                   'usuario'
           ) || '.' || lower(u.role) AS base
    FROM sigi.usuario u
), numerados AS (
    SELECT b.id,
           b.base,
           row_number() OVER (PARTITION BY b.base, u.deleted ORDER BY u.id) AS sequencia
    FROM bases b
    JOIN sigi.usuario u ON u.id = b.id
)
UPDATE sigi.usuario u
SET username = n.base || CASE WHEN n.sequencia > 1 THEN '.' || n.sequencia ELSE '' END
FROM numerados n
WHERE u.id = n.id;

CREATE INDEX IF NOT EXISTS idx_usuario_username
    ON sigi.usuario (username);

CREATE UNIQUE INDEX IF NOT EXISTS uq_usuario_username_nao_deletado
    ON sigi.usuario (LOWER(username))
    WHERE deleted = FALSE;
