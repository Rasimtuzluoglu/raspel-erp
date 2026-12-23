package com.raspel.erp.service.ticaret;

import com.raspel.erp.config.TenantChecker;
import com.raspel.erp.dto.ticaret.CrmFiyatGecmisDTO;
import com.raspel.erp.dto.ticaret.CrmMusteriProfilDTO;
import com.raspel.erp.dto.ticaret.CrmOzelGunDTO;
import com.raspel.erp.dto.ticaret.CrmSikayetDTO;
import com.raspel.erp.dto.ticaret.CrmZiyaretDTO;
import com.raspel.erp.entity.finans.CariHesap;
import com.raspel.erp.entity.sistem.Kullanici;
import com.raspel.erp.entity.ticaret.CrmMusteriProfil;
import com.raspel.erp.entity.ticaret.CrmOzelGun;
import com.raspel.erp.entity.ticaret.CrmSikayet;
import com.raspel.erp.entity.ticaret.CrmZiyaret;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.exception.ResourceNotFoundException;
import com.raspel.erp.repository.finans.CariHesapRepository;
import com.raspel.erp.repository.sistem.KullaniciRepository;
import com.raspel.erp.repository.ticaret.CrmMusteriProfilRepository;
import com.raspel.erp.repository.ticaret.CrmOzelGunRepository;
import com.raspel.erp.repository.ticaret.CrmSikayetRepository;
import com.raspel.erp.repository.ticaret.CrmZiyaretRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/** Musteri profili, ozel gunler, ziyaret takvimi ve sikayet yonetimi. */
@Service
@RequiredArgsConstructor
public class CrmMusteriOperasyonService {

    private static final Set<String> ZIYARET_TURLERI = Set.of("SAHA", "TELEFON", "OFIS", "ONLINE");
    private static final Set<String> ZIYARET_DURUMLARI = Set.of("PLANLANDI", "TAMAMLANDI", "IPTAL");
    private static final Set<String> SIKAYET_ONCELIKLERI = Set.of("DUSUK", "ORTA", "YUKSEK", "KRITIK");
    private static final Set<String> SIKAYET_DURUMLARI = Set.of("ACIK", "INCELENIYOR", "COZULDU", "KAPANDI");

    private final CrmMusteriProfilRepository profilRepository;
    private final CrmOzelGunRepository ozelGunRepository;
    private final CrmZiyaretRepository ziyaretRepository;
    private final CrmSikayetRepository sikayetRepository;
    private final CariHesapRepository cariHesapRepository;
    private final KullaniciRepository kullaniciRepository;
    private final CrmFiyatGecmisService fiyatGecmisService;
    private final TenantChecker tenantChecker;

    // ---------------- Profil & ozel gun ----------------

    @Transactional(readOnly = true)
    public CrmMusteriProfilDTO profil(Long sirketId, Long cariId) {
        cariDogrula(sirketId, cariId);
        CrmMusteriProfil profil = profilRepository.findBySirketIdAndCariHesapId(sirketId, cariId).orElse(null);
        List<CrmOzelGun> ozelGunler = ozelGunRepository
                .findBySirketIdAndCariHesapIdOrderByAyAscGunAsc(sirketId, cariId);
        return profilDTO(profil, cariId, ozelGunler);
    }

    @Transactional
    public CrmMusteriProfilDTO profilKaydet(Long sirketId, Long cariId, CrmMusteriProfilDTO dto) {
        cariDogrula(sirketId, cariId);
        CrmMusteriProfil profil = profilRepository.findBySirketIdAndCariHesapId(sirketId, cariId)
                .orElseGet(() -> CrmMusteriProfil.builder().sirketId(sirketId).cariHesapId(cariId).build());
        Integer gun = dto != null ? dto.getDogumGunu() : null;
        Integer ay = dto != null ? dto.getDogumAyi() : null;
        if ((gun == null) != (ay == null)) {
            throw new BusinessException("Dogum gunu ve ayi birlikte girilmelidir");
        }
        if (gun != null) {
            tarihDogrula(ay, gun);
        }
        profil.setDogumGunu(gun);
        profil.setDogumAyi(ay);
        if (dto != null && dto.getIletisimIzni() != null) profil.setIletisimIzni(dto.getIletisimIzni());
        profil = profilRepository.save(profil);
        List<CrmOzelGun> ozelGunler = ozelGunRepository
                .findBySirketIdAndCariHesapIdOrderByAyAscGunAsc(sirketId, cariId);
        return profilDTO(profil, cariId, ozelGunler);
    }

    @Transactional
    public CrmOzelGunDTO ozelGunEkle(Long sirketId, Long cariId, CrmOzelGunDTO dto) {
        cariDogrula(sirketId, cariId);
        if (dto == null || dto.getAd() == null || dto.getAd().isBlank()) {
            throw new BusinessException("Ozel gun adi zorunludur");
        }
        if (dto.getAd().trim().length() > 150) throw new BusinessException("Ozel gun adi en fazla 150 karakter olabilir");
        tarihDogrula(dto.getAy(), dto.getGun());
        int hatirlatma = dto.getHatirlatmaGunOnce() == null ? 3 : dto.getHatirlatmaGunOnce();
        if (hatirlatma < 0 || hatirlatma > 30) throw new BusinessException("Hatirlatma 0-30 gun arasinda olmalidir");
        CrmOzelGun kayit = ozelGunRepository.save(CrmOzelGun.builder()
                .sirketId(sirketId).cariHesapId(cariId)
                .ad(dto.getAd().trim()).ay(dto.getAy()).gun(dto.getGun())
                .hatirlatmaGunOnce(hatirlatma).aktif(true).build());
        return ozelGunDTO(kayit);
    }

    @Transactional
    public void ozelGunSil(Long sirketId, Long id) {
        CrmOzelGun kayit = ozelGunRepository.findByIdAndSirketId(id, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Ozel gun", id));
        ozelGunRepository.delete(kayit);
    }

    @Transactional(readOnly = true)
    public List<CrmFiyatGecmisDTO> fiyatGecmisi(Long sirketId, Long cariId, Long stokId, Integer limit) {
        cariDogrula(sirketId, cariId);
        return fiyatGecmisService.gecmis(sirketId, cariId, stokId, limit);
    }

    // ---------------- Ziyaret ----------------

    @Transactional(readOnly = true)
    public List<CrmZiyaretDTO> ziyaretler(Long sirketId, LocalDate baslangic, LocalDate bitis,
                                          Long temsilciId, Long cariId, String durum) {
        List<CrmZiyaret> liste = cariId != null
                ? ziyaretRepository.findBySirketIdAndCariHesapIdOrderByPlanlananTarihDesc(sirketId, cariId)
                : ziyaretRepository.findBySirketIdOrderByPlanlananTarihAsc(sirketId);
        LocalDateTime bas = baslangic == null ? null : baslangic.atStartOfDay();
        LocalDateTime bit = bitis == null ? null : bitis.atTime(LocalTime.MAX);
        String durumF = durum == null || durum.isBlank() ? null : durum.trim().toUpperCase();
        List<CrmZiyaret> filtreli = new ArrayList<>();
        for (CrmZiyaret z : liste) {
            if (temsilciId != null && !Objects.equals(z.getTemsilciId(), temsilciId)) continue;
            if (durumF != null && !durumF.equals(z.getDurum())) continue;
            if (bas != null && z.getPlanlananTarih().isBefore(bas)) continue;
            if (bit != null && z.getPlanlananTarih().isAfter(bit)) continue;
            filtreli.add(z);
        }
        return ziyaretDTOleri(filtreli);
    }

    @Transactional
    public CrmZiyaretDTO ziyaretOlustur(Long sirketId, CrmZiyaretDTO dto, Long kullaniciId) {
        if (dto == null) throw new BusinessException("Ziyaret bilgisi zorunludur");
        CariHesap cari = cariDogrula(sirketId, dto.getCariHesapId());
        if (dto.getPlanlananTarih() == null) throw new BusinessException("Planlanan tarih zorunludur");
        String tur = dto.getTur() == null ? "OFIS" : dto.getTur().trim().toUpperCase();
        if (!ZIYARET_TURLERI.contains(tur)) throw new BusinessException("Gecersiz ziyaret turu: " + dto.getTur());
        Long temsilciId = dto.getTemsilciId() != null ? dto.getTemsilciId() : cari.getTemsilciId();
        if (temsilciId == null) temsilciId = kullaniciId;
        if (temsilciId != null) hedefKullaniciDogrula(sirketId, temsilciId);
        CrmZiyaret kayit = ziyaretRepository.save(CrmZiyaret.builder()
                .sirketId(sirketId).cariHesapId(cari.getId()).temsilciId(temsilciId)
                .tur(tur).planlananTarih(dto.getPlanlananTarih()).durum("PLANLANDI")
                .notlar(dto.getNotlar()).olusturanKullaniciId(kullaniciId).build());
        return ziyaretDTOleri(List.of(kayit)).get(0);
    }

    @Transactional
    public CrmZiyaretDTO ziyaretGuncelle(Long sirketId, Long id, CrmZiyaretDTO dto) {
        CrmZiyaret kayit = ziyaretRepository.findByIdAndSirketId(id, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Ziyaret", id));
        if (dto != null) {
            if (dto.getPlanlananTarih() != null) kayit.setPlanlananTarih(dto.getPlanlananTarih());
            if (dto.getTemsilciId() != null) {
                hedefKullaniciDogrula(sirketId, dto.getTemsilciId());
                kayit.setTemsilciId(dto.getTemsilciId());
            }
            if (dto.getTur() != null) {
                String tur = dto.getTur().trim().toUpperCase();
                if (!ZIYARET_TURLERI.contains(tur)) throw new BusinessException("Gecersiz ziyaret turu: " + dto.getTur());
                kayit.setTur(tur);
            }
            if (dto.getNotlar() != null) kayit.setNotlar(dto.getNotlar());
        }
        return ziyaretDTOleri(List.of(ziyaretRepository.save(kayit))).get(0);
    }

    @Transactional
    public CrmZiyaretDTO ziyaretDurum(Long sirketId, Long id, String durum, String notlar) {
        if (durum == null || !ZIYARET_DURUMLARI.contains(durum.trim().toUpperCase())) {
            throw new BusinessException("Gecersiz ziyaret durumu: " + durum);
        }
        String yeni = durum.trim().toUpperCase();
        CrmZiyaret kayit = ziyaretRepository.findByIdAndSirketId(id, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Ziyaret", id));
        kayit.setDurum(yeni);
        if ("TAMAMLANDI".equals(yeni)) {
            if (kayit.getGerceklesenTarih() == null) kayit.setGerceklesenTarih(LocalDateTime.now());
        } else if ("PLANLANDI".equals(yeni)) {
            kayit.setGerceklesenTarih(null);
        }
        if (notlar != null) kayit.setNotlar(notlar);
        return ziyaretDTOleri(List.of(ziyaretRepository.save(kayit))).get(0);
    }

    @Transactional
    public void ziyaretSil(Long sirketId, Long id) {
        CrmZiyaret kayit = ziyaretRepository.findByIdAndSirketId(id, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Ziyaret", id));
        ziyaretRepository.delete(kayit);
    }

    // ---------------- Sikayet ----------------

    @Transactional(readOnly = true)
    public List<CrmSikayetDTO> sikayetler(Long sirketId, String durum, Long cariId,
                                          Long atananKullaniciId, String q) {
        List<CrmSikayet> liste = cariId != null
                ? sikayetRepository.findBySirketIdAndCariHesapIdOrderByAcilisTarihiDesc(sirketId, cariId)
                : sikayetRepository.findBySirketIdOrderByAcilisTarihiDesc(sirketId);
        String durumF = durum == null || durum.isBlank() ? null : durum.trim().toUpperCase();
        String arama = q == null || q.isBlank() ? null : q.trim().toLowerCase(java.util.Locale.ROOT);
        List<CrmSikayet> filtreli = new ArrayList<>();
        for (CrmSikayet s : liste) {
            if (durumF != null && !durumF.equals(s.getDurum())) continue;
            if (atananKullaniciId != null && !Objects.equals(s.getAtananKullaniciId(), atananKullaniciId)) continue;
            if (arama != null) {
                String metin = ((s.getBaslik() != null ? s.getBaslik() : "") + " "
                        + (s.getAciklama() != null ? s.getAciklama() : "") + " "
                        + (s.getKategori() != null ? s.getKategori() : "")).toLowerCase(java.util.Locale.ROOT);
                if (!metin.contains(arama)) continue;
            }
            filtreli.add(s);
        }
        return sikayetDTOleri(filtreli);
    }

    @Transactional
    public CrmSikayetDTO sikayetOlustur(Long sirketId, CrmSikayetDTO dto, Long kullaniciId) {
        if (dto == null || dto.getBaslik() == null || dto.getBaslik().isBlank()) {
            throw new BusinessException("Sikayet basligi zorunludur");
        }
        CariHesap cari = cariDogrula(sirketId, dto.getCariHesapId());
        String oncelik = dto.getOncelik() == null ? "ORTA" : dto.getOncelik().trim().toUpperCase();
        if (!SIKAYET_ONCELIKLERI.contains(oncelik)) throw new BusinessException("Gecersiz oncelik: " + dto.getOncelik());
        String durum = dto.getDurum() == null ? "ACIK" : dto.getDurum().trim().toUpperCase();
        if (!SIKAYET_DURUMLARI.contains(durum)) throw new BusinessException("Gecersiz sikayet durumu: " + dto.getDurum());
        Long atanan = dto.getAtananKullaniciId() != null ? dto.getAtananKullaniciId() : cari.getTemsilciId();
        if (atanan != null) hedefKullaniciDogrula(sirketId, atanan);
        CrmSikayet kayit = sikayetRepository.save(CrmSikayet.builder()
                .sirketId(sirketId).cariHesapId(cari.getId())
                .baslik(dto.getBaslik().trim()).aciklama(dto.getAciklama())
                .kategori(dto.getKategori()).oncelik(oncelik).durum(durum).kaynak(dto.getKaynak())
                .atananKullaniciId(atanan).cozumNotu(dto.getCozumNotu())
                .faturaId(dto.getFaturaId()).siparisId(dto.getSiparisId())
                .olusturanKullaniciId(kullaniciId).build());
        if ("COZULDU".equals(durum) || "KAPANDI".equals(durum)) {
            kayit.setCozumTarihi(LocalDateTime.now());
            kayit = sikayetRepository.save(kayit);
        }
        return sikayetDTOleri(List.of(kayit)).get(0);
    }

    @Transactional
    public CrmSikayetDTO sikayetGuncelle(Long sirketId, Long id, CrmSikayetDTO dto) {
        CrmSikayet kayit = sikayetRepository.findByIdAndSirketId(id, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Sikayet", id));
        if (dto != null) {
            if (dto.getBaslik() != null) {
                if (dto.getBaslik().isBlank()) throw new BusinessException("Sikayet basligi bos olamaz");
                kayit.setBaslik(dto.getBaslik().trim());
            }
            if (dto.getAciklama() != null) kayit.setAciklama(dto.getAciklama());
            if (dto.getKategori() != null) kayit.setKategori(dto.getKategori());
            if (dto.getOncelik() != null) {
                String oncelik = dto.getOncelik().trim().toUpperCase();
                if (!SIKAYET_ONCELIKLERI.contains(oncelik)) throw new BusinessException("Gecersiz oncelik: " + dto.getOncelik());
                kayit.setOncelik(oncelik);
            }
            if (dto.getKaynak() != null) kayit.setKaynak(dto.getKaynak());
            if (dto.getAtananKullaniciId() != null) {
                hedefKullaniciDogrula(sirketId, dto.getAtananKullaniciId());
                kayit.setAtananKullaniciId(dto.getAtananKullaniciId());
            }
            if (dto.getCozumNotu() != null) kayit.setCozumNotu(dto.getCozumNotu());
            if (dto.getFaturaId() != null) kayit.setFaturaId(dto.getFaturaId());
            if (dto.getSiparisId() != null) kayit.setSiparisId(dto.getSiparisId());
            if (dto.getDurum() != null) {
                durumUygula(kayit, dto.getDurum(), dto.getCozumNotu());
            }
        }
        return sikayetDTOleri(List.of(sikayetRepository.save(kayit))).get(0);
    }

    @Transactional
    public CrmSikayetDTO sikayetDurum(Long sirketId, Long id, String durum, String cozumNotu) {
        CrmSikayet kayit = sikayetRepository.findByIdAndSirketId(id, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Sikayet", id));
        durumUygula(kayit, durum, cozumNotu);
        return sikayetDTOleri(List.of(sikayetRepository.save(kayit))).get(0);
    }

    @Transactional
    public void sikayetSil(Long sirketId, Long id) {
        CrmSikayet kayit = sikayetRepository.findByIdAndSirketId(id, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Sikayet", id));
        sikayetRepository.delete(kayit);
    }

    // ---------------- Yardimcilar ----------------

    private void durumUygula(CrmSikayet kayit, String durum, String cozumNotu) {
        if (durum == null || !SIKAYET_DURUMLARI.contains(durum.trim().toUpperCase())) {
            throw new BusinessException("Gecersiz sikayet durumu: " + durum);
        }
        String yeni = durum.trim().toUpperCase();
        if ("COZULDU".equals(yeni) || "KAPANDI".equals(yeni)) {
            String not = cozumNotu != null && !cozumNotu.isBlank() ? cozumNotu : kayit.getCozumNotu();
            if (not == null || not.isBlank()) throw new BusinessException("Cozum notu zorunludur");
            kayit.setCozumNotu(not);
            if (kayit.getCozumTarihi() == null) kayit.setCozumTarihi(LocalDateTime.now());
        } else {
            kayit.setCozumTarihi(null);
            if (cozumNotu != null) kayit.setCozumNotu(cozumNotu);
        }
        kayit.setDurum(yeni);
    }

    private CariHesap cariDogrula(Long sirketId, Long cariId) {
        if (sirketId == null || cariId == null) throw new BusinessException("Cari hesap belirtilmedi");
        CariHesap cari = cariHesapRepository.findById(cariId)
                .orElseThrow(() -> new ResourceNotFoundException("CariHesap", cariId));
        if (!sirketId.equals(cari.getSirketId())) {
            throw new BusinessException("Bu cari hesaba erisim yetkiniz yok");
        }
        return cari;
    }

    private void hedefKullaniciDogrula(Long sirketId, Long kullaniciId) {
        Kullanici k = kullaniciRepository.findById(kullaniciId)
                .orElseThrow(() -> new ResourceNotFoundException("Kullanici", kullaniciId));
        if (Boolean.FALSE.equals(k.getActive())) throw new BusinessException("Pasif kullanici secilemez");
        boolean ayni = (k.getSirketId() != null && k.getSirketId().equals(sirketId))
                || (k.getUsername() != null && sirketId != null
                && kullaniciRepository.sirketUyeligiVarMi(k.getUsername(), sirketId));
        if (!ayni) throw new BusinessException("Kullanici bu sirkete ait degil");
    }

    private void tarihDogrula(Integer ay, Integer gun) {
        if (ay == null || gun == null || ay < 1 || ay > 12 || gun < 1 || gun > 31) {
            throw new BusinessException("Gecersiz ay/gun");
        }
        if (gun > YearMonth.of(2024, ay).lengthOfMonth()) {
            throw new BusinessException("Gecersiz ay/gun");
        }
    }

    private CrmMusteriProfilDTO profilDTO(CrmMusteriProfil profil, Long cariId, List<CrmOzelGun> ozelGunler) {
        return CrmMusteriProfilDTO.builder()
                .id(profil != null ? profil.getId() : null)
                .cariHesapId(cariId)
                .dogumGunu(profil != null ? profil.getDogumGunu() : null)
                .dogumAyi(profil != null ? profil.getDogumAyi() : null)
                .iletisimIzni(profil != null && Boolean.TRUE.equals(profil.getIletisimIzni()))
                .ozelGunler(ozelGunler.stream().map(this::ozelGunDTO).toList())
                .build();
    }

    private CrmOzelGunDTO ozelGunDTO(CrmOzelGun g) {
        return CrmOzelGunDTO.builder()
                .id(g.getId()).cariHesapId(g.getCariHesapId()).ad(g.getAd())
                .ay(g.getAy()).gun(g.getGun()).hatirlatmaGunOnce(g.getHatirlatmaGunOnce())
                .aktif(g.getAktif()).build();
    }

    private List<CrmZiyaretDTO> ziyaretDTOleri(List<CrmZiyaret> liste) {
        if (liste == null || liste.isEmpty()) return List.of();
        Set<Long> cariIdler = new HashSet<>();
        Set<Long> kullaniciIdler = new HashSet<>();
        for (CrmZiyaret z : liste) {
            cariIdler.add(z.getCariHesapId());
            if (z.getTemsilciId() != null) kullaniciIdler.add(z.getTemsilciId());
        }
        Map<Long, String> cariAdlari = new HashMap<>();
        for (CariHesap c : cariHesapRepository.findAllById(cariIdler)) cariAdlari.put(c.getId(), c.getAd());
        Map<Long, String> adlar = kullaniciAdlari(kullaniciIdler);
        return liste.stream().map(z -> CrmZiyaretDTO.builder()
                .id(z.getId()).cariHesapId(z.getCariHesapId())
                .cariHesapAd(cariAdlari.get(z.getCariHesapId()))
                .temsilciId(z.getTemsilciId()).temsilciAd(z.getTemsilciId() != null ? adlar.get(z.getTemsilciId()) : null)
                .tur(z.getTur()).planlananTarih(z.getPlanlananTarih())
                .gerceklesenTarih(z.getGerceklesenTarih()).durum(z.getDurum()).notlar(z.getNotlar())
                .olusturanKullaniciId(z.getOlusturanKullaniciId())
                .olusturmaTarihi(z.getOlusturmaTarihi()).build()).sorted(
                Comparator.comparing(CrmZiyaretDTO::getPlanlananTarih,
                        Comparator.nullsLast(Comparator.naturalOrder()))).toList();
    }

    private List<CrmSikayetDTO> sikayetDTOleri(List<CrmSikayet> liste) {
        if (liste == null || liste.isEmpty()) return List.of();
        Set<Long> cariIdler = new HashSet<>();
        Set<Long> kullaniciIdler = new HashSet<>();
        for (CrmSikayet s : liste) {
            cariIdler.add(s.getCariHesapId());
            if (s.getAtananKullaniciId() != null) kullaniciIdler.add(s.getAtananKullaniciId());
        }
        Map<Long, String> cariAdlari = new HashMap<>();
        for (CariHesap c : cariHesapRepository.findAllById(cariIdler)) cariAdlari.put(c.getId(), c.getAd());
        Map<Long, String> adlar = kullaniciAdlari(kullaniciIdler);
        LocalDateTime simdi = LocalDateTime.now();
        return liste.stream().map(s -> {
            LocalDateTime slaSon = slaSonTarihi(s.getAcilisTarihi(), s.getOncelik());
            String slaDurum;
            if ("COZULDU".equals(s.getDurum()) || "KAPANDI".equals(s.getDurum())) {
                slaDurum = s.getCozumTarihi() != null && s.getCozumTarihi().isAfter(slaSon) ? "GECIKMIS" : "ZAMANINDA";
            } else if (simdi.isAfter(slaSon)) {
                slaDurum = "GECIKMIS";
            } else if (simdi.isAfter(slaSon.minusHours(8))) {
                slaDurum = "YAKLASAN";
            } else {
                slaDurum = "NORMAL";
            }
            return CrmSikayetDTO.builder()
                    .id(s.getId()).cariHesapId(s.getCariHesapId())
                    .cariHesapAd(cariAdlari.get(s.getCariHesapId()))
                    .baslik(s.getBaslik()).aciklama(s.getAciklama()).kategori(s.getKategori())
                    .oncelik(s.getOncelik()).durum(s.getDurum()).kaynak(s.getKaynak())
                    .atananKullaniciId(s.getAtananKullaniciId())
                    .atananKullaniciAd(s.getAtananKullaniciId() != null ? adlar.get(s.getAtananKullaniciId()) : null)
                    .cozumNotu(s.getCozumNotu()).faturaId(s.getFaturaId()).siparisId(s.getSiparisId())
                    .acilisTarihi(s.getAcilisTarihi()).cozumTarihi(s.getCozumTarihi())
                    .slaSonTarihi(slaSon).slaDurumu(slaDurum).olusturmaTarihi(s.getOlusturmaTarihi())
                    .build();
        }).toList();
    }

    private LocalDateTime slaSonTarihi(LocalDateTime acilis, String oncelik) {
        long saat = switch (oncelik == null ? "ORTA" : oncelik.toUpperCase()) {
            case "KRITIK" -> 4;
            case "YUKSEK" -> 24;
            case "DUSUK" -> 72;
            default -> 48;
        };
        return (acilis != null ? acilis : LocalDateTime.now()).plusHours(saat);
    }

    private Map<Long, String> kullaniciAdlari(Set<Long> idler) {
        Map<Long, String> sonuc = new HashMap<>();
        if (idler == null || idler.isEmpty()) return sonuc;
        for (Kullanici k : kullaniciRepository.findAllById(idler)) sonuc.put(k.getId(), k.getDisplayName());
        return sonuc;
    }
}
