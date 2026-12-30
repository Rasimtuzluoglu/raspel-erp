package com.raspel.erp.service.finans;

import com.raspel.erp.config.CacheYardimci;
import com.raspel.erp.config.TenantChecker;
import com.raspel.erp.dto.finans.AvansDTO;
import com.raspel.erp.dto.finans.AvansMahsupDTO;
import com.raspel.erp.dto.finans.AvansMahsupIstek;
import com.raspel.erp.entity.finans.AvansMahsup;
import com.raspel.erp.entity.finans.CariHesap;
import com.raspel.erp.entity.finans.Hareket;
import com.raspel.erp.entity.ticaret.Fatura;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.exception.ResourceNotFoundException;
import com.raspel.erp.repository.finans.AvansMahsupRepository;
import com.raspel.erp.repository.finans.CariHesapRepository;
import com.raspel.erp.repository.finans.HareketRepository;
import com.raspel.erp.repository.ticaret.FaturaRepository;
import com.raspel.erp.service.sistem.AuditLogService;
import com.raspel.erp.service.sistem.DonemService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * Faz 9C-1: Cari avans raporu ve manuel avans mahsubu.
 *
 * <p>Avans, faturasız (faturaId=null), otomatik olmayan (kaynakTip=null) ve
 * açılış/devir satırı olmayan TAHSILAT/ODEME hareketidir. Mahsup yalnızca
 * faturanın ödenen/kalan tutarını günceller; cari deftere yeni satır yazılmaz
 * ve cari bakiye değişmez (avans zaten defterde kayıtlıdır).
 */
@Service
@Transactional
@RequiredArgsConstructor
@Slf4j
public class AvansService {

    private final AvansMahsupRepository avansMahsupRepository;
    private final HareketRepository hareketRepository;
    private final CariHesapRepository cariHesapRepository;
    private final FaturaRepository faturaRepository;
    private final HareketService hareketService;
    private final TenantChecker tenantChecker;
    private final DonemService donemService;
    private final AuditLogService auditLogService;
    private final CacheYardimci cacheYardimci;

    // ==================================================================
    // Rapor
    // ==================================================================

    @Transactional(readOnly = true)
    public Map<String, Object> avansOzeti(Long sirketId, Long cariId, String q) {
        List<AvansDTO> avanslar = new ArrayList<>();
        BigDecimal toplamKalan = BigDecimal.ZERO;
        BigDecimal musteriAvansi = BigDecimal.ZERO;
        BigDecimal tedarikciAvansi = BigDecimal.ZERO;

        if (sirketId != null) {
            List<Hareket> adaylar = hareketRepository.avansAdaylari(sirketId,
                    List.of(Hareket.HareketTuru.TAHSILAT, Hareket.HareketTuru.ODEME));
            Map<Long, BigDecimal> kullanimlar = kullanimMap(sirketId);
            String arama = q != null && !q.isBlank() ? q.trim().toLowerCase(Locale.ROOT) : null;

            for (Hareket h : adaylar) {
                CariHesap cari = h.getCariHesap();
                if (cariId != null && (cari == null || !cariId.equals(cari.getId()))) continue;
                if (arama != null) {
                    String cariAd = cari != null && cari.getAd() != null ? cari.getAd() : "";
                    if (!cariAd.toLowerCase(Locale.ROOT).contains(arama)) continue;
                }
                BigDecimal tutar = nz(h.getTutar());
                BigDecimal kullanilan = nz(kullanimlar.get(h.getId()));
                BigDecimal kalan = tutar.subtract(kullanilan);
                if (kalan.compareTo(BigDecimal.ZERO) <= 0) continue;

                avanslar.add(AvansDTO.builder()
                        .hareketId(h.getId())
                        .cariId(cari != null ? cari.getId() : null)
                        .cariAd(cari != null ? cari.getAd() : null)
                        .tur(h.getTur() != null ? h.getTur().name() : null)
                        .tarih(h.getHareketTarihi())
                        .tutar(tutar.setScale(2, RoundingMode.HALF_UP))
                        .kullanilan(kullanilan.setScale(2, RoundingMode.HALF_UP))
                        .kalan(kalan.setScale(2, RoundingMode.HALF_UP))
                        .aciklama(h.getAciklama())
                        .odemeYontemi(h.getOdemeYontemi())
                        .build());

                toplamKalan = toplamKalan.add(kalan);
                if (h.getTur() == Hareket.HareketTuru.TAHSILAT) {
                    musteriAvansi = musteriAvansi.add(kalan);
                } else if (h.getTur() == Hareket.HareketTuru.ODEME) {
                    tedarikciAvansi = tedarikciAvansi.add(kalan);
                }
            }
        }

        Map<String, Object> sonuc = new LinkedHashMap<>();
        sonuc.put("avanslar", avanslar);
        sonuc.put("toplamAdet", avanslar.size());
        sonuc.put("toplamKalan", toplamKalan.setScale(2, RoundingMode.HALF_UP));
        sonuc.put("musteriAvansi", musteriAvansi.setScale(2, RoundingMode.HALF_UP));
        sonuc.put("tedarikciAvansi", tedarikciAvansi.setScale(2, RoundingMode.HALF_UP));
        return sonuc;
    }

    private Map<Long, BigDecimal> kullanimMap(Long sirketId) {
        Map<Long, BigDecimal> map = new LinkedHashMap<>();
        for (Object[] row : avansMahsupRepository.toplamKullanimBySirketId(sirketId)) {
            if (row == null || row.length < 2 || row[0] == null) continue;
            Long avansId = ((Number) row[0]).longValue();
            BigDecimal toplam = row[1] == null ? BigDecimal.ZERO
                    : (row[1] instanceof BigDecimal b ? b : new BigDecimal(row[1].toString()));
            map.put(avansId, toplam);
        }
        return map;
    }

    @Transactional(readOnly = true)
    public List<AvansMahsupDTO> mahsuplar(Long sirketId, Long cariId) {
        if (sirketId == null) return List.of();
        List<AvansMahsup> liste = cariId != null
                ? avansMahsupRepository.findBySirketIdAndCariHesapIdOrderByTarihDescIdDesc(sirketId, cariId)
                : avansMahsupRepository.findBySirketIdOrderByTarihDescIdDesc(sirketId);
        return liste.stream().map(this::toDto).toList();
    }

    // ==================================================================
    // Manuel mahsup
    // ==================================================================

    public AvansMahsupDTO mahsupEt(AvansMahsupIstek istek, Long sirketId, Long kullaniciId) {
        if (istek == null) throw new BusinessException("Avans mahsup bilgisi zorunludur");
        if (sirketId == null) throw new BusinessException("Şirket bilgisi eksik");
        if (istek.getAvansHareketId() == null) throw new BusinessException("Avans hareketi zorunludur");
        if (istek.getFaturaId() == null) throw new BusinessException("Fatura zorunludur");

        Hareket avans = hareketRepository.findByIdForUpdate(istek.getAvansHareketId())
                .orElseThrow(() -> new ResourceNotFoundException("Hareket", istek.getAvansHareketId()));
        tenantChecker.check(avans.getSirketId(), "Hareket");
        if (!Objects.equals(sirketId, avans.getSirketId())) {
            throw new ResourceNotFoundException("Hareket bu şirkete ait değil");
        }
        boolean gecerliTur = avans.getTur() == Hareket.HareketTuru.TAHSILAT
                || avans.getTur() == Hareket.HareketTuru.ODEME;
        if (!gecerliTur || avans.getFaturaId() != null || avans.getKaynakTip() != null
                || Boolean.TRUE.equals(avans.getAcilis())) {
            throw new BusinessException("Yalnızca faturasız avans/fazla ödeme hareketleri mahsup edilebilir");
        }
        if (avans.getCariHesap() == null) {
            throw new BusinessException("Avans hareketinin cari hesabı bulunamadı");
        }

        Fatura fatura = faturaRepository.findByIdForUpdate(istek.getFaturaId())
                .orElseThrow(() -> new ResourceNotFoundException("Fatura", istek.getFaturaId()));
        tenantChecker.check(fatura.getSirketId(), "Fatura");
        if (!Objects.equals(sirketId, fatura.getSirketId())) {
            throw new ResourceNotFoundException("Fatura bu şirkete ait değil");
        }
        if (fatura.getCariHesap() == null
                || !Objects.equals(fatura.getCariHesap().getId(), avans.getCariHesap().getId())) {
            throw new BusinessException("Fatura bu cari hesaba ait değil");
        }
        Fatura.FaturaTur beklenenTur = avans.getTur() == Hareket.HareketTuru.TAHSILAT
                ? Fatura.FaturaTur.SATIS : Fatura.FaturaTur.ALIS;
        if (fatura.getTur() != beklenenTur) {
            throw new BusinessException("Avans türü ile fatura türü uyuşmuyor: "
                    + avans.getTur() + " avansı yalnızca " + beklenenTur + " faturasına mahsup edilebilir");
        }
        if (fatura.getDurum() != Fatura.FaturaDurum.KESILDI) {
            throw new BusinessException("Yalnızca kesilmiş faturalara avans mahsup edilebilir");
        }
        if ("ODENDI".equals(fatura.getOdemeDurumu()) || "IPTAL".equals(fatura.getOdemeDurumu())) {
            throw new BusinessException("Fatura zaten ödenmiş veya iptal edilmiş");
        }
        BigDecimal faturaAcik = acikTutar(fatura);
        if (faturaAcik.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("Faturanın açık tutarı bulunmuyor");
        }

        BigDecimal kullanilabilir = nz(avans.getTutar())
                .subtract(nz(avansMahsupRepository.toplamTutarByAvans(sirketId, avans.getId())));
        if (kullanilabilir.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("Avansın kullanılabilir bakiyesi bulunmuyor");
        }

        BigDecimal tutar;
        if (istek.getTutar() == null) {
            tutar = kullanilabilir.min(faturaAcik);
        } else {
            tutar = istek.getTutar();
            if (tutar.stripTrailingZeros().scale() > 2) {
                throw new BusinessException("Tutar en fazla 2 ondalık basamak içerebilir");
            }
            if (tutar.compareTo(BigDecimal.ZERO) <= 0) {
                throw new BusinessException("Tutar 0'dan büyük olmalıdır");
            }
            if (tutar.compareTo(kullanilabilir) > 0) {
                throw new BusinessException("Tutar kullanılabilir avans tutarını aşamaz. Kullanılabilir: "
                        + kullanilabilir);
            }
            if (tutar.compareTo(faturaAcik) > 0) {
                throw new BusinessException("Tutar faturanın açık tutarını aşamaz. Açık tutar: " + faturaAcik);
            }
        }
        tutar = tutar.setScale(2, RoundingMode.HALF_UP);

        LocalDate tarih = istek.getTarih() != null ? istek.getTarih() : LocalDate.now();
        donemService.kilitKontrol(sirketId, tarih, "avans mahsubu");

        String aciklama = istek.getAciklama() != null && !istek.getAciklama().isBlank()
                ? istek.getAciklama().trim() : null;

        AvansMahsup mahsup = AvansMahsup.builder()
                .sirketId(sirketId)
                .avansHareketId(avans.getId())
                .faturaId(fatura.getId())
                .cariHesapId(avans.getCariHesap().getId())
                .cariAd(avans.getCariHesap().getAd())
                .faturaNo(fatura.getFaturaNumarasi())
                .faturaTuru(fatura.getTur() != null ? fatura.getTur().name() : null)
                .tutar(tutar)
                .tarih(tarih)
                .aciklama(aciklama)
                .olusturanId(kullaniciId)
                .build();
        mahsup = avansMahsupRepository.save(mahsup);

        // Fatura ödenen/kalan/ödeme durumu güncellenir; cari bakiye değişmez
        // (avans hareketi zaten cari defterde kayıtlıdır).
        hareketService.faturaOdemeUygulaDis(fatura.getId(), tutar, "Avans mahsubu #" + mahsup.getId());

        try {
            auditLogService.logBasit(kullaniciId, sirketId, "EKLE", "AvansMahsup", mahsup.getId(),
                    "Avans mahsubu: " + (avans.getCariHesap().getAd() != null ? avans.getCariHesap().getAd() : "")
                            + " / " + (fatura.getFaturaNumarasi() != null ? fatura.getFaturaNumarasi() : "")
                            + " " + tutar,
                    aciklama, null, null, null, "Finans", 10);
        } catch (Exception e) {
            log.warn("Avans mahsubu denetim kaydı yazılamadı (mahsupId={}): {}", mahsup.getId(), e.getMessage());
        }

        cacheYardimci.commitSonrasiTemizle("dashboard");
        log.info("Avans mahsubu yapıldı - mahsupId={}, avansHareketId={}, faturaId={}, tutar={}",
                mahsup.getId(), avans.getId(), fatura.getId(), tutar);
        return toDto(mahsup);
    }

    public void mahsupIptal(Long id, Long sirketId, Long kullaniciId) {
        if (id == null) throw new BusinessException("Avans mahsubu id zorunludur");
        if (sirketId == null) throw new BusinessException("Şirket bilgisi eksik");

        AvansMahsup mahsup = avansMahsupRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("AvansMahsup", id));
        tenantChecker.check(mahsup.getSirketId(), "AvansMahsup");
        if (!Objects.equals(sirketId, mahsup.getSirketId())) {
            throw new ResourceNotFoundException("Avans mahsubu bu şirkete ait değil");
        }

        Fatura fatura = faturaRepository.findByIdForUpdate(mahsup.getFaturaId())
                .orElseThrow(() -> new ResourceNotFoundException("Fatura", mahsup.getFaturaId()));
        tenantChecker.check(fatura.getSirketId(), "Fatura");
        if (fatura.getDurum() != Fatura.FaturaDurum.KESILDI) {
            throw new BusinessException("İptal edilmiş faturaya ait avans mahsubu geri alınamaz");
        }
        donemService.kilitKontrol(sirketId, mahsup.getTarih(), "avans mahsubu iptali");

        hareketService.faturaOdemeUygulaDis(fatura.getId(), nz(mahsup.getTutar()).negate(),
                "Avans mahsubu iptali #" + id);
        avansMahsupRepository.delete(mahsup);
        avansMahsupRepository.flush();

        auditLogService.finansalSilmeLog("AvansMahsup", id,
                "Avans mahsubu iptal edildi: " + (mahsup.getCariAd() != null ? mahsup.getCariAd() : "")
                        + " / " + (mahsup.getFaturaNo() != null ? mahsup.getFaturaNo() : "")
                        + " " + mahsup.getTutar());

        cacheYardimci.commitSonrasiTemizle("dashboard");
        log.info("Avans mahsubu iptal edildi - mahsupId={}, faturaId={}, kullaniciId={}",
                id, mahsup.getFaturaId(), kullaniciId);
    }

    // ==================================================================
    // Yardımcılar
    // ==================================================================

    private static BigDecimal acikTutar(Fatura fatura) {
        if (fatura.getKalanTutar() != null) return fatura.getKalanTutar();
        return nz(fatura.getGenelToplam()).subtract(nz(fatura.getOdenenTutar()));
    }

    private AvansMahsupDTO toDto(AvansMahsup m) {
        return AvansMahsupDTO.builder()
                .id(m.getId())
                .avansHareketId(m.getAvansHareketId())
                .faturaId(m.getFaturaId())
                .faturaNo(m.getFaturaNo())
                .faturaTuru(m.getFaturaTuru())
                .cariId(m.getCariHesapId())
                .cariAd(m.getCariAd())
                .tutar(m.getTutar())
                .tarih(m.getTarih())
                .aciklama(m.getAciklama())
                .olusturanId(m.getOlusturanId())
                .olusturmaTarihi(m.getOlusturmaTarihi())
                .build();
    }

    private static BigDecimal nz(BigDecimal v) {
        return v != null ? v : BigDecimal.ZERO;
    }
}
