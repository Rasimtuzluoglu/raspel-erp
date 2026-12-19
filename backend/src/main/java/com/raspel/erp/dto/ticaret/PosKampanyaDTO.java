package com.raspel.erp.dto.ticaret;

import jakarta.validation.constraints.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PosKampanyaDTO {
    private Long id;
    private Long sirketId;
    @NotBlank(message = "Kampanya adı zorunludur")
    @Size(max = 200, message = "Kampanya adı en fazla 200 karakter olabilir")
    private String ad;
    @Size(max = 500, message = "Açıklama en fazla 500 karakter olabilir")
    private String aciklama;
    /** YUZDE | TUTAR | AL_X_ODE_Y */
    @NotBlank(message = "Kampanya türü zorunludur")
    private String tur;
    /** TUM_SEPET | URUN | KATEGORI | MARKA */
    private String kapsamTuru;
    @Size(max = 300, message = "Hedef değer en fazla 300 karakter olabilir")
    private String hedefDeger;
    /** Görüntüleme için çözülmüş hedef adı (ürün adı vb.). */
    private String hedefAd;
    @DecimalMin(value = "0.00", message = "Değer negatif olamaz")
    private BigDecimal deger;
    private Integer alAdet;
    private Integer odeAdet;
    @DecimalMin(value = "0.00", message = "Minimum tutar negatif olamaz")
    private BigDecimal minTutar;
    @DecimalMin(value = "0.00", message = "Minimum adet negatif olamaz")
    private BigDecimal minAdet;
    @DecimalMin(value = "0.00", message = "Maksimum indirim negatif olamaz")
    private BigDecimal maksimumIndirim;
    @Size(max = 50, message = "Kupon kodu en fazla 50 karakter olabilir")
    private String kuponKodu;
    /** TUM_MUSTERILER | YENI_MUSTERI | SADIK_MUSTERI | BORCLU_MUSTERI | PUANLI_MUSTERI */
    private String hedefSegment;
    private Integer oncelik;
    private Boolean birlesebilir;
    private LocalDate gecerliBaslangic;
    private LocalDate gecerliBitis;
    private Boolean aktif;
    private LocalDateTime olusturmaTarihi;
}
