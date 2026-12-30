package com.raspel.erp.dto.finans;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.math.BigDecimal;

/**
 * Banka ekstresi eşleşmeyen bir satırın deftere işlenmesi isteği.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BankaHareketiIslemIstek {

    /** CARI_TAHSILAT | CARI_ODEME | MASRAF | BANKA_GELIRI | VIRMAN */
    @NotBlank(message = "İşlem tipi zorunludur")
    private String islemTipi;

    /** CARI_TAHSILAT/CARI_ODEME için cari hesap. */
    private Long cariId;

    /** Opsiyonel bağlı fatura. */
    private Long faturaId;

    @Size(max = 100, message = "Kategori en fazla 100 karakter olabilir")
    private String kategori;

    @Size(max = 500, message = "Açıklama en fazla 500 karakter olabilir")
    private String aciklama;

    @DecimalMin(value = "0", message = "KDV oranı negatif olamaz")
    @DecimalMax(value = "100", message = "KDV oranı en fazla 100 olabilir")
    @Digits(integer = 3, fraction = 2, message = "KDV oranı en fazla 2 ondalık basamak olabilir")
    private BigDecimal kdvOrani;

    /** VIRMAN için hedef tür: BANKA | KASA */
    private String hedefTur;

    /** VIRMAN için hedef hesap kimliği. */
    private Long hedefId;
}
