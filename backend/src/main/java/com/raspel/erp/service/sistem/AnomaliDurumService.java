package com.raspel.erp.service.sistem;

import com.raspel.erp.dto.sistem.AnomaliDTO;
import com.raspel.erp.entity.sistem.AnomaliDurum;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.repository.sistem.AnomaliDurumRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Anomali bulgularinin kalici inceleme durumunu yonetir.
 * Anahtar deterministik oldugu icin yeniden tarama ayni kaydi gunceller.
 */
@Service
@RequiredArgsConstructor
public class AnomaliDurumService {

    private static final Set<String> GECERLI_DURUMLAR = Set.of("INCELENDI", "YOK_SAYILDI", "ACIK");

    private final AnomaliDurumRepository anomaliDurumRepository;

    @Transactional(readOnly = true)
    public Map<String, AnomaliDurum> durumlariGetir(Long sirketId) {
        if (sirketId == null) return Map.of();
        return anomaliDurumRepository.findBySirketId(sirketId).stream()
                .collect(Collectors.toMap(AnomaliDurum::getAnahtar, d -> d, (a, b) -> a));
    }

    /** Tarama sonucuna kalici durum ve gerekceyi isler. */
    @Transactional(readOnly = true)
    public void uygula(Long sirketId, List<AnomaliDTO> anomaliler) {
        if (sirketId == null || anomaliler == null || anomaliler.isEmpty()) return;
        Map<String, AnomaliDurum> durumlar = durumlariGetir(sirketId);
        for (AnomaliDTO a : anomaliler) {
            AnomaliDurum d = durumlar.get(a.getId());
            if (d != null) {
                a.setDurum("ACIK".equals(d.getDurum()) ? null : d.getDurum());
                a.setDurumSebebi(d.getSebep());
                a.setSnoozeUntil(d.getSnoozeUntil());
            }
        }
    }

    /** Geriye uyumlu kisayol (gerekcesiz). */
    @Transactional
    public void isaretle(Long sirketId, String anahtar, String durum, Long kullaniciId) {
        isaretle(sirketId, anahtar, durum, null, kullaniciId);
    }

    /**
     * Durum isaretler; YOK_SAYILDI icin gerekce zorunludur. ACIK gonderilirse
     * kayit silinir (bulgu yeniden acilir).
     */
    @Transactional
    public void isaretle(Long sirketId, String anahtar, String durum, String sebep, Long kullaniciId) {
        if (sirketId == null) {
            throw new BusinessException("Sirket baglami bulunamadi");
        }
        if (anahtar == null || anahtar.isBlank()) {
            throw new BusinessException("Anomali anahtari zorunludur");
        }
        String d = durum == null ? "" : durum.trim().toUpperCase(java.util.Locale.ROOT);
        if (!GECERLI_DURUMLAR.contains(d)) {
            throw new BusinessException("Gecersiz durum: " + durum);
        }
        if ("ACIK".equals(d)) {
            anomaliDurumRepository.deleteBySirketIdAndAnahtar(sirketId, anahtar);
            return;
        }
        String gerekce = sebep == null ? null : sebep.trim();
        if ("YOK_SAYILDI".equals(d) && (gerekce == null || gerekce.isBlank())) {
            throw new BusinessException("Yok saymak icin gerekce zorunludur");
        }
        AnomaliDurum kayit = anomaliDurumRepository.findBySirketIdAndAnahtar(sirketId, anahtar)
                .orElseGet(() -> AnomaliDurum.builder()
                        .sirketId(sirketId)
                        .anahtar(anahtar)
                        .build());
        kayit.setDurum(d);
        kayit.setSebep(gerekce == null || gerekce.isBlank() ? null : gerekce);
        kayit.setKullaniciId(kullaniciId);
        anomaliDurumRepository.save(kayit);
    }

    @Transactional
    public void topluIsaretle(Long sirketId, List<String> anahtarlar, String durum,
                              String sebep, Long kullaniciId) {
        if (anahtarlar == null || anahtarlar.isEmpty()) return;
        for (String anahtar : anahtarlar) {
            isaretle(sirketId, anahtar, durum, sebep, kullaniciId);
        }
    }

    @Transactional
    public void ertele(Long sirketId, String anahtar, Integer gun, Long kullaniciId) {
        if (sirketId == null) throw new BusinessException("Sirket baglami bulunamadi");
        if (anahtar == null || anahtar.isBlank()) throw new BusinessException("Anomali anahtari zorunludur");
        if (gun == null || gun <= 0) {
            anomaliDurumRepository.findBySirketIdAndAnahtar(sirketId, anahtar).ifPresent(kayit -> {
                kayit.setSnoozeUntil(null);
                anomaliDurumRepository.save(kayit);
            });
            return;
        }
        if (gun > 30) throw new BusinessException("Erteleme en fazla 30 gun olabilir");
        AnomaliDurum kayit = anomaliDurumRepository.findBySirketIdAndAnahtar(sirketId, anahtar)
                .orElseGet(() -> AnomaliDurum.builder()
                        .sirketId(sirketId)
                        .anahtar(anahtar)
                        .durum("ACIK")
                        .build());
        kayit.setSnoozeUntil(java.time.LocalDateTime.now().plusDays(gun));
        kayit.setKullaniciId(kullaniciId);
        anomaliDurumRepository.save(kayit);
    }

    @Transactional
    public void topluErtele(Long sirketId, List<String> anahtarlar, Integer gun, Long kullaniciId) {
        if (anahtarlar == null || anahtarlar.isEmpty()) return;
        for (String anahtar : anahtarlar) {
            ertele(sirketId, anahtar, gun, kullaniciId);
        }
    }
}
