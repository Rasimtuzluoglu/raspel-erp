-- V220__istisna_yetki_grant.sql
-- Istisna Yonetim Merkezi semasi icin least-privilege uygulama rolu yetkileri.

DO $mig$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'raspelerp_app') THEN
        GRANT USAGE ON SCHEMA istisna TO raspelerp_app;
        GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA istisna TO raspelerp_app;
        GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA istisna TO raspelerp_app;

        ALTER DEFAULT PRIVILEGES IN SCHEMA istisna
            GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO raspelerp_app;
        ALTER DEFAULT PRIVILEGES IN SCHEMA istisna
            GRANT USAGE, SELECT ON SEQUENCES TO raspelerp_app;
    END IF;
END $mig$;
