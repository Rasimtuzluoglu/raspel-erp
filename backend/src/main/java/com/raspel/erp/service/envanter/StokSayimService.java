package com.raspel.erp.service.envanter;

import com.raspel.erp.config.TenantChecker;
import com.raspel.erp.config.CacheYardimci;
import com.raspel.erp.dto.envanter.StokSayimDTO;
import com.raspel.erp.entity.envanter.Stok;
import com.raspel.erp.entity.envanter.StokHareket;
import com.raspel.erp.entity.envanter.StokSayim;
import com.raspel.erp.exception.ResourceNotFoundException;
import com.raspel.erp.repository.envanter.StokHareketRepository;
import com.raspel.erp.repository.envanter.StokRepository;
import com.raspel.erp.repository.envanter.StokSayimRepository;
import com.raspel.erp.service.sistem.BildirimService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.util.TeraziBarkoduUtil;

@Service
@Transactional
@RequiredArgsConstructor
@Slf4j
public class StokSayimService {

    private final StokSayimRepository stokSayimRepository;
    private final StokRepository stokRepository;
    private final StokHareketRepository stokHareketRepository;
    private final com.raspel.erp.repository.envanter.StokBarkodRepository stokBarkodRepository;
    private final TenantChecker tenantChecker;
    private final CacheYardimci cacheYardimci;
    private final BildirimService bildirimService;
    private final com.raspel.erp.service.sube.DepoStokService depoStokService;
    private final com.raspel.erp.service.envanter.MaliyetService maliyetService;
    private final com.raspel.erp.service.sistem.DonemService donemService;
    private final com.raspel.erp.repository.sube.DepoRepository depoRepository;

    /**
     * Sayım deposunu doğrular: kayıt var mı ve aynı şirkete mi ait?
     * {@code null} depo = toplam stok sayımı (legacy).
     */
    private Long depoDogrula(Long depoId, Long sirketId) {
        if (depoId == null) return null;
        var depo = depoRepository.findById(depoId)
                .orElseThrow(() -> new ResourceNotFoundException("Depo", depoId));
        tenantChecker.check(depo.getSirketId(), "Depo");
        if (sirketId != null && depo.getSirketId() != null && !sirketId.equals(depo.getSirketId())) {
            throw new ResourceNotFoundException("Depo bu sirkete ait degil");
        }
        return depoId;
    }

    @Transactional(readOnly = true)
    public Page<StokSayimDTO> tumunuGetir(Long sirketId, Pageable pageable) {
        return stokSayimRepository.findBySirketIdOrderByTarihDesc(sirketId, pageable).map(this::entityToDTO);
    }

    /** Sayım KPI özeti: toplam/durum dağılımı + farklı ve bugünkü sayımlar. */
    @Transactional(readOnly = true)
    public com.raspel.erp.dto.envanter.StokSayimOzetDTO ozet(Long sirketId) {
        if (sirketId == null) {
            return com.raspel.erp.dto.envanter.StokSayimOzetDTO.builder().build();
        }
        return com.raspel.erp.dto.envanter.StokSayimOzetDTO.builder()
                .toplam(stokSayimRepository.countBySirketId(sirketId))
                .taslak(stokSayimRepository.countBySirketIdAndDurum(sirketId, "TASLAK"))
                .tamamlanan(stokSayimRepository.countBySirketIdAndDurum(sirketId, "TAMAMLANDI"))
                .iptal(stokSayimRepository.countBySirketIdAndDurum(sirketId, "IPTAL"))
                .farkli(stokSayimRepository.countFarkliTamamlanan(sirketId))
                .bugun(stokSayimRepository.countBySirketIdAndTarih(sirketId, java.time.LocalDate.now()))
                .build();
    }

    /**
     * Sunucu taraflı sayım listesi. Boş {@code durum} ve {@code null} tarihler
     * filtre uygulamaz; {@code q} joker kaçışlı arama desenine çevrilir.
     */
    @Transactional(readOnly = true)
    public Page<StokSayimDTO> filtreliGetir(Long sirketId, String q, String durum,
                                            java.time.LocalDate baslangic, java.time.LocalDate bitis,
                                            Pageable pageable) {
        if (sirketId == null) {
            return Page.empty(pageable);
        }
        String qq = com.raspel.erp.util.AramaTemizleyici.like(q);
        String dd = (durum == null || durum.isBlank()) ? null : durum.trim();
        return stokSayimRepository.filtreliGetir(sirketId, qq, dd, baslangic, bitis, pageable)
                .map(this::entityToDTO);
    }

    @Transactional(readOnly = true)
    public StokSayimDTO getir(Long id) {
        StokSayim s = stokSayimRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("StokSayim", id));
        tenantChecker.check(s.getSirketId(), "StokSayim");
        return entityToDTO(s);
    }

    public StokSayimDTO olustur(StokSayimDTO dto, Long sirketId) {
        if (dto.getStokId() == null) {
            throw new BusinessException("Ürün seçilmelidir");
        }
        if (dto.getTarih() == null) {
            throw new BusinessException("Sayım tarihi zorunludur");
        }
        // Sayım bir dönem hareketidir: belge tarihi kilitli döneme düşemez.
        donemService.kilitKontrol(sirketId, dto.getTarih(), "stok sayımı oluşturma");
        Stok stok = stokRepository.findById(dto.getStokId())
                .orElseThrow(() -> new ResourceNotFoundException("Stok", dto.getStokId()));
        tenantChecker.check(stok.getSirketId(), "Stok");
        if (sirketId != null && stok.getSirketId() != null && !sirketId.equals(stok.getSirketId())) {
            throw new ResourceNotFoundException("Stok bu sirkete ait degil");
        }
        BigDecimal beklenen;
        Long depoId = depoDogrula(dto.getDepoId(), sirketId);
        if (depoId != null) {
            // Depo sayımı: beklenen, o depodaki mevcut miktardır (toplam değil).
            beklenen = depoStokService.miktarKilitle(depoId, stok.getId());
        } else {
            beklenen = dto.getBeklenenMiktar() != null
                    ? dto.getBeklenenMiktar()
                    : (stok.getMiktar() != null ? stok.getMiktar() : BigDecimal.ZERO);
        }
        BigDecimal sayilan = dto.getSayilanMiktar() != null ? dto.getSayilanMiktar() : BigDecimal.ZERO;
        if (sayilan.signum() < 0) {
            throw new BusinessException("Sayılan miktar negatif olamaz");
        }
        StokSayim sayim = StokSayim.builder()
                .tarih(dto.getTarih())
                .stok(stok)
                .depoId(depoId)
                .beklenenMiktar(beklenen)
                .sayilanMiktar(sayilan)
                // Fark istemciden ALINMAZ; sunucuda beklenen-sayılan üzerinden hesaplanır.
                .fark(sayilan.subtract(beklenen))
                // Faz 0.8: durum istemciden ALINMAZ. Yeni sayım her zaman TASLAK
                // başlar; stok etkisi yalnızca durumGuncelle(TAMAMLANDI) ile uygulanır.
                .durum("TASLAK")
                .sirketId(sirketId)
                .aciklama(dto.getAciklama())
                .build();
        return entityToDTO(stokSayimRepository.save(sayim));
    }

    public StokSayimDTO guncelle(Long id, StokSayimDTO dto) {
        StokSayim sayim = stokSayimRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("StokSayim", id));
        tenantChecker.check(sayim.getSirketId(), "StokSayim");
        // Hem mevcut hem yeni belge tarihi kilitli dönemde olmamalı.
        donemService.kilitKontrol(sayim.getSirketId(),
                sayim.getTarih() != null ? sayim.getTarih() : java.time.LocalDate.now(), "stok sayımı düzenleme");
        if (dto.getTarih() != null) {
            donemService.kilitKontrol(sayim.getSirketId(), dto.getTarih(), "stok sayımı düzenleme");
        }
        // Tamamlanmış/iptal sayım düzenlenemez: stok etkisi yeniden uygulanmadığı
        // için tutarsız fark oluşur. Önce durum TASLAK'a alınmalıdır.
        if (!"TASLAK".equals(sayim.getDurum())) {
            throw new BusinessException("Yalnızca taslak sayımlar düzenlenebilir.");
        }
        if (dto.getTarih() != null) sayim.setTarih(dto.getTarih());
        if (dto.getStokId() != null) {
            Stok stok = stokRepository.findById(dto.getStokId())
                    .orElseThrow(() -> new ResourceNotFoundException("Stok", dto.getStokId()));
            tenantChecker.check(stok.getSirketId(), "Stok");
            if (sayim.getSirketId() != null && stok.getSirketId() != null && !sayim.getSirketId().equals(stok.getSirketId())) {
                throw new ResourceNotFoundException("Stok bu sirkete ait degil");
            }
            sayim.setStok(stok);
        }
        if (dto.getDepoId() != null) {
            sayim.setDepoId(depoDogrula(dto.getDepoId(), sayim.getSirketId()));
        } else {
            // PUT tam güncelleme sözleşmesi: depoId null gönderilirse depo temizlenir
            // (toplam stok sayımına dönülür).
            sayim.setDepoId(null);
        }
        if (sayim.getDepoId() != null) {
            // Depo sayımında beklenen, depodaki güncel miktardır.
            sayim.setBeklenenMiktar(depoStokService.miktarKilitle(sayim.getDepoId(), sayim.getStok().getId()));
        } else if (dto.getBeklenenMiktar() != null) {
            sayim.setBeklenenMiktar(dto.getBeklenenMiktar());
        } else {
            // Depo temizlendi ve beklenen gönderilmedi: toplam stoğa dön.
            sayim.setBeklenenMiktar(nz(sayim.getStok().getMiktar()));
        }
        if (dto.getSayilanMiktar() != null) {
            if (dto.getSayilanMiktar().signum() < 0) {
                throw new BusinessException("Sayılan miktar negatif olamaz");
            }
            sayim.setSayilanMiktar(dto.getSayilanMiktar());
            sayim.setSayildi(true);
        }
        if (dto.getSayildi() != null) sayim.setSayildi(dto.getSayildi());
        // Fark istemciden ALINMAZ; güncel beklenen/sayılan üzerinden sunucuda hesaplanır.
        sayim.setFark(nz(sayim.getSayilanMiktar()).subtract(nz(sayim.getBeklenenMiktar())));
        if (dto.getOturumId() != null) sayim.setOturumId(dto.getOturumId());
        if (dto.getAciklama() != null) sayim.setAciklama(dto.getAciklama());
        return entityToDTO(stokSayimRepository.save(sayim));
    }

    public void sil(Long id) {
        StokSayim s = stokSayimRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("StokSayim", id));
        tenantChecker.check(s.getSirketId(), "StokSayim");
        donemService.kilitKontrol(s.getSirketId(),
                s.getTarih() != null ? s.getTarih() : java.time.LocalDate.now(), "stok sayımı silme");
        if ("TAMAMLANDI".equals(s.getDurum())) {
            throw new BusinessException("Tamamlanmış sayım doğrudan silinemez; önce iptal edin (stok geri alınır).");
        }
        stokSayimRepository.deleteById(id);
    }

    public StokSayimDTO durumGuncelle(Long id, String yeniDurum) {
        StokSayim sayim = stokSayimRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("StokSayim", id));
        tenantChecker.check(sayim.getSirketId(), "StokSayim");
        // Stok etkisi yaratan durum geçişleri de belge tarihine göre kilitlidir.
        donemService.kilitKontrol(sayim.getSirketId(),
                sayim.getTarih() != null ? sayim.getTarih() : java.time.LocalDate.now(),
                "stok sayımı durum güncelleme");
        if (yeniDurum == null || !java.util.List.of("TASLAK", "TAMAMLANDI", "IPTAL").contains(yeniDurum)) {
            throw new com.raspel.erp.exception.BusinessException("Geçersiz durum: " + yeniDurum);
        }
        String eskiDurum = sayim.getDurum();

        // Idempotency: tamamlanmis sayim tekrar tamamlanamaz; aksi halde fark stoga
        // ikinci kez uygulanir (API'nin iki kez cagrilmasi durumu).
        if ("TAMAMLANDI".equals(eskiDurum) && "TAMAMLANDI".equals(yeniDurum)) {
            throw new BusinessException("Bu sayım zaten tamamlanmış.");
        }

        if ("TAMAMLANDI".equals(yeniDurum) && !"TAMAMLANDI".equals(eskiDurum) && sayim.getStok() != null) {
            Stok stok = sayimStoguKilitle(sayim);
            BigDecimal sayilan = nz(sayim.getSayilanMiktar());
            boolean depoSayimi = sayim.getDepoId() != null;
            Long depoId;
            BigDecimal guncel;
            if (depoSayimi) {
                // Depo sayımı: beklenen/sayılan yalnızca o depoyu kapsar; toplam
                // stok aynı fark kadar değişir, diğer depolar etkilenmez.
                depoDogrula(sayim.getDepoId(), sayim.getSirketId());
                depoId = sayim.getDepoId();
                guncel = depoStokService.miktarKilitle(depoId, stok.getId());
            } else {
                guncel = nz(stok.getMiktar());
                depoId = depoStokService.coz(null, sayim.getSirketId());
            }
            BigDecimal uygulananFark = sayilan.subtract(guncel);
            BigDecimal oncekiToplam = nz(stok.getMiktar());
            BigDecimal yeniToplam = oncekiToplam.add(uygulananFark);
            if (yeniToplam.signum() < 0) {
                throw new BusinessException("Sayım sonrası toplam stok negatif olur. Mevcut: "
                        + oncekiToplam + ", fark: " + uygulananFark);
            }
            stok.setMiktar(yeniToplam);
            stokRepository.save(stok);
            sayim.setFark(uygulananFark);
            if (uygulananFark.signum() != 0) {
                if (uygulananFark.signum() > 0) {
                    maliyetService.girisIsle(stok, oncekiToplam, uygulananFark, null,
                            sayim.getSirketId(), "SAYIM", sayim.getId());
                } else {
                    maliyetService.cikisIsle(stok, uygulananFark.abs(), yeniToplam,
                            sayim.getSirketId(), "SAYIM", sayim.getId());
                }
                stokHareketRepository.save(StokHareket.builder()
                        .stok(stok)
                        .tur(uygulananFark.signum() > 0 ? "GIRIS" : "CIKIS")
                        .miktar(uygulananFark.abs())
                        .hareketTarihi(sayimHareketTarihi(sayim))
                        .aciklama("Stok sayımı #" + sayim.getId() + " farkı")
                        .depoId(depoId)
                        .kaynakTip("SAYIM")
                        .kaynakId(sayim.getId())
                        .build());
                depoStokService.guncelle(depoId, stok.getId(), uygulananFark);
                kritikStokBildirimiGonder(stok);
                cacheYardimci.commitSonrasiTemizle("stoklar", "dashboard");
            }
        } else if ("TAMAMLANDI".equals(eskiDurum) && !"TAMAMLANDI".equals(yeniDurum) && sayim.getStok() != null) {
            // Tamamlanmis sayimdan geri donus (IPTAL/TASLAK): uygulanan fark tersine cevrilir.
            Stok stok = sayimStoguKilitle(sayim);
            BigDecimal uygulananFark = nz(sayim.getFark());
            if (uygulananFark.signum() != 0) {
                BigDecimal guncel = nz(stok.getMiktar());
                BigDecimal yeniMiktar = guncel.subtract(uygulananFark);
                stok.setMiktar(yeniMiktar);
                stokRepository.save(stok);
                if (uygulananFark.signum() > 0) {
                    maliyetService.cikisIsle(stok, uygulananFark, yeniMiktar, sayim.getSirketId(), "SAYIM_IPTAL", sayim.getId());
                } else {
                    maliyetService.girisIsle(stok, guncel, uygulananFark.abs(), null, sayim.getSirketId(), "SAYIM_IPTAL", sayim.getId());
                }
                Long depoId = sayim.getDepoId() != null
                        ? sayim.getDepoId()
                        : depoStokService.coz(null, sayim.getSirketId());
                stokHareketRepository.save(StokHareket.builder()
                        .stok(stok)
                        .tur(uygulananFark.signum() > 0 ? "CIKIS" : "GIRIS")
                        .miktar(uygulananFark.abs())
                        .hareketTarihi(sayimHareketTarihi(sayim))
                        .aciklama("Stok sayımı #" + sayim.getId() + " geri alındı")
                        .depoId(depoId)
                        .kaynakTip("SAYIM_IPTAL")
                        .kaynakId(sayim.getId())
                        .build());
                depoStokService.guncelle(depoId, stok.getId(), uygulananFark.negate());
                kritikStokBildirimiGonder(stok);
                cacheYardimci.commitSonrasiTemizle("stoklar", "dashboard");
            }
            // Ters kayit uygulandi; tekrar uygulanmamasi icin fark sifirlanir.
            sayim.setFark(BigDecimal.ZERO);
        }
        sayim.setDurum(yeniDurum);
        return entityToDTO(stokSayimRepository.save(sayim));
    }

    /** Sayim stogunu kilitler ve tenant dogrulamasini yapar. */
    private Stok sayimStoguKilitle(StokSayim sayim) {
        Stok stok = stokRepository.findByIdForUpdate(sayim.getStok().getId())
                .orElseThrow(() -> new ResourceNotFoundException("Stok", sayim.getStok().getId()));
        tenantChecker.check(stok.getSirketId(), "Stok");
        if (sayim.getSirketId() != null && stok.getSirketId() != null && !sayim.getSirketId().equals(stok.getSirketId())) {
            throw new ResourceNotFoundException("Stok bu sirkete ait degil");
        }
        return stok;
    }

    private static BigDecimal nz(BigDecimal v) {
        return v != null ? v : BigDecimal.ZERO;
    }

    /** Sayım hareketi belge tarihiyle yazılır; tarih yoksa bugün. */
    private static java.time.LocalDate sayimHareketTarihi(StokSayim sayim) {
        return sayim.getTarih() != null ? sayim.getTarih() : java.time.LocalDate.now();
    }

    /**
     * Barkod/stok kodu taraması: aynı gün için TASLAK bir sayım varsa sayılan miktarı artırır,
     * yoksa beklenen miktar stok mevcudu olacak şekilde yeni bir TASLAK sayım başlatır.
     */
    public StokSayimDTO tara(String barkod, BigDecimal adet, Long sirketId) {
        return tara(barkod, adet, null, sirketId);
    }

    public StokSayimDTO tara(String barkod, BigDecimal adet, Long depoId, Long sirketId) {
        if (barkod == null || barkod.isBlank()) {
            throw new BusinessException("Barkod boş olamaz");
        }
        if (sirketId == null) {
            throw new BusinessException("Şirket bilgisi eksik");
        }
        String temiz = barkod.trim();
        // Ana barkod -> ek barkod -> stok kodu
        Stok stok = stokRepository.findBySirketIdAndBarkod(sirketId, temiz).stream().findFirst()
                .orElseGet(() -> stokBarkodRepository.findBySirketIdAndBarkod(sirketId, temiz)
                        .flatMap(b -> stokRepository.findById(b.getStokId()))
                        .orElseGet(() -> stokRepository.findBySirketIdAndStokKodu(sirketId, temiz).orElse(null)));
        BigDecimal miktar = (adet != null && adet.compareTo(BigDecimal.ZERO) > 0) ? adet : null;
        boolean terazi = false;
        String pluKodu = null;
        if (stok == null) {
            TeraziBarkoduUtil.Cozum cozum = TeraziBarkoduUtil.cozumle(temiz);
            if (cozum != null) {
                stok = stokRepository.findBySirketIdAndPluKodu(sirketId, cozum.pluKodu()).orElse(null);
                if (stok != null) {
                    terazi = true;
                    pluKodu = cozum.pluKodu();
                    if (cozum.deger() <= 0) {
                        throw new BusinessException("Terazi barkodundaki değer geçersiz");
                    }
                    String tip = stok.getTeraziTipi() == null || stok.getTeraziTipi().isBlank()
                            ? "FIYAT" : stok.getTeraziTipi().trim().toUpperCase(java.util.Locale.ROOT);
                    if ("AGIRLIK".equals(tip)) {
                        // Gomulu gram miktari kg olarak sayima eklenir; acik adet verilmediyse
                        // tartilan miktar kullanilir, verildiyse kasiyer adedi esas alinir.
                        if (miktar == null) {
                            miktar = BigDecimal.valueOf(cozum.deger())
                                    .divide(BigDecimal.valueOf(1000), 2, java.math.RoundingMode.HALF_UP);
                            if (miktar.signum() <= 0) miktar = BigDecimal.ONE;
                        }
                    } else if (miktar == null) {
                        miktar = BigDecimal.ONE;
                    }
                }
            }
        }
        if (stok == null) {
            throw new BusinessException("Barkod eşleşen stok bulunamadı: " + temiz);
        }
        final Stok stokSon = stok;
        if (miktar == null) miktar = BigDecimal.ONE;
        Long depo = depoDogrula(depoId, sirketId);
        java.time.LocalDate bugun = java.time.LocalDate.now();
        donemService.kilitKontrol(sirketId, bugun, "stok sayımı tarama");
        BigDecimal beklenen;
        if (depo != null) {
            beklenen = depoStokService.miktarKilitle(depo, stokSon.getId());
        } else {
            beklenen = stokSon.getMiktar() != null ? stokSon.getMiktar() : BigDecimal.ZERO;
        }
        // Yalnızca BUGÜNKÜ TASLAK sayıma eklenir; dünkü taslak sessizce büyümez.
        // Depo seçiliyse aynı deponun taslağı, seçili değilse depo-dışı taslak bulunur.
        final Long depoIdSon = depo;
        final BigDecimal beklenenSon = beklenen;
        StokSayim sayim = (depoIdSon != null
                ? stokSayimRepository.findFirstBySirketIdAndStokIdAndDepoIdAndDurumAndTarihOrderByOlusturmaTarihiDesc(
                        sirketId, stokSon.getId(), depoIdSon, "TASLAK", bugun)
                : stokSayimRepository.findFirstBySirketIdAndStokIdAndDepoIdIsNullAndDurumAndTarihOrderByOlusturmaTarihiDesc(
                        sirketId, stokSon.getId(), "TASLAK", bugun))
                .orElseGet(() -> {
                    StokSayim yeni = StokSayim.builder()
                            .tarih(bugun)
                            .stok(stokSon)
                            .depoId(depoIdSon)
                            .beklenenMiktar(beklenenSon)
                            .sayilanMiktar(BigDecimal.ZERO)
                            .durum("TASLAK")
                            .sirketId(sirketId)
                            .aciklama("Barkod taraması ile oluşturuldu")
                            .build();
                    return stokSayimRepository.saveAndFlush(yeni);
                });
        sayim.setSayilanMiktar(sayim.getSayilanMiktar() != null ? sayim.getSayilanMiktar() : BigDecimal.ZERO);
        sayim.setSayilanMiktar(sayim.getSayilanMiktar().add(miktar));
        sayim.setSayildi(true);
        sayim.setFark(sayim.getSayilanMiktar()
                .subtract(sayim.getBeklenenMiktar() != null ? sayim.getBeklenenMiktar() : BigDecimal.ZERO));
        StokSayimDTO dto = entityToDTO(stokSayimRepository.save(sayim));
        if (terazi) {
            dto.setTerazi(true);
            dto.setPluKodu(pluKodu);
        }
        return dto;
    }

    private void kritikStokBildirimiGonder(Stok stok) {
        try {
            if (stok.getMinMiktar() != null && stok.getMiktar().compareTo(stok.getMinMiktar()) <= 0 && stok.getSirketId() != null) {
                Long sirketId = stok.getSirketId();
                String ad = stok.getAd();
                java.math.BigDecimal miktar = stok.getMiktar();
                java.math.BigDecimal minMiktar = stok.getMinMiktar();
                com.raspel.erp.support.AfterCommitExecutor.calistir(() -> bildirimService.bildirimGonder(sirketId, "STOK",
                        "Kritik Stok: " + ad,
                        "Stok miktarı (" + miktar + ") kritik seviyeye (" + minMiktar + ") düştü."));
            }
        } catch (Exception e) {
            log.warn("Kritik stok bildirimi gönderilemedi: {}", e.getMessage());
        }
    }

    private StokSayimDTO entityToDTO(StokSayim s) {
        return StokSayimDTO.builder()
                .id(s.getId())
                .tarih(s.getTarih())
                .stokId(s.getStok() != null ? s.getStok().getId() : null)
                .stokAdi(s.getStok() != null ? s.getStok().getAd() : null)
                .depoId(s.getDepoId())
                .beklenenMiktar(s.getBeklenenMiktar())
                .sayilanMiktar(s.getSayilanMiktar())
                .fark(s.getFark())
                .durum(s.getDurum())
                .sirketId(s.getSirketId())
                .oturumId(s.getOturumId())
                .sayildi(s.getSayildi() != null ? s.getSayildi() : true)
                .aciklama(s.getAciklama())
                .olusturmaTarihi(s.getOlusturmaTarihi())
                .build();
    }
}