package com.raspel.erp.service.sistem;

import com.raspel.erp.config.security.YetkiKontrol;
import com.raspel.erp.entity.sistem.Kullanici;
import com.raspel.erp.entity.sistem.SohbetOda;
import com.raspel.erp.entity.sistem.SohbetOdaUye;
import com.raspel.erp.repository.sistem.KullaniciRepository;
import com.raspel.erp.repository.sistem.SohbetOdaRepository;
import com.raspel.erp.repository.sistem.SohbetOdaUyeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Sohbet odalari icin ortak erisim/gizlilik ve modul yetkisi kontrolleri.
 */
@Service
@RequiredArgsConstructor
public class SohbetErisimService {

    private final KullaniciRepository kullaniciRepository;
    private final SohbetOdaRepository odaRepository;
    private final SohbetOdaUyeRepository uyeRepository;
    private final YetkiKontrol yetkiKontrol;

    public boolean adminMi(Long kullaniciId) {
        if (kullaniciId == null) return false;
        return kullaniciRepository.findById(kullaniciId)
                .map(k -> "ADMIN".equalsIgnoreCase(k.getRole()))
                .orElse(false);
    }

    public boolean uyeMi(Long odaId, Long kullaniciId) {
        return odaId != null && kullaniciId != null
                && uyeRepository.existsByOdaIdAndKullaniciId(odaId, kullaniciId);
    }

    public boolean konuYetkisiVar(Long kullaniciId, String baglamTuru) {
        if (kullaniciId == null || baglamTuru == null) return false;
        if ("GOREV".equalsIgnoreCase(baglamTuru.trim())) return true;
        String kod = switch (baglamTuru.trim().toUpperCase()) {
            case "FATURA" -> "FATURA_READ";
            case "CARI_HESAP" -> "CARI_READ";
            case "SIPARIS" -> "SIPARIS_READ";
            case "TEKLIF" -> "SIPARIS_READ";
            case "IRSALIYE" -> "IRSALIYE_READ";
            default -> null;
        };
        if (kod == null) return false;
        if (adminMi(kullaniciId)) return true;
        return yetkiKontrol.kullaniciYetkisiVar(kullaniciId, kod);
    }

    public boolean odaYoneticisiMi(SohbetOda oda, Long odaId, Long kullaniciId) {
        if (oda == null || kullaniciId == null) return false;
        if (adminMi(kullaniciId)) return true;
        if (oda.getOlusturanKullaniciId() != null && oda.getOlusturanKullaniciId().equals(kullaniciId)) {
            return true;
        }
        Long id = odaId != null ? odaId : oda.getId();
        return uyeRepository.findByOdaIdAndKullaniciId(id, kullaniciId)
                .map(u -> "OWNER".equalsIgnoreCase(u.getRol()) || "ADMIN".equalsIgnoreCase(u.getRol()))
                .orElse(false);
    }

    /**
     * Odaya erisim (mesaj okuma/gonderme, dosya listeleme): KONU odasinda modul
     * yetkisi; tum odalarda uyelik veya global ADMIN. (Mevcut uyeKontrol davranisi.)
     */
    public boolean odaErisimiVar(SohbetOda oda, Long kullaniciId) {
        if (oda == null || kullaniciId == null) return false;
        if (oda.getId() == null) return false;
        if ("KONU".equalsIgnoreCase(oda.getTur()) && !konuYetkisiVar(kullaniciId, oda.getBaglamTuru())) {
            return false;
        }
        return adminMi(kullaniciId) || uyeMi(oda.getId(), kullaniciId);
    }

    /**
     * Oda listesinde gorunurluk: ozel odalar yalniz uyelere (departman odalari
     * yoneticilere de) gorunur; KONU odalari modul yetkisi ister.
     */
    public boolean odaGorunurMu(SohbetOda oda, boolean uyeMi, Long kullaniciId) {
        if (oda == null) return false;
        if ("KONU".equalsIgnoreCase(oda.getTur()) && !konuYetkisiVar(kullaniciId, oda.getBaglamTuru())) {
            return false;
        }
        if (!oda.isOzel()) return true;
        if (uyeMi) return true;
        return "DEPARTMAN".equalsIgnoreCase(oda.getTur()) && adminMi(kullaniciId);
    }

    /** Kullanicinin mesajlarini arayabilecegi / dosyalarini gorebilecegi oda id'leri. */
    public Set<Long> erisimliOdaIdleri(Long sirketId, Long kullaniciId) {
        Set<Long> sonuc = new HashSet<>();
        if (sirketId == null || kullaniciId == null) return sonuc;
        List<SohbetOda> odalar = odaRepository.findBySirketIdOrderByAd(sirketId);
        List<SohbetOdaUye> uyelikler = uyeRepository.findByKullaniciId(kullaniciId);
        Set<Long> uyeOdaIdleri = new HashSet<>();
        for (SohbetOdaUye u : uyelikler) uyeOdaIdleri.add(u.getOdaId());
        boolean admin = adminMi(kullaniciId);
        for (SohbetOda oda : odalar) {
            if (!admin && !uyeOdaIdleri.contains(oda.getId())) continue;
            if ("KONU".equalsIgnoreCase(oda.getTur()) && !konuYetkisiVar(kullaniciId, oda.getBaglamTuru())) continue;
            sonuc.add(oda.getId());
        }
        return sonuc;
    }
}
