package com.raspel.erp.service.istisna;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.LinkedHashMap;
import java.util.Map;

/** Bir istisna tespitinin (otomatik veya olay tabanli) ham adayi. */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class IstisnaAdayi {

    private String kuralKodu;
    /** Acik vaka tekillestirme anahtari (ornek: NEGATIF_STOK:STOK:42). */
    private String olayAnahtari;
    private String baslik;
    private String aciklama;
    private String kaynakTuru;
    private Long kaynakId;
    private String kaynakNo;
    private String correlationId;
    private String onem;
    private String sorumluRol;
    private Long sorumluKullaniciId;
    private String kategori;
    @Builder.Default
    private Map<String, Object> kanit = new LinkedHashMap<>();
}
