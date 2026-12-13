-- Kismi satis iadelerinde hangi serilerin stoga dondugunu izler. Iade
-- tamamlaninca fatura/irsaliye tuketim defterinden dusulen miktar burada
-- saklanir; iade iptal edilirse ayni seriler yeniden tuketilir.
CREATE TABLE IF NOT EXISTS stok.seri_iade (
    id                BIGSERIAL PRIMARY KEY,
    sirket_id         BIGINT,
    iade_id           BIGINT         NOT NULL,
    stok_hareket_id   BIGINT,
    seri_id           BIGINT         NOT NULL,
    miktar            NUMERIC(19, 4) NOT NULL,
    olusturma_tarihi  TIMESTAMP      NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_seri_iade_iade ON stok.seri_iade(iade_id);
CREATE INDEX IF NOT EXISTS idx_seri_iade_seri ON stok.seri_iade(seri_id);
