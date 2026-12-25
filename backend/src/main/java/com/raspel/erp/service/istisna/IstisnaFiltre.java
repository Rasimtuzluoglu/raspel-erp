package com.raspel.erp.service.istisna;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/** Istisna listesi filtreleri. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class IstisnaFiltre {
    private Long kullaniciId;
    private String kapsam;
    private String durum;
    private String onem;
    private String kategori;
    private String kuralKodu;
    private String kaynak;
    private Long sorumluKullaniciId;
    private String sorumluRol;
    private String q;
    private LocalDate baslangic;
    private LocalDate bitis;
    private Boolean gecikmis;
    private Boolean yaklasan;
    private Boolean eskalasyonda;
    private String siralama;
}
