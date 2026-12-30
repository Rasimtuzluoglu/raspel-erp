package com.raspel.erp.service.finans;

import com.raspel.erp.config.TenantChecker;
import com.raspel.erp.dto.finans.MasrafDTO;
import com.raspel.erp.entity.finans.Banka;
import com.raspel.erp.entity.finans.BankaHareketi;
import com.raspel.erp.entity.finans.Kasa;
import com.raspel.erp.entity.finans.KasaHareket;
import com.raspel.erp.entity.finans.Masraf;
import com.raspel.erp.entity.sistem.Proje;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.exception.ResourceNotFoundException;
import com.raspel.erp.repository.finans.BankaHareketiRepository;
import com.raspel.erp.repository.finans.BankaRepository;
import com.raspel.erp.repository.finans.KasaHareketRepository;
import com.raspel.erp.repository.finans.KasaRepository;
import com.raspel.erp.repository.finans.MasrafRepository;
import com.raspel.erp.repository.sistem.ProjeRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Masraf yönetimi. Tutar KDV DAHİL kabul edilir; matrah/KDV ayrıştırılır.
 * Ödeme kasa/banka seçilirse masraf anında ilgili hesaptan çıkış işlenir ve
 * muhasebe fişi (770 + 191 / kasa-banka veya satıcılar) otomatik üretilir.
 */
@Service
@Transactional
@RequiredArgsConstructor
@Slf4j
public class MasrafService {

    private final MasrafRepository masrafRepository;
    private final TenantChecker tenantChecker;
    private final com.raspel.erp.service.sistem.AuditLogService auditLogService;
    private final com.raspel.erp.config.CacheYardimci cacheYardimci;
    private final KasaRepository kasaRepository;
    private final KasaHareketRepository kasaHareketRepository;
    private final BankaRepository bankaRepository;
    private final BankaHareketiRepository bankaHareketiRepository;
    private final com.raspel.erp.service.sistem.DonemService donemService;
    private final com.raspel.erp.service.muhasebe.OtomatikMuhasebeService otomatikMuhasebeService;
    private final com.raspel.erp.repository.finans.CariHesapRepository cariHesapRepository;
    private final com.raspel.erp.service.sistem.KategoriService kategoriService;
    private final com.raspel.erp.service.sistem.DashboardYayinService dashboardYayinService;
    private final ProjeRepository projeRepository;
    private final DovizKurYardimcisi dovizKurYardimcisi;

    @Transactional(readOnly = true)
    public Page<MasrafDTO> tumunuGetir(Long sirketId, Pageable pageable) {
        return masrafRepository.findBySirketIdOrderByTarihDesc(sirketId, pageable).map(this::entityToDTO);
    }

    /** Masraf KPI özeti: bu ay/bu yıl toplam, bu yıl KDV ve toplam kayıt sayısı. */
    @Transactional(readOnly = true)
    public com.raspel.erp.dto.finans.MasrafOzetDTO ozet(Long sirketId) {
        if (sirketId == null) {
            return com.raspel.erp.dto.finans.MasrafOzetDTO.builder()
                    .buAyToplam(BigDecimal.ZERO).buYilToplam(BigDecimal.ZERO).buYilKdv(BigDecimal.ZERO)
                    .toplamKayit(0).build();
        }
        LocalDate bugun = LocalDate.now();
        LocalDate ayBaslangic = bugun.withDayOfMonth(1);
        LocalDate ayBitis = bugun.withDayOfMonth(bugun.lengthOfMonth());
        LocalDate yilBaslangic = bugun.withDayOfYear(1);
        LocalDate yilBitis = bugun.withDayOfYear(bugun.lengthOfYear());
        return com.raspel.erp.dto.finans.MasrafOzetDTO.builder()
                .buAyToplam(masrafRepository.sumTutarBySirketIdAndTarihBetween(sirketId, ayBaslangic, ayBitis))
                .buYilToplam(masrafRepository.sumTutarBySirketIdAndTarihBetween(sirketId, yilBaslangic, yilBitis))
                .buYilKdv(masrafRepository.sumKdvBySirketIdAndTarihBetween(sirketId, yilBaslangic, yilBitis))
                .toplamKayit(masrafRepository.countBySirketId(sirketId))
                .build();
    }

    @Transactional(readOnly = true)
    public MasrafDTO getir(Long id) {
        Masraf m = masrafRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Masraf", id));
        tenantChecker.check(m.getSirketId(), "Masraf");
        return entityToDTO(m);
    }

    /**
     * Masraf listesi: kategori, tarih aralığı ve serbest metin araması + sayfalama.
     */
    @Transactional(readOnly = true)
    public Page<MasrafDTO> filtreli(Long sirketId, String kategori, LocalDate baslangic,
                                    LocalDate bitis, String q, String masrafMerkezi, Long projeId,
                                    Pageable pageable) {
        if (sirketId == null) {
            return Page.empty(pageable);
        }
        String kategoriFiltre = (kategori == null || kategori.isBlank() || "TUMU".equalsIgnoreCase(kategori))
                ? null : kategori.trim().toUpperCase(Locale.ROOT);
        String merkezFiltre = normalizeMasrafMerkezi(masrafMerkezi);
        // `:q` ham terim değil, joker kaçışlı `%terim%` deseni olmalı
        // (PostgreSQL lower(bytea) hatasını önleyen `LIKE :q ESCAPE '\\'` kalıbı).
        String arama = com.raspel.erp.util.AramaTemizleyici.like(q);
        return masrafRepository.filtrele(sirketId, kategoriFiltre, baslangic, bitis, arama,
                        merkezFiltre, projeId, pageable)
                .map(this::entityToDTO);
    }

    /**
     * Masraf merkezi kırılımlı masraf raporu. Masraf merkezi tanımsız kayıtlar
     * {@code ATANMAMIS} anahtarı altında toplanır.
     */
    @Transactional(readOnly = true)
    public Map<String, Object> masrafMerkeziRaporu(Long sirketId, LocalDate baslangic, LocalDate bitis) {
        LocalDate bas = baslangic != null ? baslangic : LocalDate.of(2000, 1, 1);
        LocalDate bit = bitis != null ? bitis : LocalDate.now();
        if (bas.isAfter(bit)) {
            throw new BusinessException("Başlangıç tarihi bitiş tarihinden sonra olamaz");
        }
        Map<String, Object> sonuc = new LinkedHashMap<>();
        sonuc.put("baslangic", bas);
        sonuc.put("bitis", bit);
        if (sirketId == null) {
            sonuc.put("satirlar", List.of());
            sonuc.put("toplamAdet", 0L);
            sonuc.put("toplamTutar", para(BigDecimal.ZERO));
            sonuc.put("toplamMatrah", para(BigDecimal.ZERO));
            sonuc.put("toplamKdv", para(BigDecimal.ZERO));
            return sonuc;
        }

        Map<String, Grup> gruplar = new LinkedHashMap<>();
        long toplamAdet = 0L;
        BigDecimal toplamTutar = BigDecimal.ZERO;
        BigDecimal toplamMatrah = BigDecimal.ZERO;
        BigDecimal toplamKdv = BigDecimal.ZERO;

        for (Masraf m : masrafRepository.findBySirketIdAndTarihBetween(sirketId, bas, bit)) {
            String anahtar = (m.getMasrafMerkezi() == null || m.getMasrafMerkezi().isBlank())
                    ? "ATANMAMIS" : m.getMasrafMerkezi().trim();
            Grup g = gruplar.computeIfAbsent(anahtar, k -> new Grup());
            BigDecimal tutar = m.getTutar() != null ? m.getTutar() : BigDecimal.ZERO;
            BigDecimal matrah = m.getMatrah() != null ? m.getMatrah() : BigDecimal.ZERO;
            BigDecimal kdv = m.getKdvTutar() != null ? m.getKdvTutar() : BigDecimal.ZERO;
            g.adet++;
            g.tutar = g.tutar.add(tutar);
            g.matrah = g.matrah.add(matrah);
            g.kdvTutar = g.kdvTutar.add(kdv);
            toplamAdet++;
            toplamTutar = toplamTutar.add(tutar);
            toplamMatrah = toplamMatrah.add(matrah);
            toplamKdv = toplamKdv.add(kdv);
        }

        List<Map<String, Object>> satirlar = new ArrayList<>();
        for (Map.Entry<String, Grup> e : gruplar.entrySet()) {
            Grup g = e.getValue();
            Map<String, Object> satir = new LinkedHashMap<>();
            satir.put("masrafMerkezi", e.getKey());
            satir.put("adet", g.adet);
            satir.put("tutar", para(g.tutar));
            satir.put("matrah", para(g.matrah));
            satir.put("kdvTutar", para(g.kdvTutar));
            satirlar.add(satir);
        }
        satirlar.sort(Comparator
                .comparing((Map<String, Object> s) -> (BigDecimal) s.get("tutar"), Comparator.reverseOrder())
                .thenComparing(s -> (String) s.get("masrafMerkezi")));

        sonuc.put("satirlar", satirlar);
        sonuc.put("toplamAdet", toplamAdet);
        sonuc.put("toplamTutar", para(toplamTutar));
        sonuc.put("toplamMatrah", para(toplamMatrah));
        sonuc.put("toplamKdv", para(toplamKdv));
        return sonuc;
    }

    private static final class Grup {
        long adet;
        BigDecimal tutar = BigDecimal.ZERO;
        BigDecimal matrah = BigDecimal.ZERO;
        BigDecimal kdvTutar = BigDecimal.ZERO;
    }

    @CacheEvict(value = "lookup", allEntries = true)
    public MasrafDTO olustur(MasrafDTO dto, Long sirketId) {
        if (dto.getTutar() == null || dto.getTutar().signum() <= 0) {
            throw new BusinessException("Masraf tutarı sıfırdan büyük olmalıdır");
        }
        if (dto.getKasaId() != null && dto.getBankaId() != null) {
            throw new BusinessException("Ödeme hem kasadan hem bankadan yapılamaz; tek hesap seçin");
        }
        masrafDogrula(dto.getKategori(), dto.getOdemeYontemi(), dto.getCariHesapId());
        String masrafMerkezi = normalizeMasrafMerkezi(dto.getMasrafMerkezi());
        Long projeId = projeDogrula(dto.getProjeId(), sirketId);
        LocalDate tarih = dto.getTarih() != null ? dto.getTarih() : LocalDate.now();
        donemService.kilitKontrol(sirketId, tarih, "masraf oluşturma");

        BigDecimal kdvOrani = dto.getKdvOrani() != null ? dto.getKdvOrani() : BigDecimal.ZERO;
        var satir = com.raspel.erp.util.FaturaTutar.satir(dto.getTutar(), BigDecimal.ONE, BigDecimal.ZERO, kdvOrani);

        // Kategori registry'de get-or-create edilir (MASRAF, adlar büyük harf).
        com.raspel.erp.entity.sistem.Kategori kategori = kategoriService.resolve(
                sirketId, com.raspel.erp.entity.sistem.KategoriKapsam.MASRAF, dto.getKategori());

        Long subeId = dto.getSubeId();
        var aktifKapsam = com.raspel.erp.service.sube.SubeKapsamYardimcisi.aktif();
        if (aktifKapsam != null && aktifKapsam.kisitli()) {
            subeId = aktifKapsam.aktifSubeId();
            if (subeId == null && aktifKapsam.izinliSubeIds() != null && !aktifKapsam.izinliSubeIds().isEmpty()) {
                subeId = aktifKapsam.izinliSubeIds().get(0);
            }
        }

        Masraf masraf = Masraf.builder()
                .tarih(tarih)
                .tutar(dto.getTutar())
                .matrah(satir.net())
                .kdvOrani(kdvOrani)
                .kdvTutar(satir.kdv())
                .aciklama(dto.getAciklama())
                .kategori(kategori != null ? kategori.getAd() : dto.getKategori().trim().toUpperCase(Locale.ROOT))
                .kategoriId(kategori != null ? kategori.getId() : null)
                .cariHesapId(dto.getCariHesapId())
                .belgeNo(dto.getBelgeNo())
                .odemeYontemi(normalizeOdemeYontemi(dto.getOdemeYontemi()))
                .kasaId(dto.getKasaId())
                .bankaId(dto.getBankaId())
                .masrafMerkezi(masrafMerkezi)
                .projeId(projeId)
                .sirketId(sirketId)
                .subeId(subeId)
                .build();
        Masraf kaydedilen = masrafRepository.save(masraf);

        odemeIsle(kaydedilen);
        otomatikMuhasebeService.masrafIsle(kaydedilen);
        cacheYardimci.commitSonrasiTemizle("dashboard");
        dashboardYayinService.yayinla(sirketId, "MASRAF", "Masraf eklendi: " + kaydedilen.getTutar() + " ₺");
        return entityToDTO(kaydedilen);
    }

    @CacheEvict(value = "lookup", allEntries = true)
    public MasrafDTO guncelle(Long id, MasrafDTO dto) {
        Masraf masraf = masrafRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Masraf", id));
        tenantChecker.check(masraf.getSirketId(), "Masraf");
        // Faz 0.9: tutar/ödeme değişikliklerinde kasa/banka bakiyesi tutarlı
        // kalsın diye önce ESKİ ödeme tersine çevrilir, sonra yeni ödeme işlenir.
        if (dto.getTutar() != null && dto.getTutar().signum() <= 0) {
            throw new BusinessException("Masraf tutarı sıfırdan büyük olmalıdır");
        }
        if (dto.getKasaId() != null && dto.getBankaId() != null) {
            throw new BusinessException("Ödeme hem kasadan hem bankadan yapılamaz; tek hesap seçin");
        }
        String yeniKategori = dto.getKategori() != null ? dto.getKategori() : masraf.getKategori();
        String yeniOdeme = dto.getOdemeYontemi() != null ? dto.getOdemeYontemi() : masraf.getOdemeYontemi();
        Long yeniCari = dto.getCariHesapId() != null ? dto.getCariHesapId() : masraf.getCariHesapId();
        masrafDogrula(yeniKategori, yeniOdeme, yeniCari);
        String yeniMasrafMerkezi = normalizeMasrafMerkezi(dto.getMasrafMerkezi());
        Long yeniProjeId = projeDogrula(dto.getProjeId(), masraf.getSirketId());

        // Eski ödeme (varsa) geri alınır; kasa/banka eski tutar kadar iade edilir.
        odemeTersineCevir(masraf);

        if (dto.getTarih() != null) masraf.setTarih(dto.getTarih());
        if (dto.getTutar() != null) masraf.setTutar(dto.getTutar());
        if (dto.getAciklama() != null) masraf.setAciklama(dto.getAciklama());
        com.raspel.erp.entity.sistem.Kategori kategori = kategoriService.resolve(
                masraf.getSirketId(), com.raspel.erp.entity.sistem.KategoriKapsam.MASRAF, yeniKategori);
        masraf.setKategori(kategori != null ? kategori.getAd() : yeniKategori.trim().toUpperCase(Locale.ROOT));
        masraf.setKategoriId(kategori != null ? kategori.getId() : null);
        if (dto.getCariHesapId() != null) masraf.setCariHesapId(dto.getCariHesapId());
        if (dto.getBelgeNo() != null) masraf.setBelgeNo(dto.getBelgeNo());
        masraf.setOdemeYontemi(normalizeOdemeYontemi(yeniOdeme));
        // PUT (tam güncelleme): ödeme hesabı istemciden gelen değerle belirlenir
        // (null = ödeme hesabı yok / kaldırılır). Böylece kasa↔banka geçişi doğru işler.
        masraf.setKasaId(dto.getKasaId());
        masraf.setBankaId(dto.getBankaId());
        // PUT (tam güncelleme): masraf merkezi/proje null gelirse temizlenir.
        masraf.setMasrafMerkezi(yeniMasrafMerkezi);
        masraf.setProjeId(yeniProjeId);
        if (dto.getSubeId() != null) {
            var aktifKapsam = com.raspel.erp.service.sube.SubeKapsamYardimcisi.aktif();
            if (aktifKapsam == null || !aktifKapsam.kisitli()) masraf.setSubeId(dto.getSubeId());
        }
        // KDV yeniden ayrıştırılır (tutar KDV dahil).
        BigDecimal kdvOrani = dto.getKdvOrani() != null ? dto.getKdvOrani() : masraf.getKdvOrani();
        if (kdvOrani == null) kdvOrani = BigDecimal.ZERO;
        var satir = com.raspel.erp.util.FaturaTutar.satir(masraf.getTutar(), BigDecimal.ONE, BigDecimal.ZERO, kdvOrani);
        masraf.setKdvOrani(kdvOrani);
        masraf.setMatrah(satir.net());
        masraf.setKdvTutar(satir.kdv());
        Masraf kaydedilen = masrafRepository.save(masraf);
        // Yeni ödeme işlenir (güncel tutar/hesap ile).
        odemeIsle(kaydedilen);
        // Tutar/KDV değişmiş olabilir: eski fiş iptal edilip yenisi üretilir.
        otomatikMuhasebeService.kaynakFisIptal(kaydedilen.getSirketId(),
                com.raspel.erp.service.muhasebe.OtomatikMuhasebeService.KAYNAK_MASRAF, kaydedilen.getId());
        otomatikMuhasebeService.masrafIsle(kaydedilen);
        cacheYardimci.commitSonrasiTemizle("dashboard");
        dashboardYayinService.yayinla(kaydedilen.getSirketId(), "MASRAF",
                "Masraf güncellendi: " + kaydedilen.getTutar() + " ₺");
        return entityToDTO(kaydedilen);
    }

    @CacheEvict(value = "lookup", allEntries = true)
    public void sil(Long id) {
        Masraf m = masrafRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Masraf", id));
        tenantChecker.check(m.getSirketId(), "Masraf");
        auditLogService.finansalSilmeLog("Masraf", id,
                "Masraf silindi: " + m.getTutar() + " TL - " + (m.getAciklama() != null ? m.getAciklama() : "")
                        + (m.getTarih() != null ? " (" + m.getTarih() + ")" : ""));
        odemeTersineCevir(m);
        otomatikMuhasebeService.kaynakFisIptal(m.getSirketId(),
                com.raspel.erp.service.muhasebe.OtomatikMuhasebeService.KAYNAK_MASRAF, m.getId());
        masrafRepository.deleteById(id);
        cacheYardimci.commitSonrasiTemizle("dashboard");
        dashboardYayinService.yayinla(m.getSirketId(), "MASRAF", "Masraf silindi: " + m.getTutar() + " ₺");
    }

    /** Masraf ödemesi: seçilen kasa/banka hesabından çıkış işlenir. */
    private void odemeIsle(Masraf m) {
        BigDecimal tutar = m.getTutar();
        if (tutar == null || tutar.signum() <= 0) return;
        if (m.getKasaId() != null) {
            Kasa kasa = kasaRepository.findByIdForUpdate(m.getKasaId())
                    .orElseThrow(() -> new ResourceNotFoundException("Kasa", m.getKasaId()));
            tenantChecker.check(kasa.getSirketId(), "Kasa");
            dovizKurYardimcisi.tryHesapZorunlu(kasa, "masraf ödemesi");
            BigDecimal bakiye = kasa.getBakiye() != null ? kasa.getBakiye() : BigDecimal.ZERO;
            if (bakiye.compareTo(tutar) < 0) {
                throw new BusinessException("Kasada yetersiz bakiye. Mevcut: " + bakiye + " ₺");
            }
            kasa.setBakiye(bakiye.subtract(tutar));
            kasaRepository.save(kasa);
            kasaHareketRepository.save(KasaHareket.builder()
                    .kasa(kasa).tur("GIDER").tutar(tutar)
                    .hareketTarihi(m.getTarih() != null ? m.getTarih() : LocalDate.now())
                    .aciklama("Masraf" + (m.getBelgeNo() != null ? " #" + m.getBelgeNo() : "")
                            + (m.getAciklama() != null ? " - " + m.getAciklama() : ""))
                    .build());
        } else if (m.getBankaId() != null) {
            Banka banka = bankaRepository.findByIdForUpdate(m.getBankaId())
                    .orElseThrow(() -> new ResourceNotFoundException("Banka", m.getBankaId()));
            tenantChecker.check(banka.getSirketId(), "Banka");
            dovizKurYardimcisi.tryHesapZorunlu(banka, "masraf ödemesi");
            BigDecimal bakiye = banka.getBakiye() != null ? banka.getBakiye() : BigDecimal.ZERO;
            if (bakiye.compareTo(tutar) < 0) {
                throw new BusinessException("Bankada yetersiz bakiye. Mevcut: " + bakiye + " ₺");
            }
            banka.setBakiye(bakiye.subtract(tutar));
            bankaRepository.save(banka);
            bankaHareketiRepository.save(BankaHareketi.builder()
                    .bankaId(banka.getId())
                    .tarih(m.getTarih() != null ? m.getTarih() : LocalDate.now())
                    .aciklama("Masraf" + (m.getBelgeNo() != null ? " #" + m.getBelgeNo() : "")
                            + (m.getAciklama() != null ? " - " + m.getAciklama() : ""))
                    .borc(tutar)
                    .alacak(BigDecimal.ZERO)
                    .bakiye(banka.getBakiye())
                    .eslestirildi(false)
                    .sirketId(m.getSirketId())
                    .kaynakTip("MASRAF")
                    .build());
        }
    }

    /** Masraf silinince yapılan ödeme kasa/banka hesabına geri eklenir. */
    private void odemeTersineCevir(Masraf m) {
        BigDecimal tutar = m.getTutar();
        if (tutar == null || tutar.signum() <= 0) return;
        if (m.getKasaId() != null) {
            Kasa kasa = kasaRepository.findByIdForUpdate(m.getKasaId()).orElse(null);
            if (kasa == null) return;
            tenantChecker.check(kasa.getSirketId(), "Kasa");
            dovizKurYardimcisi.tryHesapZorunlu(kasa, "masraf iptali");
            kasa.setBakiye((kasa.getBakiye() != null ? kasa.getBakiye() : BigDecimal.ZERO).add(tutar));
            kasaRepository.save(kasa);
            kasaHareketRepository.save(KasaHareket.builder()
                    .kasa(kasa).tur("GELIR").tutar(tutar)
                    .hareketTarihi(LocalDate.now())
                    .aciklama("Masraf silindi (geri alındı) #" + m.getId())
                    .build());
        } else if (m.getBankaId() != null) {
            Banka banka = bankaRepository.findByIdForUpdate(m.getBankaId()).orElse(null);
            if (banka == null) return;
            tenantChecker.check(banka.getSirketId(), "Banka");
            dovizKurYardimcisi.tryHesapZorunlu(banka, "masraf iptali");
            banka.setBakiye((banka.getBakiye() != null ? banka.getBakiye() : BigDecimal.ZERO).add(tutar));
            bankaRepository.save(banka);
            bankaHareketiRepository.save(BankaHareketi.builder()
                    .bankaId(banka.getId())
                    .tarih(LocalDate.now())
                    .aciklama("Masraf silindi (geri alındı) #" + m.getId())
                    .borc(BigDecimal.ZERO)
                    .alacak(tutar)
                    .bakiye(banka.getBakiye())
                    .eslestirildi(false)
                    .sirketId(m.getSirketId())
                    .kaynakTip("MASRAF_IPTAL")
                    .build());
        }
    }

    private static final Set<String> ODEME_YONTEMLERI = Set.of("NAKIT", "HAVALE", "KART");

    private void masrafDogrula(String kategori, String odemeYontemi, Long cariHesapId) {
        if (kategori == null || kategori.isBlank()) {
            throw new BusinessException("Masraf kategorisi zorunludur");
        }
        if (odemeYontemi != null && !odemeYontemi.isBlank()
                && !ODEME_YONTEMLERI.contains(odemeYontemi.trim().toUpperCase(Locale.ROOT))) {
            throw new BusinessException("Geçersiz ödeme yöntemi");
        }
        if (cariHesapId != null) {
            var cari = cariHesapRepository.findById(cariHesapId)
                    .orElseThrow(() -> new ResourceNotFoundException("Cari hesap", cariHesapId));
            tenantChecker.check(cari.getSirketId(), "Cari hesap");
        }
    }

    private String normalizeOdemeYontemi(String odemeYontemi) {
        return (odemeYontemi == null || odemeYontemi.isBlank())
                ? null : odemeYontemi.trim().toUpperCase(Locale.ROOT);
    }

    /** Masraf merkezi: null/blank -> null, trim, en fazla 100 karakter. */
    private String normalizeMasrafMerkezi(String s) {
        if (s == null || s.isBlank()) return null;
        String t = s.trim();
        if (t.length() > 100) {
            throw new BusinessException("Masraf merkezi en fazla 100 karakter olabilir");
        }
        return t;
    }

    /** Proje varsa varlığını ve şirket uyumunu doğrular; null ise null döner. */
    private Long projeDogrula(Long projeId, Long sirketId) {
        if (projeId == null) return null;
        Proje proje = projeRepository.findById(projeId)
                .orElseThrow(() -> new ResourceNotFoundException("Proje", projeId));
        if (sirketId != null && !sirketId.equals(proje.getSirketId())) {
            throw new BusinessException("Proje bu şirkete ait değil");
        }
        return projeId;
    }

    private static BigDecimal para(BigDecimal v) {
        return (v != null ? v : BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
    }

    private MasrafDTO entityToDTO(Masraf m) {
        return MasrafDTO.builder()
                .id(m.getId()).tarih(m.getTarih()).tutar(m.getTutar())
                .aciklama(m.getAciklama()).kategori(m.getKategori())
                .kategoriId(m.getKategoriId())
                .cariHesapId(m.getCariHesapId()).belgeNo(m.getBelgeNo())
                .kdvOrani(m.getKdvOrani()).kdvTutar(m.getKdvTutar()).matrah(m.getMatrah())
                .odemeYontemi(m.getOdemeYontemi()).kasaId(m.getKasaId()).bankaId(m.getBankaId())
                .masrafMerkezi(m.getMasrafMerkezi()).projeId(m.getProjeId())
                .sirketId(m.getSirketId()).subeId(m.getSubeId()).olusturmaTarihi(m.getOlusturmaTarihi())
                .build();
    }
}
