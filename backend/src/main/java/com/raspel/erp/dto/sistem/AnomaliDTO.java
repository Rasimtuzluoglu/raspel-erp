package com.raspel.erp.dto.sistem;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AnomaliDTO {
    private String id;
    private String tur; // MUKERRER_FATURA, MUKERRER_ODEME, YUKSEK_TUTAR
    private String seviye; // YUKSEK, ORTA, DUSUK
    private String baslik;
    private String aciklama;
    private Long ilgiliKayitId;
    /** İlgili belge numarası (varsa; ör. fatura no) — çapraz gezinme için. */
    private String ilgiliKayitNo;
    /** Vaka gruplama ve etki siralama icin kaynak cari/tutar. */
    private Long cariId;
    private String cariAd;
    private BigDecimal tutar;
    private String oneri;
    /** Kalıcı inceleme durumu: null (açık) | INCELENDI | YOK_SAYILDI. */
    private String durum;
    /** Durum degisikligi gerekcesi (ozellikle yok saymada). */
    private String durumSebebi;
    /** Erteleme tarihi; null ise ertelenmemis. */
    private LocalDateTime snoozeUntil;
    /** Bulgunun atandigi kullanici. */
    private Long sorumluId;
    private String sorumluAd;
    private LocalDateTime tespitTarihi;
}
