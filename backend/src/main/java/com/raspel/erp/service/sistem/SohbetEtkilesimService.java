package com.raspel.erp.service.sistem;

import com.raspel.erp.dto.sistem.SohbetAramaSonucDTO;
import com.raspel.erp.dto.sistem.SohbetOkuyanDTO;
import com.raspel.erp.dto.sistem.SohbetOkuyanSayilariIstekDTO;
import com.raspel.erp.dto.sistem.SohbetSabitlemeDTO;
import com.raspel.erp.entity.sistem.Kullanici;
import com.raspel.erp.entity.sistem.SohbetGenelOkuma;
import com.raspel.erp.entity.sistem.SohbetMesaj;
import com.raspel.erp.entity.sistem.SohbetOda;
import com.raspel.erp.entity.sistem.SohbetOdaUye;
import com.raspel.erp.entity.sistem.SohbetSabitleme;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.exception.ResourceNotFoundException;
import com.raspel.erp.repository.sistem.KullaniciRepository;
import com.raspel.erp.repository.sistem.SohbetGenelOkumaRepository;
import com.raspel.erp.repository.sistem.SohbetMesajRepository;
import com.raspel.erp.repository.sistem.SohbetOdaRepository;
import com.raspel.erp.repository.sistem.SohbetOdaUyeRepository;
import com.raspel.erp.repository.sistem.SohbetSabitlemeRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Mesaj sabitleme, okundu bilgisi (kimler gordu) ve mesaj arama.
 * Okundu bilgisi icin yeni tablo acilmaz; mevcut son_okuma / son_okunan_id
 * isaretleri kullanilir.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class SohbetEtkilesimService {

    private static final int MAKS_SABIT = 10;

    private final SohbetOdaRepository odaRepository;
    private final SohbetOdaUyeRepository uyeRepository;
    private final SohbetMesajRepository mesajRepository;
    private final SohbetGenelOkumaRepository genelOkumaRepository;
    private final SohbetSabitlemeRepository sabitlemeRepository;
    private final KullaniciRepository kullaniciRepository;
    private final SohbetErisimService erisimService;
    private final SimpMessagingTemplate messagingTemplate;

    // ---------------- Sabitleme ----------------

    @Transactional(readOnly = true)
    public List<SohbetSabitlemeDTO> sabitler(Long odaId, Long sirketId, Long kullaniciId) {
        SohbetOda oda = erisilebilirOda(odaId, sirketId, kullaniciId);
        List<SohbetSabitleme> sabitler = sabitlemeRepository.findByOdaIdOrderByOlusturmaTarihiAscIdAsc(odaId);
        if (sabitler.isEmpty()) return List.of();
        Set<Long> mesajIdleri = new HashSet<>();
        Set<Long> kullaniciIdleri = new HashSet<>();
        for (SohbetSabitleme s : sabitler) {
            mesajIdleri.add(s.getMesajId());
            if (s.getSabitleyenKullaniciId() != null) kullaniciIdleri.add(s.getSabitleyenKullaniciId());
        }
        Map<Long, SohbetMesaj> mesajMap = new HashMap<>();
        for (SohbetMesaj m : mesajRepository.findAllById(mesajIdleri)) mesajMap.put(m.getId(), m);
        Map<Long, String> adlar = kullaniciAdlari(kullaniciIdleri);
        List<SohbetSabitlemeDTO> sonuc = new ArrayList<>();
        for (SohbetSabitleme s : sabitler) {
            SohbetMesaj m = mesajMap.get(s.getMesajId());
            if (m == null) continue;
            sonuc.add(toSabitlemeDTO(s, m, adlar.get(s.getSabitleyenKullaniciId())));
        }
        return sonuc;
    }

    @Transactional
    public SohbetSabitlemeDTO sabitle(Long odaId, Long mesajId, Long sirketId, Long kullaniciId) {
        SohbetOda oda = yonetilenOda(odaId, sirketId, kullaniciId);
        if (mesajId == null) throw new BusinessException("Sabitlenecek mesaj belirtilmedi");
        SohbetMesaj mesaj = mesajRepository.findById(mesajId)
                .orElseThrow(() -> new ResourceNotFoundException("Mesaj", mesajId));
        if (!oda.getSirketId().equals(mesaj.getSirketId()) || mesaj.getOdaId() == null || !mesaj.getOdaId().equals(odaId)) {
            throw new BusinessException("Mesaj bu odaya ait degil");
        }
        SohbetSabitleme mevcut = sabitlemeRepository.findByOdaIdAndMesajId(odaId, mesajId).orElse(null);
        if (mevcut != null) {
            return toSabitlemeDTO(mevcut, mesaj, kullaniciAdi(mevcut.getSabitleyenKullaniciId()));
        }
        if (sabitlemeRepository.countByOdaId(odaId) >= MAKS_SABIT) {
            throw new BusinessException("Bir kanalda en fazla " + MAKS_SABIT + " mesaj sabitlenebilir");
        }
        SohbetSabitleme kayit = sabitlemeRepository.save(SohbetSabitleme.builder()
                .sirketId(sirketId)
                .odaId(odaId)
                .mesajId(mesajId)
                .sabitleyenKullaniciId(kullaniciId)
                .build());
        String ad = kullaniciAdi(kullaniciId);
        SohbetSabitlemeDTO dto = toSabitlemeDTO(kayit, mesaj, ad);
        yayinla(oda.getSirketId(), odaId, Map.of("eylem", "EKLE", "sabitleme", dto));
        return dto;
    }

    @Transactional
    public void sabitleKaldir(Long odaId, Long mesajId, Long sirketId, Long kullaniciId) {
        SohbetOda oda = yonetilenOda(odaId, sirketId, kullaniciId);
        SohbetSabitleme mevcut = sabitlemeRepository.findByOdaIdAndMesajId(odaId, mesajId).orElse(null);
        if (mevcut == null) return;
        sabitlemeRepository.delete(mevcut);
        yayinla(oda.getSirketId(), odaId, Map.of("eylem", "CIKAR", "mesajId", mesajId));
    }

    // ---------------- Okundu bilgisi ----------------

    @Transactional(readOnly = true)
    public List<SohbetOkuyanDTO> okuyanlar(Long mesajId, Long sirketId, Long kullaniciId) {
        SohbetMesaj mesaj = erisilebilirMesaj(mesajId, sirketId, kullaniciId);
        List<SohbetOkuyanDTO> sonuc = new ArrayList<>();
        if (mesaj.getOdaId() != null) {
            List<SohbetOdaUye> uyeler = uyeRepository.findByOdaId(mesaj.getOdaId());
            Set<Long> idler = new HashSet<>();
            Map<Long, Instant> okumalar = new LinkedHashMap<>();
            for (SohbetOdaUye u : uyeler) {
                if (u.getKullaniciId() == null || u.getKullaniciId().equals(mesaj.getKullaniciId())) continue;
                if (u.getSonOkuma() == null) continue;
                if (mesaj.getOlusturmaTarihi() != null
                        && u.getSonOkuma().isBefore(mesaj.getOlusturmaTarihi())) continue;
                idler.add(u.getKullaniciId());
                okumalar.put(u.getKullaniciId(), u.getSonOkuma());
            }
            Map<Long, Kullanici> kullanicilar = kullanicilar(idler);
            for (Map.Entry<Long, Instant> e : okumalar.entrySet()) {
                Kullanici k = kullanicilar.get(e.getKey());
                if (k == null) continue;
                sonuc.add(SohbetOkuyanDTO.builder()
                        .kullaniciId(k.getId())
                        .kullaniciAd(k.getDisplayName())
                        .avatarUrl(k.getAvatarUrl())
                        .okumaTarihi(e.getValue())
                        .build());
            }
        } else {
            List<SohbetGenelOkuma> okumalar = genelOkumaRepository.findBySirketId(sirketId);
            Map<Long, Instant> okuyanlar = new LinkedHashMap<>();
            Set<Long> idler = new HashSet<>();
            for (SohbetGenelOkuma o : okumalar) {
                if (o.getKullaniciId() == null || o.getKullaniciId().equals(mesaj.getKullaniciId())) continue;
                if (o.getSonOkunanId() == null || mesaj.getId() == null || o.getSonOkunanId() < mesaj.getId()) continue;
                idler.add(o.getKullaniciId());
                okuyanlar.put(o.getKullaniciId(), o.getGuncellemeTarihi());
            }
            Map<Long, Kullanici> kullanicilar = kullanicilar(idler);
            for (Map.Entry<Long, Instant> e : okuyanlar.entrySet()) {
                Kullanici k = kullanicilar.get(e.getKey());
                if (k == null) continue;
                sonuc.add(SohbetOkuyanDTO.builder()
                        .kullaniciId(k.getId())
                        .kullaniciAd(k.getDisplayName())
                        .avatarUrl(k.getAvatarUrl())
                        .okumaTarihi(e.getValue())
                        .build());
            }
        }
        sonuc.sort(Comparator.comparing(SohbetOkuyanDTO::getKullaniciAd, Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER)));
        return sonuc;
    }

    @Transactional(readOnly = true)
    public Map<Long, Integer> okuyanSayilari(SohbetOkuyanSayilariIstekDTO istek, Long sirketId, Long kullaniciId) {
        Map<Long, Integer> sonuc = new LinkedHashMap<>();
        if (istek == null || istek.getMesajIdler() == null || istek.getMesajIdler().isEmpty()) return sonuc;
        List<Long> idler = istek.getMesajIdler().stream().filter(java.util.Objects::nonNull).distinct().limit(200).toList();
        if (idler.isEmpty()) return sonuc;
        Long odaId = istek.getOdaId();
        if (odaId != null) {
            erisilebilirOda(odaId, sirketId, kullaniciId);
        }
        List<SohbetMesaj> mesajlar = mesajRepository.findByIdInAndScope(
                idler, sirketId, odaId == null, odaId != null ? odaId : -1L);
        if (mesajlar.isEmpty()) return sonuc;
        if (odaId != null) {
            List<SohbetOdaUye> uyeler = uyeRepository.findByOdaId(odaId);
            for (SohbetMesaj m : mesajlar) {
                int sayi = 0;
                if (m.getOlusturmaTarihi() != null) {
                    for (SohbetOdaUye u : uyeler) {
                        if (u.getKullaniciId() == null || u.getKullaniciId().equals(m.getKullaniciId())) continue;
                        if (u.getSonOkuma() != null && !u.getSonOkuma().isBefore(m.getOlusturmaTarihi())) sayi++;
                    }
                }
                sonuc.put(m.getId(), sayi);
            }
        } else {
            List<SohbetGenelOkuma> okumalar = genelOkumaRepository.findBySirketId(sirketId);
            for (SohbetMesaj m : mesajlar) {
                int sayi = 0;
                for (SohbetGenelOkuma o : okumalar) {
                    if (o.getKullaniciId() == null || o.getKullaniciId().equals(m.getKullaniciId())) continue;
                    if (o.getSonOkunanId() != null && m.getId() != null && o.getSonOkunanId() >= m.getId()) sayi++;
                }
                sonuc.put(m.getId(), sayi);
            }
        }
        return sonuc;
    }

    // ---------------- Arama ----------------

    @Transactional(readOnly = true)
    public List<SohbetAramaSonucDTO> ara(String q, Long odaId, Boolean genelOnly, Long gonderenId,
                                         LocalDate baslangic, LocalDate bitis, String tur, Boolean icNot,
                                         Long cursor, Integer limit, Long sirketId, Long kullaniciId) {
        if (sirketId == null || kullaniciId == null) return List.of();
        if (q == null || q.isBlank()) throw new BusinessException("Arama metni bos olamaz");
        String metin = q.trim();
        if (metin.length() > 100) metin = metin.substring(0, 100);
        int boyut = (limit == null || limit <= 0) ? 30 : Math.min(limit, 100);
        boolean sadeceGenel = Boolean.TRUE.equals(genelOnly) && odaId == null;
        List<Long> erisimli;
        if (odaId != null) {
            erisilebilirOda(odaId, sirketId, kullaniciId);
            erisimli = List.of(-1L);
        } else {
            Set<Long> idSet = erisimService.erisimliOdaIdleri(sirketId, kullaniciId);
            if (idSet.isEmpty()) idSet.add(-1L);
            erisimli = new ArrayList<>(idSet);
        }
        Instant bas = baslangic == null ? null : baslangic.atStartOfDay(ZoneId.systemDefault()).toInstant();
        Instant bit = bitis == null ? null : bitis.plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant().minusMillis(1);
        String turFiltre = tur == null || tur.isBlank() ? null : tur.trim().toUpperCase();
        boolean odaVar = odaId != null;
        Long odaParam = odaVar ? odaId : -1L;
        boolean gonderenVar = gonderenId != null;
        Long gonderenParam = gonderenVar ? gonderenId : -1L;
        boolean turVar = turFiltre != null;
        boolean icNotVar = icNot != null;
        boolean icNotDeger = Boolean.TRUE.equals(icNot);
        boolean basVar = bas != null;
        Instant basParam = basVar ? bas : Instant.EPOCH;
        boolean bitVar = bit != null;
        Instant bitParam = bitVar ? bit : Instant.parse("9999-12-31T23:59:59Z");
        long cursorEsik = cursor != null ? cursor : Long.MAX_VALUE;
        List<SohbetMesaj> mesajlar = mesajRepository.ara(
                sirketId, metin, odaVar, odaParam, sadeceGenel, erisimli,
                gonderenVar, gonderenParam, turVar, turVar ? turFiltre : "",
                icNotVar, icNotDeger, basVar, basParam, bitVar, bitParam,
                cursorEsik, PageRequest.of(0, boyut));
        if (mesajlar == null || mesajlar.isEmpty()) return List.of();
        Set<Long> odaIdleri = new HashSet<>();
        for (SohbetMesaj m : mesajlar) if (m.getOdaId() != null) odaIdleri.add(m.getOdaId());
        Map<Long, String> odaAdlari = new HashMap<>();
        if (!odaIdleri.isEmpty()) {
            for (SohbetOda o : odaRepository.findAllById(odaIdleri)) odaAdlari.put(o.getId(), o.getAd());
        }
        List<SohbetAramaSonucDTO> sonuc = new ArrayList<>();
        for (SohbetMesaj m : mesajlar) {
            sonuc.add(SohbetAramaSonucDTO.builder()
                    .id(m.getId())
                    .odaId(m.getOdaId())
                    .odaAd(m.getOdaId() == null ? null : odaAdlari.get(m.getOdaId()))
                    .kullaniciId(m.getKullaniciId())
                    .kullaniciAd(m.getKullaniciAd())
                    .mesaj(m.getMesaj())
                    .dosyaUrl(m.getDosyaUrl())
                    .tur(m.getTur())
                    .icNot(m.isIcNot())
                    .olusturmaTarihi(m.getOlusturmaTarihi())
                    .build());
        }
        return sonuc;
    }

    // ---------------- Yardimcilar ----------------

    private SohbetOda erisilebilirOda(Long odaId, Long sirketId, Long kullaniciId) {
        if (odaId == null) throw new BusinessException("Oda belirtilmedi");
        SohbetOda oda = odaRepository.findById(odaId)
                .orElseThrow(() -> new ResourceNotFoundException("Oda", odaId));
        if (sirketId == null || !sirketId.equals(oda.getSirketId())) {
            throw new BusinessException("Bu odaya erisim yetkiniz yok");
        }
        if (!erisimService.odaErisimiVar(oda, kullaniciId)) {
            throw new BusinessException("Bu odaya erisim yetkiniz yok");
        }
        return oda;
    }

    private SohbetOda yonetilenOda(Long odaId, Long sirketId, Long kullaniciId) {
        SohbetOda oda = erisilebilirOda(odaId, sirketId, kullaniciId);
        if (!erisimService.odaYoneticisiMi(oda, odaId, kullaniciId)) {
            throw new BusinessException("Bu odada islem yapmak icin yonetici olmalisiniz");
        }
        return oda;
    }

    private SohbetMesaj erisilebilirMesaj(Long mesajId, Long sirketId, Long kullaniciId) {
        if (mesajId == null) throw new BusinessException("Mesaj belirtilmedi");
        SohbetMesaj mesaj = mesajRepository.findById(mesajId)
                .orElseThrow(() -> new ResourceNotFoundException("Mesaj", mesajId));
        if (sirketId == null || !sirketId.equals(mesaj.getSirketId())) {
            throw new BusinessException("Bu mesaja erisim yetkiniz yok");
        }
        if (mesaj.getOdaId() != null) {
            erisilebilirOda(mesaj.getOdaId(), sirketId, kullaniciId);
        }
        return mesaj;
    }

    private SohbetSabitlemeDTO toSabitlemeDTO(SohbetSabitleme s, SohbetMesaj m, String sabitleyenAd) {
        return SohbetSabitlemeDTO.builder()
                .id(s.getId())
                .odaId(s.getOdaId())
                .mesajId(s.getMesajId())
                .mesaj(m != null ? m.getMesaj() : null)
                .dosyaUrl(m != null ? m.getDosyaUrl() : null)
                .kullaniciId(m != null ? m.getKullaniciId() : null)
                .kullaniciAd(m != null ? m.getKullaniciAd() : null)
                .sabitleyenKullaniciId(s.getSabitleyenKullaniciId())
                .sabitleyenAd(sabitleyenAd)
                .olusturmaTarihi(s.getOlusturmaTarihi())
                .build();
    }

    private void yayinla(Long sirketId, Long odaId, Object govde) {
        try {
            if (sirketId != null && odaId != null) {
                messagingTemplate.convertAndSend("/topic/sohbet/oda/" + sirketId + "/" + odaId + "/sabitleme", govde);
            }
        } catch (Exception e) {
            log.warn("Sabitleme olayi yayinlanamadi: {}", e.getMessage());
        }
    }

    private Map<Long, String> kullaniciAdlari(Collection<Long> idler) {
        Map<Long, String> sonuc = new HashMap<>();
        if (idler == null || idler.isEmpty()) return sonuc;
        for (Kullanici k : kullaniciRepository.findAllById(idler)) sonuc.put(k.getId(), k.getDisplayName());
        return sonuc;
    }

    private Map<Long, Kullanici> kullanicilar(Collection<Long> idler) {
        Map<Long, Kullanici> sonuc = new HashMap<>();
        if (idler == null || idler.isEmpty()) return sonuc;
        for (Kullanici k : kullaniciRepository.findAllById(idler)) sonuc.put(k.getId(), k);
        return sonuc;
    }

    private String kullaniciAdi(Long id) {
        if (id == null) return null;
        return kullaniciRepository.findById(id).map(Kullanici::getDisplayName).orElse(null);
    }
}
