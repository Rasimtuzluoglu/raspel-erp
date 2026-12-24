-- V218__sistem_merkezi_grant.sql
-- Sistem Merkezi tablolari sistem semasinda oldugu icin mevcut grant yeterli;
-- ileri tarihli yeni nesneler icin varsayilan yetkileri tazeler.

DO $mig$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'raspelerp_app') THEN
        GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA sistem TO raspelerp_app;
        GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA sistem TO raspelerp_app;
        ALTER DEFAULT PRIVILEGES IN SCHEMA sistem
            GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO raspelerp_app;
        ALTER DEFAULT PRIVILEGES IN SCHEMA sistem
            GRANT USAGE, SELECT ON SEQUENCES TO raspelerp_app;
    END IF;
END $mig$;
