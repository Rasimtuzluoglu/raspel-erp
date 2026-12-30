package com.raspel.erp.entity.ticaret;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import com.raspel.erp.entity.finans.CariHesap;

@Entity
@Table(name = "fatura", schema = "fatura", indexes = {
    @Index(name = "idx_fatura_sirket_tarih", columnList = "sirket_id, tarih"),
    @Index(name = "idx_fatura_durum", columnList = "durum")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Fatura {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "fatura_numarasi", nullable = false)
    private String faturaNumarasi;

    @Column(nullable = false)
    private LocalDate tarih;

    @Column(name = "vade_tarihi")
    private LocalDate vadeTarihi;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private FaturaTur tur;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private FaturaDurum durum;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cari_hesap_id", nullable = true)
    private CariHesap cariHesap;

    @Column(length = 500)
    private String aciklama;

    @Column(name = "ara_toplam", nullable = false, precision = 19, scale = 2)
    private BigDecimal araToplam;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal kdv;

    @Column(name = "genel_toplam", nullable = false, precision = 19, scale = 2)
    private BigDecimal genelToplam;

    @Column(name = "genel_iskonto_tutari", nullable = false, precision = 19, scale = 2)
    @Builder.Default
    private BigDecimal genelIskontoTutari = BigDecimal.ZERO;

    @Column(name = "kampanya_indirimi", nullable = false, precision = 19, scale = 2)
    @Builder.Default
    private BigDecimal kampanyaIndirimi = BigDecimal.ZERO;

    @Column(name = "hediye_ceki_kodu", length = 50)
    private String hediyeCekiKodu;

    @Column(name = "hediye_ceki_tutari", nullable = false, precision = 19, scale = 2)
    @Builder.Default
    private BigDecimal hediyeCekiTutari = BigDecimal.ZERO;

    @Column(name = "sadakat_kullanilan_puan", nullable = false, precision = 19, scale = 2)
    @Builder.Default
    private BigDecimal sadakatKullanilanPuan = BigDecimal.ZERO;

    @Column(name = "sadakat_kazanilan_puan", nullable = false, precision = 19, scale = 2)
    @Builder.Default
    private BigDecimal sadakatKazanilanPuan = BigDecimal.ZERO;

    @Column(name = "degisim_kredi_id")
    private Long degisimKrediId;

    @Column(name = "degisim_kredi_tutari", nullable = false, precision = 19, scale = 2)
    @Builder.Default
    private BigDecimal degisimKrediTutari = BigDecimal.ZERO;

    @Column(name = "odeme_durumu", nullable = false, length = 20)
    @Builder.Default
    private String odemeDurumu = "ODENMEDI";

    @Column(name = "odenen_tutar", nullable = false, precision = 19, scale = 2)
    @Builder.Default
    private BigDecimal odenenTutar = BigDecimal.ZERO;

    @Column(name = "kalan_tutar", nullable = false, precision = 19, scale = 2)
    @Builder.Default
    private BigDecimal kalanTutar = BigDecimal.ZERO;

    // Sayfalama ile birlikte JOIN FETCH kullanildiginda Hibernate tum sonucu belleğe
    // yukleyip sayfalamayi bellekte yapar (HHH90003004). Bu yuzden kalemler lazy
    // birakilir ve sayfa basina gruplu (batch) yuklenir; N+1 olusmaz.
    @OneToMany(mappedBy = "fatura", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @org.hibernate.annotations.BatchSize(size = 50)
    @Builder.Default
    private List<FaturaKalem> kalemler = new ArrayList<>();

    /** Masraf merkezi (opsiyonel, serbest metin). */
    @Column(name = "masraf_merkezi", length = 100)
    private String masrafMerkezi;

    /** İlgili proje (opsiyonel; proje kârlılık raporunda kullanılır). */
    @Column(name = "proje_id")
    private Long projeId;

    @Column(name = "sirket_id")
    private Long sirketId;

    @Column(name = "olusturma_tarihi", nullable = false)
    private LocalDateTime olusturmaTarihi;

    @Column(name = "olusturan_kullanici_id")
    private Long olusturanKullaniciId;

    @Column(name = "olusturan_kullanici_adi", length = 100)
    private String olusturanKullaniciAdi;

    @Column(name = "teslim_eden", length = 100)
    private String teslimEden;

    @Column(name = "teslim_durumu", length = 20)
    private String teslimDurumu;

    @Column(name = "teslim_notu", columnDefinition = "TEXT")
    private String teslimNotu;

    @Column(name = "teslim_fotograf", columnDefinition = "TEXT")
    private String teslimFotograf;

    @Column(name = "sube_id")
    private Long subeId;

    @Column(name = "depo_id")
    private Long depoId;

    @Column(name = "para_birimi", length = 10)
    private String paraBirimi;

    /** Kayıt anındaki kur (1 birim döviz = ? TL); dönem sonu değerlemesi için. */
    @Column(precision = 19, scale = 6)
    private BigDecimal kur;

    @Column(name = "odeme_yontemi", length = 20)
    private String odemeYontemi;

    /** Taksit çekilen banka / finans kurumu adı */
    @Column(name = "taksit_kurum", length = 255)
    private String taksitKurum;

    @Column(name = "banka_id")
    private Long bankaId;

    @Column(name = "karta_banka_aktar")
    private Boolean kartaBankaAktar;

    /** Faturanın dayandığı irsaliye; varsa stok/irsaliye çift düşümünü önlemek için kullanılır. */
    @Column(name = "irsaliye_id")
    private Long irsaliyeId;

    /** Faturanın oluştuğu sipariş (varsa). Sipariş geri alınınca bağlı fatura iptal edilir. */
    @Column(name = "siparis_id")
    private Long siparisId;

    /**
     * Satınalma siparişi bağı (varsa). Satış siparişi bağından ayrı tutulur;
     * {@code siparisId} satış siparişini ifade eder.
     */
    @Column(name = "satinalma_siparis_id")
    private Long satinalmaSiparisId;

    /**
     * Stok hareketi bu fatura kesilmeden önce işlendi mi? (satınalma kabulü gibi).
     * true ise fatura iptali/yeniden kesilmesi stok hareketi üretmez; aksi halde
     * kabul edilen mal ikinci kez geri alınırdı.
     */
    @Column(name = "stok_islendi")
    @Builder.Default
    private Boolean stokIslendi = false;

    /** Taksit olarak çekilen tutar */
    @Column(name = "taksit_tutar", precision = 19, scale = 2)
    private BigDecimal taksitTutar;

    @Column(name = "kasa_id")
    private Long kasaId;

    /** Kart tahsilatının geçtiği POS terminali (perakende hızlı satış). */
    @Column(name = "pos_terminali_id")
    private Long posTerminaliId;

    /** POS terminali adı (görüntüleme için denormalize). */
    @Column(name = "pos_ad", length = 150)
    private String posAd;

    /** Kart komisyon tutarı (POS gün sonunda net aktarım için). */
    @Column(name = "komisyon_tutar", precision = 19, scale = 2)
    private BigDecimal komisyonTutar;

    /** Valör (bankaya geçiş) tarihi. */
    @Column(name = "valor_tarihi")
    private LocalDate valorTarihi;

    @Version
    private Long version;

    @PrePersist
    protected void onCreate() {
        olusturmaTarihi = LocalDateTime.now();
        if (durum == null) durum = FaturaDurum.TASLAK;
        if (paraBirimi == null) paraBirimi = "TRY";
    }

    public enum FaturaTur {
        SATIS, ALIS
    }

    public enum FaturaDurum {
        TASLAK, TEKLIF, KESILDI, IPTAL
    }
}