-- V214__calisma_grant.sql
-- Calisma Yonetimi semasi ve departman tablolari icin least-privilege uygulama
-- rolu (raspelerp_app) yetkileri. V123'teki app rol tanimi mevcut ise uygulanir.

DO $mig$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'raspelerp_app') THEN
        GRANT USAGE ON SCHEMA calisma TO raspelerp_app;

        GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA calisma TO raspelerp_app;
        GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA calisma TO raspelerp_app;

        ALTER DEFAULT PRIVILEGES IN SCHEMA calisma
            GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO raspelerp_app;
        ALTER DEFAULT PRIVILEGES IN SCHEMA calisma
            GRANT USAGE, SELECT ON SEQUENCES TO raspelerp_app;

        GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE sistem.departman TO raspelerp_app;
        ALTER DEFAULT PRIVILEGES IN SCHEMA sistem
            GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO raspelerp_app;
    END IF;
END $mig$;
