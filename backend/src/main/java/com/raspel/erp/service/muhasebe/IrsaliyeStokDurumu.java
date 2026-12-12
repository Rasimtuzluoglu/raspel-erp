package com.raspel.erp.service.muhasebe;

import com.raspel.erp.entity.muhasebe.Irsaliye;
import com.raspel.erp.repository.envanter.StokHareketRepository;
import com.raspel.erp.repository.muhasebe.IrsaliyeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Set;

/**
 * İrsaliyenin stok etkisinin işlenip işlenmediğine dair <b>tek doğruluk kaynağı</b>.
 *
 * <p>İrsaliye yaşam döngüsünde stok çıkışı/girişi sevk anında yapılır
 * ({@code SEVK_EDILDI}); teslim ({@code TESLIM_EDILDI}) stok etkisini değiştirmez.
 * Bu yüzden bu iki durumdaki bir irsaliyeden fatura kesilirse stok ikinci kez
 * düşülmemelidir.
 *
 * <p>Durum alanı tek başına yeterli olmayabilir (eski kayıtlar, kısmi geçişler).
 * Bu nedenle {@code StokHareket(kaynakTip=IRSALIYE, kaynakId)} kanıtı da dikkate
 * alınır: sevk hareketi ile iptal ters kaydı birbirini götürdüğü için
 * <b>net</b> miktar sıfırdan farklıysa stok hâlâ irsaliye tarafından işlenmiştir.
 */
@Component
@RequiredArgsConstructor
public class IrsaliyeStokDurumu {

    /** Stok hareketi üreten irsaliye durumları (sevk/teslim). */
    private static final Set<String> STOK_ISLENEN_DURUMLAR = Set.of("SEVK_EDILDI", "TESLIM_EDILDI");

    /**
     * V169 öncesi yaşam döngüsündeki durum adı. Yalnızca geriye uyum için
     * tanınır; yeni kayıtlar bu değeri kullanmaz.
     */
    public static final String ESKI_KESILDI = "KESILDI";

    private static final String KAYNAK_TIP_IRSALIYE = "IRSALIYE";

    private final IrsaliyeRepository irsaliyeRepository;
    private final StokHareketRepository stokHareketRepository;

    /** İrsaliye kaydı üzerinden stok işlenmiş mi? */
    public boolean stokIslenmis(Irsaliye irsaliye) {
        if (irsaliye == null) return false;
        if (stokIslenenDurum(irsaliye.getDurum())) return true;
        return hareketKanitiVar(irsaliye.getId());
    }

    /** İrsaliye id'si üzerinden stok işlenmiş mi? (Kayıt yoksa false.) */
    public boolean stokIslenmis(Long irsaliyeId) {
        if (irsaliyeId == null) return false;
        return irsaliyeRepository.findById(irsaliyeId)
                .map(this::stokIslenmis)
                .orElse(false);
    }

    /** Durum adı stok hareketi üretmiş bir yaşam döngüsü adımını mı gösteriyor? */
    public static boolean stokIslenenDurum(String durum) {
        if (durum == null) return false;
        return STOK_ISLENEN_DURUMLAR.contains(durum) || ESKI_KESILDI.equals(durum);
    }

    /**
     * İrsaliye kaynaklı hareketlerin net miktarı sıfırdan farklıysa stok etkisi
     * hâlâ geçerlidir. Sevk + iptal ters kaydı birbirini götürür (net = 0).
     */
    private boolean hareketKanitiVar(Long irsaliyeId) {
        if (irsaliyeId == null) return false;
        BigDecimal net = stokHareketRepository.netMiktarByKaynak(KAYNAK_TIP_IRSALIYE, irsaliyeId);
        return net != null && net.signum() != 0;
    }
}
