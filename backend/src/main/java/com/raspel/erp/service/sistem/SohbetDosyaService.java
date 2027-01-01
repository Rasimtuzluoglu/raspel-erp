package com.raspel.erp.service.sistem;

import com.raspel.erp.dto.sistem.SohbetDosyaDTO;
import com.raspel.erp.entity.sistem.Kullanici;
import com.raspel.erp.entity.sistem.SohbetDosya;
import com.raspel.erp.entity.sistem.SohbetMesaj;
import com.raspel.erp.entity.sistem.SohbetOda;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.exception.ResourceNotFoundException;
import com.raspel.erp.repository.sistem.KullaniciRepository;
import com.raspel.erp.repository.sistem.SohbetDosyaRepository;
import com.raspel.erp.repository.sistem.SohbetOdaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Sohbet dosya merkezi: yuklenen dosyalarin meta verisini tutar, mesajla
 * eslestirir, listeler ve arsivler. Dosyanin kendisi DosyaDepolamaService'te.
 */
@Service
@RequiredArgsConstructor
public class SohbetDosyaService {

    private final SohbetDosyaRepository dosyaRepository;
    private final SohbetOdaRepository odaRepository;
    private final KullaniciRepository kullaniciRepository;
    private final SohbetErisimService erisimService;
    private final DosyaDepolamaService dosyaDepolama;

    private static final Set<String> GORSEL_UZANTILAR = Set.of(".jpg", ".jpeg", ".png", ".webp", ".gif", ".bmp");
    private static final Set<String> SES_UZANTILAR = Set.of(".webm", ".ogg", ".mp3", ".m4a", ".wav", ".aac", ".mp4");
    private static final Set<String> BELGE_UZANTILAR = Set.of(".doc", ".docx", ".xls", ".xlsx", ".txt", ".csv", ".ppt", ".pptx");

    @Transactional
    public void yuklemeKaydet(String url, Long sirketId, Long odaId, Long kullaniciId,
                              String dosyaAdi, String mime, Long boyut) {
        if (url == null || url.isBlank() || sirketId == null) return;
        String ad = dosyaAdi == null || dosyaAdi.isBlank() ? dosyaAdiFromUrl(url) : dosyaAdi.trim();
        if (ad.length() > 255) ad = ad.substring(0, 255);
        dosyaRepository.save(SohbetDosya.builder()
                .sirketId(sirketId)
                .odaId(odaId)
                .yukleyenKullaniciId(kullaniciId)
                .dosyaAdi(ad)
                .dosyaUrl(url)
                .mimeTipi(mime)
                .boyut(boyut)
                .tur(dosyaTuru(mime, ad))
                .build());
    }

    @Transactional
    public void mesajlaBagla(String dosyaUrl, SohbetMesaj mesaj, Long sirketId) {
        if (dosyaUrl == null || dosyaUrl.isBlank() || mesaj == null || sirketId == null) return;
        try {
            SohbetDosya dosya = dosyaRepository
                    .findFirstBySirketIdAndDosyaUrlAndMesajIdIsNullOrderByIdDesc(sirketId, dosyaUrl)
                    .orElse(null);
            boolean yeni = false;
            if (dosya == null) {
                String ad = mesaj.getMesaj() != null && !mesaj.getMesaj().isBlank()
                        ? mesaj.getMesaj().trim()
                        : dosyaAdiFromUrl(dosyaUrl);
                if (ad.length() > 255) ad = ad.substring(0, 255);
                dosya = SohbetDosya.builder()
                        .sirketId(sirketId)
                        .yukleyenKullaniciId(mesaj.getKullaniciId())
                        .dosyaAdi(ad)
                        .dosyaUrl(dosyaUrl)
                        .tur(dosyaTuru(null, ad))
                        .build();
                yeni = true;
            }
            dosya.setMesajId(mesaj.getId());
            dosya.setOdaId(mesaj.getOdaId());
            if (mesaj.getTur() != null && "SESLI".equalsIgnoreCase(mesaj.getTur())) {
                dosya.setTur("SESLI");
                dosya.setSesSuresiMs(mesaj.getSesSuresiMs());
                if (dosya.getMimeTipi() == null || dosya.getMimeTipi().isBlank()) {
                    dosya.setMimeTipi("audio/webm");
                }
            }
            if (dosya.getYukleyenKullaniciId() == null) dosya.setYukleyenKullaniciId(mesaj.getKullaniciId());
            if (yeni || dosya.getId() == null) {
                dosyaRepository.save(dosya);
            } else {
                dosyaRepository.save(dosya);
            }
        } catch (Exception ignored) {
            // Meta veri baglama basarisizligi mesaj gonderimini engellemez.
        }
    }

    @Transactional
    public void mesajTemizle(Long mesajId) {
        if (mesajId == null) return;
        for (SohbetDosya d : dosyaRepository.findByMesajId(mesajId)) {
            dosyaFizikselSil(d);
        }
        dosyaRepository.deleteByMesajId(mesajId);
    }

    @Transactional
    public void odaTemizle(Long odaId) {
        if (odaId == null) return;
        for (SohbetDosya d : dosyaRepository.findByOdaId(odaId)) {
            dosyaFizikselSil(d);
        }
        dosyaRepository.deleteByOdaId(odaId);
    }

    /**
     * Sohbet dosyasinin fiziksel nesnesini siler. Dosya URL'i
     * /api/uploads/sohbet/<ad> bicimindedir; tenant klasoru sirket bazlidir.
     * Eski kayitlar duz sohbet/ klasorunde olabilecegi icin iki yol da denenir.
     */
    public void dosyaFizikselSil(SohbetDosya dosya) {
        if (dosya == null) return;
        urlFizikselSil(dosya.getSirketId(), dosya.getDosyaUrl());
    }

    public void urlFizikselSil(Long sirketId, String url) {
        String ad = urlDosyaAdi(url);
        if (ad == null || ad.isBlank() || ad.contains("..") || ad.contains("/") || ad.contains("\\")) return;
        if (sirketId != null) {
            try { dosyaDepolama.sil("sohbet/s" + sirketId, ad); } catch (Exception ignored) { }
        }
        try { dosyaDepolama.sil("sohbet", ad); } catch (Exception ignored) { }
    }

    /** Test ve saklama servisi icin URL'den dosya adi (alt klasorsuz). */
    public static String urlDosyaAdi(String url) {
        if (url == null || url.isBlank()) return null;
        String temiz = url.trim();
        int soru = temiz.indexOf('?');
        if (soru >= 0) temiz = temiz.substring(0, soru);
        int hash = temiz.indexOf('#');
        if (hash >= 0) temiz = temiz.substring(0, hash);
        int i = temiz.lastIndexOf('/');
        String ad = i >= 0 ? temiz.substring(i + 1) : temiz;
        return ad.isBlank() ? null : ad;
    }

    @Transactional(readOnly = true)
    public List<SohbetDosyaDTO> dosyalar(Long sirketId, Long kullaniciId, String tur, Long odaId,
                                         Boolean genelOnly, Boolean arsivli, Long yukleyenId,
                                         String q, LocalDate baslangic, LocalDate bitis,
                                         Long cursor, Integer limit) {
        if (sirketId == null) return List.of();
        boolean sadeceGenel = Boolean.TRUE.equals(genelOnly);
        if (odaId != null) {
            SohbetOda oda = odaRepository.findById(odaId)
                    .orElseThrow(() -> new ResourceNotFoundException("Oda", odaId));
            if (!sirketId.equals(oda.getSirketId()) || !erisimService.odaErisimiVar(oda, kullaniciId)) {
                throw new BusinessException("Bu odanin dosyalarina erisim yetkiniz yok");
            }
            sadeceGenel = false;
        }
        Set<Long> erisimli = new HashSet<>(erisimService.erisimliOdaIdleri(sirketId, kullaniciId));
        if (erisimli.isEmpty()) erisimli.add(-1L);
        int boyut = (limit == null || limit <= 0) ? 30 : Math.min(limit, 100);
        String metin = q == null || q.isBlank() ? null : q.trim();
        String turFiltre = tur == null || tur.isBlank() ? null : tur.trim().toUpperCase();
        Instant bas = baslangic == null ? null : baslangic.atStartOfDay(ZoneId.systemDefault()).toInstant();
        Instant bit = bitis == null ? null : bitis.plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant().minusMillis(1);
        boolean odaVar = odaId != null;
        Long odaParam = odaVar ? odaId : -1L;
        boolean turVar = turFiltre != null;
        boolean arsivVar = arsivli != null;
        boolean arsivDeger = Boolean.TRUE.equals(arsivli);
        boolean yukleyenVar = yukleyenId != null;
        Long yukleyenParam = yukleyenVar ? yukleyenId : -1L;
        boolean qVar = metin != null;
        boolean basVar = bas != null;
        Instant basParam = basVar ? bas : Instant.EPOCH;
        boolean bitVar = bit != null;
        Instant bitParam = bitVar ? bit : Instant.parse("9999-12-31T23:59:59Z");
        long cursorEsik = cursor != null ? cursor : Long.MAX_VALUE;
        List<SohbetDosya> kayitlar = dosyaRepository.ara(
                sirketId, odaVar, odaParam, sadeceGenel, erisimli,
                turVar, turVar ? turFiltre : "", arsivVar, arsivDeger,
                yukleyenVar, yukleyenParam, qVar, qVar ? metin : "",
                basVar, basParam, bitVar, bitParam, cursorEsik, PageRequest.of(0, boyut));
        if (kayitlar == null || kayitlar.isEmpty()) return List.of();

        Set<Long> kullaniciIdleri = new HashSet<>();
        Set<Long> odaIdleri = new HashSet<>();
        for (SohbetDosya d : kayitlar) {
            if (d.getYukleyenKullaniciId() != null) kullaniciIdleri.add(d.getYukleyenKullaniciId());
            if (d.getOdaId() != null) odaIdleri.add(d.getOdaId());
        }
        Map<Long, String> kullaniciAdlari = new LinkedHashMap<>();
        if (!kullaniciIdleri.isEmpty()) {
            for (Kullanici k : kullaniciRepository.findAllById(kullaniciIdleri)) kullaniciAdlari.put(k.getId(), k.getDisplayName());
        }
        Map<Long, String> odaAdlari = new LinkedHashMap<>();
        if (!odaIdleri.isEmpty()) {
            for (SohbetOda o : odaRepository.findAllById(odaIdleri)) odaAdlari.put(o.getId(), o.getAd());
        }
        List<SohbetDosyaDTO> sonuc = new ArrayList<>();
        for (SohbetDosya d : kayitlar) {
            sonuc.add(toDTO(d, kullaniciAdlari.get(d.getYukleyenKullaniciId()), odaAdlari.get(d.getOdaId())));
        }
        return sonuc;
    }

    @Transactional
    public SohbetDosyaDTO arsivle(Long id, boolean arsivli, Long sirketId, Long kullaniciId) {
        SohbetDosya dosya = dosyaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Dosya", id));
        if (sirketId == null || !sirketId.equals(dosya.getSirketId())) {
            throw new BusinessException("Bu dosyaya erisim yetkiniz yok");
        }
        SohbetOda oda = null;
        if (dosya.getOdaId() != null) {
            oda = odaRepository.findById(dosya.getOdaId()).orElse(null);
            if (oda == null || !sirketId.equals(oda.getSirketId()) || !erisimService.odaErisimiVar(oda, kullaniciId)) {
                throw new BusinessException("Bu dosyaya erisim yetkiniz yok");
            }
        }
        boolean yetkili = (dosya.getYukleyenKullaniciId() != null
                && dosya.getYukleyenKullaniciId().equals(kullaniciId))
                || erisimService.adminMi(kullaniciId)
                || (oda != null && erisimService.odaYoneticisiMi(oda, oda.getId(), kullaniciId));
        if (!yetkili) {
            throw new BusinessException("Bu dosyayi arsivleme yetkiniz yok");
        }
        dosya.setArsivli(arsivli);
        dosya.setArsivleyenKullaniciId(arsivli ? kullaniciId : null);
        dosya.setArsivTarihi(arsivli ? Instant.now() : null);
        dosya = dosyaRepository.save(dosya);
        String kullaniciAd = null;
        if (dosya.getYukleyenKullaniciId() != null) {
            kullaniciAd = kullaniciRepository.findById(dosya.getYukleyenKullaniciId())
                    .map(Kullanici::getDisplayName).orElse(null);
        }
        String odaAd = oda != null ? oda.getAd() : null;
        return toDTO(dosya, kullaniciAd, odaAd);
    }

    private SohbetDosyaDTO toDTO(SohbetDosya d, String yukleyenAd, String odaAd) {
        return SohbetDosyaDTO.builder()
                .id(d.getId())
                .sirketId(d.getSirketId())
                .odaId(d.getOdaId())
                .odaAd(odaAd)
                .mesajId(d.getMesajId())
                .yukleyenKullaniciId(d.getYukleyenKullaniciId())
                .yukleyenKullaniciAd(yukleyenAd)
                .dosyaAdi(d.getDosyaAdi())
                .dosyaUrl(d.getDosyaUrl())
                .mimeTipi(d.getMimeTipi())
                .boyut(d.getBoyut())
                .tur(d.getTur())
                .sesSuresiMs(d.getSesSuresiMs())
                .arsivli(Boolean.TRUE.equals(d.getArsivli()))
                .arsivleyenKullaniciId(d.getArsivleyenKullaniciId())
                .arsivTarihi(d.getArsivTarihi())
                .olusturmaTarihi(d.getOlusturmaTarihi())
                .build();
    }

    public static String dosyaTuru(String mime, String dosyaAdi) {
        String ext = uzanti(dosyaAdi);
        String m = mime == null ? "" : mime.toLowerCase();
        if (m.startsWith("image/") || GORSEL_UZANTILAR.contains(ext)) return "GORSEL";
        if (m.startsWith("audio/") || m.startsWith("video/webm") || SES_UZANTILAR.contains(ext)) return "SESLI";
        if ("application/pdf".equals(m) || ".pdf".equals(ext)) return "PDF";
        if (BELGE_UZANTILAR.contains(ext) || m.contains("word") || m.contains("excel") || m.contains("spreadsheet")
                || m.startsWith("text/")) return "BELGE";
        return "DIGER";
    }

    private static String uzanti(String ad) {
        if (ad == null) return "";
        int i = ad.lastIndexOf('.');
        return i < 0 ? "" : ad.substring(i).toLowerCase();
    }

    private static String dosyaAdiFromUrl(String url) {
        if (url == null) return "dosya";
        int i = url.lastIndexOf('/');
        String ad = i >= 0 ? url.substring(i + 1) : url;
        return ad.isBlank() ? "dosya" : ad;
    }
}
