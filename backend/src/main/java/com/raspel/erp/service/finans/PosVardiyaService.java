package com.raspel.erp.service.finans;

import com.raspel.erp.config.CacheYardimci;
import com.raspel.erp.config.TenantChecker;
import com.raspel.erp.dto.finans.PosVardiyaAcilisRequest;
import com.raspel.erp.dto.finans.PosVardiyaDTO;
import com.raspel.erp.dto.finans.PosVardiyaKapatRequest;
import com.raspel.erp.dto.finans.PosVardiyaKupurDTO;
import com.raspel.erp.dto.finans.PosVardiyaNakitRequest;
import com.raspel.erp.dto.finans.PosVardiyaRaporDTO;
import com.raspel.erp.entity.ticaret.Fatura;
import com.raspel.erp.entity.finans.Kasa;
import com.raspel.erp.entity.finans.KasaHareket;
import com.raspel.erp.entity.finans.KasaVardiya;
import com.raspel.erp.entity.finans.KasaVardiyaKupur;
import com.raspel.erp.entity.sistem.Kullanici;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.exception.ResourceNotFoundException;
import com.raspel.erp.repository.finans.KasaHareketRepository;
import com.raspel.erp.repository.finans.KasaRepository;
import com.raspel.erp.repository.finans.KasaVardiyaKupurRepository;
import com.raspel.erp.repository.finans.KasaVardiyaRepository;
import com.raspel.erp.repository.sistem.KullaniciRepository;
import com.raspel.erp.repository.ticaret.FaturaRepository;
import com.raspel.erp.service.sistem.AuditLogService;
import com.raspel.erp.service.sistem.DonemService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Kasiyer vardiyasi / kasa oturumu yonetimi.
 *
 * <p>Vardiya acilirken fiziksel acilis sayimi alinir; vardiya boyunca
 * kasa hareketleri (satis tahsilatlari, nakit giris/cikis) toplanir.
 * Kapanista beklenen nakit = acilis + nakit giris - nakit cikis hesaplanir,
 * kapanis sayimiyla fark kaydedilir. Fark varsa aciklama zorunludur.</p>
 */
@Service
@RequiredArgsConstructor
@Transactional
@Slf4j
public class PosVardiyaService {

    public static final String DURUM_ACIK = "ACIK";
    public static final String DURUM_KAPALI = "KAPALI";
    private static final String YON_ACILIS = "ACILIS";
    private static final String YON_KAPANIS = "KAPANIS";

    private final KasaVardiyaRepository vardiyaRepository;
    private final KasaVardiyaKupurRepository kupurRepository;
    private final KasaRepository kasaRepository;
    private final KasaHareketRepository kasaHareketRepository;
    private final FaturaRepository faturaRepository;
    private final KullaniciRepository kullaniciRepository;
    private final TenantChecker tenantChecker;
    private final DonemService donemService;
    private final CacheYardimci cacheYardimci;
    private final AuditLogService auditLogService;
    private final DovizKurYardimcisi dovizKurYardimcisi;

    @Transactional(readOnly = true)
    public List<PosVardiyaDTO> liste(Long sirketId, Long kasaId) {
        return liste(sirketId, kasaId, null);
    }

    @Transactional(readOnly = true)
    public List<PosVardiyaDTO> liste(Long sirketId, Long kasaId, Long subeId) {
        List<KasaVardiya> vardiyalar;
        if (subeId != null) {
            vardiyalar = vardiyaRepository.listeSube(sirketId, kasaId, subeId);
            if (kasaId == null && vardiyalar.size() > 100) {
                vardiyalar = vardiyalar.subList(0, 100);
            }
        } else {
            vardiyalar = kasaId != null
                    ? vardiyaRepository.findBySirketIdAndKasaIdOrderByAcilisZamaniDesc(sirketId, kasaId)
                    : vardiyaRepository.findTop100BySirketIdOrderByAcilisZamaniDesc(sirketId);
        }
        return vardiyalar.stream().map(this::dto).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<PosVardiyaDTO> aktifler(Long sirketId, Long kasaId) {
        return aktifler(sirketId, kasaId, null);
    }

    @Transactional(readOnly = true)
    public List<PosVardiyaDTO> aktifler(Long sirketId, Long kasaId, Long subeId) {
        List<KasaVardiya> vardiyalar = subeId != null
                ? vardiyaRepository.aktifSube(sirketId, kasaId, subeId, DURUM_ACIK)
                : (kasaId != null
                        ? vardiyaRepository.findBySirketIdAndKasaIdAndDurumOrderByAcilisZamaniDesc(
                                sirketId, kasaId, DURUM_ACIK)
                        : vardiyaRepository.findBySirketIdAndDurumOrderByAcilisZamaniDesc(sirketId, DURUM_ACIK));
        return vardiyalar.stream().map(this::dto).collect(Collectors.toList());
    }

    /** Kasa subesi (vardiya acmadan once erisim dogrulamasi icin). */
    @Transactional(readOnly = true)
    public Long kasaSubeId(Long kasaId, Long sirketId) {
        Kasa kasa = kasaRepository.findById(kasaId)
                .orElseThrow(() -> new ResourceNotFoundException("Kasa", kasaId));
        if (!Objects.equals(kasa.getSirketId(), sirketId)) {
            throw new ResourceNotFoundException("Kasa", kasaId);
        }
        return kasa.getSubeId();
    }

    @Transactional(readOnly = true)
    public PosVardiyaDTO getir(Long id, Long sirketId) {
        KasaVardiya vardiya = vardiyaBul(id, sirketId);
        PosVardiyaDTO dto = dto(vardiya);
        if (DURUM_ACIK.equals(vardiya.getDurum())) {
            // Acik vardiyada beklenen nakit henuz kayitli degildir; anlik hesaplanir
            // (kapanis ekrani ve harici istemciler guncel beklenen degeri gorebilsin).
            dto.setBeklenenNakit(rapor(vardiya, false).getBeklenenNakit());
        }
        return dto;
    }

    public PosVardiyaDTO ac(Long sirketId, Long kullaniciId, PosVardiyaAcilisRequest istek) {
        if (sirketId == null || kullaniciId == null) {
            throw new BusinessException("Vardiya acmak icin oturum bilgisi zorunludur");
        }
        Kasa kasa = kasaRepository.findByIdForUpdate(istek.getKasaId())
                .orElseThrow(() -> new ResourceNotFoundException("Kasa", istek.getKasaId()));
        tenantChecker.check(kasa.getSirketId(), "Kasa");
        if (!Objects.equals(kasa.getSirketId(), sirketId)) {
            throw new ResourceNotFoundException("Kasa", istek.getKasaId());
        }
        if (vardiyaRepository.existsByKasaIdAndDurum(kasa.getId(), DURUM_ACIK)) {
            throw new BusinessException("Bu kasada zaten acik bir vardiya var. Once mevcut vardiyayi kapatmadan yeni vardiya acilamaz.");
        }
        List<PosVardiyaKupurDTO> kupurler = normalizeKupurler(istek.getKupurler());
        BigDecimal acilisSayim = kupurToplami(kupurler);
        if (acilisSayim == null) {
            acilisSayim = istek.getAcilisSayim();
        }
        if (acilisSayim == null) {
            throw new BusinessException("Acilis sayimi veya kupur listesi girilmelidir");
        }
        if (acilisSayim.signum() < 0) {
            throw new BusinessException("Acilis sayimi negatif olamaz");
        }
        KasaVardiya vardiya = vardiyaRepository.save(KasaVardiya.builder()
                .kasaId(kasa.getId())
                .sirketId(sirketId)
                .kullaniciId(kullaniciId)
                .acilisZamani(LocalDateTime.now())
                .durum(DURUM_ACIK)
                .acilisSayim(acilisSayim)
                .aciklama(istek.getAciklama())
                .build());
        kupurKaydet(vardiya.getId(), YON_ACILIS, kupurler);
        auditLogService.log(kullaniciId, sirketId, "VARDİYA_AC", "KasaVardiya", vardiya.getId(),
                "Vardiya acildi: " + kasa.getAd() + " acilis=" + acilisSayim, null);
        return dto(vardiya);
    }

    public PosVardiyaDTO kapat(Long id, Long sirketId, Long kullaniciId, boolean yoneticiMi,
                               PosVardiyaKapatRequest istek) {
        KasaVardiya vardiya = vardiyaBulForUpdate(id, sirketId);
        if (!DURUM_ACIK.equals(vardiya.getDurum())) {
            throw new BusinessException("Vardiya zaten kapali");
        }
        if (!yoneticiMi && !Objects.equals(vardiya.getKullaniciId(), kullaniciId)) {
            throw new BusinessException("Bu vardiyayi yalnizca vardiyayi acan kasiyer veya yonetici kapatabilir");
        }
        LocalDateTime kapanis = LocalDateTime.now();
        List<PosVardiyaKupurDTO> kupurler = normalizeKupurler(istek.getKupurler());
        BigDecimal kapanisSayim = kupurToplami(kupurler);
        if (kapanisSayim == null) {
            kapanisSayim = istek.getKapanisSayim();
        }
        if (kapanisSayim == null) {
            throw new BusinessException("Kapanis sayimi veya kupur listesi girilmelidir");
        }
        if (kapanisSayim.signum() < 0) {
            throw new BusinessException("Kapanis sayimi negatif olamaz");
        }
        RaporVerisi veri = raporVerisi(vardiya, kapanis);
        BigDecimal beklenen = vardiya.getAcilisSayim().add(veri.nakitGiris).subtract(veri.nakitCikis);
        BigDecimal fark = kapanisSayim.subtract(beklenen);
        String farkAciklama = istek.getFarkAciklama() == null ? null : istek.getFarkAciklama().trim();
        if (fark.signum() != 0) {
            if (farkAciklama == null || farkAciklama.length() < 3) {
                throw new BusinessException("Kasa sayiminda fark var (" + fark + "). Fark aciklamasi en az 3 karakter olmalidir.");
            }
        } else if (farkAciklama != null && farkAciklama.isEmpty()) {
            farkAciklama = null;
        }
        vardiya.setKapanisZamani(kapanis);
        vardiya.setKapanisKullaniciId(kullaniciId);
        vardiya.setDurum(DURUM_KAPALI);
        vardiya.setKapanisSayim(kapanisSayim);
        vardiya.setBeklenenNakit(beklenen);
        vardiya.setFark(fark);
        vardiya.setFarkAciklama(farkAciklama);
        KasaVardiya kaydedilen = vardiyaRepository.save(vardiya);
        kupurKaydet(kaydedilen.getId(), YON_KAPANIS, kupurler);
        auditLogService.log(kullaniciId, sirketId, "VARDİYA_KAPAT", "KasaVardiya", kaydedilen.getId(),
                "Vardiya kapatildi: beklenen=" + beklenen + " kapanis=" + kapanisSayim + " fark=" + fark, null);
        return dto(kaydedilen);
    }

    public PosVardiyaRaporDTO nakitHareket(Long id, Long sirketId, Long kullaniciId, boolean yoneticiMi,
                                           PosVardiyaNakitRequest istek) {
        KasaVardiya vardiya = vardiyaBulForUpdate(id, sirketId);
        if (!DURUM_ACIK.equals(vardiya.getDurum())) {
            throw new BusinessException("Kapali vardiyaya nakit hareketi eklenemez");
        }
        if (!yoneticiMi && !Objects.equals(vardiya.getKullaniciId(), kullaniciId)) {
            throw new BusinessException("Bu vardiyada nakit hareketi yapmaya yetkiniz yok");
        }
        String tur = istek.getTur() == null ? "" : istek.getTur().trim().toUpperCase(java.util.Locale.ROOT);
        if (!"GELIR".equals(tur) && !"GIDER".equals(tur)) {
            throw new BusinessException("Gecersiz hareket turu: " + istek.getTur());
        }
        BigDecimal tutar = istek.getTutar();
        if (tutar == null || tutar.signum() <= 0) {
            throw new BusinessException("Tutar 0'dan buyuk olmalidir");
        }
        Kasa kasa = kasaRepository.findByIdForUpdate(vardiya.getKasaId())
                .orElseThrow(() -> new ResourceNotFoundException("Kasa", vardiya.getKasaId()));
        tenantChecker.check(kasa.getSirketId(), "Kasa");
        dovizKurYardimcisi.tryHesapZorunlu(kasa, "vardiya nakit hareketi");
        donemService.kilitKontrol(sirketId, LocalDate.now(), "vardiya nakit hareketi");
        BigDecimal mevcut = kasa.getBakiye() != null ? kasa.getBakiye() : BigDecimal.ZERO;
        kasa.setBakiye("GELIR".equals(tur) ? mevcut.add(tutar) : mevcut.subtract(tutar));
        kasaRepository.save(kasa);
        kasaHareketRepository.save(KasaHareket.builder()
                .kasa(kasa)
                .tur(tur)
                .tutar(tutar)
                .hareketTarihi(LocalDate.now())
                .aciklama(istek.getAciklama() != null && !istek.getAciklama().isBlank()
                        ? istek.getAciklama() : "Vardiya nakit hareketi")
                .kaynakTip("VARDİYA_NAKİT")
                .kaynakId(vardiya.getId())
                .build());
        cacheYardimci.commitSonrasiTemizle("dashboard");
        auditLogService.log(kullaniciId, sirketId, "VARDİYA_NAKİT", "KasaVardiya", vardiya.getId(),
                "Vardiya nakit " + tur + ": " + tutar, null);
        return rapor(vardiya, false);
    }

    @Transactional(readOnly = true)
    public PosVardiyaRaporDTO rapor(Long id, Long sirketId, boolean zRaporu) {
        KasaVardiya vardiya = vardiyaBul(id, sirketId);
        return rapor(vardiya, zRaporu);
    }

    private PosVardiyaRaporDTO rapor(KasaVardiya vardiya, boolean zRaporu) {
        if (zRaporu && !DURUM_KAPALI.equals(vardiya.getDurum())) {
            throw new BusinessException("Vardiya kapanmadan Z raporu alinamaz");
        }
        LocalDateTime bitis = vardiya.getKapanisZamani();
        RaporVerisi veri = raporVerisi(vardiya, bitis);
        BigDecimal beklenen = DURUM_KAPALI.equals(vardiya.getDurum()) && vardiya.getBeklenenNakit() != null
                ? vardiya.getBeklenenNakit()
                : vardiya.getAcilisSayim().add(veri.nakitGiris).subtract(veri.nakitCikis);
        List<PosVardiyaKupurDTO> acilisKupur = kupurRepository
                .findByVardiyaIdAndYonOrderByKupurDesc(vardiya.getId(), YON_ACILIS).stream()
                .map(this::kupurDto).collect(Collectors.toList());
        List<PosVardiyaKupurDTO> kapanisKupur = kupurRepository
                .findByVardiyaIdAndYonOrderByKupurDesc(vardiya.getId(), YON_KAPANIS).stream()
                .map(this::kupurDto).collect(Collectors.toList());
        return PosVardiyaRaporDTO.builder()
                .vardiyaId(vardiya.getId())
                .kasaId(vardiya.getKasaId())
                .kasaAd(kasaAdBul(vardiya.getKasaId()))
                .kullaniciId(vardiya.getKullaniciId())
                .kullaniciAd(kullaniciAdBul(vardiya.getKullaniciId()))
                .durum(vardiya.getDurum())
                .acilisZamani(vardiya.getAcilisZamani())
                .kapanisZamani(vardiya.getKapanisZamani())
                .acilisSayim(vardiya.getAcilisSayim())
                .nakitGiris(veri.nakitGiris)
                .nakitCikis(veri.nakitCikis)
                .beklenenNakit(beklenen)
                .kapanisSayim(vardiya.getKapanisSayim())
                .fark(vardiya.getFark())
                .farkAciklama(vardiya.getFarkAciklama())
                .aciklama(vardiya.getAciklama())
                .satisAdedi(veri.satisAdedi)
                .satisToplam(veri.satisToplam)
                .acilisKupurler(acilisKupur)
                .kapanisKupurler(kapanisKupur)
                .hareketler(veri.hareketler)
                .build();
    }

    private static class RaporVerisi {
        BigDecimal nakitGiris = BigDecimal.ZERO;
        BigDecimal nakitCikis = BigDecimal.ZERO;
        long satisAdedi = 0;
        BigDecimal satisToplam = BigDecimal.ZERO;
        List<PosVardiyaRaporDTO.Hareket> hareketler = new ArrayList<>();
    }

    private RaporVerisi raporVerisi(KasaVardiya vardiya, LocalDateTime bitis) {
        RaporVerisi veri = new RaporVerisi();
        List<KasaHareket> hareketler = bitis == null
                ? kasaHareketRepository.vardiyaHareketleriAcik(vardiya.getKasaId(), vardiya.getAcilisZamani())
                : kasaHareketRepository.vardiyaHareketleri(vardiya.getKasaId(), vardiya.getAcilisZamani(), bitis);
        if (hareketler == null) hareketler = List.of();
        for (KasaHareket h : hareketler) {
            BigDecimal t = h.getTutar() != null ? h.getTutar() : BigDecimal.ZERO;
            if ("GELIR".equals(h.getTur())) {
                veri.nakitGiris = veri.nakitGiris.add(t);
            } else if ("GIDER".equals(h.getTur())) {
                veri.nakitCikis = veri.nakitCikis.add(t);
            }
            veri.hareketler.add(PosVardiyaRaporDTO.Hareket.builder()
                    .id(h.getId())
                    .hareketTarihi(h.getHareketTarihi())
                    .olusturmaTarihi(h.getOlusturmaTarihi())
                    .tur(h.getTur())
                    .tutar(t)
                    .aciklama(h.getAciklama())
                    .kaynakTip(h.getKaynakTip())
                    .build());
        }
        LocalDate basGun = vardiya.getAcilisZamani().toLocalDate();
        LocalDate bitGun = bitis != null ? bitis.toLocalDate() : LocalDate.now();
        if (bitGun.isBefore(basGun)) bitGun = basGun;
        List<Fatura> faturalar = faturaRepository.findBySirketIdAndTarihBetween(
                vardiya.getSirketId(), basGun, bitGun);
        if (faturalar != null) {
            for (Fatura f : faturalar) {
                if (!Objects.equals(vardiya.getKasaId(), f.getKasaId())) continue;
                if (f.getTur() != Fatura.FaturaTur.SATIS) continue;
                if (f.getDurum() == Fatura.FaturaDurum.IPTAL) continue;
                LocalDateTime olusturma = f.getOlusturmaTarihi();
                if (olusturma != null) {
                    if (olusturma.isBefore(vardiya.getAcilisZamani())) continue;
                    if (bitis != null && !olusturma.isBefore(bitis)) continue;
                }
                veri.satisAdedi++;
                veri.satisToplam = veri.satisToplam.add(
                        f.getGenelToplam() != null ? f.getGenelToplam() : BigDecimal.ZERO);
            }
        }
        return veri;
    }

    private List<PosVardiyaKupurDTO> normalizeKupurler(List<PosVardiyaKupurDTO> liste) {
        if (liste == null) return List.of();
        List<PosVardiyaKupurDTO> temiz = new ArrayList<>();
        for (PosVardiyaKupurDTO k : liste) {
            if (k == null) continue;
            if (k.getKupur() == null || k.getKupur().signum() <= 0) {
                throw new BusinessException("Kupur degeri 0'dan buyuk olmalidir");
            }
            int adet = k.getAdet() != null ? k.getAdet() : 0;
            if (adet < 0) throw new BusinessException("Kupur adedi negatif olamaz");
            BigDecimal tutar = k.getKupur().multiply(BigDecimal.valueOf(adet));
            temiz.add(PosVardiyaKupurDTO.builder().kupur(k.getKupur()).adet(adet).tutar(tutar).build());
        }
        return temiz;
    }

    private BigDecimal kupurToplami(List<PosVardiyaKupurDTO> kupurler) {
        if (kupurler == null || kupurler.isEmpty()) return null;
        return kupurler.stream()
                .map(k -> k.getTutar() != null ? k.getTutar() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private void kupurKaydet(Long vardiyaId, String yon, List<PosVardiyaKupurDTO> kupurler) {
        if (kupurler == null || kupurler.isEmpty()) return;
        for (PosVardiyaKupurDTO k : kupurler) {
            kupurRepository.save(KasaVardiyaKupur.builder()
                    .vardiyaId(vardiyaId)
                    .yon(yon)
                    .kupur(k.getKupur())
                    .adet(k.getAdet())
                    .tutar(k.getTutar() != null ? k.getTutar() : k.getKupur().multiply(BigDecimal.valueOf(k.getAdet())))
                    .build());
        }
    }

    private KasaVardiya vardiyaBul(Long id, Long sirketId) {
        KasaVardiya vardiya = vardiyaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("KasaVardiya", id));
        tenantChecker.check(vardiya.getSirketId(), "KasaVardiya");
        if (sirketId != null && !Objects.equals(vardiya.getSirketId(), sirketId)) {
            throw new ResourceNotFoundException("KasaVardiya", id);
        }
        return vardiya;
    }

    private KasaVardiya vardiyaBulForUpdate(Long id, Long sirketId) {
        KasaVardiya vardiya = vardiyaRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("KasaVardiya", id));
        tenantChecker.check(vardiya.getSirketId(), "KasaVardiya");
        if (sirketId != null && !Objects.equals(vardiya.getSirketId(), sirketId)) {
            throw new ResourceNotFoundException("KasaVardiya", id);
        }
        return vardiya;
    }

    private Long kasaSubeBul(Long kasaId) {
        if (kasaId == null || kasaRepository == null) return null;
        return kasaRepository.findById(kasaId).map(Kasa::getSubeId).orElse(null);
    }

    private PosVardiyaDTO dto(KasaVardiya v) {
        return PosVardiyaDTO.builder()
                .id(v.getId())
                .kasaId(v.getKasaId())
                .kasaAd(kasaAdBul(v.getKasaId()))
                .subeId(kasaSubeBul(v.getKasaId()))
                .sirketId(v.getSirketId())
                .kullaniciId(v.getKullaniciId())
                .kullaniciAd(kullaniciAdBul(v.getKullaniciId()))
                .kapanisKullaniciId(v.getKapanisKullaniciId())
                .kapanisKullaniciAd(v.getKapanisKullaniciId() != null ? kullaniciAdBul(v.getKapanisKullaniciId()) : null)
                .acilisZamani(v.getAcilisZamani())
                .kapanisZamani(v.getKapanisZamani())
                .durum(v.getDurum())
                .acilisSayim(v.getAcilisSayim())
                .kapanisSayim(v.getKapanisSayim())
                .beklenenNakit(v.getBeklenenNakit())
                .fark(v.getFark())
                .farkAciklama(v.getFarkAciklama())
                .aciklama(v.getAciklama())
                .acilisKupurler(kupurRepository.findByVardiyaIdAndYonOrderByKupurDesc(v.getId(), YON_ACILIS)
                        .stream().map(this::kupurDto).collect(Collectors.toList()))
                .kapanisKupurler(kupurRepository.findByVardiyaIdAndYonOrderByKupurDesc(v.getId(), YON_KAPANIS)
                        .stream().map(this::kupurDto).collect(Collectors.toList()))
                .build();
    }

    private PosVardiyaKupurDTO kupurDto(KasaVardiyaKupur k) {
        return PosVardiyaKupurDTO.builder()
                .kupur(k.getKupur()).adet(k.getAdet()).tutar(k.getTutar()).build();
    }

    private String kasaAdBul(Long kasaId) {
        return kasaRepository.findById(kasaId).map(Kasa::getAd).orElse(null);
    }

    private String kullaniciAdBul(Long kullaniciId) {
        if (kullaniciId == null) return null;
        return kullaniciRepository.findById(kullaniciId)
                .map(k -> k.getDisplayName() != null && !k.getDisplayName().isBlank()
                        ? k.getDisplayName() : k.getUsername())
                .orElse(null);
    }
}
