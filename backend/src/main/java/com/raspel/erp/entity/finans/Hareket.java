package com.raspel.erp.entity.finans;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.SQLRestriction;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Hareket Entity
 * Cari hesaplara yapılan tahsilat veya ödeme işlemlerini temsil eder.
 *
 * <p>Faz 2.6: soft iptal. {@code iptal = true} kayıtlar tüm JPA sorgularından
 * otomatik olarak hariç tutulur (denetim izi korunur, bakiye etkisi geri alınır).
 *
 * <p><b>Cari defter (mutabakat) kuralı:</b> cari bakiyeyi değiştiren HER işlem
 * bu defterde bir satır üretir; {@code cari_hesap.bakiye == SUM(hareket.bakiyeEtkisi())}.
 * Fatura ve iade gibi belgelerden otomatik üretilen satırlar {@code kaynakTip}/
 * {@code kaynakId} ile belgeye bağlanır (elle düzenlenemez, belge iptalinde
 * otomatik olarak soft-iptal edilir).
 */
@Entity
@Table(name = "hareket", schema = "cari", indexes = {
    @Index(name = "idx_hareket_kaynak", columnList = "kaynak_tip,kaynak_id")
})
@SQLRestriction("iptal = false")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Hareket {

    /** Otomatik defter satırı kaynak tipi: kesilmiş fatura (borç/alacak + peşin ödeme). */
    public static final String KAYNAK_FATURA = "FATURA";
    /** Otomatik defter satırı kaynak tipi: tamamlanmış iade. */
    public static final String KAYNAK_IADE = "IADE";

    /** Bakiyeyi ARTIRAN türler (alacak yönü). */
    public static final List<HareketTuru> BAKIYE_ARTIRAN =
            List.of(HareketTuru.TAHSILAT, HareketTuru.ALACAK);
    /** Bakiyeyi AZALTAN türler (borç yönü). */
    public static final List<HareketTuru> BAKIYE_AZALTAN =
            List.of(HareketTuru.ODEME, HareketTuru.BORC);

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    /** İlgili Cari Hesap */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cari_hesap_id", nullable = false)
    private CariHesap cariHesap;
    
    /** Hareket türü: TAHSILAT, ODEME, BORC (borçlandırma) veya ALACAK (alacaklandırma) */
    @Column(nullable = false, length = 20)
    @Enumerated(EnumType.STRING)
    private HareketTuru tur;
    
    /** Hareket tutarı (her zaman pozitif, işaret Hareket Türü ile belirlenir) */
    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal tutar;
    
    /** Hareket tarihi */
    @Column(nullable = false)
    private LocalDate hareketTarihi;
    
    /** Hareket açıklaması */
    @Column(length = 500)
    private String aciklama;

    @Column(name = "odeme_sekli", length = 20)
    private String odemeSekli;

    /** Ödeme yöntemi: NAKIT, KART, TAKSIT, HAVALE */
    @Column(name = "odeme_yontemi", length = 20)
    private String odemeYontemi;

    /** Taksit çekilen banka / finans kurumu adı */
    @Column(name = "taksit_kurum", length = 255)
    private String taksitKurum;

    /** Taksit olarak çekilen tutar */
    @Column(name = "taksit_tutar", precision = 19, scale = 2)
    private BigDecimal taksitTutar;

    /** POS terminali ID (kart tek çekim) */
    @Column(name = "pos_terminali_id")
    private Long posTerminaliId;

    /** POS terminali adı (görüntüleme için denormalize) */
    @Column(name = "pos_ad", length = 150)
    private String posAd;

    /** Kart komisyon tutarı */
    @Column(name = "komisyon_tutar", precision = 19, scale = 2)
    private BigDecimal komisyonTutar;

    /** Valör (bankaya geçiş) tarihi */
    @Column(name = "valor_tarihi")
    private LocalDate valorTarihi;

    /** Bağlı fatura (opsiyonel). Tahsilat/ödeme faturaya işlenince fatura ödeme durumu güncellenir. */
    @Column(name = "fatura_id")
    private Long faturaId;

    /**
     * Otomatik üretilen defter satırının kaynak tipi (FATURA / IADE).
     * Elle girilen hareketlerde null'dır. Faturaya bağlı ELLE girilen
     * tahsilatlar {@code faturaId} kullanır; otomatik defter satırları
     * {@code faturaId}'yi doldurmaz (fatura iptal akışını bloklamamak için).
     */
    @Column(name = "kaynak_tip", length = 20)
    private String kaynakTip;

    /** Otomatik defter satırının kaynak belge id'si (fatura/iade id). */
    @Column(name = "kaynak_id")
    private Long kaynakId;
    
    @Column(name = "sirket_id")
    private Long sirketId;

    /**
     * Bağlı olduğu tahsilat işlemi (batch). Bir tahsilat girişinde oluşan
     * tüm TAHSILAT satırları aynı işlem id'sini taşır; legacy kayıtlarda
     * tek satırlık işlem oluşturulur.
     */
    @Column(name = "tahsilat_islem_id")
    private Long tahsilatIslemId;

    /** Soft iptal bayrağı (Faz 2.6). true ise kayıt sorgularda görünmez. */
    @Column(nullable = false)
    @Builder.Default
    private Boolean iptal = false;

    @Column(name = "iptal_tarihi")
    private LocalDateTime iptalTarihi;

    /** Açılış fişi/devir kaydı mı (Faz 2.8). */
    @Column(nullable = false)
    @Builder.Default
    private Boolean acilis = false;

    /** İyimser kilitleme (eşzamanlı güncellemelerde kayıp veriyi önler). */
    @Version
    private Long version;

    /** Oluşturma tarihi */
    @Column(nullable = false, updatable = false)
    private LocalDateTime olusturmaTarihi;
    
    @PrePersist
    protected void onCreate() {
        this.olusturmaTarihi = LocalDateTime.now();
        if (this.iptal == null) this.iptal = false;
        if (this.acilis == null) this.acilis = false;
    }

    /** Tür bakiyeyi artırıyor mu (alacak yönü)? İşaret kuralının TEK kaynağı. */
    public static boolean bakiyeArtirir(HareketTuru tur) {
        return tur != null && BAKIYE_ARTIRAN.contains(tur);
    }

    /** Nakit akışı hareketi mi (tahsilat/ödeme)? Borç/alacaklandırma nakit değildir. */
    public static boolean nakitHareketi(HareketTuru tur) {
        return tur == HareketTuru.TAHSILAT || tur == HareketTuru.ODEME;
    }

    /**
     * Hareketin cari bakiyeye işaretli etkisi: alacak yönünde {@code +tutar},
     * borç yönünde {@code -tutar}. {@code cari_hesap.bakiye == SUM(bakiyeEtkisi)}
     * değişmezini sağlayan tek hesap noktasıdır.
     */
    public BigDecimal bakiyeEtkisi() {
        if (tutar == null) return BigDecimal.ZERO;
        return bakiyeArtirir(tur) ? tutar : tutar.negate();
    }

    /**
     * Hareket türünü temsil eden enum
     */
    public enum HareketTuru {
        TAHSILAT("Tahsilat"),
        ODEME("Ödeme"),
        BORC("Borçlandırma"),
        ALACAK("Alacaklandırma");

        private final String goruntulemeAdi;

        HareketTuru(String goruntulemeAdi) {
            this.goruntulemeAdi = goruntulemeAdi;
        }

        public String getGoruntulemeAdi() {
            return goruntulemeAdi;
        }
    }
}