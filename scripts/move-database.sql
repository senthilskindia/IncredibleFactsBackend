-- Moves the app's tables out of MySQL's built-in `sys` database into their
-- own `incredible_facts` database, keeping all data.
--
-- 1. Stop the backend.
-- 2. Back up first:  mysqldump -u root -p sys users fact daily_fact upload_images fact_likes > backup.sql
-- 3. Check the table names:  SHOW TABLES FROM sys;   (adjust the list below if needed)
-- 4. Run:  mysql -u root -p < scripts/move-database.sql
-- 5. In config/secrets.properties set:
--      spring.datasource.url=jdbc:mysql://localhost:3306/incredible_facts
-- 6. Start the backend.

CREATE DATABASE IF NOT EXISTS incredible_facts;

RENAME TABLE
  sys.users         TO incredible_facts.users,
  sys.fact          TO incredible_facts.fact,
  sys.daily_fact    TO incredible_facts.daily_fact,
  sys.upload_images TO incredible_facts.upload_images;

-- Only if it exists (created by this version of the backend):
-- RENAME TABLE sys.fact_likes TO incredible_facts.fact_likes;
