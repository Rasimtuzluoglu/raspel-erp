package com.raspel.erp.service.finans;

import com.raspel.erp.config.TenantChecker;
import com.raspel.erp.dto.finans.BankaDTO;
import com.raspel.erp.dto.finans.BankaHareketiDTO;
import com.raspel.erp.dto.finans.BankaManuelHareketIstek;
import com.raspel.erp.entity.finans.Banka;
import com.raspel.erp.entity.finans.BankaHareketi;
import com.raspel.erp.exception.ResourceNotFoundException;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.repository.finans.BankaHareketiRepository;
import com.raspel.erp.repository.finans.BankaRepository;
import com.raspel.erp.service.sistem.AuditLogService;
import com.raspel.erp.service.sistem.DonemService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.time.LocalDate;

@Service
@Transactional
@RequiredArgsConstructor
@Slf4j
public class BankaService {

    private final BankaRepository bankaRepository;
    private final BankaHareketiRepository bankaHareketiRepository;
    private final TenantChecker tenantChecker;
    private final com.raspel.erp.config.CacheYardimci cacheYardimci;
    private final com.raspel.erp.service.sistem.DashboardYayinService dashboardYayinService;
    private final DonemService donemService;
    private final AuditLogService auditLogService;
    private final DovizKurYardimcisi dovizKurYardimcisi;

    @Transactional(readOnly = true)
    public Page<BankaDTO> tumBankalariGetir(Long sirketId, Pageable pageable) {
        return bankaRepository.findBySirketId(sirketId, pageable).map(this::entityDTOyeCevir);
    }

    @Transactional(readOnly = true)
    public BankaDTO bankaGetir(Long id) {
        Banka banka = bankaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Banka", id));
        tenantChecker.check(banka.getSirketId(), "Banka");
        return entityDTOyeCevir(banka);
    }

    /**
     * Bankalar ekranı KPI özeti: hesap sayısı, toplam/pozitif bakiye ve
     * eşleşmemiş (mutabakat bekleyen) hareket sayısı.
     */
    @Transactional(readOnly = true)
    public com.raspel.erp.dto.finans.BankaOzetDTO ozet(Long sirketId) {
        if (sirketId == null) {
            return com.raspel.erp.dto.finans.BankaOzetDTO.builder()
                    .toplamBakiye(BigDecimal.ZERO).pozitifBakiye(BigDecimal.ZERO).build();
        }
        BigDecimal toplam = bankaRepository.sumBakiyeBySirketId(sirketId);
        BigDecimal pozitif = bankaRepository.sumPozitifBakiyeBySirketId(sirketId);
        return com.raspel.erp.dto.finans.BankaOzetDTO.builder()
                .toplamBanka(bankaRepository.countBySirketId(sirketId))
                .toplamBakiye(toplam != null ? toplam : BigDecimal.ZERO)
                .pozitifBakiye(pozitif != null ? pozitif : BigDecimal.ZERO)
                .eslesmemisHareket(bankaHareketiRepository.countBySirketIdAndEslestirildiFalse(sirketId))
                .build();
    }

    /** IBAN'i karsilastirma icin normalize eder (bosluk yok, buyuk harf). */
    private String normalizeIban(String iban) {
        if (iban == null) return null;
        String s = iban.replaceAll("\\s+", "").toUpperCase(java.util.Locale.ROOT);
        return s.isBlank() ? null : s;
    }

    @CacheEvict(value = "lookup", allEntries = true)
    public BankaDTO bankaOlustur(BankaDTO dto, Long sirketId) {
        log.info("Yeni banka hesabı oluşturuluyor: {}, sirketId: {}", dto.getAd(), sirketId);
        String iban = normalizeIban(dto.getIban());
        String hesapNo = dto.getHesapNo() != null && !dto.getHesapNo().isBlank() ? dto.getHesapNo().trim() : null;
        // Mükerrer kontrolü: aynı şirkette aynı IBAN/hesapNo iki kez tanımlanamaz.
        if (sirketId != null && iban != null && bankaRepository.existsBySirketIdAndIbanIgnoreCase(sirketId, iban)) {
            throw new BusinessException("Bu IBAN ile kayıtlı bir banka hesabı zaten var.");
        }
        if (sirketId != null && hesapNo != null && bankaRepository.existsBySirketIdAndHesapNoIgnoreCase(sirketId, hesapNo)) {
            throw new BusinessException("Bu hesap numarası ile kayıtlı bir banka hesabı zaten var.");
        }
        String pb = dovizKurYardimcisi.normalizeParaBirimi(dto.getParaBirimi());
        boolean doviz = !"TRY".equals(pb);
        BigDecimal acilisHam = dto.getBakiye() != null ? dto.getBakiye() : BigDecimal.ZERO;
        BigDecimal kur = BigDecimal.ONE;
        BigDecimal tlAcilis = acilisHam;
        BigDecimal dovizAcilis = BigDecimal.ZERO;
        if (doviz) {
            kur = dovizKurYardimcisi.kurGetir(pb, LocalDate.now());
            tlAcilis = dovizKurYardimcisi.tlKarsilik(acilisHam.abs(), kur);
            if (acilisHam.signum() < 0) tlAcilis = tlAcilis.negate();
            dovizAcilis = acilisHam;
        }
        Banka banka = Banka.builder()
                .ad(dto.getAd())
                .hesapNo(hesapNo)
                .iban(iban)
                .bakiye(tlAcilis)
                .paraBirimi(pb)
                .dovizBakiye(dovizAcilis)
                .sirketId(sirketId)
                .build();
        Banka kaydedilen = bankaRepository.save(banka);
        // QA-07: acilis bakiyesi banka hareketi olarak da yazilir (bakiye =
        // acilis + alacak - borc denklemi).
        BigDecimal acilis = kaydedilen.getBakiye() != null ? kaydedilen.getBakiye() : BigDecimal.ZERO;
        if (acilis.signum() != 0) {
            bankaHareketiRepository.save(com.raspel.erp.entity.finans.BankaHareketi.builder()
                    .bankaId(kaydedilen.getId())
                    .tarih(java.time.LocalDate.now())
                    .aciklama("Açılış bakiyesi")
                    .borc(acilis.signum() < 0 ? acilis.abs() : BigDecimal.ZERO)
                    .alacak(acilis.signum() > 0 ? acilis : BigDecimal.ZERO)
                    .bakiye(acilis)
                    .eslestirildi(false)
                    .sirketId(sirketId)
                    .kaynakTip("ACILIS")
                    .paraBirimi(pb)
                    .kur(kur)
                    .dovizTutar(doviz ? acilisHam.abs() : null)
                    .build());
        }
        cacheYardimci.commitSonrasiTemizle("dashboard");
        dashboardYayinService.yayinla(kaydedilen.getSirketId(), "BANKA", "Yeni banka hesabı: " + kaydedilen.getAd());
        return entityDTOyeCevir(kaydedilen);
    }

    @CacheEvict(value = "lookup", allEntries = true)
    public BankaDTO bankaGuncelle(Long id, BankaDTO dto) {
        Banka banka = bankaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Banka", id));
        tenantChecker.check(banka.getSirketId(), "Banka");
        Long sirketId = banka.getSirketId();
        if (dto.getParaBirimi() != null && !dto.getParaBirimi().isBlank()) {
            String yeniPb = dovizKurYardimcisi.normalizeParaBirimi(dto.getParaBirimi());
            String mevcutPb = dovizKurYardimcisi.normalizeParaBirimi(banka.getParaBirimi());
            if (!yeniPb.equals(mevcutPb)) {
                throw new BusinessException("Para birimi değiştirilemez");
            }
        }
        if (dto.getIban() != null) {
            String iban = normalizeIban(dto.getIban());
            if (sirketId != null && iban != null
                    && bankaRepository.existsBySirketIdAndIbanIgnoreCaseAndIdNot(sirketId, iban, id)) {
                throw new BusinessException("Bu IBAN ile kayıtlı bir banka hesabı zaten var.");
            }
            banka.setIban(iban);
        }
        if (dto.getHesapNo() != null) {
            String hesapNo = dto.getHesapNo().isBlank() ? null : dto.getHesapNo().trim();
            if (sirketId != null && hesapNo != null
                    && bankaRepository.existsBySirketIdAndHesapNoIgnoreCaseAndIdNot(sirketId, hesapNo, id)) {
                throw new BusinessException("Bu hesap numarası ile kayıtlı bir banka hesabı zaten var.");
            }
            banka.setHesapNo(hesapNo);
        }
        if (dto.getAd() != null) banka.setAd(dto.getAd());
        Banka guncellenen = bankaRepository.save(banka);
        cacheYardimci.commitSonrasiTemizle("dashboard");
        dashboardYayinService.yayinla(guncellenen.getSirketId(), "BANKA",
                "Banka hesabı güncellendi: " + guncellenen.getAd());
        return entityDTOyeCevir(guncellenen);
    }

    @CacheEvict(value = "lookup", allEntries = true)
    public void bankaSil(Long id) {
        Banka banka = bankaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Banka", id));
        tenantChecker.check(banka.getSirketId(), "Banka");
        if (banka.getBakiye() != null && banka.getBakiye().compareTo(BigDecimal.ZERO) != 0) {
            throw new BusinessException("Bakiyesi sıfır olmayan banka hesabı silinemez. Mevcut bakiye: " + banka.getBakiye() + " ₺");
        }
        if (dovizKurYardimcisi.dovizMi(banka.getParaBirimi())
                && banka.getDovizBakiye() != null && banka.getDovizBakiye().compareTo(BigDecimal.ZERO) != 0) {
            throw new BusinessException("Döviz bakiyesi sıfır olmayan banka hesabı silinemez. Mevcut döviz bakiye: "
                    + banka.getDovizBakiye() + " " + dovizKurYardimcisi.normalizeParaBirimi(banka.getParaBirimi()));
        }
        long hareketSayisi = bankaHareketiRepository.countByBankaId(id);
        if (hareketSayisi > 0) {
            throw new BusinessException("Bu banka hesabına ait " + hareketSayisi + " adet hareket kaydı bulunmaktadır. Önce hareketleri temizleyiniz.");
        }
        bankaRepository.deleteById(id);
        cacheYardimci.commitSonrasiTemizle("dashboard");
        dashboardYayinService.yayinla(banka.getSirketId(), "BANKA", "Banka hesabı silindi: " + banka.getAd());
    }

    private BankaDTO entityDTOyeCevir(Banka banka) {
        return BankaDTO.builder()
                .id(banka.getId())
                .ad(banka.getAd())
                .hesapNo(banka.getHesapNo())
                .iban(banka.getIban())
                .bakiye(banka.getBakiye())
                .paraBirimi(banka.getParaBirimi())
                .dovizBakiye(banka.getDovizBakiye())
                .olusturmaTarihi(banka.getOlusturmaTarihi())
                .build();
    }

    // ---------- Manuel banka hareketi (Faz 9B) ----------

    @Transactional
    public BankaHareketiDTO hareketEkle(Long bankaId, BankaManuelHareketIstek istek, Long sirketId, Long kullaniciId) {
        if (istek == null) {
            throw new BusinessException("İstek boş olamaz");
        }
        BigDecimal borc = istek.getBorc() != null ? istek.getBorc() : BigDecimal.ZERO;
        BigDecimal alacak = istek.getAlacak() != null ? istek.getAlacak() : BigDecimal.ZERO;
        if (borc.signum() < 0 || alacak.signum() < 0) {
            throw new BusinessException("Borç ve alacak negatif olamaz");
        }
        if (borc.stripTrailingZeros().scale() > 2 || alacak.stripTrailingZeros().scale() > 2) {
            throw new BusinessException("Tutar en fazla 2 ondalık basamak olabilir");
        }
        boolean borcVar = borc.signum() > 0;
        boolean alacakVar = alacak.signum() > 0;
        if (borcVar == alacakVar) {
            throw new BusinessException("Borç ve alacaktan yalnızca biri sıfırdan büyük olmalıdır");
        }
        LocalDate tarih = istek.getTarih() != null ? istek.getTarih() : LocalDate.now();
        LocalDate valorTarihi = istek.getValorTarihi() != null ? istek.getValorTarihi() : tarih;
        String aciklama = istek.getAciklama() != null && !istek.getAciklama().isBlank()
                ? istek.getAciklama().trim() : "Manuel banka hareketi";
        if (aciklama.length() > 500) aciklama = aciklama.substring(0, 500);

        donemService.kilitKontrol(sirketId, tarih, "banka hareketi ekleme");
        Banka banka = bankaRepository.findByIdForUpdate(bankaId)
                .orElseThrow(() -> new ResourceNotFoundException("Banka", bankaId));
        tenantChecker.check(banka.getSirketId(), "Banka");
        if (sirketId != null && banka.getSirketId() != null && !sirketId.equals(banka.getSirketId())) {
            throw new ResourceNotFoundException("Banka bu sirkete ait degil");
        }
        Long etkinSirketId = sirketId != null ? sirketId : banka.getSirketId();
        String pb = dovizKurYardimcisi.normalizeParaBirimi(banka.getParaBirimi());
        boolean doviz = !"TRY".equals(pb);
        BigDecimal mevcut = banka.getBakiye() != null ? banka.getBakiye() : BigDecimal.ZERO;
        BigDecimal yeniBakiye;
        BigDecimal kur = BigDecimal.ONE;
        BigDecimal dovizTutar = null;
        BigDecimal kayitBorc;
        BigDecimal kayitAlacak;
        if (doviz) {
            BigDecimal verilenKur = dovizKurYardimcisi.kurDogrula(istek.getKur());
            kur = verilenKur != null ? verilenKur : dovizKurYardimcisi.kurGetir(pb, tarih);
            dovizTutar = borcVar ? borc : alacak;
            BigDecimal tlTutar = dovizKurYardimcisi.tlKarsilik(dovizTutar, kur);
            BigDecimal mevcutDoviz = banka.getDovizBakiye() != null ? banka.getDovizBakiye() : BigDecimal.ZERO;
            if (alacakVar) {
                yeniBakiye = mevcut.add(tlTutar);
                banka.setDovizBakiye(mevcutDoviz.add(dovizTutar));
            } else {
                yeniBakiye = mevcut.subtract(tlTutar);
                banka.setDovizBakiye(mevcutDoviz.subtract(dovizTutar));
            }
            kayitBorc = borcVar ? tlTutar : BigDecimal.ZERO;
            kayitAlacak = alacakVar ? tlTutar : BigDecimal.ZERO;
        } else {
            yeniBakiye = mevcut.add(alacak).subtract(borc);
            kayitBorc = borc;
            kayitAlacak = alacak;
        }
        // Yetersiz bakiye kontrolü yok: banka hesabı kredili mevduat olabilir.
        banka.setBakiye(yeniBakiye);
        bankaRepository.save(banka);

        BankaHareketi hareket = BankaHareketi.builder()
                .bankaId(bankaId)
                .sirketId(etkinSirketId)
                .tarih(tarih)
                .valorTarihi(valorTarihi)
                .aciklama(aciklama)
                .borc(kayitBorc)
                .alacak(kayitAlacak)
                .bakiye(yeniBakiye)
                .eslestirildi(false)
                .kaynak("DEFTER")
                .kaynakTip("MANUEL")
                .paraBirimi(pb)
                .kur(kur)
                .dovizTutar(dovizTutar)
                .build();
        BankaHareketi kaydedilen = bankaHareketiRepository.save(hareket);
        String ozet = "Manuel banka hareketi eklendi: " + (borcVar ? "Borç " + kayitBorc : "Alacak " + kayitAlacak)
                + " - " + banka.getAd();
        try {
            auditLogService.logBasit(kullaniciId, etkinSirketId, "EKLE", "BankaHareketi", kaydedilen.getId(),
                    ozet, aciklama, null, null, null, "Finans", 10);
        } catch (Exception e) {
            log.warn("Manuel banka hareketi denetim kaydı yazılamadı: {}", e.getMessage());
        }
        cacheYardimci.commitSonrasiTemizle("dashboard");
        dashboardYayinService.yayinla(etkinSirketId, "BANKA", ozet);
        return hareketToDTO(kaydedilen);
    }

    @Transactional
    public void hareketSilManuel(Long bankaId, Long hareketId, Long sirketId, Long kullaniciId) {
        BankaHareketi hareket = bankaHareketiRepository.findById(hareketId)
                .orElseThrow(() -> new ResourceNotFoundException("Banka hareketi", hareketId));
        tenantChecker.check(hareket.getSirketId(), "Banka hareketi");
        if (hareket.getBankaId() == null || !hareket.getBankaId().equals(bankaId)) {
            throw new BusinessException("Banka hareketi bu banka hesabına ait değil");
        }
        if (sirketId != null && hareket.getSirketId() != null && !sirketId.equals(hareket.getSirketId())) {
            throw new ResourceNotFoundException("Banka hareketi bu sirkete ait degil");
        }
        if (!"DEFTER".equalsIgnoreCase(hareket.getKaynak())
                || hareket.getKaynakTip() == null
                || !"MANUEL".equalsIgnoreCase(hareket.getKaynakTip())) {
            throw new BusinessException("Yalnızca manuel banka hareketleri silinebilir");
        }
        LocalDate tarih = hareket.getTarih() != null ? hareket.getTarih() : LocalDate.now();
        Long etkinSirketId = sirketId != null ? sirketId : hareket.getSirketId();
        donemService.kilitKontrol(etkinSirketId, tarih, "banka hareketi silme");

        Banka banka = bankaRepository.findByIdForUpdate(bankaId)
                .orElseThrow(() -> new ResourceNotFoundException("Banka", bankaId));
        tenantChecker.check(banka.getSirketId(), "Banka");
        if (sirketId != null && banka.getSirketId() != null && !sirketId.equals(banka.getSirketId())) {
            throw new ResourceNotFoundException("Banka bu sirkete ait degil");
        }
        BigDecimal borc = hareket.getBorc() != null ? hareket.getBorc() : BigDecimal.ZERO;
        BigDecimal alacak = hareket.getAlacak() != null ? hareket.getAlacak() : BigDecimal.ZERO;
        BigDecimal mevcut = banka.getBakiye() != null ? banka.getBakiye() : BigDecimal.ZERO;
        banka.setBakiye(mevcut.subtract(alacak).add(borc));
        if (dovizKurYardimcisi.dovizMi(banka.getParaBirimi()) && hareket.getDovizTutar() != null) {
            BigDecimal doviz = hareket.getDovizTutar();
            BigDecimal mevcutDoviz = banka.getDovizBakiye() != null ? banka.getDovizBakiye() : BigDecimal.ZERO;
            if (alacak.signum() > 0) {
                banka.setDovizBakiye(mevcutDoviz.subtract(doviz));
            } else if (borc.signum() > 0) {
                banka.setDovizBakiye(mevcutDoviz.add(doviz));
            }
        }
        bankaRepository.save(banka);

        String detay = "Manuel banka hareketi silindi: "
                + (borc.signum() > 0 ? "Borç " + borc : "Alacak " + alacak)
                + (hareket.getAciklama() != null ? " - " + hareket.getAciklama() : "");
        auditLogService.finansalSilmeLog("BankaHareketi", hareketId, detay.length() > 500 ? detay.substring(0, 500) : detay);
        bankaHareketiRepository.deleteById(hareketId);
        cacheYardimci.commitSonrasiTemizle("dashboard");
        dashboardYayinService.yayinla(hareket.getSirketId() != null ? hareket.getSirketId() : etkinSirketId,
                "BANKA", "Manuel banka hareketi silindi: " + (hareket.getAciklama() != null ? hareket.getAciklama() : ""));
    }

    private BankaHareketiDTO hareketToDTO(BankaHareketi h) {
        return BankaHareketiDTO.builder()
                .id(h.getId())
                .bankaId(h.getBankaId())
                .tarih(h.getTarih())
                .valorTarihi(h.getValorTarihi())
                .aciklama(h.getAciklama())
                .borc(h.getBorc())
                .alacak(h.getAlacak())
                .bakiye(h.getBakiye())
                .eslesenFaturaId(h.getEslesenFaturaId())
                .eslestirildi(h.getEslestirildi())
                .kaynak(h.getKaynak())
                .kaynakTip(h.getKaynakTip())
                .kaynakId(h.getKaynakId())
                .paraBirimi(h.getParaBirimi())
                .kur(h.getKur())
                .dovizTutar(h.getDovizTutar())
                .transferId(h.getTransferId())
                .sirketId(h.getSirketId())
                .olusturmaTarihi(h.getOlusturmaTarihi())
                .build();
    }
}
