-- aeventos_users: uma linha por uuid. MariaDB 10.6+.
-- Rodar com todos os servidores que usam esta tabela PARADOS, ja com o jar corrigido no lugar.
-- Cada passo deve terminar sem erro antes do proximo.

-- 1) Backup (copia intacta)
CREATE TABLE aeventos_users_bkp LIKE aeventos_users;
INSERT INTO aeventos_users_bkp SELECT * FROM aeventos_users;

-- 2) Tabela nova, com uuid unico
CREATE TABLE aeventos_users_new LIKE aeventos_users;
ALTER TABLE aeventos_users_new MODIFY uuid VARCHAR(36) NOT NULL, ADD UNIQUE KEY uq_aeventos_users_uuid (uuid);

-- 3) Consolidacao: maior valor de cada evento entre as linhas do uuid; totais recalculados
INSERT INTO aeventos_users_new (id, username, uuid, total_wins, total_participations, wins, participations)
WITH w AS (
  SELECT uuid, k, MAX(CAST(JSON_VALUE(u.wins, CONCAT('$."', REPLACE(REPLACE(j.k, '\\', '\\\\'), '"', '\\"'), '"')) AS UNSIGNED)) v
  FROM aeventos_users u, JSON_TABLE(JSON_KEYS(u.wins), '$[*]' COLUMNS (k VARCHAR(128) PATH '$')) j
  GROUP BY uuid, k
), p AS (
  SELECT uuid, k, MAX(CAST(JSON_VALUE(u.participations, CONCAT('$."', REPLACE(REPLACE(j.k, '\\', '\\\\'), '"', '\\"'), '"')) AS UNSIGNED)) v
  FROM aeventos_users u, JSON_TABLE(JSON_KEYS(u.participations), '$[*]' COLUMNS (k VARCHAR(128) PATH '$')) j
  GROUP BY uuid, k
), wa AS (SELECT uuid, SUM(v) t, JSON_OBJECTAGG(k, v) j FROM w GROUP BY uuid),
   pa AS (SELECT uuid, SUM(v) t, JSON_OBJECTAGG(k, v) j FROM p GROUP BY uuid),
   b AS (SELECT uuid, MIN(id) id, MAX(id) last_id FROM aeventos_users GROUP BY uuid)
SELECT b.id, n.username, b.uuid, COALESCE(wa.t, 0), COALESCE(pa.t, 0), COALESCE(wa.j, '{}'), COALESCE(pa.j, '{}')
FROM b JOIN aeventos_users n ON n.id = b.last_id
LEFT JOIN wa ON wa.uuid = b.uuid
LEFT JOIN pa ON pa.uuid = b.uuid;

-- 3b) Os totais antigos podem ser maiores que a soma dos mapas: nunca reduzir
UPDATE aeventos_users_new n JOIN (SELECT uuid, MAX(total_wins) w, MAX(total_participations) p FROM aeventos_users GROUP BY uuid) o
 ON o.uuid = n.uuid
SET n.total_wins = GREATEST(n.total_wins, o.w), n.total_participations = GREATEST(n.total_participations, o.p);

-- 4) Conferencia: os dois numeros devem ser iguais e a segunda consulta deve dar 0
SELECT (SELECT COUNT(DISTINCT uuid) FROM aeventos_users) AS uuids, (SELECT COUNT(*) FROM aeventos_users_new) AS linhas_novas;
SELECT COUNT(*) AS perderam_vitorias FROM aeventos_users o JOIN aeventos_users_new n ON n.uuid = o.uuid
 WHERE n.total_wins < o.total_wins OR n.total_participations < o.total_participations;

-- 5) Troca (so se o passo 4 estiver certo)
RENAME TABLE aeventos_users TO aeventos_users_old, aeventos_users_new TO aeventos_users;

-- REVERSAO (antes de reabrir o servidor; depois disso, partidas novas seriam perdidas):
-- RENAME TABLE aeventos_users TO aeventos_users_new, aeventos_users_old TO aeventos_users;
