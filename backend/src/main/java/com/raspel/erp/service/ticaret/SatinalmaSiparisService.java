package com.raspel.erp.service.ticaret;

import com.raspel.erp.config.TenantChecker;
import com.raspel.erp.dto.ticaret.FaturaDTO;
import com.raspel.erp.dto.ticaret.FaturaKalemDTO;
import com.raspel.erp.dto.ticaret.SatinalmaSiparisDTO;
import com.raspel.erp.dto.ticaret.SatinalmaSiparisKalemDTO;
import com.raspel.erp.dto.envanter.StokHareketDTO;
import com.raspel.erp.entity.envanter.Stok;
import com.raspel.erp.entity.finans.CariHesap;
import com.raspel.erp.entity.ticaret.SatinalmaSiparis;
import com.raspel.erp.entity.ticaret.SatinalmaSiparisKalem;
import com.raspel.erp.exception.ResourceNotFoundException;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.repository.finans.CariHesapRepository;
import com.raspel.erp.repository.ticaret.SatinalmaSiparisKalemRepository;
import com.raspel.erp.repository.ticaret.SatinalmaSiparisRepository;
import com.raspel.erp.repository.envanter.StokRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import com.raspel.erp.repository.ticaret.SiparisRepository;
import com.raspel.erp.dto.ticaret.TeslimAlinanKalemDTO;

@Service
@Transactional
@RequiredArgsConstructor
public class SatinalmaSiparisService {

    private static final String TASLAK = "TASLAK";
    private static final String SIPARIS_VERILDI = "SIPARIS_VERILDI";
    private static final String KISMI_TESLIM_ALINDI = "KISMI_TESLIM_ALINDI";
    private static final String TESLIM_ALINDI = "TESLIM_ALINDI";
    private static final String FATURALANDI = "FATURALANDI";
    private static final String IPTAL = "IPTAL";

    /**
     * Y6: açık durum geçiş matrisi. FATURALANDI ve IPTAL terminaldir;
     * FATURALANDI yalnızca faturaya dönüştürme servisiyle oluşur.
     */
    private static final Map<String, Set<String>> GECIS_MATRISI = Map.of(
            TASLAK, Set.of(SIPARIS_VERILDI, IPTAL),
            SIPARIS_VERILDI, Set.of(TASLAK, TESLIM_ALINDI, IPTAL),
            KISMI_TESLIM_ALINDI, Set.of(SIPARIS_VERILDI, TESLIM_ALINDI, IPTAL),
            TESLIM_ALINDI, Set.of(SIPARIS_VERILDI, IPTAL),
            FATURALANDI, Set.of(),
            IPTAL, Set.of()
    );

    private final SatinalmaSiparisRepository siparisRepository;
    private final SatinalmaSiparisKalemRepository kalemRepository;
    private final CariHesapRepository cariHesapRepository;
    private final StokRepository stokRepository;
    private final TenantChecker tenantChecker;
    private final FaturaService faturaService;
    private final com.raspel.erp.service.envanter.StokService stokService;
    private final com.raspel.erp.service.sistem.DonemService donemService;
    private final com.raspel.erp.repository.ticaret.SatinalmaTalepRepository talepRepository;
    private final com.raspel.erp.service.sistem.SeriNoServisi seriNoServisi;

    @org.springframework.beans.factory.annotation.Value("${app.kdv.varsayilan-oran:20}")
    private BigDecimal varsayilanKdvOrani;

    @Transactional(readOnly = true)
    public Page<SatinalmaSiparisDTO> tumunuGetir(Long sirketId, Pageable pageable) {
        Page<SatinalmaSiparis> sayfa = siparisRepository.findBySirketIdOrderByTarihDesc(sirketId, pageable);
        List<SatinalmaSiparis> siparisler = sayfa.getContent();
        if (siparisler.isEmpty()) return sayfa.map(this::entityToDTO);

        // N+1 onlemi: kalem, stok ve cari verilerini toplu sorgularla getir.
        List<Long> siparisIdler = siparisler.stream().map(SatinalmaSiparis::getId).collect(Collectors.toList());
        Map<Long, List<SatinalmaSiparisKalem>> kalemMap = kalemRepository.findBySiparisIdIn(siparisIdler).stream()
                .collect(Collectors.groupingBy(SatinalmaSiparisKalem::getSiparisId));

        Map<Long, Stok> stokMap = stokMapOlustur(kalemMap.values().stream()
                .flatMap(List::stream).map(SatinalmaSiparisKalem::getStokId).collect(Collectors.toSet()));
        Map<Long, CariHesap> cariMap = cariMapOlustur(siparisler.stream()
                .map(SatinalmaSiparis::getCariHesapId).collect(Collectors.toSet()));

        return sayfa.map(s -> entityToDTO(s,
                kalemMap.getOrDefault(s.getId(), List.of()), stokMap, cariMap));
    }

    @Transactional(readOnly = true)
    public SatinalmaSiparisDTO getir(Long id) {
        SatinalmaSiparis s = siparisRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Sipariş", id));
        tenantChecker.check(s.getSirketId(), "Sipariş");
        return entityToDTO(s);
    }

    public SatinalmaSiparisDTO olustur(SatinalmaSiparisDTO dto) {
        return olustur(dto, null);
    }

    public SatinalmaSiparisDTO olustur(SatinalmaSiparisDTO dto, Long sirketId) {
        // Tenant baglami request'ten gelir; DTO'da yoksa/null ise buradan set edilir.
        if (sirketId != null) {
            dto.setSirketId(sirketId);
        }
        Long etkinSirketId = sirketId != null ? sirketId : dto.getSirketId();
        donemService.kilitKontrol(etkinSirketId, dto.getTarih() != null ? dto.getTarih() : LocalDate.now(), "satınalma siparişi oluşturma");

        // Talepten donusum: talep dogrulanir ve ayni islemde SIPARISE_DONUSTU yapilir.
        // Aksi halde ayni talep icin sinirsiz siparis uretilebiliyordu.
        com.raspel.erp.entity.ticaret.SatinalmaTalep talep = null;
        if (dto.getTalepId() != null) {
            talep = talepRepository.findById(dto.getTalepId())
                    .orElseThrow(() -> new ResourceNotFoundException("Talep", dto.getTalepId()));
            tenantChecker.check(talep.getSirketId(), "Talep");
            if (dto.getSirketId() != null && talep.getSirketId() != null
                    && !dto.getSirketId().equals(talep.getSirketId())) {
                throw new ResourceNotFoundException("Talep bu sirkete ait degil");
            }
            if (!"ONAYLANDI".equals(talep.getDurum())) {
                throw new BusinessException(
                        "Yalnızca onaylanmış talep siparişe dönüştürülebilir (talep durumu: " + talep.getDurum() + ").");
            }
        }

        // Numara istemciden gelmiyorsa sunucuda uretilir (NOT NULL kisiti).
        String siparisNo = dto.getSiparisNo();
        if (siparisNo == null || siparisNo.isBlank()) {
            siparisNo = seriNoServisi.satinalmaSiparisNoUret(etkinSirketId);
        }

        SatinalmaSiparis s = SatinalmaSiparis.builder()
                .siparisNo(siparisNo)
                .tarih(dto.getTarih())
                .cariHesapId(dto.getCariHesapId())
                .talepId(dto.getTalepId())
                .durum(TASLAK)
                .aciklama(dto.getAciklama())
                .sirketId(dto.getSirketId())
                .depoId(dto.getDepoId())
                .beklenenTeslimTarihi(dto.getBeklenenTeslimTarihi())
                .paraBirimi(paraBirimiVeyaTry(dto.getParaBirimi()))
                .build();
        // Toplamlar kalemlerden KDV-dahil kanonik modelle hesaplanir (fatura ile uyumlu).
        toplamlariHesapla(s, dto.getKalemler());
        tenantChecker.checkSirketId(dto.getSirketId(), "Satınalma Siparişi");
        s = siparisRepository.save(s);

        if (dto.getKalemler() != null) {
            for (SatinalmaSiparisKalemDTO k : dto.getKalemler()) {
                kalemRepository.save(SatinalmaSiparisKalem.builder()
                        .siparisId(s.getId()).stokId(k.getStokId())
                        .aciklama(k.getAciklama()).miktar(k.getMiktar())
                        .birim(k.getBirim()).birimFiyat(k.getBirimFiyat())
                        .kdvOrani(k.getKdvOrani()).tutar(k.getTutar())
                        .teslimAlinanMiktar(BigDecimal.ZERO)
                        .depoId(k.getDepoId())
                        .build());
            }
        }
        if (talep != null) {
            talep.setDurum("SIPARISE_DONUSTU");
            talepRepository.save(talep);
        }
        return entityToDTO(s);
    }

    public SatinalmaSiparisDTO guncelle(Long id, SatinalmaSiparisDTO dto) {
        SatinalmaSiparis s = siparisRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Sipariş", id));
        tenantChecker.check(s.getSirketId(), "Sipariş");
        if (FATURALANDI.equals(s.getDurum())) {
            throw new BusinessException("Faturası oluşturulmuş satınalma siparişi doğrudan düzenlenemez");
        }
        if (Boolean.TRUE.equals(s.getStokIslendi()) && dto.getKalemler() != null) {
            throw new BusinessException(
                    "Stok girişi işlenmiş satınalma siparişinin kalemleri düzenlenemez; teslim almayı geri alın.");
        }
        donemService.kilitKontrol(s.getSirketId(), s.getTarih() != null ? s.getTarih() : LocalDate.now(), "satınalma siparişi güncelleme");
        // Y6: durum guncelle uzerinden dogrulamasiz atlanamaz. Yalnizca ayni durum
        // kabul edilir; gecisler durumGuncelle() ile matrise tabidir.
        if (dto.getDurum() != null && !dto.getDurum().equals(s.getDurum())) {
            durumGecisDogrula(s.getDurum(), dto.getDurum());
            throw new BusinessException(
                    "Sipariş durumu yalnızca durum güncelleme işlemiyle değiştirilebilir: "
                            + s.getDurum() + " -> " + dto.getDurum());
        }
        s.setSiparisNo(dto.getSiparisNo());
        s.setTarih(dto.getTarih());
        s.setCariHesapId(dto.getCariHesapId());
        s.setTalepId(dto.getTalepId());
        if (dto.getDepoId() != null) s.setDepoId(dto.getDepoId());
        if (dto.getBeklenenTeslimTarihi() != null) s.setBeklenenTeslimTarihi(dto.getBeklenenTeslimTarihi());
        if (dto.getParaBirimi() != null) s.setParaBirimi(paraBirimiVeyaTry(dto.getParaBirimi()));
        s.setAciklama(dto.getAciklama());
        if (dto.getKalemler() != null) {
            // Kalemler verildiyse toplamlar sunucuda yeniden hesaplanir (istemciye guvenilmez).
            toplamlariHesapla(s, dto.getKalemler());
        }
        s = siparisRepository.save(s);
        if (dto.getKalemler() != null) {
            kalemRepository.deleteBySiparisId(s.getId());
            for (SatinalmaSiparisKalemDTO k : dto.getKalemler()) {
                kalemRepository.save(SatinalmaSiparisKalem.builder()
                        .siparisId(s.getId()).stokId(k.getStokId())
                        .aciklama(k.getAciklama()).miktar(k.getMiktar())
                        .birim(k.getBirim()).birimFiyat(k.getBirimFiyat())
                        .kdvOrani(k.getKdvOrani()).tutar(k.getTutar())
                        .teslimAlinanMiktar(BigDecimal.ZERO)
                        .depoId(k.getDepoId())
                        .build());
            }
        }
        return entityToDTO(s);
    }

    /** Kalemlerden KDV-dahil kanonik modelle toplamlari hesaplar; bos kalem reddedilir. */
    private void toplamlariHesapla(SatinalmaSiparis s, List<SatinalmaSiparisKalemDTO> kalemler) {
        if (kalemler == null || kalemler.isEmpty()) {
            throw new BusinessException("Satınalma siparişine en az bir kalem eklenmelidir");
        }
        List<com.raspel.erp.util.FaturaTutar.Satir> satirlar = new java.util.ArrayList<>();
        for (SatinalmaSiparisKalemDTO k : kalemler) {
            BigDecimal miktar = k.getMiktar() != null ? k.getMiktar() : BigDecimal.ONE;
            if (miktar.signum() <= 0) {
                throw new BusinessException("Kalem miktarı 0'dan büyük olmalıdır");
            }
            BigDecimal birimFiyat = k.getBirimFiyat() != null ? k.getBirimFiyat() : BigDecimal.ZERO;
            BigDecimal kdvOrani = k.getKdvOrani() != null ? k.getKdvOrani() : varsayilanKdvOrani;
            com.raspel.erp.util.FaturaTutar.Satir satir =
                    com.raspel.erp.util.FaturaTutar.satir(birimFiyat, miktar, BigDecimal.ZERO, kdvOrani);
            satirlar.add(satir);
            k.setMiktar(miktar);
            k.setKdvOrani(kdvOrani);
            k.setTutar(satir.brut());
        }
        com.raspel.erp.util.FaturaTutar.Belge belge =
                com.raspel.erp.util.FaturaTutar.belge(satirlar, BigDecimal.ZERO);
        s.setAraToplam(belge.araToplam());
        s.setKdv(belge.kdv());
        s.setGenelToplam(belge.genelToplam());
    }

    public SatinalmaSiparisDTO durumGuncelle(Long id, String durum) {
        SatinalmaSiparis s = siparisRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Sipariş", id));
        tenantChecker.check(s.getSirketId(), "Sipariş");
        if (durum == null || durum.isBlank()) {
            throw new BusinessException("Sipariş durumu boş olamaz");
        }
        if (durum.equals(s.getDurum())) {
            return entityToDTO(s);
        }
        if (FATURALANDI.equals(s.getDurum())) {
            throw new BusinessException(
                    "Faturası oluşturulmuş satınalma siparişi geri alınamaz; önce alış faturasını iptal edin.");
        }
        if (FATURALANDI.equals(durum)) {
            throw new BusinessException(
                    "Sipariş yalnızca alış faturasına dönüştürme işlemiyle FATURALANDI durumuna geçebilir.");
        }
        if (KISMI_TESLIM_ALINDI.equals(durum)) {
            throw new BusinessException(
                    "Kısmi teslim için teslim-al işlemi kullanılmalıdır (kalem miktarları zorunludur).");
        }
        durumGecisDogrula(s.getDurum(), durum);
        donemService.kilitKontrol(s.getSirketId(),
                s.getTarih() != null ? s.getTarih() : LocalDate.now(), "satınalma siparişi durum güncelleme");

        if (TESLIM_ALINDI.equals(durum)) {
            tamTeslimAl(s);
        } else if (Boolean.TRUE.equals(s.getStokIslendi())) {
            // Stok girişi işlenmiş sipariş geri alınırsa stok ters kaydedilir; böylece
            // yanlış "Teslim Al" tıklaması kalıcı stok şişmesi bırakmaz.
            teslimAlStokTersKayit(s);
        }
        s.setDurum(durum);
        return entityToDTO(siparisRepository.save(s));
    }

    /**
     * Kısmi mal kabul: yalnızca verilen kalem miktarları stoğa alınır ve kalem
     * bazında {@code teslimAlinanMiktar} birikir. Tüm kalemler tamamlanınca
     * sipariş {@code TESLIM_ALINDI}, aksi halde {@code KISMI_TESLIM_ALINDI} olur.
     *
     * @param gelenler boş/null ise tüm kalemlerin kalan miktarı kabul edilir
     */
    public SatinalmaSiparisDTO teslimAl(Long id, List<TeslimAlinanKalemDTO> gelenler) {
        SatinalmaSiparis s = siparisRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Sipariş", id));
        tenantChecker.check(s.getSirketId(), "Sipariş");
        if (!SIPARIS_VERILDI.equals(s.getDurum()) && !KISMI_TESLIM_ALINDI.equals(s.getDurum())) {
            throw new BusinessException(
                    "Yalnızca sipariş verilmiş veya kısmi teslim alınmış siparişte mal kabul yapılabilir (durum: "
                            + s.getDurum() + ").");
        }
        // O10: stok girişi siparişin/kabulün deposuna yazılır; dönem kilidi de kontrol edilir.
        donemService.kilitKontrol(s.getSirketId(), LocalDate.now(), "satın alma teslim alma");

        List<SatinalmaSiparisKalem> kalemler = kalemRepository.findBySiparisId(s.getId());
        if (kalemler.isEmpty()) {
            throw new BusinessException("Teslim alınacak sipariş kalemi yok");
        }
        Map<Long, TeslimAlinanKalemDTO> istekMap = new java.util.LinkedHashMap<>();
        if (gelenler != null) {
            for (TeslimAlinanKalemDTO istek : gelenler) {
                if (istek == null || istek.getKalemId() == null) {
                    throw new BusinessException("Teslim alınan kalem için kalemId zorunludur");
                }
                if (istekMap.put(istek.getKalemId(), istek) != null) {
                    throw new BusinessException("Aynı kalem birden fazla kez gönderilemez: " + istek.getKalemId());
                }
            }
        }
        Set<Long> siparisKalemIdleri = kalemler.stream()
                .map(SatinalmaSiparisKalem::getId).collect(Collectors.toSet());
        for (Long kalemId : istekMap.keySet()) {
            if (!siparisKalemIdleri.contains(kalemId)) {
                throw new BusinessException("Kalem bu siparişe ait değil: " + kalemId);
            }
        }

        BigDecimal toplamKabul = BigDecimal.ZERO;
        for (SatinalmaSiparisKalem k : kalemler) {
            BigDecimal kalan = kalanMiktar(k);
            TeslimAlinanKalemDTO istek = istekMap.get(k.getId());
            BigDecimal kabul;
            if (gelenler == null || gelenler.isEmpty()) {
                kabul = kalan;
            } else if (istek == null) {
                kabul = BigDecimal.ZERO;
            } else {
                kabul = istek.getMiktar() != null ? istek.getMiktar() : kalan;
                if (kabul.signum() < 0) {
                    throw new BusinessException("Teslim alınan miktar negatif olamaz");
                }
                if (kabul.compareTo(kalan) > 0) {
                    throw new BusinessException("Teslim alınan miktar kalan miktarı aşamaz (kalan: " + kalan + ")");
                }
            }
            if (kabul.signum() <= 0) {
                continue;
            }
            if (k.getStokId() == null) {
                // Stok kartı olmayan hizmet kalemi: miktar takip edilir, stok hareketi yazılmaz.
                k.setTeslimAlinanMiktar(teslimAlinanVeyaSifir(k).add(kabul));
                kalemRepository.save(k);
                toplamKabul = toplamKabul.add(kabul);
                continue;
            }
            Long depoId = istek != null && istek.getDepoId() != null
                    ? istek.getDepoId()
                    : (k.getDepoId() != null ? k.getDepoId() : s.getDepoId());
            stokService.hareketEkle(girisHareketi(s, k, kabul, depoId, "Satınalma teslim: "),
                    k.getBirimFiyat(), s.getParaBirimi());
            k.setTeslimAlinanMiktar(teslimAlinanVeyaSifir(k).add(kabul));
            if (k.getDepoId() == null && depoId != null) k.setDepoId(depoId);
            kalemRepository.save(k);
            toplamKabul = toplamKabul.add(kabul);
        }

        if (toplamKabul.signum() <= 0 && !tamamenTeslimAlindi(kalemler)) {
            throw new BusinessException("En az bir kalem için teslim alınan miktar girilmelidir");
        }
        s.setDurum(tamamenTeslimAlindi(kalemler) ? TESLIM_ALINDI : KISMI_TESLIM_ALINDI);
        if (toplamKabul.signum() > 0) s.setStokIslendi(true);
        return entityToDTO(siparisRepository.save(s));
    }

    /** Durum geçiş matrisini uygular; tanımsız geçiş 400 (BusinessException) üretir. */
    private void durumGecisDogrula(String mevcut, String hedef) {
        Set<String> izinli = GECIS_MATRISI.get(mevcut);
        if (izinli == null) {
            throw new BusinessException("Bilinmeyen sipariş durumu: " + mevcut);
        }
        if (!izinli.contains(hedef)) {
            throw new BusinessException("Geçersiz durum geçişi: " + mevcut + " -> " + hedef);
        }
    }

    /** Tüm kalemlerin kalan miktarı sıfırsa sipariş tamamen teslim alınmıştır. */
    private boolean tamamenTeslimAlindi(List<SatinalmaSiparisKalem> kalemler) {
        return kalemler.stream().allMatch(k -> kalanMiktar(k).signum() <= 0);
    }

    private BigDecimal kalanMiktar(SatinalmaSiparisKalem k) {
        BigDecimal kalan = miktarVeyaSifir(k).subtract(teslimAlinanVeyaSifir(k));
        return kalan.signum() > 0 ? kalan : BigDecimal.ZERO;
    }

    private BigDecimal miktarVeyaSifir(SatinalmaSiparisKalem k) {
        return k.getMiktar() != null ? k.getMiktar() : BigDecimal.ZERO;
    }

    private BigDecimal teslimAlinanVeyaSifir(SatinalmaSiparisKalem k) {
        return k.getTeslimAlinanMiktar() != null ? k.getTeslimAlinanMiktar() : BigDecimal.ZERO;
    }

    /**
     * Y5/O10: teslim alma stoğa girişi; kalemin birim fiyatı maliyet motoruna
     * geçirilir ve hareket siparişin/kabulün deposuna yazılır.
     */
    private StokHareketDTO girisHareketi(SatinalmaSiparis s, SatinalmaSiparisKalem k,
                                         BigDecimal miktar, Long depoId, String aciklama) {
        return StokHareketDTO.builder()
                .stokId(k.getStokId())
                .tur("GIRIS")
                .miktar(miktar)
                .hareketTarihi(LocalDate.now())
                .cariHesapId(s.getCariHesapId())
                .depoId(depoId)
                .aciklama(aciklama + s.getSiparisNo())
                .kaynakTip("SATINALMA")
                .kaynakId(s.getId())
                .build();
    }

    /**
     * Tüm kalan miktarları teslim alır (tekil "Teslim Al" ve kısmi kabulün
     * tamamlanması). Daha önce kısmi kabul edilen miktarlar korunur.
     */
    private void tamTeslimAl(SatinalmaSiparis s) {
        List<SatinalmaSiparisKalem> kalemler = kalemRepository.findBySiparisId(s.getId());
        boolean hareketVar = false;
        for (SatinalmaSiparisKalem k : kalemler) {
            BigDecimal kalan = kalanMiktar(k);
            if (k.getStokId() == null || kalan.signum() <= 0) {
                if (k.getStokId() == null && kalan.signum() > 0) {
                    k.setTeslimAlinanMiktar(miktarVeyaSifir(k));
                    kalemRepository.save(k);
                }
                continue;
            }
            Long depoId = k.getDepoId() != null ? k.getDepoId() : s.getDepoId();
            stokService.hareketEkle(girisHareketi(s, k, kalan, depoId, "Satınalma teslim: "),
                    k.getBirimFiyat(), s.getParaBirimi());
            k.setTeslimAlinanMiktar(miktarVeyaSifir(k));
            if (k.getDepoId() == null && depoId != null) k.setDepoId(depoId);
            kalemRepository.save(k);
            hareketVar = true;
        }
        if (hareketVar) s.setStokIslendi(true);
    }

    /**
     * "Teslim Al" ile işlenen stok girişini tersine çevirir. Yalnızca fiilen
     * kabul edilen miktar düşülür (legacy kayıtlarda kabul miktarı yoksa sipariş
     * miktarı kullanılır). Stok yetersizse geri alma engellenir; kullanıcı alış
     * faturası/iade akışını kullanmalıdır.
     */
    private void teslimAlStokTersKayit(SatinalmaSiparis s) {
        List<SatinalmaSiparisKalem> kalemler = kalemRepository.findBySiparisId(s.getId());
        for (SatinalmaSiparisKalem k : kalemler) {
            BigDecimal alinan = k.getTeslimAlinanMiktar() != null ? k.getTeslimAlinanMiktar() : BigDecimal.ZERO;
            // Legacy: stok_islendi=true iken kabul miktarı hiç yazılmamış olabilir.
            BigDecimal iade = alinan.signum() > 0 ? alinan : miktarVeyaSifir(k);
            if (k.getStokId() == null || iade.signum() <= 0) {
                k.setTeslimAlinanMiktar(BigDecimal.ZERO);
                kalemRepository.save(k);
                continue;
            }
            Long depoId = k.getDepoId() != null ? k.getDepoId() : s.getDepoId();
            stokService.hareketEkle(StokHareketDTO.builder()
                    .stokId(k.getStokId())
                    .tur("CIKIS")
                    .miktar(iade)
                    .hareketTarihi(LocalDate.now())
                    .cariHesapId(s.getCariHesapId())
                    .depoId(depoId)
                    .aciklama("Satınalma teslim geri alındı: " + s.getSiparisNo())
                    .kaynakTip("SATINALMA_IPTAL")
                    .kaynakId(s.getId())
                    .build());
            k.setTeslimAlinanMiktar(BigDecimal.ZERO);
            kalemRepository.save(k);
        }
        s.setStokIslendi(false);
    }

    private String paraBirimiVeyaTry(String paraBirimi) {
        return paraBirimi == null || paraBirimi.isBlank()
                ? "TRY" : paraBirimi.trim().toUpperCase(Locale.ROOT);
    }

    /**
     * Satın alma siparişini alış faturasına dönüştürür.
     * Sipariş kalemleri fatura kalemlerine kopyalanır, fatura KESİLDİ olarak oluşturulur
     * (stok artar + tedarikçi bakiyesi güncellenir) ve sipariş FATURALANDI durumuna geçer.
     */
    public FaturaDTO faturayaCevir(Long id, Long kullaniciId, String displayName) {
        SatinalmaSiparis s = siparisRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Sipariş", id));
        tenantChecker.check(s.getSirketId(), "Sipariş");
        if (FATURALANDI.equals(s.getDurum())) {
            throw new BusinessException("Bu sipariş zaten faturaya dönüştürülmüş");
        }
        if (KISMI_TESLIM_ALINDI.equals(s.getDurum())) {
            throw new BusinessException(
                    "Kısmi teslim alınmış sipariş faturaya dönüştürülemez; önce kalan malları teslim alın.");
        }

        List<SatinalmaSiparisKalem> kalemler = kalemRepository.findBySiparisId(id);
        if (kalemler.isEmpty()) {
            throw new BusinessException("Faturaya dönüştürülecek sipariş kalemi yok");
        }

        List<FaturaKalemDTO> faturaKalemleri = kalemler.stream().map(k -> {
            BigDecimal adet = k.getMiktar() != null && k.getMiktar().compareTo(BigDecimal.ZERO) > 0
                    ? k.getMiktar() : BigDecimal.ONE;
            String aciklama = k.getAciklama() != null && !k.getAciklama().isBlank()
                    ? k.getAciklama() : stokAdi(k.getStokId());
            return FaturaKalemDTO.builder()
                    .aciklama(aciklama)
                    .adet(adet)
                    .birimFiyat(k.getBirimFiyat() != null ? k.getBirimFiyat() : BigDecimal.ZERO)
                    .kdvOrani(k.getKdvOrani())
                    .stokId(k.getStokId())
                    .build();
        }).collect(Collectors.toList());

        FaturaDTO faturaDTO = FaturaDTO.builder()
                .tur("ALIS")
                .durum("KESILDI")
                .tarih(LocalDate.now())
                .cariHesapId(s.getCariHesapId())
                .depoId(s.getDepoId())
                .satinalmaSiparisId(s.getId())
                .paraBirimi(s.getParaBirimi())
                .aciklama(s.getAciklama() != null ? s.getAciklama() : "Sipariş: " + s.getSiparisNo())
                .kalemler(faturaKalemleri)
                .build();

        // Teslim alınmışsa stok girişi orada işlendi; fatura tekrar giriş yapmasın.
        // Bu davranış istemciye açık bir bayrak değildir (ayrı sunucu içi metot).
        FaturaDTO olusturulan = Boolean.TRUE.equals(s.getStokIslendi())
                ? faturaService.faturaOlusturStokIslendi(faturaDTO, s.getSirketId(), kullaniciId, displayName)
                : faturaService.faturaOlustur(faturaDTO, s.getSirketId(), kullaniciId, displayName);

        s.setDurum(FATURALANDI);
        siparisRepository.save(s);

        return olusturulan;
    }

    private String stokAdi(Long stokId) {
        if (stokId == null) return "Ürün";
        return stokRepository.findById(stokId).map(Stok::getAd).orElse("Ürün");
    }

    public void sil(Long id) {
        SatinalmaSiparis s = siparisRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Sipariş", id));
        tenantChecker.check(s.getSirketId(), "Sipariş");
        if (FATURALANDI.equals(s.getDurum())) {
            throw new BusinessException("Faturası oluşturulmuş satınalma siparişi silinemez");
        }
        if (Boolean.TRUE.equals(s.getStokIslendi())) {
            throw new BusinessException(
                    "Stok girişi işlenmiş satınalma siparişi silinemez; önce teslim almayı geri alın.");
        }
        kalemRepository.deleteBySiparisId(id);
        siparisRepository.deleteById(id);
    }

    private SatinalmaSiparisDTO entityToDTO(SatinalmaSiparis s) {
        List<SatinalmaSiparisKalem> kalemler = kalemRepository.findBySiparisId(s.getId());
        Map<Long, Stok> stokMap = stokMapOlustur(kalemler.stream()
                .map(SatinalmaSiparisKalem::getStokId).collect(Collectors.toSet()));
        Map<Long, CariHesap> cariMap = cariMapOlustur(
                new java.util.HashSet<>(java.util.Collections.singletonList(s.getCariHesapId())));
        return entityToDTO(s, kalemler, stokMap, cariMap);
    }

    private Map<Long, Stok> stokMapOlustur(java.util.Collection<Long> stokIdler) {
        List<Long> gecerli = stokIdler.stream().filter(java.util.Objects::nonNull).distinct().collect(Collectors.toList());
        if (gecerli.isEmpty()) return java.util.Map.of();
        return stokRepository.findAllById(gecerli).stream()
                .collect(Collectors.toMap(Stok::getId, st -> st, (a, b) -> a));
    }

    private Map<Long, CariHesap> cariMapOlustur(java.util.Collection<Long> cariIdler) {
        List<Long> gecerli = cariIdler.stream().filter(java.util.Objects::nonNull).distinct().collect(Collectors.toList());
        if (gecerli.isEmpty()) return java.util.Map.of();
        return cariHesapRepository.findAllById(gecerli).stream()
                .collect(Collectors.toMap(CariHesap::getId, c -> c, (a, b) -> a));
    }

    private SatinalmaSiparisDTO entityToDTO(SatinalmaSiparis s, List<SatinalmaSiparisKalem> kalemler,
                                            Map<Long, Stok> stokMap, Map<Long, CariHesap> cariMap) {
        List<SatinalmaSiparisKalemDTO> kalemlerDto = kalemler.stream()
                .map(k -> {
                    Stok stok = k.getStokId() != null ? stokMap.get(k.getStokId()) : null;
                    return SatinalmaSiparisKalemDTO.builder()
                            .id(k.getId()).siparisId(k.getSiparisId()).stokId(k.getStokId())
                            .stokAdi(stok != null ? stok.getAd() : null)
                            .aciklama(k.getAciklama()).miktar(k.getMiktar())
                            .birim(k.getBirim()).birimFiyat(k.getBirimFiyat())
                            .kdvOrani(k.getKdvOrani()).tutar(k.getTutar())
                            .teslimAlinanMiktar(k.getTeslimAlinanMiktar())
                            .depoId(k.getDepoId())
                            .olusturmaTarihi(k.getOlusturmaTarihi()).build();
                })
                .collect(Collectors.toList());

        CariHesap cari = s.getCariHesapId() != null ? cariMap.get(s.getCariHesapId()) : null;
        return SatinalmaSiparisDTO.builder()
                .id(s.getId()).siparisNo(s.getSiparisNo()).tarih(s.getTarih())
                .cariHesapId(s.getCariHesapId())
                .cariHesapAdi(cari != null ? cari.getAd() : null)
                .talepId(s.getTalepId()).durum(s.getDurum())
                .araToplam(s.getAraToplam()).kdv(s.getKdv()).genelToplam(s.getGenelToplam())
                .aciklama(s.getAciklama()).sirketId(s.getSirketId())
                .stokIslendi(s.getStokIslendi())
                .depoId(s.getDepoId()).beklenenTeslimTarihi(s.getBeklenenTeslimTarihi()).paraBirimi(s.getParaBirimi())
                .olusturmaTarihi(s.getOlusturmaTarihi()).kalemler(kalemlerDto).build();
    }
}