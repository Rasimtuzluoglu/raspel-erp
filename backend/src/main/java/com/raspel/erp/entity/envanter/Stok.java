package com.raspel.erp.entity.envanter;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "stok", schema = "stok")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Stok {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "stok_kodu", nullable = false, length = 50)
    private String stokKodu;

    @Column(nullable = false, length = 300)
    private String ad;

    @Column(length = 50)
    private String birim;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal fiyat;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal miktar;

    /** İade sonrası satılabilir olmayan (hasarlı) stok miktarı; satış stoğuna dahil değildir. */
    @Column(name = "hasar_miktar", nullable = false, precision = 19, scale = 2)
    @Builder.Default
    private BigDecimal hasarMiktar = BigDecimal.ZERO;

    @Column(name = "min_miktar", precision = 19, scale = 2)
    private BigDecimal minMiktar;

    @Column(name = "kdv_orani", precision = 5, scale = 2)
    private BigDecimal kdvOrani;

    @Column(name = "stok_grubu", length = 100)
    private String stokGrubu;

    @Column(length = 100)
    private String barkod;

    @Column(name = "raf_no", length = 50)
    private String rafNo;

    @Column(length = 100)
    private String marka;

    @Column(name = "satis_fiyati", precision = 19, scale = 2)
    private BigDecimal satisFiyati;

    @Column(precision = 10, scale = 2)
    private BigDecimal agirlik;

    @Column(length = 100)
    private String kategori;

    /** Kategori registry bağlantısı (kapsam STOK). Legacy {@code kategori} alanı senkron tutulur. */
    @Column(name = "kategori_id")
    private Long kategoriId;

    @Column(length = 500)
    private String aciklama;

    @Column(name = "foto_url", length = 500)
    private String fotoUrl;

    /** Küçük (thumbnail) görsel adresi; liste/kart görünümleri bunu kullanır. */
    @Column(name = "foto_thumb_url", length = 500)
    private String fotoThumbUrl;

    @Column(length = 50)
    private String birim2;

    @Column(name = "cevrim_katsayisi", precision = 19, scale = 4)
    private BigDecimal cevrimKatsayisi;

    @Column(name = "tedarikci_id")
    private Long tedarikciId;

    @Column(name = "tedarikci_stok_kodu", length = 100)
    private String tedarikciStokKodu;

    @Column(name = "tedarikci_fiyat", precision = 19, scale = 2)
    private BigDecimal tedarikciFiyat;

    /** Varsayılan depo (stok giriş/çıkışında ön seçili gelir). */
    @Column(name = "varsayilan_depo_id")
    private Long varsayilanDepoId;

    /** Ağırlıklı ortalama birim maliyet (COGS motoru). */
    @Column(name = "ortalama_maliyet", precision = 19, scale = 4)
    private BigDecimal ortalamaMaliyet;

    @Column(name = "maliyet_yontemi", length = 20)
    private String maliyetYontemi;

    /** Ust urun (varyant ise dolu). Variantlar ayri satilabilir stok satiridir. */
    @Column(name = "ust_stok_id")
    private Long ustStokId;

    /** Varyant ozellikleri serbest metin (orn. "Beden=M, Renk=Kirmizi"). */
    @Column(name = "varyant_ozellikleri", length = 1000)
    private String varyantOzellikleri;

    /** Terazi barkodundaki 5 haneli PLU kodu (1-5 hane sayi). */
    @Column(name = "plu_kodu", length = 10)
    private String pluKodu;

    /** Stok zekasi: MDF/PVC dekor kodu ve uyumluluk eslestirmesi. */
    @Column(name = "dekor_kodu", length = 100)
    private String dekorKodu;

    /** ADET | SERI | LOT | RULO */
    @Column(name = "izleme_tipi", nullable = false, length = 20)
    @Builder.Default
    private String izlemeTipi = "ADET";

    /** Olcum hassasiyeti: 0-4 ondalik hane. */
    @Column(name = "olcum_hassasiyeti", nullable = false)
    @Builder.Default
    private Integer olcumHassasiyeti = 2;

    /** Parcali satis/kesim yapilabilir mi? */
    @Column(nullable = false)
    @Builder.Default
    private Boolean bolunebilir = true;

    /** FIYAT | AGIRLIK; PLU tanimliysa varsayilan FIYAT. */
    @Column(name = "terazi_tipi", length = 20)
    private String teraziTipi;

    @Version
    private Integer version;

    @Column(name = "sirket_id")
    private Long sirketId;

    @Column(name = "olusturma_tarihi", nullable = false)
    private LocalDateTime olusturmaTarihi;

    @PrePersist
    protected void onCreate() {
        olusturmaTarihi = LocalDateTime.now();
        if (miktar == null) miktar = BigDecimal.ZERO;
        if (fiyat == null) fiyat = BigDecimal.ZERO;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getStokKodu() { return stokKodu; }
    public void setStokKodu(String stokKodu) { this.stokKodu = stokKodu; }
    public String getAd() { return ad; }
    public void setAd(String ad) { this.ad = ad; }
    public String getBirim() { return birim; }
    public void setBirim(String birim) { this.birim = birim; }
    public BigDecimal getFiyat() { return fiyat; }
    public void setFiyat(BigDecimal fiyat) { this.fiyat = fiyat; }
    public BigDecimal getMiktar() { return miktar; }
    public void setMiktar(BigDecimal miktar) { this.miktar = miktar; }
    public BigDecimal getMinMiktar() { return minMiktar; }
    public void setMinMiktar(BigDecimal minMiktar) { this.minMiktar = minMiktar; }
    public BigDecimal getKdvOrani() { return kdvOrani; }
    public void setKdvOrani(BigDecimal kdvOrani) { this.kdvOrani = kdvOrani; }
    public String getStokGrubu() { return stokGrubu; }
    public void setStokGrubu(String stokGrubu) { this.stokGrubu = stokGrubu; }
    public String getBarkod() { return barkod; }
    public void setBarkod(String barkod) { this.barkod = barkod; }
    public String getRafNo() { return rafNo; }
    public void setRafNo(String rafNo) { this.rafNo = rafNo; }
    public String getMarka() { return marka; }
    public void setMarka(String marka) { this.marka = marka; }
    public BigDecimal getSatisFiyati() { return satisFiyati; }
    public void setSatisFiyati(BigDecimal satisFiyati) { this.satisFiyati = satisFiyati; }
    public BigDecimal getAgirlik() { return agirlik; }
    public void setAgirlik(BigDecimal agirlik) { this.agirlik = agirlik; }
    public String getKategori() { return kategori; }
    public void setKategori(String kategori) { this.kategori = kategori; }
    public String getAciklama() { return aciklama; }
    public void setAciklama(String aciklama) { this.aciklama = aciklama; }
    public String getFotoUrl() { return fotoUrl; }
    public void setFotoUrl(String fotoUrl) { this.fotoUrl = fotoUrl; }
    public String getBirim2() { return birim2; }
    public void setBirim2(String birim2) { this.birim2 = birim2; }
    public BigDecimal getCevrimKatsayisi() { return cevrimKatsayisi; }
    public void setCevrimKatsayisi(BigDecimal cevrimKatsayisi) { this.cevrimKatsayisi = cevrimKatsayisi; }
    public Long getTedarikciId() { return tedarikciId; }
    public void setTedarikciId(Long tedarikciId) { this.tedarikciId = tedarikciId; }
    public String getTedarikciStokKodu() { return tedarikciStokKodu; }
    public void setTedarikciStokKodu(String tedarikciStokKodu) { this.tedarikciStokKodu = tedarikciStokKodu; }
    public BigDecimal getTedarikciFiyat() { return tedarikciFiyat; }
    public void setTedarikciFiyat(BigDecimal tedarikciFiyat) { this.tedarikciFiyat = tedarikciFiyat; }
    public BigDecimal getOrtalamaMaliyet() { return ortalamaMaliyet; }
    public void setOrtalamaMaliyet(BigDecimal ortalamaMaliyet) { this.ortalamaMaliyet = ortalamaMaliyet; }
    public String getMaliyetYontemi() { return maliyetYontemi; }
    public void setMaliyetYontemi(String maliyetYontemi) { this.maliyetYontemi = maliyetYontemi; }
    public Integer getVersion() { return version; }
    public void setVersion(Integer version) { this.version = version; }
    public Long getSirketId() { return sirketId; }
    public void setSirketId(Long sirketId) { this.sirketId = sirketId; }
    public LocalDateTime getOlusturmaTarihi() { return olusturmaTarihi; }
    public void setOlusturmaTarihi(LocalDateTime olusturmaTarihi) { this.olusturmaTarihi = olusturmaTarihi; }
}