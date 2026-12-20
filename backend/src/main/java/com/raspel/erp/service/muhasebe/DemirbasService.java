package com.raspel.erp.service.muhasebe;

import com.raspel.erp.dto.muhasebe.DemirbasAmortismanDTO;
import com.raspel.erp.dto.muhasebe.DemirbasCikisIstek;
import com.raspel.erp.dto.muhasebe.DemirbasDTO;
import com.raspel.erp.dto.muhasebe.DemirbasIslemSonucDTO;
import com.raspel.erp.dto.muhasebe.DemirbasOzetDTO;
import com.raspel.erp.entity.muhasebe.Demirbas;
import com.raspel.erp.entity.muhasebe.DemirbasAmortisman;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.exception.ResourceNotFoundException;
import com.raspel.erp.repository.muhasebe.DemirbasAmortismanRepository;
import com.raspel.erp.repository.muhasebe.DemirbasRepository;
import com.raspel.erp.service.sistem.ExcelExportService;
import com.raspel.erp.service.sube.SubeErisimService;
import com.raspel.erp.util.AmortismanHesaplayici;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.*;

/**
 * Demirbaş ve amortisman yönetimi.
 *
 * <p>Tüm hesaplamalar {@link AmortismanHesaplayici} ile yapılır; dönem işleme
 * {@code (demirbas_id, yil, ay)} tekil anahtarı sayesinde idempotenttir.
 * Alış, amortisman ve satış/ıskarta için {@link OtomatikMuhasebeService}
 * üzerinden yevmiye fişi üretilir.</p>
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class DemirbasService {

    private final DemirbasRepository demirbasRepository;
    private final DemirbasAmortismanRepository amortismanRepository;
    private final OtomatikMuhasebeService otomatikMuhasebeService;
    private final ExcelExportService excelExportService;

    private static final Set<String> GECERLI_YONTEMLER = Set.of("NORMAL", "AZALAN_BAKIYELER", "KIST");
    private static final String DURUM_AKTIF = "AKTIF";
    private static final String DURUM_TAMAMEN = "TAMAMEN_AMORTIS";
    private static final String DURUM_SATILDI = "SATILDI";
    private static final String DURUM_ISKARTA = "ISKARTA";

    private boolean gorunur(Demirbas d, SubeErisimService.Kapsam kapsam) {
        if (d == null) return false;
        if (kapsam == null || !kapsam.kisitli()) return true;
        if (kapsam.aktifSubeId() != null) return kapsam.aktifSubeId().equals(d.getSubeId());
        return d.getSubeId() != null && kapsam.izinliSubeIds() != null
                && kapsam.izinliSubeIds().contains(d.getSubeId());
    }

    @Transactional(readOnly = true)
    public Page<DemirbasDTO> listele(Long sirketId, String arama, String kategori, String durum,
                                    Pageable pageable, SubeErisimService.Kapsam kapsam) {
        if (sirketId == null) return Page.empty(pageable);
        String q = arama != null && !arama.isBlank() ? arama.trim().toLowerCase(Locale.ROOT) : null;
        String kat = kategori != null && !kategori.isBlank() && !"TUMU".equalsIgnoreCase(kategori)
                ? kategori.trim() : null;
        String dur = durum != null && !durum.isBlank() && !"TUMU".equalsIgnoreCase(durum)
                ? durum.trim().toUpperCase(Locale.ROOT) : null;

        List<Demirbas> filtreli = demirbasRepository.findBySirketIdOrderByAlisTarihiDescIdDesc(sirketId)
                .stream()
                .filter(d -> gorunur(d, kapsam))
                .filter(d -> kat == null || (d.getKategori() != null && d.getKategori().equalsIgnoreCase(kat)))
                .filter(d -> dur == null || dur.equalsIgnoreCase(d.getDurum()))
                .filter(d -> q == null || icerir(d.getDemirbasKodu(), q) || icerir(d.getAd(), q)
                        || icerir(d.getKategori(), q) || icerir(d.getSeriNo(), q)
                        || icerir(d.getMarka(), q) || icerir(d.getModel(), q))
                .toList();
        if (pageable == null || pageable.isUnpaged()) {
            return new PageImpl<>(filtreli.stream().map(this::entityToDTO).toList());
        }
        int bas = (int) Math.min(pageable.getOffset(), filtreli.size());
        int bit = Math.min(bas + pageable.getPageSize(), filtreli.size());
        List<DemirbasDTO> dilim = filtreli.subList(bas, bit).stream().map(this::entityToDTO).toList();
        return new PageImpl<>(dilim, pageable, filtreli.size());
    }

    private boolean icerir(String deger, String q) {
        return deger != null && deger.toLowerCase(Locale.ROOT).contains(q);
    }

    @Transactional(readOnly = true)
    public DemirbasOzetDTO ozet(Long sirketId, SubeErisimService.Kapsam kapsam) {
        if (sirketId == null) {
            return DemirbasOzetDTO.builder().toplamMaliyet(BigDecimal.ZERO)
                    .birikmisAmortisman(BigDecimal.ZERO).netDefterDegeri(BigDecimal.ZERO)
                    .buYilAmortisman(BigDecimal.ZERO).aktifNetDefterDegeri(BigDecimal.ZERO).build();
        }
        List<Demirbas> liste = demirbasRepository.findBySirketIdOrderByAlisTarihiDescIdDesc(sirketId)
                .stream().filter(d -> gorunur(d, kapsam)).toList();
        BigDecimal toplamMaliyet = BigDecimal.ZERO;
        BigDecimal birikmis = BigDecimal.ZERO;
        BigDecimal net = BigDecimal.ZERO;
        BigDecimal aktifNet = BigDecimal.ZERO;
        long aktif = 0;
        Set<Long> idler = new HashSet<>();
        for (Demirbas d : liste) {
            idler.add(d.getId());
            toplamMaliyet = toplamMaliyet.add(nz(d.getMaliyetBedeli()));
            birikmis = birikmis.add(nz(d.getBirikmisAmortisman()));
            net = net.add(nz(d.getNetDefterDegeri()));
            if (aktifDurum(d.getDurum())) {
                aktif++;
                aktifNet = aktifNet.add(nz(d.getNetDefterDegeri()));
            }
        }
        BigDecimal buYil = BigDecimal.ZERO;
        int yil = LocalDate.now().getYear();
        for (DemirbasAmortisman a : amortismanRepository.findBySirketIdAndYilOrderByDemirbasIdAscYilAscAyAsc(sirketId, yil)) {
            if (idler.contains(a.getDemirbasId())) buYil = buYil.add(nz(a.getTutar()));
        }
        return DemirbasOzetDTO.builder()
                .toplamVarlik(liste.size())
                .aktifVarlik(aktif)
                .toplamMaliyet(toplamMaliyet.setScale(2, RoundingMode.HALF_UP))
                .birikmisAmortisman(birikmis.setScale(2, RoundingMode.HALF_UP))
                .netDefterDegeri(net.setScale(2, RoundingMode.HALF_UP))
                .aktifNetDefterDegeri(aktifNet.setScale(2, RoundingMode.HALF_UP))
                .buYilAmortisman(buYil.setScale(2, RoundingMode.HALF_UP))
                .build();
    }

    private boolean aktifDurum(String durum) {
        return DURUM_AKTIF.equalsIgnoreCase(durum) || DURUM_TAMAMEN.equalsIgnoreCase(durum);
    }

    @Transactional(readOnly = true)
    public DemirbasDTO getir(Long id, Long sirketId, SubeErisimService.Kapsam kapsam) {
        Demirbas d = getirYetkili(id, sirketId, kapsam);
        DemirbasDTO dto = entityToDTO(d);
        dto.setAmortismanlar(amortismanRepository.findByDemirbasIdOrderByYilAscAyAsc(d.getId())
                .stream().map(this::amortismanToDTO).toList());
        return dto;
    }

    private Demirbas getirYetkili(Long id, Long sirketId, SubeErisimService.Kapsam kapsam) {
        Demirbas d = demirbasRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Demirbas", id));
        if (!Objects.equals(d.getSirketId(), sirketId)) {
            throw new ResourceNotFoundException("Demirbas", id);
        }
        if (!gorunur(d, kapsam)) {
            throw new org.springframework.security.access.AccessDeniedException("Bu demirbasa erisim yetkiniz yok");
        }
        return d;
    }

    @Transactional
    public DemirbasDTO olustur(DemirbasDTO dto, Long sirketId, Long kullaniciId, SubeErisimService.Kapsam kapsam) {
        if (dto == null) throw new BusinessException("Demirbas bilgisi zorunludur");
        if (dto.getDemirbasKodu() == null || dto.getDemirbasKodu().isBlank()) {
            throw new BusinessException("Demirbas kodu zorunludur");
        }
        if (dto.getAd() == null || dto.getAd().isBlank()) {
            throw new BusinessException("Demirbas adi zorunludur");
        }
        if (dto.getAlisTarihi() == null) throw new BusinessException("Alis tarihi zorunludur");
        if (dto.getMaliyetBedeli() == null || dto.getMaliyetBedeli().signum() <= 0) {
            throw new BusinessException("Maliyet bedeli sifirdan buyuk olmalidir");
        }
        if (dto.getFaydaliOmurYil() == null || dto.getFaydaliOmurYil() <= 0) {
            throw new BusinessException("Faydali omur en az 1 yil olmalidir");
        }
        String kod = dto.getDemirbasKodu().trim();
        if (demirbasRepository.existsBySirketIdAndDemirbasKoduIgnoreCase(sirketId, kod)) {
            throw new BusinessException("Bu demirbas kodu zaten kayitli: " + kod);
        }
        String yontem = normalizeYontem(dto.getAmortismanYontemi());
        BigDecimal maliyet = dto.getMaliyetBedeli().setScale(2, RoundingMode.HALF_UP);
        BigDecimal kalinti = nz(dto.getKalintiDeger()).setScale(2, RoundingMode.HALF_UP);
        if (kalinti.signum() < 0) throw new BusinessException("Kalinti deger negatif olamaz");
        if (kalinti.compareTo(maliyet) > 0) throw new BusinessException("Kalinti deger maliyet bedelinden buyuk olamaz");

        Long subeId = dto.getSubeId();
        if (kapsam != null && kapsam.kisitli()) {
            subeId = kapsam.aktifSubeId() != null ? kapsam.aktifSubeId()
                    : (kapsam.izinliSubeIds() != null && !kapsam.izinliSubeIds().isEmpty()
                    ? kapsam.izinliSubeIds().get(0) : null);
            if (subeId == null) throw new BusinessException("Sube secilmelidir");
        }

        Demirbas d = Demirbas.builder()
                .sirketId(sirketId)
                .subeId(subeId)
                .demirbasKodu(kod)
                .ad(dto.getAd().trim())
                .kategori(dto.getKategori())
                .seriNo(dto.getSeriNo())
                .marka(dto.getMarka())
                .model(dto.getModel())
                .tedarikciCariId(dto.getTedarikciCariId())
                .alisTarihi(dto.getAlisTarihi())
                .maliyetBedeli(maliyet)
                .faydaliOmurYil(dto.getFaydaliOmurYil())
                .amortismanYontemi(yontem)
                .kistUygula(Boolean.TRUE.equals(dto.getKistUygula()))
                .kalintiDeger(kalinti)
                .birikmisAmortisman(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP))
                .netDefterDegeri(maliyet)
                .durum(DURUM_AKTIF)
                .sorumluKullaniciId(dto.getSorumluKullaniciId())
                .aciklama(dto.getAciklama())
                .olusturanKullaniciId(kullaniciId)
                .build();
        Demirbas kaydedilen = demirbasRepository.save(d);
        otomatikMuhasebeService.demirbasAlisIsle(kaydedilen);
        log.info("Demirbas olusturuldu: {} - {} (sirket {})", kaydedilen.getDemirbasKodu(), kaydedilen.getAd(), sirketId);
        return entityToDTO(kaydedilen);
    }

    private String normalizeYontem(String yontem) {
        if (yontem == null || yontem.isBlank()) return AmortismanHesaplayici.NORMAL;
        String y = yontem.trim().toUpperCase(Locale.ROOT);
        if (!GECERLI_YONTEMLER.contains(y)) {
            throw new BusinessException("Gecersiz amortisman yontemi: " + yontem);
        }
        return y;
    }

    @Transactional
    public DemirbasDTO guncelle(Long id, DemirbasDTO dto, Long sirketId, SubeErisimService.Kapsam kapsam) {
        Demirbas d = getirYetkili(id, sirketId, kapsam);
        if (dto == null) throw new BusinessException("Demirbas bilgisi zorunludur");
        String yeniKod = dto.getDemirbasKodu() != null && !dto.getDemirbasKodu().isBlank()
                ? dto.getDemirbasKodu().trim() : d.getDemirbasKodu();
        if (!yeniKod.equalsIgnoreCase(d.getDemirbasKodu())
                && demirbasRepository.existsBySirketIdAndDemirbasKoduIgnoreCaseAndIdNot(sirketId, yeniKod, id)) {
            throw new BusinessException("Bu demirbas kodu zaten kayitli: " + yeniKod);
        }
        String yeniAd = dto.getAd() != null && !dto.getAd().isBlank() ? dto.getAd().trim() : d.getAd();
        String yeniYontem = dto.getAmortismanYontemi() != null && !dto.getAmortismanYontemi().isBlank()
                ? normalizeYontem(dto.getAmortismanYontemi()) : d.getAmortismanYontemi();
        LocalDate yeniAlis = dto.getAlisTarihi() != null ? dto.getAlisTarihi() : d.getAlisTarihi();
        BigDecimal yeniMaliyet = dto.getMaliyetBedeli() != null
                ? dto.getMaliyetBedeli().setScale(2, RoundingMode.HALF_UP) : d.getMaliyetBedeli();
        Integer yeniOmur = dto.getFaydaliOmurYil() != null ? dto.getFaydaliOmurYil() : d.getFaydaliOmurYil();
        BigDecimal yeniKalinti = dto.getKalintiDeger() != null
                ? dto.getKalintiDeger().setScale(2, RoundingMode.HALF_UP) : d.getKalintiDeger();
        boolean yeniKist = dto.getKistUygula() != null ? dto.getKistUygula() : Boolean.TRUE.equals(d.getKistUygula());

        if (yeniMaliyet.signum() <= 0) throw new BusinessException("Maliyet bedeli sifirdan buyuk olmalidir");
        if (yeniOmur == null || yeniOmur <= 0) throw new BusinessException("Faydali omur en az 1 yil olmalidir");
        if (yeniKalinti == null || yeniKalinti.signum() < 0) throw new BusinessException("Kalinti deger negatif olamaz");
        if (yeniKalinti.compareTo(yeniMaliyet) > 0) {
            throw new BusinessException("Kalinti deger maliyet bedelinden buyuk olamaz");
        }

        boolean finansalDegisti = yeniMaliyet.compareTo(nz(d.getMaliyetBedeli())) != 0
                || !Objects.equals(yeniOmur, d.getFaydaliOmurYil())
                || !yeniKalinti.equals(nz(d.getKalintiDeger()))
                || !Objects.equals(yeniAlis, d.getAlisTarihi())
                || !yeniYontem.equals(d.getAmortismanYontemi())
                || yeniKist != Boolean.TRUE.equals(d.getKistUygula());
        if (finansalDegisti && amortismanRepository.countByDemirbasId(id) > 0) {
            throw new BusinessException("Amortisman kaydi olan demirbasta maliyet, omur, yontem veya alis tarihi degistirilemez");
        }
        if (!DURUM_AKTIF.equalsIgnoreCase(d.getDurum()) && finansalDegisti) {
            throw new BusinessException("Cikis yapilmis demirbasta finansal alanlar degistirilemez");
        }

        boolean maliyetDegisti = yeniMaliyet.compareTo(nz(d.getMaliyetBedeli())) != 0;
        d.setDemirbasKodu(yeniKod);
        d.setAd(yeniAd);
        d.setAlisTarihi(yeniAlis);
        d.setMaliyetBedeli(yeniMaliyet);
        d.setFaydaliOmurYil(yeniOmur);
        d.setKalintiDeger(yeniKalinti);
        d.setAmortismanYontemi(yeniYontem);
        d.setKistUygula(yeniKist);
        if (dto.getKategori() != null) d.setKategori(dto.getKategori());
        if (dto.getSeriNo() != null) d.setSeriNo(dto.getSeriNo());
        if (dto.getMarka() != null) d.setMarka(dto.getMarka());
        if (dto.getModel() != null) d.setModel(dto.getModel());
        if (dto.getTedarikciCariId() != null) d.setTedarikciCariId(dto.getTedarikciCariId());
        if (dto.getSorumluKullaniciId() != null) d.setSorumluKullaniciId(dto.getSorumluKullaniciId());
        if (dto.getAciklama() != null) d.setAciklama(dto.getAciklama());
        if (kapsam == null || !kapsam.kisitli()) {
            if (dto.getSubeId() != null) d.setSubeId(dto.getSubeId());
        }
        if (amortismanRepository.countByDemirbasId(id) == 0) {
            d.setBirikmisAmortisman(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
            d.setNetDefterDegeri(yeniMaliyet);
        }
        Demirbas kaydedilen = demirbasRepository.save(d);
        if (maliyetDegisti && amortismanRepository.countByDemirbasId(id) == 0) {
            otomatikMuhasebeService.kaynakFisIptal(sirketId, OtomatikMuhasebeService.KAYNAK_DEMIRBAS_ALIS, id);
            otomatikMuhasebeService.demirbasAlisIsle(kaydedilen);
        }
        return entityToDTO(kaydedilen);
    }

    @Transactional
    public void sil(Long id, Long sirketId, SubeErisimService.Kapsam kapsam) {
        Demirbas d = getirYetkili(id, sirketId, kapsam);
        if (amortismanRepository.countByDemirbasId(id) > 0) {
            throw new BusinessException("Amortisman kaydi olan demirbas silinemez");
        }
        otomatikMuhasebeService.kaynakFisIptal(sirketId, OtomatikMuhasebeService.KAYNAK_DEMIRBAS_ALIS, id);
        otomatikMuhasebeService.kaynakFisIptal(sirketId, OtomatikMuhasebeService.KAYNAK_DEMIRBAS_CIKIS, id);
        demirbasRepository.delete(d);
    }

    /** Tanımlı faydalı ömür boyunca aylık amortisman planı (kaydetmeden önizleme). */
    @Transactional(readOnly = true)
    public List<DemirbasAmortismanDTO> planOnizleme(Long id, Long sirketId, SubeErisimService.Kapsam kapsam) {
        Demirbas d = getirYetkili(id, sirketId, kapsam);
        return AmortismanHesaplayici.plan(d.getMaliyetBedeli(), d.getKalintiDeger(), d.getFaydaliOmurYil(),
                        d.getAmortismanYontemi(), d.getKistUygula(), d.getAlisTarihi())
                .stream()
                .map(s -> DemirbasAmortismanDTO.builder()
                        .demirbasId(d.getId())
                        .yil(s.yil()).ay(s.ay()).tutar(s.tutar())
                        .birikmisAmortisman(s.birikmis()).netDefterDegeri(s.net())
                        .onizleme(true).build())
                .toList();
    }

    /**
     * Belirtilen dönem için amortismanı işler. Daha önce işlenmiş demirbaşlar
     * atlanır (idempotent). Her demirbaş için 770/257 yevmiye fişi üretilir.
     */
    @Transactional
    public DemirbasIslemSonucDTO donemIsle(Long sirketId, int yil, int ay, Long kullaniciId,
                                           SubeErisimService.Kapsam kapsam) {
        if (sirketId == null) throw new BusinessException("Sirket bilgisi bulunamadi");
        if (ay < 1 || ay > 12) throw new BusinessException("Gecersiz ay: " + ay);
        if (yil < 2000 || yil > 2100) throw new BusinessException("Gecersiz yil: " + yil);
        YearMonth donem = YearMonth.of(yil, ay);
        LocalDate donemSonu = donem.atEndOfMonth();

        List<Demirbas> adaylar = demirbasRepository.aktiflerBySirketIdAndAlisTarihiBefore(sirketId, donemSonu)
                .stream().filter(d -> gorunur(d, kapsam)).toList();
        int islenen = 0;
        int atlanan = 0;
        BigDecimal toplam = BigDecimal.ZERO;
        Long tekFisId = null;
        int fisSayisi = 0;

        for (Demirbas d : adaylar) {
            if (amortismanRepository.existsByDemirbasIdAndYilAndAy(d.getId(), yil, ay)) {
                atlanan++;
                continue;
            }
            List<AmortismanHesaplayici.Satir> plan = AmortismanHesaplayici.plan(
                    d.getMaliyetBedeli(), d.getKalintiDeger(), d.getFaydaliOmurYil(),
                    d.getAmortismanYontemi(), d.getKistUygula(), d.getAlisTarihi());
            Optional<AmortismanHesaplayici.Satir> satir = plan.stream()
                    .filter(s -> s.yil() == yil && s.ay() == ay)
                    .findFirst();
            if (satir.isEmpty() || satir.get().tutar().signum() <= 0) continue;

            BigDecimal maliyet = nz(d.getMaliyetBedeli());
            BigDecimal kalinti = nz(d.getKalintiDeger());
            BigDecimal maxAmortisman = maliyet.subtract(kalinti);
            BigDecimal oncekiBirikmis = nz(d.getBirikmisAmortisman());
            BigDecimal tutar = satir.get().tutar();
            BigDecimal yeniBirikmis = oncekiBirikmis.add(tutar);
            if (yeniBirikmis.compareTo(maxAmortisman) > 0) {
                yeniBirikmis = maxAmortisman;
                tutar = yeniBirikmis.subtract(oncekiBirikmis);
            }
            if (tutar.signum() <= 0) continue;
            BigDecimal yeniNet = maliyet.subtract(yeniBirikmis);

            String aciklama = "Amortisman " + donem + " - " + d.getDemirbasKodu()
                    + (d.getAd() != null ? " " + d.getAd() : "");
            Long fisId = otomatikMuhasebeService.demirbasAmortismanIsle(
                    sirketId, d.getId(), yil, ay, tutar, donemSonu, aciklama);

            d.setBirikmisAmortisman(yeniBirikmis.setScale(2, RoundingMode.HALF_UP));
            d.setNetDefterDegeri(yeniNet.setScale(2, RoundingMode.HALF_UP));
            if (yeniNet.compareTo(kalinti) <= 0 && DURUM_AKTIF.equalsIgnoreCase(d.getDurum())) {
                d.setDurum(DURUM_TAMAMEN);
            }
            demirbasRepository.save(d);

            amortismanRepository.save(DemirbasAmortisman.builder()
                    .demirbasId(d.getId())
                    .sirketId(sirketId)
                    .yil(yil).ay(ay)
                    .tutar(tutar.setScale(2, RoundingMode.HALF_UP))
                    .birikmisAmortisman(yeniBirikmis.setScale(2, RoundingMode.HALF_UP))
                    .netDefterDegeri(yeniNet.setScale(2, RoundingMode.HALF_UP))
                    .islendi(true).fisId(fisId)
                    .islemTarihi(LocalDateTime.now())
                    .build());
            islenen++;
            toplam = toplam.add(tutar);
            if (fisId != null) {
                fisSayisi++;
                if (fisSayisi == 1) tekFisId = fisId;
            }
        }
        log.info("Demirbas donem amortismani islendi - Sirket: {}, Donem: {}, Islenen: {}, Atlanan: {}, Toplam: {}",
                sirketId, donem, islenen, atlanan, toplam);
        return DemirbasIslemSonucDTO.builder()
                .yil(yil).ay(ay)
                .islenenAdet(islenen).atlananAdet(atlanan)
                .toplamTutar(toplam.setScale(2, RoundingMode.HALF_UP))
                .fisId(fisSayisi == 1 ? tekFisId : null)
                .build();
    }

    /** Satış veya ıskarta çıkışı; 255/257/100/679/689 yevmiye fişi üretir. */
    @Transactional
    public DemirbasDTO satisYap(Long id, DemirbasCikisIstek istek, Long sirketId, Long kullaniciId,
                                SubeErisimService.Kapsam kapsam) {
        Demirbas d = getirYetkili(id, sirketId, kapsam);
        if (!aktifDurum(d.getDurum())) {
            throw new BusinessException("Bu demirbas icin zaten cikis yapilmis: " + d.getDurum());
        }
        if (istek == null) throw new BusinessException("Cikis bilgisi zorunludur");
        LocalDate tarih = istek.getTarih() != null ? istek.getTarih() : LocalDate.now();
        if (d.getAlisTarihi() != null && tarih.isBefore(d.getAlisTarihi())) {
            throw new BusinessException("Cikis tarihi alis tarihinden once olamaz");
        }
        boolean iskarta = Boolean.TRUE.equals(istek.getIskarta());
        BigDecimal bedel = iskarta ? BigDecimal.ZERO : nz(istek.getBedel());
        if (!iskarta && bedel.signum() < 0) throw new BusinessException("Satis bedeli negatif olamaz");

        d.setDurum(iskarta ? DURUM_ISKARTA : DURUM_SATILDI);
        d.setCikisTarihi(tarih);
        d.setCikisBedeli(bedel.setScale(2, RoundingMode.HALF_UP));
        if (istek.getAciklama() != null && !istek.getAciklama().isBlank()) {
            String mevcut = d.getAciklama();
            String ek = " | Cikis: " + istek.getAciklama().trim();
            d.setAciklama(mevcut == null || mevcut.isBlank() ? ek.substring(3) : mevcut + ek);
        }
        Demirbas kaydedilen = demirbasRepository.save(d);
        otomatikMuhasebeService.demirbasCikisIsle(kaydedilen);
        log.info("Demirbas cikisi yapildi: {} - {} ({})", kaydedilen.getDemirbasKodu(), kaydedilen.getDurum(), tarih);
        return entityToDTO(kaydedilen);
    }

    @Transactional(readOnly = true)
    public byte[] excel(Long sirketId, SubeErisimService.Kapsam kapsam) {
        List<Demirbas> liste = demirbasRepository.findBySirketIdOrderByAlisTarihiDescIdDesc(sirketId)
                .stream().filter(d -> gorunur(d, kapsam)).toList();
        String[] kolonlar = {"Kod", "Ad", "Kategori", "Seri No", "Alis Tarihi", "Maliyet Bedeli",
                "Faydali Omur", "Yontem", "Kist", "Kalinti Deger", "Birikmis Amortisman",
                "Net Defter Degeri", "Durum", "Cikis Tarihi"};
        List<Map<String, Object>> satirlar = new ArrayList<>();
        for (Demirbas d : liste) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("Kod", d.getDemirbasKodu());
            m.put("Ad", d.getAd());
            m.put("Kategori", d.getKategori());
            m.put("Seri No", d.getSeriNo());
            m.put("Alis Tarihi", d.getAlisTarihi() != null ? d.getAlisTarihi().toString() : "");
            m.put("Maliyet Bedeli", d.getMaliyetBedeli());
            m.put("Faydali Omur", d.getFaydaliOmurYil());
            m.put("Yontem", d.getAmortismanYontemi());
            m.put("Kist", Boolean.TRUE.equals(d.getKistUygula()) ? "Evet" : "Hayir");
            m.put("Kalinti Deger", d.getKalintiDeger());
            m.put("Birikmis Amortisman", d.getBirikmisAmortisman());
            m.put("Net Defter Degeri", d.getNetDefterDegeri());
            m.put("Durum", d.getDurum());
            m.put("Cikis Tarihi", d.getCikisTarihi() != null ? d.getCikisTarihi().toString() : "");
            satirlar.add(m);
        }
        return excelExportService.export("Demirbaslar", kolonlar, satirlar);
    }

    /**
     * Ay sonu zamanlanmış işi: ayın 1'inde saat 02:30'da önceki ayın amortismanını
     * tüm şirketler için işler. Idempotent olduğu için tekrar çalışması güvenlidir.
     */
    @Scheduled(cron = "${app.demirbas.amortisman-cron:0 30 2 1 * *}")
    public void aylikAmortismanIsle() {
        YearMonth oncekiAy = YearMonth.now().minusMonths(1);
        for (Long sirketId : demirbasRepository.findDistinctSirketIds()) {
            try {
                DemirbasIslemSonucDTO sonuc = donemIsle(sirketId, oncekiAy.getYear(), oncekiAy.getMonthValue(),
                        null, SubeErisimService.Kapsam.tumu());
                log.info("Zamanlanmis demirbas amortismani - Sirket: {}, Donem: {}, Islenen: {}",
                        sirketId, oncekiAy, sonuc.getIslenenAdet());
            } catch (Exception e) {
                log.error("Zamanlanmis demirbas amortismani basarisiz - Sirket: {}, Donem: {}",
                        sirketId, oncekiAy, e);
            }
        }
    }

    private DemirbasDTO entityToDTO(Demirbas d) {
        return DemirbasDTO.builder()
                .id(d.getId()).sirketId(d.getSirketId()).subeId(d.getSubeId())
                .demirbasKodu(d.getDemirbasKodu()).ad(d.getAd()).kategori(d.getKategori())
                .seriNo(d.getSeriNo()).marka(d.getMarka()).model(d.getModel())
                .tedarikciCariId(d.getTedarikciCariId()).alisTarihi(d.getAlisTarihi())
                .maliyetBedeli(d.getMaliyetBedeli()).faydaliOmurYil(d.getFaydaliOmurYil())
                .amortismanYontemi(d.getAmortismanYontemi()).kistUygula(d.getKistUygula())
                .kalintiDeger(d.getKalintiDeger())
                .birikmisAmortisman(d.getBirikmisAmortisman())
                .netDefterDegeri(d.getNetDefterDegeri())
                .durum(d.getDurum()).cikisTarihi(d.getCikisTarihi()).cikisBedeli(d.getCikisBedeli())
                .sorumluKullaniciId(d.getSorumluKullaniciId()).aciklama(d.getAciklama())
                .olusturanKullaniciId(d.getOlusturanKullaniciId())
                .olusturmaTarihi(d.getOlusturmaTarihi()).guncellemeTarihi(d.getGuncellemeTarihi())
                .build();
    }

    private DemirbasAmortismanDTO amortismanToDTO(DemirbasAmortisman a) {
        return DemirbasAmortismanDTO.builder()
                .id(a.getId()).demirbasId(a.getDemirbasId())
                .yil(a.getYil()).ay(a.getAy()).tutar(a.getTutar())
                .birikmisAmortisman(a.getBirikmisAmortisman())
                .netDefterDegeri(a.getNetDefterDegeri())
                .islendi(a.getIslendi()).fisId(a.getFisId()).islemTarihi(a.getIslemTarihi())
                .onizleme(false)
                .build();
    }

    private static BigDecimal nz(BigDecimal v) {
        return v != null ? v : BigDecimal.ZERO;
    }
}
