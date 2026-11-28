package com.raspel.erp.service.sistem;

import com.raspel.erp.dto.sistem.AnomaliDTO;
import com.raspel.erp.entity.sistem.AnomaliAtama;
import com.raspel.erp.entity.sistem.Kullanici;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.repository.sistem.AnomaliAtamaRepository;
import com.raspel.erp.repository.sistem.KullaniciRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/** Anomali bulgularinin sorumlu kullaniciya atanmasini yonetir. */
@Service
@RequiredArgsConstructor
public class AnomaliAtamaService {

    private static final java.util.Set<String> ATANABILIR_ROLLER =
            java.util.Set.of("ADMIN", "USER", "MUHASEBE");

    private final AnomaliAtamaRepository atamaRepository;
    private final KullaniciRepository kullaniciRepository;

    @Transactional(readOnly = true)
    public Map<String, AnomaliAtama> atamalariGetir(Long sirketId) {
        if (sirketId == null) return Map.of();
        return atamaRepository.findBySirketId(sirketId).stream()
                .collect(Collectors.toMap(AnomaliAtama::getAnahtar, a -> a, (a, b) -> a));
    }

    @Transactional(readOnly = true)
    public void uygula(Long sirketId, List<AnomaliDTO> anomaliler) {
        if (sirketId == null || anomaliler == null || anomaliler.isEmpty()) return;
        Map<String, AnomaliAtama> atamalar = atamalariGetir(sirketId);
        if (atamalar.isEmpty()) return;
        Set<Long> sorumluIdleri = atamalar.values().stream()
                .map(AnomaliAtama::getSorumluId)
                .collect(Collectors.toSet());
        Map<Long, String> adlar = kullaniciRepository.findAllById(sorumluIdleri).stream()
                .collect(Collectors.toMap(
                        Kullanici::getId,
                        k -> k.getDisplayName() != null ? k.getDisplayName() : k.getUsername(),
                        (a, b) -> a));
        for (AnomaliDTO a : anomaliler) {
            AnomaliAtama atama = atamalar.get(a.getId());
            if (atama != null) {
                a.setSorumluId(atama.getSorumluId());
                a.setSorumluAd(adlar.get(atama.getSorumluId()));
            }
        }
    }

    @Transactional
    public void ata(Long sirketId, String anahtar, Long sorumluId, Long kullaniciId) {
        if (sirketId == null) throw new BusinessException("Sirket baglami bulunamadi");
        if (anahtar == null || anahtar.isBlank()) throw new BusinessException("Anomali anahtari zorunludur");
        if (sorumluId == null) {
            atamaRepository.deleteBySirketIdAndAnahtar(sirketId, anahtar);
            return;
        }
        Kullanici sorumlu = kullaniciRepository.findById(sorumluId)
                .orElseThrow(() -> new BusinessException("Sorumlu kullanici bulunamadi"));
        if (sorumlu.getSirketId() != null && !sirketId.equals(sorumlu.getSirketId())) {
            throw new BusinessException("Sorumlu kullanici bu sirkete ait degil");
        }
        AnomaliAtama atama = atamaRepository.findBySirketIdAndAnahtar(sirketId, anahtar)
                .orElseGet(() -> AnomaliAtama.builder()
                        .sirketId(sirketId)
                        .anahtar(anahtar)
                        .build());
        atama.setSorumluId(sorumluId);
        atamaRepository.save(atama);
    }

    @Transactional
    public void topluAta(Long sirketId, List<String> anahtarlar, Long sorumluId, Long kullaniciId) {
        if (anahtarlar == null || anahtarlar.isEmpty()) return;
        for (String anahtar : anahtarlar) {
            ata(sirketId, anahtar, sorumluId, kullaniciId);
        }
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> sorumlular(Long sirketId) {
        if (sirketId == null) return List.of();
        return kullaniciRepository.findBySirketId(sirketId).stream()
                .filter(k -> !Boolean.FALSE.equals(k.getActive()))
                .filter(k -> k.getRole() != null
                        && ATANABILIR_ROLLER.contains(k.getRole().toUpperCase(java.util.Locale.ROOT)))
                .map(k -> {
                    java.util.Map<String, Object> m = new java.util.LinkedHashMap<>();
                    m.put("id", k.getId());
                    m.put("ad", k.getDisplayName() != null ? k.getDisplayName() : k.getUsername());
                    m.put("rol", k.getRole());
                    return m;
                })
                .collect(Collectors.toList());
    }
}
