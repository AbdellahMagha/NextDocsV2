-- NextDocs - Correctif immédiat : relier manager1@nextdocs.com à l'équipe "Développement"
-- Objectif : remplir teams.manager_id (et sécuriser users.team_id si besoin)
--
-- À exécuter dans PostgreSQL (psql / pgAdmin), sur la base NextDocs.

BEGIN;

-- 1) S'assurer que manager1 a bien un team_id (utile pour le fallback côté services)
UPDATE users u
SET team_id = t.id
FROM teams t
WHERE lower(u.email) = 'manager1@nextdocs.com'
  AND t.name = 'Développement'
  AND (u.team_id IS NULL OR u.team_id <> t.id);

-- 2) Fix principal : remplir la colonne manager_id de l'équipe "Développement"
UPDATE teams t
SET manager_id = u.id
FROM users u
WHERE lower(u.email) = 'manager1@nextdocs.com'
  AND t.name = 'Développement'
  AND (t.manager_id IS NULL OR t.manager_id <> u.id);

-- 3) Vérification rapide (doit renvoyer une ligne avec manager_email = manager1@nextdocs.com)
-- (laisser commenté si vous exécutez via un outil qui n'affiche pas les SELECT)
-- SELECT t.id AS team_id, t.name AS team_name, t.manager_id, u.email AS manager_email
-- FROM teams t
-- LEFT JOIN users u ON u.id = t.manager_id
-- WHERE t.name = 'Développement';

COMMIT;

