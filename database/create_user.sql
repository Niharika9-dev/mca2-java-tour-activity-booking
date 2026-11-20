-- =====================================================================
-- Project J11 : one-time setup — run as SYSTEM against the XE pluggable DB
--   sqlplus system/<password>@localhost:1521/XEPDB1 @create_user.sql
-- Then:  sqlplus j11_app/<password>@localhost:1521/XEPDB1 @schema.sql
--        sqlplus j11_app/<password>@localhost:1521/XEPDB1 @seed_data.sql
-- =====================================================================
ACCEPT j11_pwd CHAR PROMPT 'Password for J11_APP: ' HIDE

CREATE USER j11_app IDENTIFIED BY "&j11_pwd"
  DEFAULT TABLESPACE users
  QUOTA UNLIMITED ON users;

GRANT CREATE SESSION, CREATE TABLE, CREATE SEQUENCE, CREATE VIEW, CREATE PROCEDURE TO j11_app;
