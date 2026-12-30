package com.raspel.erp.service.finans;

import com.raspel.erp.config.CacheYardimci;
import com.raspel.erp.config.TenantChecker;
import com.raspel.erp.dto.finans.VirmanDTO;
import com.raspel.erp.dto.finans.VirmanOlusturIstek;
import com.raspel.erp.entity.finans.*;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.exception.ResourceNotFoundException;
import com.raspel.erp.repository.finans.*;
import com.raspel.erp.service.sistem.AuditLogService;
import com.raspel.erp.service.sistem.DonemService;
import com.raspel.erp.util.AramaTemizleyici;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

/** Virman merkezi: CARI / BANKA / KASA hesaplari arasi aktarim ve cari-cari mahsup. */
@Service
@Transactional
@RequiredArgsConstructor
@Slf4j
public class VirmanService {

    private static final String KAYNAK_VIRMAN = "VIRMAN";
    private static final Set<String> GECERLI_TURLER = Set.of("CARI", "BANKA", "KASA");
    private static final List<String> HARIC_DURUMLAR = List.of("IPTAL", "REDDEDILDI");

    private final VirmanRepository virmanRepository;
    private final CariHesapRepository cariHesapRepository;
    private final BankaRepository bankaRepository;
    private final KasaRepository kasaRepository;
    private final HareketRepository hareketRepository;
    private final BankaHareketiRepository bankaHareketiRepository;
    private final KasaHareketRepository kasaHareketRepository;
    private final BankaTransferiRepository bankaTransferiRepository;
    private final FinansZekasiService finansZekasiService;
    private final CariHesapService cariHesapService;
    private final TenantChecker tenantChecker;
    private final DonemService donemService;
    private final AuditLogService auditLogService;
    private final CacheYardimci cacheYardimci;
    private final DovizKurYardimcisi dovizKurYardimcisi;

    // ==================================================================
    // Olusturma
    // ==================================================================

    public VirmanDTO olustur(VirmanOlusturIstek istek, Long sirketId, Long kullaniciId) {
        if (istek == null) throw new BusinessException("Virman bilgisi zorunludur");
        if (sirketId == null) throw new BusinessException("Şirket bilgisi eksik");

        String kaynakTur = normalizeTur(istek.getKaynakTur(), "Kaynak türü");
        String hedefTur = normalizeTur(istek.getHedefTur(), "Hedef türü");
        if (istek.getKaynakId() == null || istek.getHedefId() == null) {
            throw new BusinessException("Kaynak ve hedef hesap zorunludur");
        }
        if (kaynakTur.equals(hedefTur) && istek.getKaynakId().equals(istek.getHedefId())) {
            throw new BusinessException("Kaynak ve hedef aynı olamaz");
        }

        BigDecimal tutar = istek.getTutar();
        if (tutar == null || tutar.signum() <= 0) {
            throw new BusinessException("Tutar 0'dan büyük olmalıdır");
        }
        if (tutar.scale() > 2) {
            throw new BusinessException("Tutar en fazla 2 ondalık basamak içerebilir");
        }
        tutar = tutar.setScale(2, RoundingMode.HALF_UP);

        LocalDate tarih = istek.getTarih() != null ? istek.getTarih() : LocalDate.now();
        LocalDate valorTarihi = istek.getValorTarihi() != null ? istek.getValorTarihi() : tarih;
        String aciklama = istek.getAciklama() != null && !istek.getAciklama().isBlank()
                ? istek.getAciklama().trim() : null;

        donemService.kilitKontrol(sirketId, tarih, "virman oluşturma");

        Long kaynakId = istek.getKaynakId();
        Long hedefId = istek.getHedefId();
        String tur = kaynakTur + "_" + hedefTur;

        // Hesaplari yukle (tenant + sirket dogrulamasi). Ayni tipteki iki hesap
        // id sirasina gore kilitlenir (deadlock onlemi).
        CariHesap kaynakCari = null, hedefCari = null;
        if ("CARI".equals(kaynakTur)) kaynakCari = cariGetir(kaynakId, sirketId);
        if ("CARI".equals(hedefTur)) hedefCari = cariGetir(hedefId, sirketId);

        Map<Long, Banka> bankalar = new HashMap<>();
        List<Long> bankaIdleri = new ArrayList<>();
        if ("BANKA".equals(kaynakTur)) bankaIdleri.add(kaynakId);
        if ("BANKA".equals(hedefTur)) bankaIdleri.add(hedefId);
        for (Long bid : bankaIdleri.stream().distinct().sorted().toList()) {
            bankalar.put(bid, bankaKilitliGetir(bid, sirketId));
        }

        Map<Long, Kasa> kasalar = new HashMap<>();
        List<Long> kasaIdleri = new ArrayList<>();
        if ("KASA".equals(kaynakTur)) kasaIdleri.add(kaynakId);
        if ("KASA".equals(hedefTur)) kasaIdleri.add(hedefId);
        for (Long kid : kasaIdleri.stream().distinct().sorted().toList()) {
            kasalar.put(kid, kasaKilitliGetir(kid, sirketId));
        }

        String kaynakAd = switch (kaynakTur) {
            case "CARI" -> kaynakCari != null ? kaynakCari.getAd() : null;
            case "BANKA" -> bankalar.get(kaynakId).getAd();
            case "KASA" -> kasalar.get(kaynakId).getAd();
            default -> null;
        };
        String hedefAd = switch (hedefTur) {
            case "CARI" -> hedefCari != null ? hedefCari.getAd() : null;
            case "BANKA" -> bankalar.get(hedefId).getAd();
            case "KASA" -> kasalar.get(hedefId).getAd();
            default -> null;
        };

        boolean bankaBanka = "BANKA_BANKA".equals(tur);
        List<String> tarafParaBirimleri = new ArrayList<>();
        boolean herhangiDoviz = false;
        if ("BANKA".equals(kaynakTur)) {
            String p = dovizKurYardimcisi.normalizeParaBirimi(bankalar.get(kaynakId).getParaBirimi());
            tarafParaBirimleri.add(p);
            if (!"TRY".equals(p)) herhangiDoviz = true;
        }
        if ("KASA".equals(kaynakTur)) {
            String p = dovizKurYardimcisi.normalizeParaBirimi(kasalar.get(kaynakId).getParaBirimi());
            tarafParaBirimleri.add(p);
            if (!"TRY".equals(p)) herhangiDoviz = true;
        }
        if ("BANKA".equals(hedefTur)) {
            String p = dovizKurYardimcisi.normalizeParaBirimi(bankalar.get(hedefId).getParaBirimi());
            tarafParaBirimleri.add(p);
            if (!"TRY".equals(p)) herhangiDoviz = true;
        }
        if ("KASA".equals(hedefTur)) {
            String p = dovizKurYardimcisi.normalizeParaBirimi(kasalar.get(hedefId).getParaBirimi());
            tarafParaBirimleri.add(p);
            if (!"TRY".equals(p)) herhangiDoviz = true;
        }
        if (bankaBanka && herhangiDoviz) {
            throw new BusinessException("Dövizli banka-banka transferi desteklenmiyor; "
                    + "lütfen manuel hareket veya farklı bir yöntem kullanın.");
        }
        if (!"CARI".equals(kaynakTur) && !"CARI".equals(hedefTur)
                && new HashSet<>(tarafParaBirimleri).size() > 1) {
            throw new BusinessException("Farklı para birimleri arasındaki transfer desteklenmiyor: "
                    + tarafParaBirimleri.get(0) + " → " + tarafParaBirimleri.get(1));
        }
        String pb = tarafParaBirimleri.stream().filter(x -> !"TRY".equals(x)).findFirst().orElse("TRY");
        boolean doviz = !"TRY".equals(pb);
        BigDecimal kur = BigDecimal.ONE;
        BigDecimal dovizTutar = null;
        if (doviz) {
            BigDecimal verilenKur = dovizKurYardimcisi.kurDogrula(istek.getKur());
            kur = verilenKur != null ? verilenKur : dovizKurYardimcisi.kurGetir(pb, tarih);
            dovizTutar = dovizKurYardimcisi.dovizKarsilik(tutar, kur);
            if (dovizTutar.signum() <= 0) {
                throw new BusinessException("Tutar döviz karşılığı 0 olamaz");
            }
        }

        // Kaynak banka/kasa bakiyesi yeterli olmali (cari eksiye dusebilir).
        if ("BANKA".equals(kaynakTur)) {
            Banka kb = bankalar.get(kaynakId);
            if (dovizKurYardimcisi.dovizMi(kb.getParaBirimi())) {
                if (nz(kb.getDovizBakiye()).compareTo(nz(dovizTutar)) < 0) {
                    throw new BusinessException("Kaynak banka döviz bakiyesi yetersiz. Mevcut: "
                            + nz(kb.getDovizBakiye()) + " " + pb);
                }
            } else if (nz(kb.getBakiye()).compareTo(tutar) < 0) {
                throw new BusinessException("Kaynak banka bakiyesi yetersiz. Mevcut: " + nz(kb.getBakiye()));
            }
        }
        if ("KASA".equals(kaynakTur)) {
            Kasa kk = kasalar.get(kaynakId);
            if (dovizKurYardimcisi.dovizMi(kk.getParaBirimi())) {
                if (nz(kk.getDovizBakiye()).compareTo(nz(dovizTutar)) < 0) {
                    throw new BusinessException("Kaynak kasa döviz bakiyesi yetersiz. Mevcut: "
                            + nz(kk.getDovizBakiye()) + " " + pb);
                }
            } else if (nz(kk.getBakiye()).compareTo(tutar) < 0) {
                throw new BusinessException("Kaynak kasa bakiyesi yetersiz. Mevcut: " + nz(kk.getBakiye()));
            }
        }

        Virman virman = Virman.builder()
                .sirketId(sirketId)
                .virmanNo(geciciVirmanNo())
                .tur(tur)
                .kaynakTur(kaynakTur).kaynakId(kaynakId).kaynakAd(kaynakAd)
                .hedefTur(hedefTur).hedefId(hedefId).hedefAd(hedefAd)
                .tutar(tutar).paraBirimi(pb).kur(kur).dovizTutar(dovizTutar)
                .tarih(tarih).valorTarihi(valorTarihi)
                .aciklama(aciklama)
                .durum(bankaBanka ? "ONAY_BEKLIYOR" : "TAMAMLANDI")
                .olusturanId(kullaniciId)
                .build();
        virman = virmanRepository.saveAndFlush(virman);
        virman.setVirmanNo(String.format("VRM-%d-%06d", tarih.getYear(), virman.getId()));
        virman = virmanRepository.saveAndFlush(virman);

        if (bankaBanka) {
            Map<String, Object> transfer = finansZekasiService.transferOlustur(
                    sirketId, kaynakId, hedefId, tutar, tarih, valorTarihi, aciklama, kullaniciId);
            Object transferIdObj = transfer.get("id");
            Long transferId = transferIdObj instanceof Number n ? n.longValue() : null;
            if (transferId == null) {
                throw new BusinessException("Banka transferi oluşturulamadı");
            }
            virman.setReferansTip("BANKA_TRANSFERI");
            virman.setReferansId(transferId);
            Virman kaydedilen = virmanRepository.saveAndFlush(virman);
            log.info("Virman oluşturuldu: {} ({} {} -> {})", kaydedilen.getVirmanNo(), tur, kaynakId, hedefId);
            return toDto(kaydedilen);
        }

        String desc = "Virman " + virman.getVirmanNo() + ": " + kaynakAd + " \u2192 " + hedefAd
                + (aciklama != null ? " - " + aciklama : "");
        Long kaynakHareketId;
        Long hedefHareketId;

        switch (tur) {
            case "CARI_CARI" -> {
                Hareket kh = hareketRepository.save(cariHareket(kaynakCari, Hareket.HareketTuru.BORC,
                        tutar, tarih, valorTarihi, desc, null, virman.getId(), sirketId));
                Hareket hh = hareketRepository.save(cariHareket(hedefCari, Hareket.HareketTuru.ALACAK,
                        tutar, tarih, valorTarihi, desc, null, virman.getId(), sirketId));
                kaynakHareketId = kh.getId();
                hedefHareketId = hh.getId();
                cariHesapService.bakiyeGuncelle(kaynakId, tutar.negate());
                cariHesapService.bakiyeGuncelle(hedefId, tutar);
            }
            case "CARI_BANKA" -> {
                Banka hedefBanka = bankalar.get(hedefId);
                Hareket kh = hareketRepository.save(cariHareket(kaynakCari, Hareket.HareketTuru.TAHSILAT,
                        tutar, tarih, valorTarihi, desc, "HAVALE", virman.getId(), sirketId));
                BigDecimal yeniBakiye = nz(hedefBanka.getBakiye()).add(tutar);
                hedefBanka.setBakiye(yeniBakiye);
                if (dovizKurYardimcisi.dovizMi(hedefBanka.getParaBirimi())) {
                    hedefBanka.setDovizBakiye(nz(hedefBanka.getDovizBakiye()).add(nz(dovizTutar)));
                }
                bankaRepository.save(hedefBanka);
                BankaHareketi bh = bankaHareketiRepository.save(bankaHareketi(
                        hedefBanka.getId(), sirketId, tarih, valorTarihi, desc,
                        BigDecimal.ZERO, tutar, yeniBakiye, virman.getId(), pb, kur, dovizTutar));
                kaynakHareketId = kh.getId();
                hedefHareketId = bh.getId();
                cariHesapService.bakiyeGuncelle(kaynakId, tutar);
            }
            case "CARI_KASA" -> {
                Kasa hedefKasa = kasalar.get(hedefId);
                Hareket kh = hareketRepository.save(cariHareket(kaynakCari, Hareket.HareketTuru.TAHSILAT,
                        tutar, tarih, valorTarihi, desc, "NAKIT", virman.getId(), sirketId));
                BigDecimal yeniBakiye = nz(hedefKasa.getBakiye()).add(tutar);
                hedefKasa.setBakiye(yeniBakiye);
                if (dovizKurYardimcisi.dovizMi(hedefKasa.getParaBirimi())) {
                    hedefKasa.setDovizBakiye(nz(hedefKasa.getDovizBakiye()).add(nz(dovizTutar)));
                }
                kasaRepository.save(hedefKasa);
                KasaHareket khareket = kasaHareketRepository.save(kasaHareket(
                        hedefKasa, "GELIR", tutar, tarih, valorTarihi, desc, virman.getId(),
                        pb, kur, dovizTutar));
                kaynakHareketId = kh.getId();
                hedefHareketId = khareket.getId();
                cariHesapService.bakiyeGuncelle(kaynakId, tutar);
            }
            case "BANKA_CARI" -> {
                Banka kaynakBanka = bankalar.get(kaynakId);
                BigDecimal yeniBakiye = nz(kaynakBanka.getBakiye()).subtract(tutar);
                kaynakBanka.setBakiye(yeniBakiye);
                if (dovizKurYardimcisi.dovizMi(kaynakBanka.getParaBirimi())) {
                    kaynakBanka.setDovizBakiye(nz(kaynakBanka.getDovizBakiye()).subtract(nz(dovizTutar)));
                }
                bankaRepository.save(kaynakBanka);
                BankaHareketi bh = bankaHareketiRepository.save(bankaHareketi(
                        kaynakBanka.getId(), sirketId, tarih, valorTarihi, desc,
                        tutar, BigDecimal.ZERO, yeniBakiye, virman.getId(), pb, kur, dovizTutar));
                Hareket hh = hareketRepository.save(cariHareket(hedefCari, Hareket.HareketTuru.ODEME,
                        tutar, tarih, valorTarihi, desc, "HAVALE", virman.getId(), sirketId));
                kaynakHareketId = bh.getId();
                hedefHareketId = hh.getId();
                cariHesapService.bakiyeGuncelle(hedefId, tutar.negate());
            }
            case "KASA_CARI" -> {
                Kasa kaynakKasa = kasalar.get(kaynakId);
                BigDecimal yeniBakiye = nz(kaynakKasa.getBakiye()).subtract(tutar);
                kaynakKasa.setBakiye(yeniBakiye);
                if (dovizKurYardimcisi.dovizMi(kaynakKasa.getParaBirimi())) {
                    kaynakKasa.setDovizBakiye(nz(kaynakKasa.getDovizBakiye()).subtract(nz(dovizTutar)));
                }
                kasaRepository.save(kaynakKasa);
                KasaHareket khareket = kasaHareketRepository.save(kasaHareket(
                        kaynakKasa, "GIDER", tutar, tarih, valorTarihi, desc, virman.getId(),
                        pb, kur, dovizTutar));
                Hareket hh = hareketRepository.save(cariHareket(hedefCari, Hareket.HareketTuru.ODEME,
                        tutar, tarih, valorTarihi, desc, "NAKIT", virman.getId(), sirketId));
                kaynakHareketId = khareket.getId();
                hedefHareketId = hh.getId();
                cariHesapService.bakiyeGuncelle(hedefId, tutar.negate());
            }
            case "KASA_BANKA" -> {
                Kasa kaynakKasa = kasalar.get(kaynakId);
                kaynakKasa.setBakiye(nz(kaynakKasa.getBakiye()).subtract(tutar));
                if (dovizKurYardimcisi.dovizMi(kaynakKasa.getParaBirimi())) {
                    kaynakKasa.setDovizBakiye(nz(kaynakKasa.getDovizBakiye()).subtract(nz(dovizTutar)));
                }
                kasaRepository.save(kaynakKasa);
                KasaHareket khareket = kasaHareketRepository.save(kasaHareket(
                        kaynakKasa, "GIDER", tutar, tarih, valorTarihi, desc, virman.getId(),
                        pb, kur, dovizTutar));
                Banka hedefBanka = bankalar.get(hedefId);
                BigDecimal yeniBanka = nz(hedefBanka.getBakiye()).add(tutar);
                hedefBanka.setBakiye(yeniBanka);
                if (dovizKurYardimcisi.dovizMi(hedefBanka.getParaBirimi())) {
                    hedefBanka.setDovizBakiye(nz(hedefBanka.getDovizBakiye()).add(nz(dovizTutar)));
                }
                bankaRepository.save(hedefBanka);
                BankaHareketi bh = bankaHareketiRepository.save(bankaHareketi(
                        hedefBanka.getId(), sirketId, tarih, valorTarihi, desc,
                        BigDecimal.ZERO, tutar, yeniBanka, virman.getId(), pb, kur, dovizTutar));
                kaynakHareketId = khareket.getId();
                hedefHareketId = bh.getId();
            }
            case "BANKA_KASA" -> {
                Banka kaynakBanka = bankalar.get(kaynakId);
                BigDecimal yeniBanka = nz(kaynakBanka.getBakiye()).subtract(tutar);
                kaynakBanka.setBakiye(yeniBanka);
                if (dovizKurYardimcisi.dovizMi(kaynakBanka.getParaBirimi())) {
                    kaynakBanka.setDovizBakiye(nz(kaynakBanka.getDovizBakiye()).subtract(nz(dovizTutar)));
                }
                bankaRepository.save(kaynakBanka);
                BankaHareketi bh = bankaHareketiRepository.save(bankaHareketi(
                        kaynakBanka.getId(), sirketId, tarih, valorTarihi, desc,
                        tutar, BigDecimal.ZERO, yeniBanka, virman.getId(), pb, kur, dovizTutar));
                Kasa hedefKasa = kasalar.get(hedefId);
                hedefKasa.setBakiye(nz(hedefKasa.getBakiye()).add(tutar));
                if (dovizKurYardimcisi.dovizMi(hedefKasa.getParaBirimi())) {
                    hedefKasa.setDovizBakiye(nz(hedefKasa.getDovizBakiye()).add(nz(dovizTutar)));
                }
                kasaRepository.save(hedefKasa);
                KasaHareket khareket = kasaHareketRepository.save(kasaHareket(
                        hedefKasa, "GELIR", tutar, tarih, valorTarihi, desc, virman.getId(),
                        pb, kur, dovizTutar));
                kaynakHareketId = bh.getId();
                hedefHareketId = khareket.getId();
            }
            case "KASA_KASA" -> {
                Kasa kaynakKasa = kasalar.get(kaynakId);
                kaynakKasa.setBakiye(nz(kaynakKasa.getBakiye()).subtract(tutar));
                if (dovizKurYardimcisi.dovizMi(kaynakKasa.getParaBirimi())) {
                    kaynakKasa.setDovizBakiye(nz(kaynakKasa.getDovizBakiye()).subtract(nz(dovizTutar)));
                }
                kasaRepository.save(kaynakKasa);
                KasaHareket khareket = kasaHareketRepository.save(kasaHareket(
                        kaynakKasa, "GIDER", tutar, tarih, valorTarihi, desc, virman.getId(),
                        pb, kur, dovizTutar));
                Kasa hedefKasa = kasalar.get(hedefId);
                hedefKasa.setBakiye(nz(hedefKasa.getBakiye()).add(tutar));
                if (dovizKurYardimcisi.dovizMi(hedefKasa.getParaBirimi())) {
                    hedefKasa.setDovizBakiye(nz(hedefKasa.getDovizBakiye()).add(nz(dovizTutar)));
                }
                kasaRepository.save(hedefKasa);
                KasaHareket hedefHareket = kasaHareketRepository.save(kasaHareket(
                        hedefKasa, "GELIR", tutar, tarih, valorTarihi, desc, virman.getId(),
                        pb, kur, dovizTutar));
                kaynakHareketId = khareket.getId();
                hedefHareketId = hedefHareket.getId();
            }
            default -> throw new BusinessException("Desteklenmeyen virman türü: " + tur);
        }

        virman.setKaynakHareketId(kaynakHareketId);
        virman.setHedefHareketId(hedefHareketId);
        Virman kaydedilen = virmanRepository.save(virman);
        cacheYardimci.commitSonrasiTemizle("dashboard");
        log.info("Virman oluşturuldu: {} ({} {} -> {})", kaydedilen.getVirmanNo(), tur, kaynakId, hedefId);
        return toDto(kaydedilen);
    }

    // ==================================================================
    // Listeleme / ozet
    // ==================================================================

    @Transactional(readOnly = true)
    public Page<VirmanDTO> listele(Long sirketId, String q, String tur, String durum,
                                    LocalDate baslangic, LocalDate bitis, Pageable pageable) {
        if (sirketId == null) return Page.empty(pageable);
        String arama = AramaTemizleyici.like(q);
        String turFiltre = tur != null && !tur.isBlank() ? tur.trim().toUpperCase(Locale.ROOT) : null;
        String durumFiltre = durum != null && !durum.isBlank() ? durum.trim().toUpperCase(Locale.ROOT) : null;

        Specification<Virman> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("sirketId"), sirketId));
            if (arama != null) {
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("virmanNo")), arama, '\\'),
                        cb.like(cb.lower(root.get("kaynakAd")), arama, '\\'),
                        cb.like(cb.lower(root.get("hedefAd")), arama, '\\'),
                        cb.like(cb.lower(root.get("aciklama")), arama, '\\')
                ));
            }
            if (turFiltre != null) predicates.add(cb.equal(root.get("tur"), turFiltre));
            if (durumFiltre != null) predicates.add(cb.equal(root.get("durum"), durumFiltre));
            if (baslangic != null) predicates.add(cb.greaterThanOrEqualTo(root.get("tarih"), baslangic));
            if (bitis != null) predicates.add(cb.lessThanOrEqualTo(root.get("tarih"), bitis));
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        return virmanRepository.findAll(spec, varsayilanSirali(pageable)).map(this::toDto);
    }

    private Pageable varsayilanSirali(Pageable pageable) {
        Sort varsayilan = Sort.by(Sort.Direction.DESC, "tarih").and(Sort.by(Sort.Direction.DESC, "id"));
        if (pageable == null) return PageRequest.of(0, 25, varsayilan);
        if (!pageable.getSort().isSorted()) {
            if (pageable.isUnpaged()) return Pageable.unpaged(varsayilan);
            return PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), varsayilan);
        }
        return pageable;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> ozet(Long sirketId) {
        List<Virman> liste = sirketId != null ? virmanRepository.findBySirketId(sirketId) : List.of();
        LocalDate bugun = LocalDate.now();
        int toplamAdet = 0, bugunAdet = 0, onayBekleyenAdet = 0, iptalAdet = 0;
        BigDecimal toplamTutar = BigDecimal.ZERO;
        BigDecimal bugunTutar = BigDecimal.ZERO;
        Map<String, Map<String, Object>> turDagilimi = new LinkedHashMap<>();

        for (Virman v : liste) {
            boolean gecerli = v.getDurum() == null || !HARIC_DURUMLAR.contains(v.getDurum());
            if (gecerli) {
                BigDecimal tutar = nz(v.getTutar());
                toplamAdet++;
                toplamTutar = toplamTutar.add(tutar);
                if (bugun.equals(v.getTarih())) {
                    bugunAdet++;
                    bugunTutar = bugunTutar.add(tutar);
                }
                String t = v.getTur() != null ? v.getTur() : "DIGER";
                Map<String, Object> grup = turDagilimi.computeIfAbsent(t, k -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("adet", 0);
                    m.put("tutar", BigDecimal.ZERO);
                    return m;
                });
                grup.put("adet", (Integer) grup.get("adet") + 1);
                grup.put("tutar", ((BigDecimal) grup.get("tutar")).add(tutar));
            }
            if ("ONAY_BEKLIYOR".equals(v.getDurum())) onayBekleyenAdet++;
            if ("IPTAL".equals(v.getDurum())) iptalAdet++;
        }

        Map<String, Object> sonuc = new LinkedHashMap<>();
        sonuc.put("toplamAdet", toplamAdet);
        sonuc.put("toplamTutar", toplamTutar.setScale(2, RoundingMode.HALF_UP));
        sonuc.put("bugunAdet", bugunAdet);
        sonuc.put("bugunTutar", bugunTutar.setScale(2, RoundingMode.HALF_UP));
        sonuc.put("onayBekleyenAdet", onayBekleyenAdet);
        sonuc.put("iptalAdet", iptalAdet);
        sonuc.put("turDagilimi", turDagilimi);
        return sonuc;
    }

    // ==================================================================
    // Iptal
    // ==================================================================

    public VirmanDTO iptal(Long id, String gerekce, Long kullaniciId, Long sirketId) {
        if (sirketId == null) throw new BusinessException("Şirket bilgisi eksik");
        if (gerekce == null || gerekce.trim().length() < 3) {
            throw new BusinessException("İptal gerekçesi en az 3 karakter olmalıdır");
        }
        Virman virman = virmanRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Virman", id));
        tenantChecker.check(virman.getSirketId(), "Virman");
        if (!Objects.equals(sirketId, virman.getSirketId())) {
            throw new ResourceNotFoundException("Virman bu şirkete ait değil");
        }
        if ("IPTAL".equals(virman.getDurum())) {
            throw new BusinessException("Bu virman zaten iptal edilmiş");
        }
        donemService.kilitKontrol(sirketId, virman.getTarih(), "virman iptali");

        if ("BANKA_BANKA".equals(virman.getTur())) {
            BankaTransferi transfer = virman.getReferansId() != null
                    ? bankaTransferiRepository.findByIdAndSirketId(virman.getReferansId(), sirketId).orElse(null)
                    : null;
            if (transfer == null) {
                throw new ResourceNotFoundException("Banka transferi", virman.getReferansId());
            }
            String durum = transfer.getDurum();
            if ("ONAYLANDI".equals(durum) || "ONAYANDI".equals(durum)) {
                throw new BusinessException(
                        "Onaylanmış banka transferi bu ekrandan iptal edilemez; ters yönde yeni bir transfer oluşturun");
            }
            if (!List.of("ONAY_BEKLIYOR", "REDDEDILDI").contains(durum)) {
                throw new BusinessException("Transfer durumu iptale uygun değil: " + durum);
            }
            finansZekasiService.transferIptal(sirketId, virman.getReferansId());
        } else {
            // Cari defter satirlari: soft iptal + bakiye ters kaydi.
            List<Hareket> hareketler = hareketRepository.findByKaynakTipAndKaynakId(KAYNAK_VIRMAN, virman.getId());
            List<CariTersKayit> cariTers = new ArrayList<>();
            for (Hareket h : hareketler) {
                Long cariId = h.getCariHesap() != null ? h.getCariHesap().getId() : null;
                if (cariId != null) cariTers.add(new CariTersKayit(cariId, h.bakiyeEtkisi().negate()));
                h.setIptal(true);
                h.setIptalTarihi(LocalDateTime.now());
                hareketRepository.save(h);
            }
            for (CariTersKayit c : cariTers) {
                cariHesapService.bakiyeGuncelle(c.cariId(), c.tutar());
            }

            // Banka hareketleri: kilitle, bakiyeyi net tutardan geri al, satiri sil.
            for (BankaHareketi bh : bankaHareketiRepository.findByKaynakTipAndKaynakId(KAYNAK_VIRMAN, virman.getId())) {
                Banka banka = bankaRepository.findByIdForUpdate(bh.getBankaId())
                        .orElseThrow(() -> new ResourceNotFoundException("Banka", bh.getBankaId()));
                tenantChecker.check(banka.getSirketId(), "Banka");
                BigDecimal net = nz(bh.getAlacak()).subtract(nz(bh.getBorc()));
                banka.setBakiye(nz(banka.getBakiye()).subtract(net));
                if (dovizKurYardimcisi.dovizMi(banka.getParaBirimi()) && bh.getDovizTutar() != null) {
                    BigDecimal doviz = nz(bh.getDovizTutar());
                    if (nz(bh.getAlacak()).signum() > 0) {
                        banka.setDovizBakiye(nz(banka.getDovizBakiye()).subtract(doviz));
                    } else if (nz(bh.getBorc()).signum() > 0) {
                        banka.setDovizBakiye(nz(banka.getDovizBakiye()).add(doviz));
                    }
                }
                bankaRepository.save(banka);
                bankaHareketiRepository.delete(bh);
            }

            // Kasa hareketleri: kilitle, bakiyeyi ters kaydet, satiri sil.
            for (KasaHareket kh : kasaHareketRepository.findByKaynakTipAndKaynakId(KAYNAK_VIRMAN, virman.getId())) {
                Long kasaId = kh.getKasa() != null ? kh.getKasa().getId() : null;
                if (kasaId == null) continue;
                Kasa kasa = kasaRepository.findByIdForUpdate(kasaId)
                        .orElseThrow(() -> new ResourceNotFoundException("Kasa", kasaId));
                tenantChecker.check(kasa.getSirketId(), "Kasa");
                BigDecimal tutar = nz(kh.getTutar());
                BigDecimal mevcut = nz(kasa.getBakiye());
                kasa.setBakiye("GELIR".equals(kh.getTur()) ? mevcut.subtract(tutar) : mevcut.add(tutar));
                if (dovizKurYardimcisi.dovizMi(kasa.getParaBirimi()) && kh.getDovizTutar() != null) {
                    BigDecimal doviz = nz(kh.getDovizTutar());
                    if ("GELIR".equals(kh.getTur())) {
                        kasa.setDovizBakiye(nz(kasa.getDovizBakiye()).subtract(doviz));
                    } else if ("GIDER".equals(kh.getTur())) {
                        kasa.setDovizBakiye(nz(kasa.getDovizBakiye()).add(doviz));
                    }
                }
                kasaRepository.save(kasa);
                kasaHareketRepository.delete(kh);
            }
        }

        virman.setDurum("IPTAL");
        virman.setIptalEdenId(kullaniciId);
        virman.setIptalTarihi(LocalDateTime.now());
        virman.setIptalNedeni(gerekce.trim());
        Virman kaydedilen = virmanRepository.save(virman);
        auditLogService.finansalSilmeLog("Virman", virman.getId(),
                "Virman iptal edildi: " + virman.getVirmanNo() + " - " + gerekce.trim());
        cacheYardimci.commitSonrasiTemizle("dashboard");
        log.info("Virman iptal edildi: {} (id={})", virman.getVirmanNo(), id);
        return toDto(kaydedilen);
    }

    private record CariTersKayit(Long cariId, BigDecimal tutar) {}

    // ==================================================================
    // Yardimcilar
    // ==================================================================

    private String normalizeTur(String tur, String alan) {
        if (tur == null || tur.isBlank()) throw new BusinessException(alan + " zorunludur");
        String norm = tur.trim().toUpperCase(Locale.ROOT);
        if (!GECERLI_TURLER.contains(norm)) {
            throw new BusinessException("Geçersiz " + alan.toLowerCase(Locale.ROOT) + ": " + tur);
        }
        return norm;
    }

    private String geciciVirmanNo() {
        return "TMP-" + UUID.randomUUID().toString().replace("-", "").substring(0, 24);
    }

    private CariHesap cariGetir(Long id, Long sirketId) {
        CariHesap c = cariHesapRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("CariHesap", id));
        tenantChecker.check(c.getSirketId(), "CariHesap");
        if (!Objects.equals(sirketId, c.getSirketId())) {
            throw new ResourceNotFoundException("CariHesap bu şirkete ait değil");
        }
        return c;
    }

    private Banka bankaKilitliGetir(Long id, Long sirketId) {
        Banka b = bankaRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Banka", id));
        tenantChecker.check(b.getSirketId(), "Banka");
        if (!Objects.equals(sirketId, b.getSirketId())) {
            throw new ResourceNotFoundException("Banka bu şirkete ait değil");
        }
        return b;
    }

    private Kasa kasaKilitliGetir(Long id, Long sirketId) {
        Kasa k = kasaRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Kasa", id));
        tenantChecker.check(k.getSirketId(), "Kasa");
        if (!Objects.equals(sirketId, k.getSirketId())) {
            throw new ResourceNotFoundException("Kasa bu şirkete ait değil");
        }
        return k;
    }

    private Hareket cariHareket(CariHesap cari, Hareket.HareketTuru tur, BigDecimal tutar,
                                LocalDate tarih, LocalDate valorTarihi, String aciklama,
                                String odemeYontemi, Long virmanId, Long sirketId) {
        return Hareket.builder()
                .cariHesap(cari)
                .tur(tur)
                .tutar(tutar)
                .hareketTarihi(tarih)
                .valorTarihi(valorTarihi)
                .aciklama(aciklama)
                .odemeYontemi(odemeYontemi)
                .faturaId(null)
                .tahsilatIslemId(null)
                .acilis(false)
                .iptal(false)
                .kaynakTip(KAYNAK_VIRMAN)
                .kaynakId(virmanId)
                .sirketId(sirketId)
                .build();
    }

    private BankaHareketi bankaHareketi(Long bankaId, Long sirketId, LocalDate tarih, LocalDate valorTarihi,
                                        String aciklama, BigDecimal borc, BigDecimal alacak, BigDecimal bakiye,
                                        Long virmanId, String paraBirimi, BigDecimal kur, BigDecimal dovizTutar) {
        return BankaHareketi.builder()
                .bankaId(bankaId)
                .sirketId(sirketId)
                .tarih(tarih)
                .valorTarihi(valorTarihi)
                .aciklama(aciklama)
                .borc(borc)
                .alacak(alacak)
                .bakiye(bakiye)
                .eslestirildi(false)
                .kaynak("DEFTER")
                .kaynakTip(KAYNAK_VIRMAN)
                .kaynakId(virmanId)
                .paraBirimi(paraBirimi)
                .kur(kur)
                .dovizTutar(dovizTutar)
                .build();
    }

    private KasaHareket kasaHareket(Kasa kasa, String tur, BigDecimal tutar, LocalDate tarih,
                                    LocalDate valorTarihi, String aciklama, Long virmanId,
                                    String paraBirimi, BigDecimal kur, BigDecimal dovizTutar) {
        return KasaHareket.builder()
                .kasa(kasa)
                .tur(tur)
                .tutar(tutar)
                .paraBirimi(paraBirimi)
                .kur(kur)
                .dovizTutar(dovizTutar)
                .hareketTarihi(tarih)
                .valorTarihi(valorTarihi)
                .aciklama(aciklama)
                .kaynakTip(KAYNAK_VIRMAN)
                .kaynakId(virmanId)
                .build();
    }

    private static BigDecimal nz(BigDecimal v) {
        return v != null ? v : BigDecimal.ZERO;
    }

    public VirmanDTO toDto(Virman v) {
        return VirmanDTO.builder()
                .id(v.getId())
                .virmanNo(v.getVirmanNo())
                .tur(v.getTur())
                .kaynakTur(v.getKaynakTur())
                .kaynakId(v.getKaynakId())
                .kaynakAd(v.getKaynakAd())
                .hedefTur(v.getHedefTur())
                .hedefId(v.getHedefId())
                .hedefAd(v.getHedefAd())
                .tutar(v.getTutar())
                .paraBirimi(v.getParaBirimi())
                .kur(v.getKur())
                .dovizTutar(v.getDovizTutar())
                .tarih(v.getTarih())
                .valorTarihi(v.getValorTarihi())
                .aciklama(v.getAciklama())
                .durum(v.getDurum())
                .kaynakHareketId(v.getKaynakHareketId())
                .hedefHareketId(v.getHedefHareketId())
                .referansTip(v.getReferansTip())
                .referansId(v.getReferansId())
                .olusturanId(v.getOlusturanId())
                .iptalEdenId(v.getIptalEdenId())
                .iptalTarihi(v.getIptalTarihi())
                .iptalNedeni(v.getIptalNedeni())
                .olusturmaTarihi(v.getOlusturmaTarihi())
                .build();
    }
}
