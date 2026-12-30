package com.raspel.erp.dto.ticaret;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import com.raspel.erp.entity.ticaret.Fatura;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FaturaDTO {

    private Long id;

    private String faturaNumarasi;

    @NotNull(message = "Fatura tarihi girilmelidir")
    private LocalDate tarih;

    private LocalDate vadeTarihi;

    @NotBlank(message = "Fatura türü seçilmelidir")
    private String tur;

    private String durum;

    private Long cariHesapId;
    private String cariHesapAd;

    private String aciklama;

    private BigDecimal araToplam;
    private BigDecimal kdv;
    private BigDecimal genelToplam;
    private BigDecimal genelIskontoTutari;
    /** POS/hızlı satış iskontosu (KDV dahil tutar). genelIskontoTutari yoksa bu kullanılır. */
    private BigDecimal indirim;
    /** POS kampanya/indirim motoru bu faturada çalıştırılsın mı? (yalnız POS gönderir) */
    private Boolean kampanyaUygula;
    private String kuponKodu;
    private String hediyeCekiKodu;
    /** Yönetici onayı gerektiğinde /yonetici-onay ucundan alınan kısa süreli token. */
    private String yoneticiOnayToken;
    /** Sunucunun hesapladığı kampanya indirimi (KDV dahil). */
    private BigDecimal kampanyaIndirimi;
    /** Sunucunun hesapladığı/uyguladığı hediye çeki tutarı (KDV dahil). */
    private BigDecimal hediyeCekiTutari;
    /** POS sadakat puanı: kullanılacak puan (istek; 1 puan = 1 TL). */
    private BigDecimal sadakatKullanPuan;
    private BigDecimal sadakatKullanilanPuan;
    private BigDecimal sadakatKazanilanPuan;
    /** Değişim kredisi: istekte kredi id'si, cevapta uygulanan tutar. */
    private Long degisimKrediId;
    private BigDecimal degisimKrediTutari;
    private BigDecimal toplamAgirlik;
    private String odemeDurumu;
    private BigDecimal odenenTutar;
    private BigDecimal kalanTutar;

    @NotEmpty(message = "En az bir kalem eklenmelidir")
    @Valid
    private List<FaturaKalemDTO> kalemler;

    /** Karma/parçalı ödeme satırları (NAKIT/KART/HAVALE/TAKSIT/VERESIYE). */
    @Valid
    private List<FaturaOdemeDTO> odemeler;

    private LocalDateTime olusturmaTarihi;
    private Long olusturanKullaniciId;
    private String olusturanKullaniciAdi;
    private String teslimEden;
    private String teslimDurumu;
    private String teslimNotu;
    private String teslimFotograf;
    /** Bu fis icin teslimat kaydi var mi (Faturalar > Sofor Ata gorunurlugu). */
    private Boolean teslimatVar;
    /** Teslimat durumu (varsa): BEKLEMEDE/YOLDA/TESLIM_EDILDI/IPTAL. */
    private String teslimatDurum;
    /** Teslimati goturen sofor adi (varsa). */
    private String driverAd;
    private Long depoId;
    private Long subeId;
    /** Masraf merkezi (opsiyonel, serbest metin). */
    @Size(max = 100, message = "Masraf merkezi en fazla 100 karakter olabilir")
    private String masrafMerkezi;
    /** İlgili proje (opsiyonel; proje kârlılık raporunda kullanılır). */
    private Long projeId;
    private String depoAd;
    private String paraBirimi;
    /** Dövizli faturada kayıt anındaki kur; verilmezse TCMB satış kuru kullanılır. */
    private BigDecimal kur;
    private String odemeYontemi;
    private String taksitKurum;
    private BigDecimal taksitTutar;
    /** TAKSIT satışında taksit sayısı (verilirse taksit planı oluşturulur). */
    private Integer taksitSayisi;
    /** TAKSIT planında iki taksit arası ay (varsayılan 1). */
    private Integer periyotAy;
    private Long kasaId;
    private String kasaAd;
    private Long bankaId;
    /** KART tahsilatı banka hesabına aktarılsın mı (POS gün sonu beklenmeden). */
    private Boolean kartaBankaAktar;
    /** Kart tahsilatının geçtiği POS terminali (perakende hızlı satış). */
    private Long posTerminaliId;
    private String posAd;
    /** Kart komisyon tutarı; verilmezse POS terminalinin komisyon oranından hesaplanır. */
    private BigDecimal komisyonTutar;
    private java.time.LocalDate valorTarihi;
    /** true ise kredi limiti aşımı onaylanmış sayılır (açık onay; denetim için loglanır). */
    private Boolean krediLimitiGormezdenGel;
    /** Faturanın dayandığı irsaliye; verilirse stok çift düşümü önlenir. */
    private Long irsaliyeId;

    /** Faturanın oluştuğu sipariş. */
    private Long siparisId;
    /** Faturanin olustugu satinalma siparisi (varsa); satis siparisinden ayridir. */
    private Long satinalmaSiparisId;
    /** Stok hareketi fatura kesilmeden islendi mi (satinalma kabulu). */
    private Boolean stokIslendi;

    /** Müşteriye fatura e-postası gönderilsin mi? null = evet (yalnızca KESİLDİ faturada). */
    private Boolean emailGonder;

    /** Fatura kesilirken e-posta bildiriminin durumu: GONDERILDI / GONDERILEMEDI / null (gönderilmedi). */
    private String emailGonderimDurumu;

    /** Yazdırma izi (liste için): kaç kez ve en son hangi biçimde yazdırıldı. */
    private Long yazdirmaSayisi;
    private LocalDateTime sonYazdirmaTarihi;
    private String sonYazdirmaFormat;
    private String sonYazdirmaYazici;
}