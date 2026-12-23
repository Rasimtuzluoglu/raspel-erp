package com.raspel.erp.dto.envanter;

import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StokSayimDTO {
    private Long id;
    private LocalDate tarih;
    private Long stokId;
    private String stokAdi;
    /** Sayımın yapıldığı depo; boş ise toplam stok sayımı. */
    private Long depoId;
    private BigDecimal beklenenMiktar;
    private BigDecimal sayilanMiktar;
    private BigDecimal fark;
    private String durum;
    private Long sirketId;
    private Long oturumId;
    private Boolean sayildi;
    private String aciklama;
    private LocalDateTime olusturmaTarihi;
    /** Barkod taramasinda terazi barkodu cozumlendiyse true (kalici alan degil). */
    private Boolean terazi;
    private String pluKodu;
}
