-- V229__s3_storage_gecis.sql
-- MinIO kaldirildi; nesne depolama S3 uyumlu (SeaweedFS) olarak yeniden kuruldu.
-- Bulut yedek ayarindaki eski saglayici degerini ve varsayilani S3'e tasi.
ALTER TABLE sistem.backup_ayar ALTER COLUMN provider SET DEFAULT 'S3';
UPDATE sistem.backup_ayar SET provider = 'S3' WHERE UPPER(provider) = 'MINIO';
