package com.raspel.erp.service.sistem;

import com.raspel.erp.dto.sistem.AjandaGorevDTO;
import com.raspel.erp.dto.sistem.SohbetBaglantilariDTO;
import com.raspel.erp.dto.sistem.SohbetGorevDTO;
import com.raspel.erp.dto.sistem.SohbetGorevIstekDTO;
import com.raspel.erp.dto.sistem.SohbetHatirlaticiDTO;
import com.raspel.erp.dto.sistem.SohbetHatirlaticiIstekDTO;
import com.raspel.erp.entity.sistem.AjandaGorev;
import com.raspel.erp.entity.sistem.AjandaHatirlatici;
import com.raspel.erp.entity.sistem.Kullanici;
import com.raspel.erp.entity.sistem.SohbetMesaj;
import com.raspel.erp.entity.sistem.SohbetMesajBaglanti;
import com.raspel.erp.entity.sistem.SohbetOda;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.exception.ResourceNotFoundException;
import com.raspel.erp.repository.sistem.AjandaGorevRepository;
import com.raspel.erp.repository.sistem.AjandaHatirlaticiRepository;
import com.raspel.erp.repository.sistem.KullaniciRepository;
import com.raspel.erp.repository.sistem.SohbetMesajBaglantiRepository;
import com.raspel.erp.repository.sistem.SohbetMesajRepository;
import com.raspel.erp.repository.sistem.SohbetOdaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Mesajdan ajanda gorevi/hatirlaticisi olusturma, bagli gorev durumunu
 * takip etme. Ajanda kayitlarini mevcut Ajanda servis/repolari uzerinden yonetir.
 */
@Service
@RequiredArgsConstructor
public class SohbetEylemService {

    private static final Set<String> ONCELIKLER = Set.of("DUSUK", "ORTA", "YUKSEK");

    private final SohbetMesajRepository mesajRepository;
    private final SohbetMesajBaglantiRepository baglantiRepository;
    private final SohbetOdaRepository odaRepository;
    private final KullaniciRepository kullaniciRepository;
    private final AjandaGorevRepository ajandaGorevRepository;
    private final AjandaHatirlaticiRepository ajandaHatirlaticiRepository;
    private final AjandaService ajandaService;
    private final SohbetErisimService erisimService;

    @Transactional
    public SohbetGorevDTO gorevOlustur(Long mesajId, SohbetGorevIstekDTO istek, Long sirketId, Long kullaniciId) {
        SohbetMesaj mesaj = erisilebilirMesaj(mesajId, sirketId, kullaniciId);
        SohbetGorevIstekDTO req = istek != null ? istek : new SohbetGorevIstekDTO();
        Kullanici atanan = hedefKullanici(req.getKullaniciId() != null ? req.getKullaniciId() : kullaniciId, sirketId);
        String baslik = baslikCoz(req.getBaslik(), mesaj);
        String aciklama = req.getAciklama();
        if (aciklama != null && aciklama.length() > 2000) {
            throw new BusinessException("Gorev aciklamasi en fazla 2000 karakter olabilir");
        }
        String oncelik = req.getOncelik() == null || req.getOncelik().isBlank()
                ? "ORTA" : req.getOncelik().trim().toUpperCase();
        if (!ONCELIKLER.contains(oncelik)) {
            throw new BusinessException("Gecersiz oncelik: " + oncelik);
        }
        AjandaGorev gorev = ajandaGorevRepository.save(AjandaGorev.builder()
                .kullaniciId(atanan.getId())
                .sirketId(sirketId)
                .baslik(baslik)
                .aciklama(aciklama)
                .bitisTarihi(req.getBitisTarihi())
                .oncelik(oncelik)
                .durum("BEKLIYOR")
                .build());
        SohbetMesajBaglanti baglanti = baglantiRepository.save(SohbetMesajBaglanti.builder()
                .sirketId(sirketId)
                .odaId(mesaj.getOdaId())
                .mesajId(mesaj.getId())
                .tur("GOREV")
                .hedefId(gorev.getId())
                .olusturanKullaniciId(kullaniciId)
                .build());
        return gorevDTO(baglanti, gorev, atanan.getDisplayName());
    }

    @Transactional
    public SohbetHatirlaticiDTO hatirlaticiOlustur(Long mesajId, SohbetHatirlaticiIstekDTO istek,
                                                  Long sirketId, Long kullaniciId) {
        SohbetMesaj mesaj = erisilebilirMesaj(mesajId, sirketId, kullaniciId);
        if (istek == null || istek.getHatirlatmaZamani() == null) {
            throw new BusinessException("Hatirlatma zamani zorunludur");
        }
        if (!istek.getHatirlatmaZamani().isAfter(LocalDateTime.now())) {
            throw new BusinessException("Hatirlatma zamani gelecekte olmalidir");
        }
        Kullanici hedef = hedefKullanici(istek.getKullaniciId() != null ? istek.getKullaniciId() : kullaniciId, sirketId);
        String baslik = baslikCoz(istek.getBaslik(), mesaj);
        AjandaHatirlatici hatirlatici = ajandaHatirlaticiRepository.save(AjandaHatirlatici.builder()
                .kullaniciId(hedef.getId())
                .sirketId(sirketId)
                .baslik(baslik)
                .hatirlatmaZamani(istek.getHatirlatmaZamani())
                .bildirildi(false)
                .build());
        SohbetMesajBaglanti baglanti = baglantiRepository.save(SohbetMesajBaglanti.builder()
                .sirketId(sirketId)
                .odaId(mesaj.getOdaId())
                .mesajId(mesaj.getId())
                .tur("HATIRLATICI")
                .hedefId(hatirlatici.getId())
                .olusturanKullaniciId(kullaniciId)
                .build());
        return hatirlaticiDTO(baglanti, hatirlatici);
    }

    @Transactional(readOnly = true)
    public SohbetBaglantilariDTO baglantilar(Long odaId, Long sirketId, Long kullaniciId) {
        if (odaId != null) {
            SohbetOda oda = odaRepository.findById(odaId)
                    .orElseThrow(() -> new ResourceNotFoundException("Oda", odaId));
            if (sirketId == null || !sirketId.equals(oda.getSirketId()) || !erisimService.odaErisimiVar(oda, kullaniciId)) {
                throw new BusinessException("Bu odaya erisim yetkiniz yok");
            }
        }
        List<SohbetMesajBaglanti> baglantilar = odaId == null
                ? baglantiRepository.findBySirketIdAndOdaIdIsNullOrderByOlusturmaTarihiAsc(sirketId)
                : baglantiRepository.findBySirketIdAndOdaIdOrderByOlusturmaTarihiAsc(sirketId, odaId);
        if (baglantilar == null || baglantilar.isEmpty()) return new SohbetBaglantilariDTO();

        Set<Long> gorevIdleri = new HashSet<>();
        Set<Long> hatirlaticiIdleri = new HashSet<>();
        Set<Long> kullaniciIdleri = new HashSet<>();
        for (SohbetMesajBaglanti b : baglantilar) {
            if ("GOREV".equalsIgnoreCase(b.getTur())) gorevIdleri.add(b.getHedefId());
            if ("HATIRLATICI".equalsIgnoreCase(b.getTur())) hatirlaticiIdleri.add(b.getHedefId());
        }
        Map<Long, AjandaGorev> gorevMap = new HashMap<>();
        for (AjandaGorev g : ajandaGorevRepository.findAllById(gorevIdleri)) {
            gorevMap.put(g.getId(), g);
            if (g.getKullaniciId() != null) kullaniciIdleri.add(g.getKullaniciId());
        }
        Map<Long, AjandaHatirlatici> hatirlaticiMap = new HashMap<>();
        for (AjandaHatirlatici h : ajandaHatirlaticiRepository.findAllById(hatirlaticiIdleri)) {
            hatirlaticiMap.put(h.getId(), h);
        }
        Map<Long, String> adlar = new HashMap<>();
        if (!kullaniciIdleri.isEmpty()) {
            for (Kullanici k : kullaniciRepository.findAllById(kullaniciIdleri)) adlar.put(k.getId(), k.getDisplayName());
        }
        List<SohbetGorevDTO> gorevler = new ArrayList<>();
        List<SohbetHatirlaticiDTO> hatirlaticilar = new ArrayList<>();
        for (SohbetMesajBaglanti b : baglantilar) {
            if ("GOREV".equalsIgnoreCase(b.getTur())) {
                AjandaGorev g = gorevMap.get(b.getHedefId());
                if (g != null) gorevler.add(gorevDTO(b, g, adlar.get(g.getKullaniciId())));
            } else if ("HATIRLATICI".equalsIgnoreCase(b.getTur())) {
                AjandaHatirlatici h = hatirlaticiMap.get(b.getHedefId());
                if (h != null) hatirlaticilar.add(hatirlaticiDTO(b, h));
            }
        }
        return SohbetBaglantilariDTO.builder().gorevler(gorevler).hatirlaticilar(hatirlaticilar).build();
    }

    @Transactional
    public SohbetGorevDTO gorevTamamla(Long gorevId, Long sirketId, Long kullaniciId) {
        SohbetMesajBaglanti baglanti = baglantiRepository
                .findFirstBySirketIdAndTurAndHedefIdOrderByIdDesc(sirketId, "GOREV", gorevId)
                .orElseThrow(() -> new ResourceNotFoundException("Bagli gorev", gorevId));
        erisilebilirMesaj(baglanti.getMesajId(), sirketId, kullaniciId);
        AjandaGorevDTO guncel = ajandaService.gorevTamamla(gorevId, kullaniciId);
        Kullanici atanan = guncel != null && guncel.getId() != null
                ? ajandaGorevRepository.findById(gorevId).map(g -> kullaniciRepository.findById(g.getKullaniciId()).orElse(null)).orElse(null)
                : null;
        AjandaGorev gorev = ajandaGorevRepository.findById(gorevId).orElse(null);
        if (gorev == null) throw new ResourceNotFoundException("Gorev", gorevId);
        return gorevDTO(baglanti, gorev, atanan != null ? atanan.getDisplayName() : kullaniciAdi(gorev.getKullaniciId()));
    }

    // ---------------- Yardimcilar ----------------

    private SohbetMesaj erisilebilirMesaj(Long mesajId, Long sirketId, Long kullaniciId) {
        if (mesajId == null) throw new BusinessException("Mesaj belirtilmedi");
        SohbetMesaj mesaj = mesajRepository.findById(mesajId)
                .orElseThrow(() -> new ResourceNotFoundException("Mesaj", mesajId));
        if (sirketId == null || !sirketId.equals(mesaj.getSirketId())) {
            throw new BusinessException("Bu mesaja erisim yetkiniz yok");
        }
        if (mesaj.getOdaId() != null) {
            SohbetOda oda = odaRepository.findById(mesaj.getOdaId())
                    .orElseThrow(() -> new ResourceNotFoundException("Oda", mesaj.getOdaId()));
            if (!sirketId.equals(oda.getSirketId()) || !erisimService.odaErisimiVar(oda, kullaniciId)) {
                throw new BusinessException("Bu mesaja erisim yetkiniz yok");
            }
        }
        return mesaj;
    }

    private Kullanici hedefKullanici(Long kullaniciId, Long sirketId) {
        Kullanici k = kullaniciRepository.findById(kullaniciId)
                .orElseThrow(() -> new ResourceNotFoundException("Kullanici", kullaniciId));
        if (Boolean.FALSE.equals(k.getActive())) {
            throw new BusinessException("Pasif kullaniciya gorev/hatirlatici atanamaz");
        }
        boolean ayniSirket = (k.getSirketId() != null && k.getSirketId().equals(sirketId))
                || (k.getUsername() != null && sirketId != null
                && kullaniciRepository.sirketUyeligiVarMi(k.getUsername(), sirketId));
        if (!ayniSirket) {
            throw new BusinessException("Kullanici bu sirkete ait degil");
        }
        return k;
    }

    private String baslikCoz(String baslik, SohbetMesaj mesaj) {
        String b = baslik != null ? baslik.trim() : "";
        if (b.isEmpty()) {
            String mesajMetni = mesaj != null && mesaj.getMesaj() != null ? mesaj.getMesaj().trim() : "";
            b = mesajMetni.isEmpty() ? "Sohbet gorevi" : mesajMetni;
        }
        if (b.length() > 200) b = b.substring(0, 200);
        return b;
    }

    private SohbetGorevDTO gorevDTO(SohbetMesajBaglanti baglanti, AjandaGorev g, String atananAd) {
        return SohbetGorevDTO.builder()
                .baglantiId(baglanti.getId())
                .mesajId(baglanti.getMesajId())
                .odaId(baglanti.getOdaId())
                .gorevId(g.getId())
                .baslik(g.getBaslik())
                .aciklama(g.getAciklama())
                .bitisTarihi(g.getBitisTarihi())
                .oncelik(g.getOncelik())
                .durum(g.getDurum())
                .atananKullaniciId(g.getKullaniciId())
                .atananKullaniciAd(atananAd)
                .olusturanKullaniciId(baglanti.getOlusturanKullaniciId())
                .olusturmaTarihi(baglanti.getOlusturmaTarihi())
                .build();
    }

    private SohbetHatirlaticiDTO hatirlaticiDTO(SohbetMesajBaglanti baglanti, AjandaHatirlatici h) {
        return SohbetHatirlaticiDTO.builder()
                .baglantiId(baglanti.getId())
                .mesajId(baglanti.getMesajId())
                .odaId(baglanti.getOdaId())
                .hatirlaticiId(h.getId())
                .baslik(h.getBaslik())
                .hatirlatmaZamani(h.getHatirlatmaZamani())
                .bildirildi(h.getBildirildi())
                .olusturanKullaniciId(baglanti.getOlusturanKullaniciId())
                .olusturmaTarihi(baglanti.getOlusturmaTarihi())
                .build();
    }

    private String kullaniciAdi(Long id) {
        if (id == null) return null;
        return kullaniciRepository.findById(id).map(Kullanici::getDisplayName).orElse(null);
    }
}
