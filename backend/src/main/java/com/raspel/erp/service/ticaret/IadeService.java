package com.raspel.erp.service.ticaret;

import com.raspel.erp.config.TenantChecker;
import com.raspel.erp.config.CacheYardimci;
import com.raspel.erp.dto.ticaret.IadeDTO;
import com.raspel.erp.dto.ticaret.IadeKalemDTO;
import com.raspel.erp.entity.envanter.Stok;
import com.raspel.erp.entity.envanter.StokHareket;
import com.raspel.erp.entity.ticaret.Iade;
import com.raspel.erp.entity.ticaret.IadeKalem;
import com.raspel.erp.entity.ticaret.Fatura;
import com.raspel.erp.entity.finans.Hareket;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.exception.ResourceNotFoundException;
import com.raspel.erp.repository.envanter.StokHareketRepository;
import com.raspel.erp.repository.envanter.StokRepository;
import com.raspel.erp.repository.ticaret.FaturaRepository;
import com.raspel.erp.repository.ticaret.IadeKalemRepository;
import com.raspel.erp.repository.ticaret.IadeRepository;
import com.raspel.erp.service.finans.CariHesapService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
@Transactional
@RequiredArgsConstructor
@Slf4j
public class IadeService {

    private final IadeRepository iadeRepository;
    private final IadeKalemRepository iadeKalemRepository;
    private final StokRepository stokRepository;
    private final StokHareketRepository stokHareketRepository;
    private final FaturaRepository faturaRepository;
    private final com.raspel.erp.repository.ticaret.FaturaKalemRepository faturaKalemRepository;
    private final CariHesapService cariHesapService;
    private final com.raspel.erp.service.sube.DepoStokService depoStokService;
    private final com.raspel.erp.service.envanter.MaliyetService maliyetService;
    private final com.raspel.erp.service.envanter.StokSeriService stokSeriService;
    private final TenantChecker tenantChecker;
    private final CacheYardimci cacheYardimci;
    private final com.raspel.erp.service.sistem.DonemService donemService;
    private final com.raspel.erp.repository.finans.KasaRepository kasaRepository;
    private final com.raspel.erp.repository.finans.KasaHareketRepository kasaHareketRepository;
    private final com.raspel.erp.repository.finans.BankaRepository bankaRepository;
    private final com.raspel.erp.repository.finans.BankaHareketiRepository bankaHareketiRepository;
    private final com.raspel.erp.service.muhasebe.OtomatikMuhasebeService otomatikMuhasebeService;
    private final com.raspel.erp.service.finans.TaksitService taksitService;
    private final com.raspel.erp.service.finans.HareketService hareketService;
    private final PosKampanyaMotoruService posKampanyaMotoruService;
    private final DegisimKrediService degisimKrediService;
    private final com.raspel.erp.service.finans.DovizKurYardimcisi dovizKurYardimcisi;

    private static final java.util.Set<String> IADE_NEDENLERI = java.util.Set.of(
            "YANLIS_URUN", "KUSURLU_URUN", "DEGISIM", "MEMNUN_KALMADI", "DIGER");

    @org.springframework.beans.factory.annotation.Value("${app.kdv.varsayilan-oran:20}")
    private BigDecimal varsayilanKdvOrani;

    @Transactional(readOnly = true)
    public Page<IadeDTO> tumunuGetir(Long sirketId, Pageable pageable) {
        return tumunuGetir(sirketId, null, pageable);
    }

    @Transactional(readOnly = true)
    public Page<IadeDTO> tumunuGetir(Long sirketId, Long subeId, Pageable pageable) {
        Page<Iade> sayfa = subeId == null
                ? iadeRepository.findBySirketIdOrderByTarihDesc(sirketId, pageable)
                : iadeRepository.findBySirketIdAndSubeIdOrderByTarihDesc(sirketId, subeId, pageable);
        Map<Long, List<IadeKalem>> kalemlerByIade = topluKalemler(sayfa.getContent());
        return sayfa.map(iade -> entityToDTO(iade,
                kalemlerByIade.getOrDefault(iade.getId(), List.of())));
    }

    /**
     * Sayfadaki iadelerin kalemlerini TEK sorguda alip iadeId'ye gore gruplar.
     *
     * <p>REDTEAM/perf: {@code entityToDTO} kalemleri iade basina cekiyordu
     * ({@code findByIadeId}); 50 satirlik sayfa 50 + 50 stok sorgusu demekti.
     * Liste ekrani en sik kullanilan ekranlardan biri oldugu icin sorgu sayisi
     * sabitlendi.
     */
    private Map<Long, List<IadeKalem>> topluKalemler(List<Iade> iadeler) {
        if (iadeler == null || iadeler.isEmpty()) {
            return Map.of();
        }
        List<Long> idler = iadeler.stream().map(Iade::getId).filter(Objects::nonNull).distinct().toList();
        if (idler.isEmpty()) {
            return Map.of();
        }
        return iadeKalemRepository.findByIadeIdIn(idler).stream()
                .filter(k -> k.getIadeId() != null)
                .collect(Collectors.groupingBy(IadeKalem::getIadeId));
    }

    @Transactional(readOnly = true)
    public IadeDTO getir(Long id) {
        Iade iade = iadeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Iade", id));
        tenantChecker.check(iade.getSirketId(), "Iade");
        return entityToDTO(iade);
    }

    public IadeDTO olustur(IadeDTO dto, Long sirketId) {
        donemService.kilitKontrol(sirketId,
                dto.getTarih() != null ? dto.getTarih() : LocalDate.now(), "iade oluşturma");
        // Değişim, satış iadesi yönündedir (stok geri girer, cari alacaklanır); yeni satış ayrıca yapılır.
        String tur = dto.getTur() != null ? dto.getTur().toUpperCase() : "SATIS";
        if (!"SATIS".equals(tur) && !"ALIS".equals(tur) && !"DEGISIM".equals(tur)) {
            throw new BusinessException("Geçersiz iade türü: " + dto.getTur());
        }
        dto.setTur(tur);
        String nedenKodu = normalizeNedenKodu(dto.getNedenKodu());
        String nedenAciklama = trimToNull(dto.getNedenAciklama());
        if ("DIGER".equals(nedenKodu) && nedenAciklama == null) {
            throw new BusinessException("Diğer iade nedeni için açıklama zorunludur");
        }
        if (nedenAciklama != null && nedenAciklama.length() > 500) {
            throw new BusinessException("İade nedeni açıklaması en fazla 500 karakter olabilir");
        }
        iadeSiniriDogrula(dto, null);
        BigDecimal toplamTutar = BigDecimal.ZERO;
        if (dto.getKalemler() != null && !dto.getKalemler().isEmpty()) {
            for (IadeKalemDTO k : dto.getKalemler()) {
                BigDecimal kdvOrani = k.getKdvOrani() != null ? k.getKdvOrani() : varsayilanKdvOrani;
                // Birim fiyat KDV DAHİL kabul edilir (fatura ile aynı kanonik model).
                BigDecimal kalemTutar = com.raspel.erp.util.FaturaTutar
                        .satir(k.getBirimFiyat(), k.getMiktar(), BigDecimal.ZERO, kdvOrani).brut();
                toplamTutar = toplamTutar.add(kalemTutar);
            }
        } else if (dto.getTutar() != null) {
            toplamTutar = dto.getTutar();
        }

        Iade iade = Iade.builder()
                .subeId(iadeSubeIdCoz(dto))
                .faturaId(dto.getFaturaId())
                .cariHesapId(dto.getCariHesapId())
                .kasaId(dto.getKasaId())
                .bankaId(dto.getBankaId())
                .tur(dto.getTur() != null ? dto.getTur() : "SATIS")
                .tarih(dto.getTarih())
                .tutar(toplamTutar)
                .aciklama(dto.getAciklama())
                .durum(dto.getDurum() != null ? dto.getDurum() : "TASLAK")
                .nedenKodu(nedenKodu)
                .nedenAciklama(trimToNull(dto.getNedenAciklama()))
                .sirketId(sirketId)
                .build();
        iade = iadeRepository.save(iade);
        if (iade.getId() != null && iade.getIadeFisNo() == null) {
            iade.setIadeFisNo(String.format("IAD-%06d", iade.getId()));
            iade = iadeRepository.save(iade);
        }

        if (dto.getKalemler() != null) {
            for (IadeKalemDTO k : dto.getKalemler()) {
                stokTenantDogrula(k.getStokId(), sirketId);
                BigDecimal kdvOrani = k.getKdvOrani() != null ? k.getKdvOrani() : varsayilanKdvOrani;
                BigDecimal kalemTutar = com.raspel.erp.util.FaturaTutar
                        .satir(k.getBirimFiyat(), k.getMiktar(), BigDecimal.ZERO, kdvOrani).brut();
                String hasarAciklama = trimToNull(k.getHasarAciklama());
                String stokDurumu = normalizeStokDurumu(k.getStokDurumu());
                if ("HASARLI".equals(stokDurumu) && hasarAciklama == null) {
                    throw new BusinessException("Hasarlı iade kalemi için hasar açıklaması zorunludur");
                }
                if (hasarAciklama != null && hasarAciklama.length() > 200) {
                    throw new BusinessException("Hasar açıklaması en fazla 200 karakter olabilir");
                }
                iadeKalemRepository.save(IadeKalem.builder()
                        .iadeId(iade.getId()).stokId(k.getStokId())
                        .aciklama(k.getAciklama()).miktar(k.getMiktar())
                        .birim(k.getBirim()).birimFiyat(k.getBirimFiyat())
                        .kdvOrani(kdvOrani).tutar(kalemTutar)
                        .stokDurumu(stokDurumu)
                        .hasarAciklama(hasarAciklama)
                        .build());
            }
        }

        if ("TAMAMLANDI".equals(iade.getDurum())) {
            yoneticiOnayUygula(iade, sirketId, dto.getYoneticiOnayToken());
            iade = iadeRepository.save(iade);
            stokHareketleriIsle(iade);
            otomatikMuhasebeService.iadeIsle(iade);
            if (degisimKrediService != null) degisimKrediService.olustur(iade);
        }

        return entityToDTO(iade);
    }

    private String normalizeNedenKodu(String nedenKodu) {
        if (nedenKodu == null || nedenKodu.isBlank()) return null;
        String n = nedenKodu.trim().toUpperCase(Locale.ROOT);
        if (!IADE_NEDENLERI.contains(n)) {
            throw new BusinessException("Geçersiz iade nedeni kodu: " + nedenKodu);
        }
        return n;
    }

    private String normalizeStokDurumu(String stokDurumu) {
        if (stokDurumu == null || stokDurumu.isBlank()) return "SATILABILIR";
        String s = stokDurumu.trim().toUpperCase(Locale.ROOT);
        if (!"SATILABILIR".equals(s) && !"HASARLI".equals(s)) {
            throw new BusinessException("Geçersiz stok durumu: " + stokDurumu);
        }
        return s;
    }

    private String trimToNull(String metin) {
        if (metin == null) return null;
        String t = metin.trim();
        return t.isEmpty() ? null : t;
    }

    private boolean yoneticiOnayGerekli(Long sirketId, BigDecimal tutar) {
        if (sirketId == null || tutar == null || tutar.signum() <= 0 || posKampanyaMotoruService == null) return false;
        BigDecimal esik = posKampanyaMotoruService.iadeOnayEsigiTutar(sirketId);
        return esik != null && esik.signum() > 0 && tutar.compareTo(esik) >= 0;
    }

    private void yoneticiOnayUygula(Iade iade, Long sirketId, String token) {
        BigDecimal tutar = iade.getTutar() != null ? iade.getTutar() : BigDecimal.ZERO;
        if (!yoneticiOnayGerekli(sirketId, tutar)) return;
        Long onaylayan = posKampanyaMotoruService.yoneticiOnaylayanId(sirketId, token);
        if (onaylayan == null || onaylayan <= 0) {
            throw new BusinessException("Bu tutardaki iade için yönetici onayı gerekir ("
                    + tutar + " TL). Yönetici kullanıcı adı ve şifresiyle onay alın.");
        }
        iade.setYoneticiOnaylayanId(onaylayan);
        iade.setYoneticiOnayTarihi(java.time.LocalDateTime.now());
    }

    /**
     * İade, bağlı faturayı aşamaz: kalem bazında iade miktarı fatura kalem miktarını,
     * toplam iade tutarı da (önceki iadeler dahil) fatura genel toplamını geçemez.
     * Faturasız iadeler için yalnızca pozitiflik kontrolü yapılır.
     *
     * <p>REDTEAM/Y7: İade yalnızca <b>KESILDI</b> durumundaki faturaya bağlanabilir
     * (iptal edilmiş/teklif/taslak faturaya iade, ters yönlü finansal etki üretir).
     * Ayrıca iade türü fatura türüyle zorunlu olarak eşleşir.
     *
     * @param haricIadeId güncelleme sırasında kaydın kendisinin önceki iade
     *                    toplamına iki kez sayılmaması için hariç tutulacak id
     *                    (oluşturmada {@code null})
     */
    private void iadeSiniriDogrula(IadeDTO dto, Long haricIadeId) {
        if (dto.getFaturaId() == null) return;
        Fatura fatura = faturaRepository.findById(dto.getFaturaId()).orElse(null);
        if (fatura == null) {
            throw new ResourceNotFoundException("Fatura", dto.getFaturaId());
        }
        tenantChecker.check(fatura.getSirketId(), "Fatura");

        // Y7-a: yalnızca kesilmiş fatura iade alabilir. İptal edilmiş fatura için
        // stok/cari/kasa etkileri zaten ters kayıtla geri alınmıştır; ikinci kez
        // iade işlemek bakiyeyi iki kez bozar.
        if (fatura.getDurum() != Fatura.FaturaDurum.KESILDI) {
            throw new BusinessException("Yalnızca kesilmiş faturaya iade oluşturulabilir. Fatura #"
                    + fatura.getFaturaNumarasi() + " durumu: " + fatura.getDurum());
        }

        // Y7-b: iade türü fatura türüyle eşleşmeli.
        iadeTuruDogrula(dto.getTur(), fatura);

        // Bu faturaya bağlı, iptal edilmemiş önceki iadeler (miktar ve tutar sınırı için).
        List<Iade> oncekiIadeListesi = iadeRepository
                .findByFaturaIdInAndSirketId(List.of(fatura.getId()), fatura.getSirketId())
                .stream()
                .filter(i -> !"IPTAL".equals(i.getDurum()))
                .filter(i -> haricIadeId == null || !haricIadeId.equals(i.getId()))
                .collect(Collectors.toList());

        // Kalem bazlı üst sınır: (önceki iadeler + bu iade) ilgili fatura kalem miktarını aşamaz.
        if (dto.getKalemler() != null && !dto.getKalemler().isEmpty()) {
            Map<Long, BigDecimal> faturaMiktarlari = new java.util.HashMap<>();
            for (com.raspel.erp.entity.ticaret.FaturaKalem fk : faturaKalemRepository.findByFaturaId(fatura.getId())) {
                if (fk.getStokId() == null) continue;
                faturaMiktarlari.merge(fk.getStokId(), fk.getAdet() != null ? fk.getAdet() : BigDecimal.ZERO, BigDecimal::add);
            }
            Map<Long, BigDecimal> oncekiIadeMiktarlari = new java.util.HashMap<>();
            for (Iade onceki : oncekiIadeListesi) {
                for (IadeKalem ik : iadeKalemRepository.findByIadeId(onceki.getId())) {
                    if (ik.getStokId() == null) continue;
                    oncekiIadeMiktarlari.merge(ik.getStokId(), ik.getMiktar() != null ? ik.getMiktar() : BigDecimal.ZERO, BigDecimal::add);
                }
            }
            Map<Long, BigDecimal> iadeMiktarlari = new java.util.HashMap<>();
            for (IadeKalemDTO k : dto.getKalemler()) {
                if (k.getStokId() == null) continue;
                iadeMiktarlari.merge(k.getStokId(), k.getMiktar() != null ? k.getMiktar() : BigDecimal.ZERO, BigDecimal::add);
            }
            for (Map.Entry<Long, BigDecimal> e : iadeMiktarlari.entrySet()) {
                BigDecimal satisMiktari = faturaMiktarlari.getOrDefault(e.getKey(), BigDecimal.ZERO);
                BigDecimal toplamIade = oncekiIadeMiktarlari.getOrDefault(e.getKey(), BigDecimal.ZERO).add(e.getValue());
                if (toplamIade.compareTo(satisMiktari) > 0) {
                    throw new BusinessException("Toplam iade miktarı faturadaki satış miktarını aşamaz (stok: "
                            + e.getKey() + ", satış: " + satisMiktari + ", toplam iade: " + toplamIade + ")");
                }
            }
        }

        // Tutar bazlı üst sınır: önceki iadeler + bu iade <= fatura toplamı.
        BigDecimal yeniTutar = dto.getTutar() != null ? dto.getTutar() : BigDecimal.ZERO;
        if (dto.getKalemler() != null && !dto.getKalemler().isEmpty()) {
            yeniTutar = BigDecimal.ZERO;
            for (IadeKalemDTO k : dto.getKalemler()) {
                BigDecimal kdvOrani = k.getKdvOrani() != null ? k.getKdvOrani() : varsayilanKdvOrani;
                // İade tutarı, fatura ile aynı KDV DAHİL modelle hesaplanır.
                yeniTutar = yeniTutar.add(com.raspel.erp.util.FaturaTutar
                        .satir(k.getBirimFiyat(), k.getMiktar(), BigDecimal.ZERO, kdvOrani).brut());
            }
        }
        BigDecimal oncekiIadeler = oncekiIadeListesi.stream()
                .map(i -> i.getTutar() != null ? i.getTutar() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal faturaToplam = fatura.getGenelToplam() != null ? fatura.getGenelToplam() : BigDecimal.ZERO;
        if (oncekiIadeler.add(yeniTutar).compareTo(faturaToplam) > 0) {
            throw new BusinessException("Toplam iade tutarı fatura tutarını aşamaz (fatura: "
                    + faturaToplam + ", önceki iadeler: " + oncekiIadeler + ", bu iade: " + yeniTutar + ")");
        }
    }

    /**
     * İade türü ile fatura türü eşleşmesi.
     *
     * <ul>
     *   <li>SATIS faturası  -> SATIS veya DEGISIM iadesi (değişim, satış iadesi
     *       yönündedir: stok geri girer, yeni satış ayrıca yapılır)</li>
     *   <li>ALIS faturası   -> yalnızca ALIS iadesi. ALIS faturasına SATIS/DEGISIM
     *       iadesi işlenirse stok ve cari ters yönde etkilenir.</li>
     * </ul>
     *
     * <p>Fatura türü belirtilmemiş legacy kayıtlarda kısıt uygulanmaz.
     */
    private void iadeTuruDogrula(String iadeTuru, Fatura fatura) {
        if (fatura == null || fatura.getTur() == null) return;
        String tur = iadeTuru != null ? iadeTuru.trim().toUpperCase(Locale.ROOT) : "SATIS";
        if (fatura.getTur() == Fatura.FaturaTur.ALIS) {
            if (!"ALIS".equals(tur)) {
                throw new BusinessException("Alış faturasına yalnızca ALIS iadesi yapılabilir (istenen: "
                        + tur + "). Değişim yalnızca satış faturasında geçerlidir.");
            }
        } else if (fatura.getTur() == Fatura.FaturaTur.SATIS) {
            if (!"SATIS".equals(tur) && !"DEGISIM".equals(tur)) {
                throw new BusinessException("Satış faturasına yalnızca SATIS veya DEGISIM iadesi yapılabilir (istenen: "
                        + tur + ")");
            }
        }
    }

    public IadeDTO guncelle(Long id, IadeDTO dto) {
        Iade iade = iadeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Iade", id));
        tenantChecker.check(iade.getSirketId(), "Iade");
        donemService.kilitKontrol(iade.getSirketId(), iade.getTarih(), "iade düzenleme");
        if (dto.getTarih() != null) {
            donemService.kilitKontrol(iade.getSirketId(), dto.getTarih(), "iade düzenleme");
        }
        String eskiDurum = iade.getDurum();

        if ("TAMAMLANDI".equals(eskiDurum)) {
            tamamlanmisIadeFinansalAlanKontrol(iade, dto);
        }

        // Y7-c: güncelleme de fatura sınırı/tür eşleşmesi kurallarına tabidir.
        // Etkin (kayıt + istek birleşimi) değerler üzerinden doğrulanır; kaydın
        // kendisi "önceki iade" toplamına iki kez sayılmaz.
        String etkinTur = dto.getTur() != null ? dto.getTur().trim().toUpperCase(Locale.ROOT) : iade.getTur();
        Long etkinFaturaId = dto.getFaturaId() != null ? dto.getFaturaId() : iade.getFaturaId();
        if (etkinTur != null && !List.of("SATIS", "ALIS", "DEGISIM").contains(etkinTur)) {
            throw new BusinessException("Geçersiz iade türü: " + dto.getTur());
        }
        boolean finansalDegisiklik = dto.getFaturaId() != null || dto.getTur() != null
                || dto.getTutar() != null
                || (dto.getKalemler() != null && !dto.getKalemler().isEmpty());
        // Tamamlanmış iadede finansal alanlar zaten donduruldu; yeniden doğrulama
        // yapılmaz (fatura sonradan iptal edilmiş olsa bile açıklama düzenlenebilir).
        if (finansalDegisiklik && !"TAMAMLANDI".equals(eskiDurum)) {
            iadeSiniriDogrula(IadeDTO.builder()
                    .id(iade.getId())
                    .faturaId(etkinFaturaId)
                    .tur(etkinTur)
                    .tarih(dto.getTarih() != null ? dto.getTarih() : iade.getTarih())
                    .tutar(dto.getTutar() != null ? dto.getTutar() : iade.getTutar())
                    .kalemler(dto.getKalemler())
                    .build(), iade.getId());
        }

        if (dto.getTur() != null) iade.setTur(etkinTur);
        if (dto.getFaturaId() != null && !dto.getFaturaId().equals(iade.getFaturaId())) {
            Long yeniSube = iadeSubeIdCoz(IadeDTO.builder().faturaId(dto.getFaturaId())
                    .subeId(iade.getSubeId()).build());
            if (iade.getSubeId() != null && yeniSube != null && !iade.getSubeId().equals(yeniSube)) {
                throw new org.springframework.security.access.AccessDeniedException("Iade subesi degistirilemez");
            }
            if (iade.getSubeId() == null && yeniSube != null) iade.setSubeId(yeniSube);
            iade.setFaturaId(dto.getFaturaId());
        }
        if (dto.getTarih() != null) iade.setTarih(dto.getTarih());
        if (dto.getAciklama() != null) iade.setAciklama(dto.getAciklama());
        if (dto.getDurum() != null) iade.setDurum(dto.getDurum());
        if (dto.getNedenKodu() != null) {
            String nedenKodu = normalizeNedenKodu(dto.getNedenKodu());
            String nedenAciklama = dto.getNedenAciklama() != null
                    ? trimToNull(dto.getNedenAciklama()) : iade.getNedenAciklama();
            if ("DIGER".equals(nedenKodu) && nedenAciklama == null) {
                throw new BusinessException("Diğer iade nedeni için açıklama zorunludur");
            }
            iade.setNedenKodu(nedenKodu);
            iade.setNedenAciklama(nedenAciklama);
        }
        if (dto.getNedenKodu() == null && dto.getNedenAciklama() != null) {
            String nedenAciklama = trimToNull(dto.getNedenAciklama());
            if ("DIGER".equals(iade.getNedenKodu()) && nedenAciklama == null) {
                throw new BusinessException("Diğer iade nedeni için açıklama zorunludur");
            }
            if (nedenAciklama != null && nedenAciklama.length() > 500) {
                throw new BusinessException("İade nedeni açıklaması en fazla 500 karakter olabilir");
            }
            iade.setNedenAciklama(nedenAciklama);
        }
        if (iade.getId() != null && iade.getIadeFisNo() == null) {
            iade.setIadeFisNo(String.format("IAD-%06d", iade.getId()));
        }

        BigDecimal toplamTutar = BigDecimal.ZERO;
        if (dto.getKalemler() != null && !dto.getKalemler().isEmpty()) {
            iadeKalemRepository.deleteByIadeId(iade.getId());
            for (IadeKalemDTO k : dto.getKalemler()) {
                stokTenantDogrula(k.getStokId(), iade.getSirketId());
                BigDecimal kdvOrani = k.getKdvOrani() != null ? k.getKdvOrani() : varsayilanKdvOrani;
                // Birim fiyat KDV DAHİL kabul edilir (fatura ile aynı kanonik model).
                BigDecimal kalemTutar = com.raspel.erp.util.FaturaTutar
                        .satir(k.getBirimFiyat(), k.getMiktar(), BigDecimal.ZERO, kdvOrani).brut();
                toplamTutar = toplamTutar.add(kalemTutar);
                String hasarAciklama = trimToNull(k.getHasarAciklama());
                String stokDurumu = normalizeStokDurumu(k.getStokDurumu());
                if ("HASARLI".equals(stokDurumu) && hasarAciklama == null) {
                    throw new BusinessException("Hasarlı iade kalemi için hasar açıklaması zorunludur");
                }
                if (hasarAciklama != null && hasarAciklama.length() > 200) {
                    throw new BusinessException("Hasar açıklaması en fazla 200 karakter olabilir");
                }
                iadeKalemRepository.save(IadeKalem.builder()
                        .iadeId(iade.getId()).stokId(k.getStokId())
                        .aciklama(k.getAciklama()).miktar(k.getMiktar())
                        .birim(k.getBirim()).birimFiyat(k.getBirimFiyat())
                        .kdvOrani(kdvOrani).tutar(kalemTutar)
                        .stokDurumu(stokDurumu)
                        .hasarAciklama(hasarAciklama)
                        .build());
            }
            iade.setTutar(toplamTutar);
        } else if (dto.getTutar() != null) {
            iade.setTutar(dto.getTutar());
        }

        boolean yeniTamamlandi = "TAMAMLANDI".equals(iade.getDurum()) && !"TAMAMLANDI".equals(eskiDurum);
        boolean iptalEdildi = "IPTAL".equals(iade.getDurum()) && "TAMAMLANDI".equals(eskiDurum);
        if (yeniTamamlandi) {
            yoneticiOnayUygula(iade, iade.getSirketId(), dto.getYoneticiOnayToken());
            stokHareketleriIsle(iade);
            otomatikMuhasebeService.iadeIsle(iade);
            if (degisimKrediService != null) degisimKrediService.olustur(iade);
            cacheYardimci.commitSonrasiTemizle("stoklar", "dashboard");
        } else if (iptalEdildi) {
            if (degisimKrediService != null) degisimKrediService.iptalEt(iade);
            stokHareketleriniTersineCevir(iade);
            otomatikMuhasebeService.kaynakFisIptal(iade.getSirketId(),
                    com.raspel.erp.service.muhasebe.OtomatikMuhasebeService.KAYNAK_IADE, iade.getId());
            cacheYardimci.commitSonrasiTemizle("stoklar", "dashboard");
        }

        return entityToDTO(iadeRepository.save(iade));
    }

    /**
     * Tamamlanmış iadede tüm finansal alanlar dondurulur.
     *
     * <p>REDTEAM/Y7: Daha önce yalnızca {@code kalemler}/{@code tutar}/{@code durum}
     * korunuyordu; {@code faturaId} ve {@code tarih} serbestçe değiştirilebiliyordu.
     * Fatura bağı değişince cari/kasa/stok etkisi yeni faturaya kaymış gibi
     * görünüyor, tarih değişince iade başka bir döneme taşınıyordu (kilitli dönem
     * atlatma vektörü). Düzeltme tek yolludur: önce iade iptal edilir, sonra
     * yeni iade oluşturulur.
     */
    private void tamamlanmisIadeFinansalAlanKontrol(Iade iade, IadeDTO dto) {
        if (dto.getKalemler() != null && !dto.getKalemler().isEmpty()) {
            throw new BusinessException("Tamamlanmış iadenin kalemleri değiştirilemez. Önce iadeyi iptal edin.");
        }
        if (dto.getTutar() != null && (iade.getTutar() == null || dto.getTutar().compareTo(iade.getTutar()) != 0)) {
            throw new BusinessException("Tamamlanmış iadenin tutarı değiştirilemez. Önce iadeyi iptal edin.");
        }
        if (dto.getFaturaId() != null && !Objects.equals(dto.getFaturaId(), iade.getFaturaId())) {
            throw new BusinessException("Tamamlanmış iadenin fatura bağlantısı değiştirilemez. "
                    + "Önce iadeyi iptal edin.");
        }
        if (dto.getTarih() != null && !Objects.equals(dto.getTarih(), iade.getTarih())) {
            throw new BusinessException("Tamamlanmış iadenin tarihi değiştirilemez. Önce iadeyi iptal edin.");
        }
        if (dto.getTur() != null && (iade.getTur() == null
                || !dto.getTur().trim().equalsIgnoreCase(iade.getTur()))) {
            throw new BusinessException("Tamamlanmış iadenin türü değiştirilemez. Önce iadeyi iptal edin.");
        }
        if (dto.getCariHesapId() != null && !Objects.equals(dto.getCariHesapId(), iade.getCariHesapId())) {
            throw new BusinessException("Tamamlanmış iadenin cari hesabı değiştirilemez. "
                    + "Önce iadeyi iptal edin.");
        }
        if (dto.getKasaId() != null && !Objects.equals(dto.getKasaId(), iade.getKasaId())) {
            throw new BusinessException("Tamamlanmış iadenin iade kasası değiştirilemez. "
                    + "Önce iadeyi iptal edin.");
        }
        if (dto.getBankaId() != null && !Objects.equals(dto.getBankaId(), iade.getBankaId())) {
            throw new BusinessException("Tamamlanmış iadenin iade bankası değiştirilemez. "
                    + "Önce iadeyi iptal edin.");
        }
        if ("TASLAK".equals(dto.getDurum())) {
            throw new BusinessException("Tamamlanmış iade TASLAK'a alınamaz. Yalnızca IPTAL edilebilir.");
        }
    }

    public void sil(Long id) {
        Iade iade = iadeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Iade", id));
        tenantChecker.check(iade.getSirketId(), "Iade");
        if ("TAMAMLANDI".equals(iade.getDurum())) {
            throw new BusinessException("Tamamlanmış iade doğrudan silinemez, önce iptal edilmelidir");
        }
        iadeKalemRepository.deleteByIadeId(id);
        iadeRepository.deleteById(id);
    }

    public IadeDTO durumGuncelle(Long id, String yeniDurum) {
        return durumGuncelle(id, yeniDurum, null);
    }

    public IadeDTO durumGuncelle(Long id, String yeniDurum, String yoneticiOnayToken) {
        Iade iade = iadeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Iade", id));
        tenantChecker.check(iade.getSirketId(), "Iade");
        donemService.kilitKontrol(iade.getSirketId(), iade.getTarih(), "iade durum güncelleme");
        if (yeniDurum == null || !List.of("TASLAK", "TAMAMLANDI", "IPTAL").contains(yeniDurum)) {
            throw new BusinessException("Geçersiz durum: " + yeniDurum);
        }

        // REDTEAM C6: Durum geçiş kuralları.
        // `guncelle()` zaten "TAMAMLANDI -> TASLAK" geçişini engelliyordu; bu metot
        // ENGELLEMIYORDU. Zincir: TAMAMLANDI -> TASLAK -> TAMAMLANDI stok/cari/kasa
        // etkilerini İKİ KEZ uyguluyordu (5 adet iade = 10 adet stok; kanıt:
        // stok_hareket id 213331 ve 213332).
        //
        // Kural tablosu:
        //   TASLAK     -> TAMAMLANDI | IPTAL
        //   TAMAMLANDI -> IPTAL                (geri alma tek yollu)
        //   IPTAL      -> (terminal)           yeniden canlandırılamaz
        //   aynı durum -> reddedilir           (etkisiz tekrarlar sessiz geçmesin)
        String eskiDurum = iade.getDurum();
        if (yeniDurum.equals(eskiDurum)) {
            throw new BusinessException("İade zaten " + eskiDurum + " durumunda. Durum değişmedi.");
        }
        if ("TAMAMLANDI".equals(eskiDurum)) {
            // Tamamlanmış bir iade yalnızca iptal edilebilir.
            if (!"IPTAL".equals(yeniDurum)) {
                throw new BusinessException("Tamamlanmış iade yalnızca iptal edilebilir. "
                        + "Mevcut durum: TAMAMLANDI, istenen: " + yeniDurum);
            }
        } else if ("IPTAL".equals(eskiDurum)) {
            // İptal edilmiş iade stok/fatura etkileri geri alınmıştır; tekrar
            // tamamlanırsa etkiler ikinci kez uygulanır. Yeni bir iade kaydı açılmalıdır.
            throw new BusinessException("İptal edilmiş iade yeniden tamamlanamaz. "
                    + "Yeni bir iade kaydı oluşturun. Mevcut durum: IPTAL, istenen: " + yeniDurum);
        } else if (!"TAMAMLANDI".equals(yeniDurum) && !"IPTAL".equals(yeniDurum)) {
            throw new BusinessException("Taslak iade yalnızca TAMAMLANDI veya IPTAL yapılabilir. "
                    + "İstenen: " + yeniDurum);
        }

        if ("TAMAMLANDI".equals(yeniDurum) && !"TAMAMLANDI".equals(eskiDurum)) {
            // Yönetici onay eşiği aşılmışsa tamamlama öncesi onay zorunludur.
            yoneticiOnayUygula(iade, iade.getSirketId(), yoneticiOnayToken);
            // Tamamlama etkileri yalnızca TAMAMLANDI -> IPTAL ile geri alınabilir.
            stokHareketleriIsle(iade);
            iade.setDurum(yeniDurum);
            otomatikMuhasebeService.iadeIsle(iade);
            if (degisimKrediService != null) degisimKrediService.olustur(iade);
            cacheYardimci.commitSonrasiTemizle("stoklar", "dashboard");
        } else if ("IPTAL".equals(yeniDurum) && "TAMAMLANDI".equals(eskiDurum)) {
            if (degisimKrediService != null) degisimKrediService.iptalEt(iade);
            stokHareketleriniTersineCevir(iade);
            otomatikMuhasebeService.kaynakFisIptal(iade.getSirketId(),
                    com.raspel.erp.service.muhasebe.OtomatikMuhasebeService.KAYNAK_IADE, iade.getId());
            cacheYardimci.commitSonrasiTemizle("stoklar", "dashboard");
        }
        iade.setDurum(yeniDurum);
        return entityToDTO(iadeRepository.save(iade));
    }

    private void stokHareketleriIsle(Iade iade) {
        boolean alisIadesi = "ALIS".equals(iade.getTur());
        List<IadeKalem> kalemler = iadeKalemRepository.findByIadeId(iade.getId());
        Long depoId = depoIdBul(iade);
        for (IadeKalem k : kalemler) {
            if (k.getStokId() == null) continue;
            Stok stok = stokRepository.findByIdForUpdate(k.getStokId())
                    .orElseThrow(() -> new ResourceNotFoundException("Stok", k.getStokId()));
            // Güvenlik: iadenin şirketi dışındaki stoklara dokunulamaz.
            tenantChecker.check(stok.getSirketId(), "Stok");
            if (iade.getSirketId() != null && stok.getSirketId() != null && !iade.getSirketId().equals(stok.getSirketId())) {
                throw new ResourceNotFoundException("Stok bu sirkete ait degil");
            }
            if (!alisIadesi && "HASARLI".equalsIgnoreCase(k.getStokDurumu())) {
                // Hasarlı iade satılabilir stoğa ve depo kırılımına eklenmez;
                // yalnızca ayrı hasar miktarında izlenir.
                BigDecimal hasar = (stok.getHasarMiktar() != null ? stok.getHasarMiktar() : BigDecimal.ZERO)
                        .add(k.getMiktar());
                stok.setHasarMiktar(hasar);
                stokRepository.save(stok);
                continue;
            }
            if (alisIadesi) {
                if (stok.getMiktar().compareTo(k.getMiktar()) < 0)
                    throw new BusinessException("Yetersiz stok! Ürün: " + stok.getAd() + ", Mevcut: " + stok.getMiktar());
                stok.setMiktar(stok.getMiktar().subtract(k.getMiktar()));
                maliyetService.cikisIsle(stok, k.getMiktar(), stok.getMiktar(), iade.getSirketId(), "IADE", iade.getId());
            } else {
                BigDecimal eskiMiktar = stok.getMiktar() != null ? stok.getMiktar() : BigDecimal.ZERO;
                stok.setMiktar(stok.getMiktar().add(k.getMiktar()));
                maliyetService.girisIsle(stok, eskiMiktar, k.getMiktar(), null, iade.getSirketId(), "IADE", iade.getId());
            }
            stokRepository.save(stok);
            stokHareketRepository.save(StokHareket.builder()
                    .stok(stok).tur(alisIadesi ? "CIKIS" : "GIRIS")
                    .miktar(k.getMiktar())
                    .hareketTarihi(iade.getTarih() != null ? iade.getTarih() : LocalDate.now())
                    .aciklama("İade #" + iade.getId())
                    .depoId(depoId)
                    .kaynakTip("IADE").kaynakId(iade.getId())
                    .build());
            depoStokService.guncelle(depoId, stok.getId(),
                    alisIadesi ? k.getMiktar().negate() : k.getMiktar());
        }
        // Satis/degisim iadesinde seri/lot miktarlari da geri yuklenir
        // (hasarlı kalemler satılabilir stoğa dönmediği için hariç tutulur).
        if (!alisIadesi) {
            List<IadeKalem> saglamKalemler = kalemler.stream()
                    .filter(k -> !"HASARLI".equalsIgnoreCase(k.getStokDurumu()))
                    .collect(Collectors.toList());
            if (!saglamKalemler.isEmpty()) seriIadeleriGeriYukle(iade, saglamKalemler);
        }
        cariBakiyeUygula(iade, false);
        iadeOdemeYap(iade);
    }

    /**
     * Tamamlanan iadede müşteriye/tedarikçiye para iadesi (kasa veya banka çıkışı).
     * Yalnızca kasaId/bankaId seçilmişse ve tutar > 0 ise uygulanır.
     */
    private void iadeOdemeYap(Iade iade) {
        BigDecimal tutar = iade.getTutar() != null ? iade.getTutar() : BigDecimal.ZERO;
        if (tutar.signum() <= 0) return;
        // QA-05: Faturaya bagli iadelerde nakit/banka cikisi, faturanin fiilen
        // tahsil edilmis (odenen) tutariyla sinirlanir. Odenmemis/eksik odenmis
        // faturada iade yalnizca cari alacak olarak yazilir; kasadan karsiliksiz
        // nakit cikisi yapilmaz.
        boolean alisIadesi = "ALIS".equals(iade.getTur());
        BigDecimal odemeTutar = tutar;
        if (!alisIadesi && iade.getFaturaId() != null) {
            Fatura fatura = faturaRepository.findById(iade.getFaturaId()).orElse(null);
            if (fatura != null) {
                BigDecimal odenen = fatura.getOdenenTutar() != null ? fatura.getOdenenTutar() : BigDecimal.ZERO;
                BigDecimal oncekiIade = BigDecimal.ZERO;
                if (fatura.getId() != null && iade.getSirketId() != null) {
                    List<Iade> ayniFaturaIadeleri = iadeRepository
                            .findByFaturaIdInAndSirketId(List.of(fatura.getId()), iade.getSirketId());
                    if (ayniFaturaIadeleri != null) {
                        oncekiIade = ayniFaturaIadeleri.stream()
                                .filter(x -> x.getId() != null && !x.getId().equals(iade.getId()))
                                .filter(x -> "TAMAMLANDI".equalsIgnoreCase(x.getDurum()))
                                .map(x -> x.getTutar() != null ? x.getTutar() : BigDecimal.ZERO)
                                .reduce(BigDecimal.ZERO, BigDecimal::add);
                    }
                }
                BigDecimal kullanilabilir = odenen.subtract(oncekiIade);
                if (kullanilabilir.signum() < 0) kullanilabilir = BigDecimal.ZERO;
                if (odemeTutar.compareTo(kullanilabilir) > 0) {
                    log.info("Iade #{} nakit iadesi odenen tutarla sinirlandi: istenen={}, odenen={}, oncekiIade={}, uygulanan={}",
                            iade.getId(), tutar, odenen, oncekiIade, kullanilabilir);
                    odemeTutar = kullanilabilir;
                }
            }
        }
        if (odemeTutar.signum() <= 0) return;
        java.time.LocalDate tarih = iade.getTarih() != null ? iade.getTarih() : LocalDate.now();
        // Satis iadesi = musteriye para cikisi (GIDER); alis iadesi = tedarikciden
        // para girisi (GELIR). Yon tek bir varsayimla yazilirsa alis iadesi kasayi
        // ikinci kez azaltiyordu.
        try {
            if (iade.getKasaId() != null) {
                var kasa = kasaRepository.findByIdForUpdate(iade.getKasaId())
                        .orElseThrow(() -> new ResourceNotFoundException("Kasa", iade.getKasaId()));
                tenantChecker.check(kasa.getSirketId(), "Kasa");
                dovizKurYardimcisi.tryHesapZorunlu(kasa, "iade ödemesi");
                BigDecimal mevcut = kasa.getBakiye() != null ? kasa.getBakiye() : BigDecimal.ZERO;
                kasa.setBakiye(alisIadesi ? mevcut.add(odemeTutar) : mevcut.subtract(odemeTutar));
                kasaRepository.save(kasa);
                kasaHareketRepository.save(com.raspel.erp.entity.finans.KasaHareket.builder()
                        .kasa(kasa).tur(alisIadesi ? "GELIR" : "GIDER").tutar(odemeTutar)
                        .hareketTarihi(tarih)
                        .aciklama("İade ödemesi #" + iade.getId())
                        .kaynakTip("IADE").kaynakId(iade.getId())
                        .build());
            } else if (iade.getBankaId() != null) {
                var banka = bankaRepository.findByIdForUpdate(iade.getBankaId())
                        .orElseThrow(() -> new ResourceNotFoundException("Banka", iade.getBankaId()));
                tenantChecker.check(banka.getSirketId(), "Banka");
                dovizKurYardimcisi.tryHesapZorunlu(banka, "iade ödemesi");
                BigDecimal mevcut = banka.getBakiye() != null ? banka.getBakiye() : BigDecimal.ZERO;
                banka.setBakiye(alisIadesi ? mevcut.add(odemeTutar) : mevcut.subtract(odemeTutar));
                bankaRepository.save(banka);
                bankaHareketiRepository.save(com.raspel.erp.entity.finans.BankaHareketi.builder()
                        .bankaId(banka.getId())
                        .tarih(tarih)
                        .aciklama("İade ödemesi #" + iade.getId())
                        .borc(alisIadesi ? BigDecimal.ZERO : odemeTutar)
                        .alacak(alisIadesi ? odemeTutar : BigDecimal.ZERO)
                        .bakiye(banka.getBakiye())
                        .kaynakTip("IADE").kaynakId(iade.getId())
                        .build());
            }
        } catch (BusinessException | ResourceNotFoundException e) {
            throw e;
        } catch (Exception e) {
            log.warn("İade para iadesi işlenemedi (iade id: {}): {}", iade.getId(), e.getMessage());
        }
    }

    /** İade iptalinde kasa/banka para iadesini geri alır (bağlı hareketi siler, bakiyeyi düzeltir). */
    private void iadeOdemeTersKaydet(Iade iade) {
        try {
            for (var kh : kasaHareketRepository.findByKaynakTipAndKaynakId("IADE", iade.getId())) {
                var kasa = kh.getKasa();
                if (kasa != null) {
                    BigDecimal tutar = kh.getTutar() != null ? kh.getTutar() : BigDecimal.ZERO;
                    BigDecimal mevcut = kasa.getBakiye() != null ? kasa.getBakiye() : BigDecimal.ZERO;
                    // GELIR (alış iadesi tahsilatı) geri alınırken kasadan düşülür;
                    // GIDER (satış iadesi ödemesi) geri alınırken kasaya eklenir.
                    kasa.setBakiye("GELIR".equals(kh.getTur()) ? mevcut.subtract(tutar) : mevcut.add(tutar));
                    kasaRepository.save(kasa);
                }
                kasaHareketRepository.delete(kh);
            }
            for (var bh : bankaHareketiRepository.findByKaynakTipAndKaynakId("IADE", iade.getId())) {
                var banka = bh.getBankaId() != null ? bankaRepository.findById(bh.getBankaId()).orElse(null) : null;
                if (banka != null) {
                    BigDecimal tutar = bh.getBorc() != null ? bh.getBorc() : BigDecimal.ZERO;
                    if (tutar.signum() == 0 && bh.getAlacak() != null) tutar = bh.getAlacak();
                    BigDecimal mevcut = banka.getBakiye() != null ? banka.getBakiye() : BigDecimal.ZERO;
                    boolean giris = bh.getAlacak() != null && bh.getAlacak().signum() > 0;
                    banka.setBakiye(giris ? mevcut.subtract(tutar) : mevcut.add(tutar));
                    bankaRepository.save(banka);
                }
                bankaHareketiRepository.delete(bh);
            }
        } catch (Exception e) {
            log.warn("İade para iadesi geri alınamadı (iade id: {}): {}", iade.getId(), e.getMessage());
        }
    }

    /** İade kaleminde gönderilen stoğun iade şirketine ait olduğunu doğrular. */
    private void stokTenantDogrula(Long stokId, Long sirketId) {
        if (stokId == null) return;
        stokRepository.findById(stokId).ifPresent(stok -> {
            tenantChecker.check(stok.getSirketId(), "Stok");
            if (sirketId != null && stok.getSirketId() != null && !sirketId.equals(stok.getSirketId())) {
                throw new ResourceNotFoundException("Stok bu sirkete ait degil");
            }
        });
    }

    /** Iadeye bagli faturanin deposu; yoksa varsayilan aktif depo. */
    private Long depoIdBul(Iade iade) {
        Long depoId = null;
        if (iade.getFaturaId() != null) {
            depoId = faturaRepository.findById(iade.getFaturaId()).map(Fatura::getDepoId).orElse(null);
        }
        return depoStokService.coz(depoId, iade.getSirketId());
    }

    private void stokHareketleriniTersineCevir(Iade iade) {
        boolean alisIadesi = "ALIS".equals(iade.getTur());
        List<IadeKalem> kalemler = iadeKalemRepository.findByIadeId(iade.getId());
        Long depoId = depoIdBul(iade);
        for (IadeKalem k : kalemler) {
            if (k.getStokId() == null) continue;
            Stok stok = stokRepository.findByIdForUpdate(k.getStokId())
                    .orElseThrow(() -> new ResourceNotFoundException("Stok", k.getStokId()));
            // Güvenlik: iadenin şirketi dışındaki stoklara dokunulamaz.
            tenantChecker.check(stok.getSirketId(), "Stok");
            if (iade.getSirketId() != null && stok.getSirketId() != null && !iade.getSirketId().equals(stok.getSirketId())) {
                throw new ResourceNotFoundException("Stok bu sirkete ait degil");
            }
            if (!alisIadesi && "HASARLI".equalsIgnoreCase(k.getStokDurumu())) {
                BigDecimal hasar = (stok.getHasarMiktar() != null ? stok.getHasarMiktar() : BigDecimal.ZERO)
                        .subtract(k.getMiktar()).max(BigDecimal.ZERO);
                stok.setHasarMiktar(hasar);
                stokRepository.save(stok);
                continue;
            }
            if (alisIadesi) {
                BigDecimal eskiMiktar = stok.getMiktar() != null ? stok.getMiktar() : BigDecimal.ZERO;
                stok.setMiktar(stok.getMiktar().add(k.getMiktar()));
                maliyetService.girisIsle(stok, eskiMiktar, k.getMiktar(), null, iade.getSirketId(), "IADE", iade.getId());
            } else {
                if (stok.getMiktar().compareTo(k.getMiktar()) < 0)
                    throw new BusinessException("Yetersiz stok! Ürün: " + stok.getAd() + ", Mevcut: " + stok.getMiktar());
                stok.setMiktar(stok.getMiktar().subtract(k.getMiktar()));
                maliyetService.cikisIsle(stok, k.getMiktar(), stok.getMiktar(), iade.getSirketId(), "IADE", iade.getId());
            }
            stokRepository.save(stok);
            stokHareketRepository.save(StokHareket.builder()
                    .stok(stok).tur(alisIadesi ? "GIRIS" : "CIKIS")
                    .miktar(k.getMiktar())
                    .hareketTarihi(iade.getTarih() != null ? iade.getTarih() : LocalDate.now())
                    .aciklama("İade iptal #" + iade.getId())
                    .depoId(depoId)
                    .kaynakTip("IADE").kaynakId(iade.getId())
                    .build());
            depoStokService.guncelle(depoId, stok.getId(),
                    alisIadesi ? k.getMiktar() : k.getMiktar().negate());
        }
        // Iade iptali: geri yuklenen seriler yeniden tuketilir (stok da azaliyor).
        if (!alisIadesi) {
            stokSeriService.iadeGeriAl(iade.getId());
        }
        cariBakiyeUygula(iade, true);
        iadeOdemeTersKaydet(iade);
    }

    /**
     * Iade tamamlandiginda cari bakiyeye etki uygular; iptal edilince tersine cevirir.
     * Satis iadesi musterinin borcunu azaltir (+), alis iadesi tedarikci alacagini azaltir (-).
     * Faturaya bagli iadelerde cari faturadan cozulur; faturasiz iadelerde iade.cariHesapId kullanilir.
     *
     * <p><b>Defter = bakiye:</b> iade tamamlandığında cari deftere iade kaynaklı
     * bir satır yazılır (satış/değişim iadesi ALACAK, alış iadesi BORC) ve bakiye
     * aynı işaretli etkiyle güncellenir. İade iptalinde satır soft-iptal edilir ve
     * bakiye satırın etkisi kadar geri alınır; böylece iadeler ekstrede görünür ve
     * bakiye ile defter mutabık kalır.
     */
    /**
     * Kismi satis/degisim iadesinde seri/lot miktarlarini kaynak belgenin
     * tuketim defterinden geri yukler. Kaynak, faturanin bagli oldugu irsaliye
     * varsa irsaliye; yoksa faturanin kendisidir (stok orada tuketilmistir).
     */
    private void seriIadeleriGeriYukle(Iade iade, List<IadeKalem> kalemler) {
        if (iade.getFaturaId() == null) {
            log.warn("Iade #{} faturaya bagli degil; seri geri yuklemesi atlandi", iade.getId());
            return;
        }
        Fatura fatura = faturaRepository.findById(iade.getFaturaId()).orElse(null);
        if (fatura == null) return;
        String kaynakTip;
        Long kaynakId;
        if (fatura.getIrsaliyeId() != null) {
            kaynakTip = "IRSALIYE";
            kaynakId = fatura.getIrsaliyeId();
        } else {
            kaynakTip = "FATURA";
            kaynakId = fatura.getId();
        }
        for (IadeKalem k : kalemler) {
            if (k.getStokId() == null || k.getMiktar() == null || k.getMiktar().signum() <= 0) continue;
            stokSeriService.iadeIcinGeriYukle(iade.getId(), k.getStokId(), k.getMiktar(),
                    kaynakTip, kaynakId, iade.getSirketId());
        }
    }

    private void cariBakiyeUygula(Iade iade, boolean ters) {
        Fatura fatura = iade.getFaturaId() != null
                ? faturaRepository.findById(iade.getFaturaId()).orElse(null) : null;
        Long cariId = fatura != null && fatura.getCariHesap() != null
                ? fatura.getCariHesap().getId() : iade.getCariHesapId();
        if (cariId == null) return;
        BigDecimal iadeTutar = iade.getTutar() != null ? iade.getTutar() : BigDecimal.ZERO;

        // Bağlı faturanın kalan/ödenen tutarını da güncelle; aksi halde iade sonrası
        // fatura hâlâ tam borçlu görünür.
        if (fatura != null) {
            faturaKalanGuncelle(fatura, ters ? iadeTutar.negate() : iadeTutar);
        }

        // Satış/değişim iadesi cariyi alacaklandırır (+), alış iadesi borçlandırır (-).
        boolean cariAlacaklanir = "SATIS".equals(iade.getTur()) || "DEGISIM".equals(iade.getTur());
        BigDecimal etki = cariAlacaklanir ? iadeTutar : iadeTutar.negate();

        if (ters) {
            BigDecimal defterEtkisi = iade.getId() != null
                    ? hareketService.kaynakHareketleriniIptalEt(Hareket.KAYNAK_IADE, iade.getId())
                    : BigDecimal.ZERO;
            // Defter satırı yoksa (bu değişiklikten önce tamamlanmış iade) eski davranış.
            BigDecimal geriAlinacak = (defterEtkisi == null || defterEtkisi.signum() == 0)
                    ? etki.negate() : defterEtkisi.negate();
            cariHesapService.bakiyeGuncelle(cariId, geriAlinacak);
            return;
        }

        if (iadeTutar.signum() > 0) {
            hareketService.kaynakHareketiYaz(cariId,
                    cariAlacaklanir ? Hareket.HareketTuru.ALACAK : Hareket.HareketTuru.BORC,
                    iadeTutar, iade.getTarih(),
                    "İade #" + (iade.getId() != null ? iade.getId() : "") + " (" + iade.getTur() + " iadesi"
                            + (fatura != null && fatura.getFaturaNumarasi() != null
                                    ? ", fatura " + fatura.getFaturaNumarasi() : "") + ")",
                    Hareket.KAYNAK_IADE, iade.getId(), iade.getSirketId());
        }
        cariHesapService.bakiyeGuncelle(cariId, etki);
    }

    /**
     * İade nedeniyle faturanın KALAN tutarını delta kadar değiştirir (delta: iade
     * tamamlandığında +iadeTutar, iptalinde -iadeTutar). Ödenen tutar şişirilmez;
     * iade, ödenmiş faturada müşteri lehine alacak olarak cariye yansır.
     */
    private void faturaKalanGuncelle(Fatura fatura, BigDecimal delta) {
        if (delta == null || delta.signum() == 0) return;
        BigDecimal toplam = fatura.getGenelToplam() != null ? fatura.getGenelToplam() : BigDecimal.ZERO;
        BigDecimal mevcutKalan = fatura.getKalanTutar() != null ? fatura.getKalanTutar() : toplam;
        BigDecimal kalan = mevcutKalan.subtract(delta);
        if (kalan.signum() < 0) kalan = BigDecimal.ZERO;
        if (kalan.compareTo(toplam) > 0) kalan = toplam;
        fatura.setKalanTutar(kalan);

        BigDecimal odenen = fatura.getOdenenTutar() != null ? fatura.getOdenenTutar() : BigDecimal.ZERO;
        if (odenen.compareTo(toplam) > 0) {
            odenen = toplam;
            fatura.setOdenenTutar(odenen);
        }
        // Kalan 0 ise fatura kapanmıştır (ödeme veya iade ile) -> ODENDI.
        fatura.setOdemeDurumu(kalan.signum() <= 0 ? "ODENDI"
                : odenen.signum() > 0 ? "KISMI_ODENDI" : "ODENMEDI");
        faturaRepository.save(fatura);

        // REDTEAM/O5: iade faturayı (kalan tutar/ödeme durumu) değiştirdiği için
        // `faturalar` cache'i commit sonrası temizlenmeli; aksi halde listede
        // bayat "kalan tutar" görünür.
        cacheYardimci.commitSonrasiTemizle("faturalar");

        // REDTEAM/O6: fatura tamamen kapandıysa (tam iade / tam ödeme) bağlı
        // taksit planının bekleyen kalemleri hayalet taksit olarak kalmamalı.
        // Ödenmiş/hareketli kalemler denetim izi için korunur.
        if (kalan.signum() <= 0 && fatura.getId() != null) {
            int silinen = taksitService.faturaTaksitleriniTemizle(fatura.getId(), fatura.getSirketId());
            if (silinen > 0) {
                log.info("Fatura #{} kapandı; {} bekleyen taksit kalemi temizlendi", fatura.getId(), silinen);
            }
        }
    }

    /**
     * Iade subesi: kaynak fatura varsa onun subesi esastir; istemci subeId'si yalniz
     * controller tarafindan aktif baglamdan doldurulur. Cakisma erisimi reddeder.
     */
    private Long iadeSubeIdCoz(IadeDTO dto) {
        Long kaynakSube = null;
        if (dto.getFaturaId() != null && faturaRepository != null) {
            kaynakSube = faturaRepository.findById(dto.getFaturaId())
                    .map(com.raspel.erp.entity.ticaret.Fatura::getSubeId).orElse(null);
        }
        Long istekSube = dto.getSubeId();
        if (kaynakSube != null && istekSube != null && !kaynakSube.equals(istekSube)) {
            throw new org.springframework.security.access.AccessDeniedException("Kaynak fatura aktif subeye ait degil");
        }
        return kaynakSube != null ? kaynakSube : istekSube;
    }

    private IadeDTO entityToDTO(Iade i) {
        return entityToDTO(i, iadeKalemRepository.findByIadeId(i.getId()));
    }

    /** Kalemleri onceden toplu yuklenmis hali (liste ekranlari icin). */
    private IadeDTO entityToDTO(Iade i, List<IadeKalem> kalemEntities) {
        List<Long> stokIdler = kalemEntities.stream()
                .map(IadeKalem::getStokId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());

        Map<Long, Stok> stokHaritasi = stokIdler.isEmpty()
                ? Map.of()
                : stokRepository.findAllById(stokIdler).stream()
                        .collect(Collectors.toMap(Stok::getId, s -> s));

        List<IadeKalemDTO> kalemler = kalemEntities.stream()
                .map(k -> {
                    String stokAd = null;
                    String stokKodu = null;
                    if (k.getStokId() != null) {
                        Stok stok = stokHaritasi.get(k.getStokId());
                        if (stok != null) {
                            stokAd = stok.getAd();
                            stokKodu = stok.getStokKodu();
                        }
                    }
                    return IadeKalemDTO.builder()
                            .id(k.getId()).stokId(k.getStokId())
                            .stokAd(stokAd).stokKodu(stokKodu)
                            .aciklama(k.getAciklama()).miktar(k.getMiktar())
                            .birim(k.getBirim()).birimFiyat(k.getBirimFiyat())
                            .kdvOrani(k.getKdvOrani()).tutar(k.getTutar())
                            .stokDurumu(k.getStokDurumu() != null ? k.getStokDurumu() : "SATILABILIR")
                            .hasarAciklama(k.getHasarAciklama())
                            .build();
                }).collect(Collectors.toList());

        // Bağlı faturadan cari bilgisini çöz (liste ekranında cari adı görünür).
        Long cariId = null;
        String cariAd = null;
        if (i.getFaturaId() != null) {
            Fatura f = faturaRepository.findById(i.getFaturaId()).orElse(null);
            if (f != null && f.getCariHesap() != null) {
                cariId = f.getCariHesap().getId();
                cariAd = f.getCariHesap().getAd();
            }
        }
        // Faturasız iade: cari bilgisi iade kaydından çözülür.
        if (cariId == null && i.getCariHesapId() != null) {
            cariId = i.getCariHesapId();
            com.raspel.erp.dto.finans.CariHesapDTO cari = cariHesapService.cariHesapGetir(cariId);
            cariAd = cari != null ? cari.getAd() : null;
        }
        return IadeDTO.builder()
                .id(i.getId()).faturaId(i.getFaturaId()).subeId(i.getSubeId()).tur(i.getTur()).tarih(i.getTarih())
                .tutar(i.getTutar()).aciklama(i.getAciklama()).durum(i.getDurum())
                .cariHesapId(cariId).cariHesapAd(cariAd)
                .kasaId(i.getKasaId()).bankaId(i.getBankaId())
                .sirketId(i.getSirketId()).olusturmaTarihi(i.getOlusturmaTarihi())
                .nedenKodu(i.getNedenKodu()).nedenAciklama(i.getNedenAciklama())
                .yoneticiOnaylayanId(i.getYoneticiOnaylayanId())
                .yoneticiOnayTarihi(i.getYoneticiOnayTarihi())
                .iadeFisNo(i.getIadeFisNo())
                .yoneticiOnayGerekli(yoneticiOnayGerekli(i.getSirketId(), i.getTutar()))
                .kalemler(kalemler)
                .build();
    }
}
