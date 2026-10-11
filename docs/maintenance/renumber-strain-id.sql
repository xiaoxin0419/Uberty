-- One-time migration for the verified 3,362-row dataset.
-- Run against uberty with mysql batch mode (WITHOUT --force).
-- A failed CHECK stops the batch; disconnect rolls back uncommitted DML.
-- The uniquely named backup is deliberately retained for recovery.
CREATE TABLE microbial_strains_pro_backup_id_20261011 LIKE microbial_strains_pro;
SET autocommit = 0;
LOCK TABLES microbial_strains_pro WRITE, microbial_strains_pro_backup_id_20261011 WRITE;
CREATE TEMPORARY TABLE strain_id_migration_guard (valid INT NOT NULL CHECK (valid = 1));
INSERT INTO strain_id_migration_guard
SELECT CASE WHEN COUNT(*) = 3362 AND MIN(id) = 12801 AND MAX(id) = 16162
  AND SUM(CASE WHEN number REGEXP '^[0-9]+$' AND CAST(number AS UNSIGNED) = id - 12800 THEN 1 ELSE 0 END) = 3362
  THEN 1 ELSE 0 END FROM microbial_strains_pro;
INSERT INTO microbial_strains_pro_backup_id_20261011 SELECT * FROM microbial_strains_pro;
-- Commit the backup before changing any IDs, while retaining the write locks.
COMMIT;
UPDATE microbial_strains_pro SET id = id - 12800;
INSERT INTO strain_id_migration_guard
SELECT CASE WHEN COUNT(*) = 3362 AND MIN(id) = 1 AND MAX(id) = 3362
  AND SUM(CASE WHEN CAST(number AS UNSIGNED) = id THEN 1 ELSE 0 END) = 3362
  THEN 1 ELSE 0 END FROM microbial_strains_pro;
COMMIT;
UNLOCK TABLES;
SET autocommit = 1;
ALTER TABLE microbial_strains_pro AUTO_INCREMENT = 3363;
SELECT COUNT(*) AS row_count, MIN(id) AS first_id, MAX(id) AS last_id FROM microbial_strains_pro;
SET SESSION information_schema_stats_expiry = 0;
SELECT AUTO_INCREMENT FROM information_schema.TABLES WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'microbial_strains_pro';
