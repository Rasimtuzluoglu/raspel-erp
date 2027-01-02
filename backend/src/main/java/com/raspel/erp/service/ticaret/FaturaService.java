package com.raspel.erp.service.ticaret;

import com.raspel.erp.config.TenantChecker;
import com.raspel.erp.config.CacheYardimci;
import com.raspel.erp.dto.ticaret.FaturaDTO;
import com.raspel.erp.dto.ticaret.DegisimKrediDTO;
import com.raspel.erp.dto.ticaret.FaturaParaIziDTO;
import com.raspel.erp.dto.ticaret.FaturaTopluHesaplaDTO;
import com.raspel.erp.dto.ticaret.FaturaKalemDTO;
import com.raspel.erp.dto.ticaret.CariSonUrunDTO;
import com.raspel.erp.dto.ticaret.CariUrunFiyatDTO;
import com.raspel.erp.dto.ticaret.PosKampanyaHesaplamaDTO;
import com.raspel.erp.dto.ticaret.PosKampanyaHesaplamaIstek;
import com.raspel.erp.repository.ticaret.CariUrunFiyatProjeksiyon;
import com.raspel.erp.dto.envanter.StokFiyatGecmisiDTO;
import com.raspel.erp.repository.ticaret.StokFiyatGecmisiProjeksiyon;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.exception.ResourceNotFoundException;
import jakarta.persistence.LockModeType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;
import com.raspel.erp.service.sistem.BildirimService;
import com.raspel.erp.service.sistem.DashboardYayinService;
import com.raspel.erp.service.sistem.TcmbKurService;
import com.raspel.erp.entity.finans.CariHesap;
import com.raspel.erp.repository.finans.CariHesapRepository;
import com.raspel.erp.service.finans.CariHesapService;
import com.raspel.erp.service.sistem.EmailService;
import com.raspel.erp.entity.ticaret.Fatura;
import com.raspel.erp.entity.ticaret.FaturaKalem;
import com.raspel.erp.entity.ticaret.FaturaOdeme;
import com.raspel.erp.entity.ticaret.Teslimat;
import com.raspel.erp.repository.ticaret.FaturaRepository;
import com.raspel.erp.repository.ticaret.FaturaKalemRepository;
import com.raspel.erp.repository.ticaret.FaturaOdemeRepository;
import com.raspel.erp.dto.ticaret.FaturaOdemeDTO;
import com.raspel.erp.util.OdemeTenderHesaplayici;
import com.raspel.erp.repository.ticaret.CariSonUrunProjeksiyon;
import com.raspel.erp.service.sistem.PdfRaporService;
import com.raspel.erp.service.sistem.SeriNoServisi;
import com.raspel.erp.entity.sistem.Sirket;
import com.raspel.erp.repository.sistem.SirketRepository;
import com.raspel.erp.repository.sistem.ProjeRepository;
import com.raspel.erp.entity.sistem.Proje;
import com.raspel.erp.entity.envanter.Stok;
import com.raspel.erp.entity.envanter.StokHareket;
import com.raspel.erp.repository.envanter.StokHareketRepository;
import com.raspel.erp.repository.envanter.StokRepository;
import com.raspel.erp.repository.sube.DepoRepository;
import com.raspel.erp.entity.finans.Kasa;
import com.raspel.erp.entity.finans.KasaHareket;
import com.raspel.erp.entity.finans.Hareket;
import com.raspel.erp.repository.finans.KasaRepository;
import com.raspel.erp.repository.finans.KasaHareketRepository;

@Service
@Transactional
@RequiredArgsConstructor
@Slf4j
public class FaturaService {

    private final FaturaRepository faturaRepository;
    private final FaturaKalemRepository faturaKalemRepository;
    private final FaturaOdemeRepository faturaOdemeRepository;
    private final CariHesapRepository cariHesapRepository;
    private final CariHesapService cariHesapService;
    private final com.raspel.erp.service.muhasebe.OtomatikMuhasebeService otomatikMuhasebeService;
    private final StokRepository stokRepository;
    private final StokHareketRepository stokHareketRepository;
    private final DepoRepository depoRepository;
    private final com.raspel.erp.service.sube.DepoStokService depoStokService;
    private final com.raspel.erp.service.envanter.StokSeriService stokSeriService;
    private final SeriNoServisi seriNoServisi;
    private final BildirimService bildirimService;
    private final DashboardYayinService dashboardYayinService;
        private final EmailService emailService;
    private final PdfRaporService pdfRaporService;
    private final SirketRepository sirketRepository;
    private final TenantChecker tenantChecker;
    private final CacheYardimci cacheYardimci;
    private final TcmbKurService tcmbKurService;
    private final KasaRepository kasaRepository;
    private final KasaHareketRepository kasaHareketRepository;
    private final com.raspel.erp.repository.finans.BankaRepository bankaRepository;
    private final com.raspel.erp.repository.finans.BankaHareketiRepository bankaHareketiRepository;
    private final com.raspel.erp.repository.muhasebe.IrsaliyeRepository irsaliyeRepository;
    private final com.raspel.erp.repository.ticaret.SiparisRepository siparisRepository;
    private final com.raspel.erp.repository.ticaret.SatinalmaSiparisRepository satinalmaSiparisRepository;
    private final com.raspel.erp.repository.finans.HareketRepository hareketRepository;
    private final com.raspel.erp.service.finans.HareketService hareketService;
    private final com.raspel.erp.service.finans.TaksitService taksitService;
    private final FaturaGecmisService faturaGecmisService;
    private final com.raspel.erp.service.envanter.MaliyetService maliyetService;
    private final com.raspel.erp.service.sistem.DonemService donemService;
    private final com.raspel.erp.service.ticaret.IskontoMotoruService iskontoMotoruService;
    private final PosKampanyaMotoruService posKampanyaMotoruService;
    private final DegisimKrediService degisimKrediService;
    private final HediyeCekiService hediyeCekiService;
    private final SadakatService sadakatService;
    private final com.raspel.erp.repository.ticaret.IadeRepository iadeRepository;
    private final com.raspel.erp.repository.ticaret.TeslimatRepository teslimatRepository;
    private final com.raspel.erp.repository.ik.PersonelRepository personelRepository;
    private final com.raspel.erp.repository.finans.PosTerminaliRepository posTerminaliRepository;
    private final com.raspel.erp.service.finans.DovizKurYardimcisi dovizKurYardimcisi;
    private final com.raspel.erp.service.muhasebe.IrsaliyeStokDurumu irsaliyeStokDurumu;
    private final com.raspel.erp.service.istisna.IstisnaOlayYayinlayici istisnaOlayYayinlayici;
    private final ProjeRepository projeRepository;

    /** Toplu islemlerde bellek yukunu sinirlamak icin persistence context temizligi. */
    @jakarta.persistence.PersistenceContext
    private jakarta.persistence.EntityManager entityManager;

    @org.springframework.beans.factory.annotation.Value("${app.kdv.varsayilan-oran:20}")
    private BigDecimal varsayilanKdvOrani;

    /** Liste ekranında izin verilen sıralama alanları (entity property yolları). */
    private static final Map<String, String> FATURA_SIRALAMA_ALANLARI = Map.ofEntries(
            Map.entry("tarih", "tarih"),
            Map.entry("id", "id"),
            Map.entry("faturaNumarasi", "faturaNumarasi"),
            Map.entry("cariHesapAd", "cariHesap.ad"),
            Map.entry("genelToplam", "genelToplam"),
            Map.entry("kalanTutar", "kalanTutar"),
            Map.entry("odemeDurumu", "odemeDurumu"),
            Map.entry("durum", "durum"),
            Map.entry("tur", "tur")
    );

    /**
     * Fatura listesi için güvenli ve kararlı sıralama üretir.
     * Beyaz liste dışındaki alanlar yok sayılır; sıralama yoksa en yeni fatura
     * önce gelecek şekilde varsayılan uygulanır.
     */
    private Pageable faturaSirali(Pageable pageable) {
        int sayfa = pageable != null && !pageable.isUnpaged() ? pageable.getPageNumber() : 0;
        int boyut = pageable != null && !pageable.isUnpaged() ? pageable.getPageSize() : 50;
        List<Sort.Order> sirala = new ArrayList<>();
        if (pageable != null && pageable.getSort().isSorted()) {
            for (Sort.Order order : pageable.getSort()) {
                String alan = FATURA_SIRALAMA_ALANLARI.get(order.getProperty());
                if (alan != null) {
                    sirala.add(new Sort.Order(order.getDirection(), alan));
                }
            }
        }
        if (sirala.isEmpty()) {
            sirala.add(Sort.Order.desc("tarih"));
            sirala.add(Sort.Order.desc("id"));
        }
        Sort sort = Sort.by(sirala);
        return pageable != null && pageable.isUnpaged()
                ? Pageable.unpaged(sort)
                : PageRequest.of(sayfa, boyut, sort);
    }

    @Transactional(readOnly = true)
    public Page<FaturaDTO> tumFaturalariGetir(Long sirketId, Pageable pageable) {
        return sayfaDTOyaCevir(faturaRepository.findBySirketId(sirketId, faturaSirali(pageable)));
    }

    /** Sube secili liste: yalniz o subeye bagli faturalar (legacy null sube haric). */
    @Transactional(readOnly = true)
    public Page<FaturaDTO> tumFaturalariGetir(Long sirketId, Long subeId, Pageable pageable) {
        if (subeId == null) return tumFaturalariGetir(sirketId, pageable);
        return sayfaDTOyaCevir(faturaRepository.findBySirketIdAndSubeId(sirketId, subeId, faturaSirali(pageable)));
    }

    @Transactional(readOnly = true)
    public Page<FaturaDTO> ara(Long sirketId, String q, Pageable pageable) {
        return ara(sirketId, q, null, null, null, null, null, null, null, pageable);
    }

    @Transactional(readOnly = true)
    public Page<FaturaDTO> ara(Long sirketId, String q, LocalDate bas, LocalDate bit, Pageable pageable) {
        return ara(sirketId, q, bas, bit, null, null, null, null, null, pageable);
    }

    /** Filtreli fatura arama: tur/durum/odeme/vadesi gecen/teslimat secenekleri opsiyoneldir. */
    @Transactional(readOnly = true)
    public Page<FaturaDTO> ara(Long sirketId, String q, LocalDate bas, LocalDate bit,
                               Fatura.FaturaTur tur, Fatura.FaturaDurum durum, String odemeDurumu,
                               Boolean vadesiGecen, Boolean teslimatVar, Pageable pageable) {
        return ara(sirketId, null, q, bas, bit, tur, durum, odemeDurumu, vadesiGecen, teslimatVar, pageable);
    }

    /** Sube kapsamli filtreli fatura arama. */
    @Transactional(readOnly = true)
    public Page<FaturaDTO> ara(Long sirketId, Long subeId, String q, LocalDate bas, LocalDate bit,
                               Fatura.FaturaTur tur, Fatura.FaturaDurum durum, String odemeDurumu,
                               Boolean vadesiGecen, Boolean teslimatVar, Pageable pageable) {
        String like = com.raspel.erp.util.AramaTemizleyici.like(q);
        if (subeId == null) {
            return sayfaDTOyaCevir(faturaRepository.ara(sirketId, like, bas, bit, tur, durum, odemeDurumu,
                    vadesiGecen, teslimatVar, LocalDate.now(), faturaSirali(pageable)));
        }
        return sayfaDTOyaCevir(faturaRepository.araKapsamli(sirketId, subeId, like, bas, bit, tur, durum,
                odemeDurumu, vadesiGecen, teslimatVar, LocalDate.now(), faturaSirali(pageable)));
    }

    /**
     * Fatura subesini belirler: istemcinin gonderdigi subeId'ye guvenilmez; controller
     * aktif baglamdan server-side doldurur. Depo varsa depo subesi esastir; aktif sube
     * ile depo subesi celisirse erisim reddedilir. {@code mevcutSubeId} guncellemede korunur.
     */
    private Long faturaSubeIdCoz(FaturaDTO dto, Long mevcutSubeId) {
        Long depoSube = null;
        if (dto.getDepoId() != null && depoRepository != null) {
            depoSube = depoRepository.findById(dto.getDepoId())
                    .map(com.raspel.erp.entity.sube.Depo::getSubeId).orElse(null);
        }
        if (mevcutSubeId != null) return mevcutSubeId;
        Long istekSube = dto.getSubeId();
        if (istekSube != null && depoSube != null && !istekSube.equals(depoSube)) {
            throw new org.springframework.security.access.AccessDeniedException("Secili depo aktif subeye ait degil");
        }
        return depoSube != null ? depoSube : istekSube;
    }

    @Transactional(readOnly = true)
    public FaturaDTO faturaGetir(Long id) {
        Fatura fatura = faturaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Fatura", id));
        tenantChecker.check(fatura.getSirketId(), "Fatura");
        return entityDTOyeCevir(fatura);
    }

    /**
     * Benzersiz fatura numarasından fatura getirir (tenant bazlı). Bir satış fişinde
     * sorun olduğunda fiş üzerindeki numaradan kayda ulaşmak için kullanılır.
     */
    @Transactional(readOnly = true)
    public FaturaDTO faturaNumarasiIleGetir(String faturaNumarasi, Long sirketId) {
        if (faturaNumarasi == null || faturaNumarasi.isBlank()) {
            throw new BusinessException("Fatura numarası gereklidir");
        }
        if (sirketId == null) {
            throw new BusinessException("Şirket bağlamı bulunamadı");
        }
        Fatura fatura = faturaRepository
                .findFirstBySirketIdAndFaturaNumarasiIgnoreCase(sirketId, faturaNumarasi.trim())
                .orElseThrow(() -> new ResourceNotFoundException("Fatura bulunamadı: " + faturaNumarasi));
        tenantChecker.check(fatura.getSirketId(), "Fatura");
        return entityDTOyeCevir(fatura);
    }

    /**
     * Bir faturanin para izini dondurur: bagli kasa/banka hareketleri, iadeler ve
     * irsaliye bagi. Bir satista sorun oldugunda paranin hangi hesaba, hangi belgeyle
     * baglandigini gosterir.
     */
    @Transactional(readOnly = true)
    public FaturaParaIziDTO faturaParaIzi(Long id) {
        Fatura fatura = faturaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Fatura", id));
        tenantChecker.check(fatura.getSirketId(), "Fatura");

        List<FaturaParaIziDTO.HareketIzi> kasa = new ArrayList<>();
        for (KasaHareket kh : kasaHareketRepository.findByFaturaId(id)) {
            kasa.add(FaturaParaIziDTO.HareketIzi.builder()
                    .id(kh.getId())
                    .hesapAd(kh.getKasa() != null ? kh.getKasa().getAd() : null)
                    .tur(kh.getTur())
                    .tutar(kh.getTutar())
                    .tarih(kh.getHareketTarihi())
                    .aciklama(kh.getAciklama())
                    .kaynakTip(kh.getKaynakTip())
                    .build());
        }

        List<FaturaParaIziDTO.HareketIzi> banka = new ArrayList<>();
        for (com.raspel.erp.entity.finans.BankaHareketi bh : bankaHareketiRepository.findByKaynakFaturaId(id)) {
            String hesapAd = bh.getBankaId() != null
                    ? bankaRepository.findById(bh.getBankaId()).map(b -> b.getAd()).orElse(null) : null;
            boolean giris = bh.getAlacak() != null && bh.getAlacak().signum() > 0;
            banka.add(FaturaParaIziDTO.HareketIzi.builder()
                    .id(bh.getId())
                    .hesapAd(hesapAd)
                    .tur(giris ? "GIRIS" : "CIKIS")
                    .tutar(giris ? bh.getAlacak() : bh.getBorc())
                    .tarih(bh.getTarih())
                    .aciklama(bh.getAciklama())
                    .kaynakTip(bh.getKaynakTip())
                    .build());
        }

        List<FaturaParaIziDTO.IadeIzi> iadeler = iadeRepository
                .findByFaturaIdInAndSirketId(List.of(id), fatura.getSirketId())
                .stream()
                .map(i -> FaturaParaIziDTO.IadeIzi.builder()
                        .id(i.getId())
                        .tur(i.getTur())
                        .tarih(i.getTarih())
                        .tutar(i.getTutar())
                        .durum(i.getDurum())
                        .aciklama(i.getAciklama())
                        .build())
                .collect(Collectors.toList());

        String kasaAd = fatura.getKasaId() != null
                ? kasaRepository.findById(fatura.getKasaId()).map(Kasa::getAd).orElse(null) : null;
        String bankaAd = fatura.getBankaId() != null
                ? bankaRepository.findById(fatura.getBankaId()).map(b -> b.getAd()).orElse(null) : null;

        return FaturaParaIziDTO.builder()
                .faturaId(fatura.getId())
                .faturaNumarasi(fatura.getFaturaNumarasi())
                .genelToplam(fatura.getGenelToplam())
                .odenenTutar(fatura.getOdenenTutar())
                .kalanTutar(fatura.getKalanTutar())
                .odemeDurumu(fatura.getOdemeDurumu())
                .kasaId(fatura.getKasaId())
                .kasaAd(kasaAd)
                .bankaId(fatura.getBankaId())
                .bankaAd(bankaAd)
                .irsaliyeId(fatura.getIrsaliyeId())
                .kasaHareketleri(kasa)
                .bankaHareketleri(banka)
                .iadeler(iadeler)
                .build();
    }

    /**
     * Bir cari hesabin son faturasini dondurur (kopyalama icin). Fatura yoksa null.
     */
    @Transactional(readOnly = true)
    public FaturaDTO cariSonFatura(Long cariId, Long sirketId) {
        return faturaRepository.findTopByCariHesapIdAndSirketIdOrderByTarihDescIdDesc(cariId, sirketId)
                .map(this::entityDTOyeCevir)
                .orElse(null);
    }

    /**
     * Bir cari hesaba ait tüm faturaları (fişleri) sayfalı olarak döndürür.
     */
    @Transactional(readOnly = true)
    public Page<FaturaDTO> cariFaturalari(Long cariId, Long sirketId, Pageable pageable) {
        return sayfaDTOyaCevir(faturaRepository.findByCariHesapIdAndSirketIdOrderByTarihDesc(cariId, sirketId, pageable));
    }

    /**
     * Bir cari hesabın belirli bir ürünü geçmişte aldığı fiyatları döndürür.
     */
    @Transactional(readOnly = true)
    public CariUrunFiyatDTO cariUrunFiyatGecmisi(Long cariId, Long stokId, Long sirketId) {
        List<CariUrunFiyatProjeksiyon> gecmis = faturaKalemRepository.cariUrunFiyatGecmisi(
                cariId, stokId, sirketId, Fatura.FaturaTur.SATIS, Fatura.FaturaDurum.KESILDI);

        List<CariUrunFiyatDTO.Kayit> kayitlar = gecmis.stream()
                .map(p -> CariUrunFiyatDTO.Kayit.builder()
                        .birimFiyat(p.getBirimFiyat())
                        .tarih(p.getTarih())
                        .faturaNumarasi(p.getFaturaNumarasi())
                        .adet(p.getAdet())
                        .build())
                .collect(Collectors.toList());

        BigDecimal sonFiyat = kayitlar.isEmpty() ? null : kayitlar.get(0).getBirimFiyat();
        return CariUrunFiyatDTO.builder()
                .gecmis(kayitlar)
                .sonFiyat(sonFiyat)
                .build();
    }

    /**
     * Cari hesabin son aldigi urunleri dondurur (SATIS + KESILDI faturalar).
     * En son alim tarihine gore siralanir.
     */
    @Transactional(readOnly = true)
    public List<CariSonUrunDTO> cariSonUrunler(Long cariId, Long sirketId, int limit) {
        List<CariSonUrunProjeksiyon> projeksiyonlar = faturaKalemRepository.cariSonUrunler(
                cariId, sirketId, Fatura.FaturaTur.SATIS, Fatura.FaturaDurum.KESILDI);
        if (projeksiyonlar.isEmpty()) return List.of();

        int gercekLimit = Math.min(Math.max(limit, 1), 50);
        List<CariSonUrunProjeksiyon> sinirli = projeksiyonlar.stream()
                .limit(gercekLimit)
                .collect(Collectors.toList());

        List<Long> stokIdler = sinirli.stream()
                .map(CariSonUrunProjeksiyon::getStokId)
                .filter(java.util.Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        Map<Long, Stok> stokMap = stokIdler.isEmpty() ? Map.of()
                : stokRepository.findAllById(stokIdler).stream()
                        .collect(Collectors.toMap(Stok::getId, s -> s));

        // "Son fiyat": MAX(birimFiyat) yerine tarihe gore en yeni kalem fiyati.
        Map<Long, java.math.BigDecimal> sonFiyatMap = faturaKalemRepository.cariSonUrunFiyatlari(
                        cariId, sirketId, Fatura.FaturaTur.SATIS, Fatura.FaturaDurum.KESILDI).stream()
                .filter(p -> p.getStokId() != null)
                .collect(Collectors.toMap(
                        com.raspel.erp.repository.ticaret.CariUrunSonFiyatProjeksiyon::getStokId,
                        com.raspel.erp.repository.ticaret.CariUrunSonFiyatProjeksiyon::getBirimFiyat,
                        (a, b) -> a));

        return sinirli.stream().map(p -> {
            Stok stok = stokMap.get(p.getStokId());
            return CariSonUrunDTO.builder()
                    .stokId(p.getStokId())
                    .stokKodu(stok != null ? stok.getStokKodu() : null)
                    .stokAd(stok != null ? stok.getAd() : null)
                    .sonAlisTarihi(p.getSonAlisTarihi())
                    .sonBirimFiyat(sonFiyatMap.getOrDefault(p.getStokId(), p.getSonBirimFiyat()))
                    .adet(p.getAdet())
                    .build();
        }).collect(Collectors.toList());
    }

    /**
     * Bir stogun son 5 alis fiyatini ve trend yonunu dondurur.
     */
    @Transactional(readOnly = true)
    public StokFiyatGecmisiDTO stokFiyatGecmisi(Long stokId, Long sirketId) {
        List<StokFiyatGecmisiProjeksiyon> gecmis = faturaKalemRepository.stokFiyatGecmisi(
                stokId, sirketId, Fatura.FaturaTur.ALIS, Fatura.FaturaDurum.KESILDI);

        BigDecimal guncelFiyat = stokRepository.findById(stokId)
                .map(s -> {
                    tenantChecker.check(s.getSirketId(), "Stok");
                    if (sirketId != null && s.getSirketId() != null && !sirketId.equals(s.getSirketId())) {
                        throw new ResourceNotFoundException("Stok bu sirkete ait degil");
                    }
                    return s.getFiyat();
                })
                .orElse(null);

        List<StokFiyatGecmisiDTO.Kayit> kayitlar = gecmis.stream()
                .limit(5)
                .map(p -> StokFiyatGecmisiDTO.Kayit.builder()
                        .birimFiyat(p.getBirimFiyat())
                        .tarih(p.getTarih())
                        .faturaNumarasi(p.getFaturaNumarasi())
                        .build())
                .collect(Collectors.toList());

        String trend = "STABIL";
        if (kayitlar.size() >= 2) {
            BigDecimal ilk = kayitlar.get(kayitlar.size() - 1).getBirimFiyat();
            BigDecimal son = kayitlar.get(0).getBirimFiyat();
            if (ilk != null && son != null && ilk.compareTo(BigDecimal.ZERO) != 0) {
                int karsilastirma = son.compareTo(ilk);
                if (karsilastirma > 0) trend = "ARTIS";
                else if (karsilastirma < 0) trend = "AZALIS";
            }
        }

        return StokFiyatGecmisiDTO.builder()
                .gecmis(kayitlar)
                .guncelFiyat(guncelFiyat)
                .trend(trend)
                .build();
    }

    public FaturaDTO faturaOlustur(FaturaDTO dto, Long sirketId, Long kullaniciId, String displayName) {
        return faturaOlustur(dto, sirketId, kullaniciId, displayName, false, false);
    }

    /**
     * Sunucu içi akış: stok hareketi başka bir adımda işlenmiş fatura oluşturur
     * (örn. satınalma teslimi stoğu zaten girmiştir). İstemci bu davranışı
     * tetikleyemez; HTTP sözleşmesinde böyle bir bayrak yoktur.
     */
    public FaturaDTO faturaOlusturStokIslendi(FaturaDTO dto, Long sirketId, Long kullaniciId, String displayName) {
        return faturaOlustur(dto, sirketId, kullaniciId, displayName, true, false);
    }

    /**
     * Belge (irsaliye/sipariş) dönüşümü: kalem birim fiyatı belgede saklı anlık
     * görüntüdür ve <b>aynen</b> taşınır. Fiyat alanı boş/0 olsa bile stok kartının
     * güncel satış fiyatına düşülmez; aksi halde geçmiş tarihli belge bugünkü
     * fiyatla faturalanırdı. Yalnızca sunucu içi dönüşüm yolları kullanır.
     */
    public FaturaDTO faturaOlusturBelgeden(FaturaDTO dto, Long sirketId, Long kullaniciId, String displayName) {
        return faturaOlustur(dto, sirketId, kullaniciId, displayName, false, true);
    }

    private FaturaDTO faturaOlustur(FaturaDTO dto, Long sirketId, Long kullaniciId, String displayName,
                                    boolean stokZatenIslendi, boolean belgeFiyatiKoru) {
        log.info("Fatura oluşturuluyor - Tür: {}, sirketId: {}", dto.getTur(), sirketId);

        // Kilitli döneme ait tarihli belge oluşturulamaz.
        java.time.LocalDate faturaTarihi = dto.getTarih() != null ? dto.getTarih() : java.time.LocalDate.now();
        donemService.kilitKontrol(sirketId, faturaTarihi, "fatura oluşturma");
        String faturaMasrafMerkezi = normalizeMasrafMerkezi(dto.getMasrafMerkezi());
        Long faturaProjeId = projeDogrula(dto.getProjeId(), sirketId);

        CariHesap cariHesap = null;
        if (dto.getCariHesapId() != null) {
            cariHesap = cariHesapRepository.findById(dto.getCariHesapId())
                    .orElseThrow(() -> new ResourceNotFoundException("Cari hesap", dto.getCariHesapId()));
            tenantChecker.check(cariHesap.getSirketId(), "Cari hesap");
            if (sirketId != null && cariHesap.getSirketId() != null && !sirketId.equals(cariHesap.getSirketId())) {
                throw new ResourceNotFoundException("Cari hesap bu sirkete ait degil");
            }
            if (Boolean.FALSE.equals(cariHesap.getAktif())) {
                throw new BusinessException("Pasif cari hesap ile işlem yapılamaz: " + cariHesap.getAd());
            }
        }

        Fatura.FaturaTur tur;
        try {
            tur = Fatura.FaturaTur.valueOf(dto.getTur().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new BusinessException("Geçersiz fatura türü: " + dto.getTur());
        }
        boolean cokluOdeme = dto.getOdemeler() != null && !dto.getOdemeler().isEmpty();
        if (!cokluOdeme && "VERESIYE".equalsIgnoreCase(dto.getOdemeYontemi())) {
            if (tur != Fatura.FaturaTur.SATIS) {
                throw new BusinessException("Veresiye yalnızca satış faturalarında kullanılabilir");
            }
            if (cariHesap == null) {
                throw new BusinessException("Veresiye satış için cari hesap seçilmelidir");
            }
            if (dto.getOdenenTutar() != null && dto.getOdenenTutar().signum() > 0) {
                throw new BusinessException("Veresiye satışta peşin tahsilat alınamaz");
            }
        }

        String faturaNo = dto.getFaturaNumarasi() != null && !dto.getFaturaNumarasi().isBlank()
                ? dto.getFaturaNumarasi()
                : seriNoServisi.faturaNoUret(sirketId);

        List<Long> stokIdler = dto.getKalemler().stream()
                .map(FaturaKalemDTO::getStokId)
                .filter(id -> id != null)
                .distinct()
                .collect(Collectors.toList());
        Map<Long, Stok> stokHaritasi = stokIdler.isEmpty() ? Map.of()
                : stokRepository.findAllById(stokIdler).stream()
                        .collect(Collectors.toMap(Stok::getId, s -> s, (a, b) -> a));
        // Guvenlik: cozulen stoklarin tamami istegin sirketine ait olmalidir.
        for (Stok s : stokHaritasi.values()) {
            tenantChecker.check(s.getSirketId(), "Stok");
            if (sirketId != null && s.getSirketId() != null && !sirketId.equals(s.getSirketId())) {
                throw new ResourceNotFoundException("Stok bu sirkete ait degil");
            }
        }
        // QA-06: Taslak dahil her faturada var olmayan stok referansi reddedilir;
        // aksi halde fatura_kalem'de yetim stok_id kayitlari olusabiliyordu.
        for (FaturaKalemDTO k : dto.getKalemler()) {
            if (k.getStokId() != null && !stokHaritasi.containsKey(k.getStokId())) {
                throw new ResourceNotFoundException("Stok bulunamadı: " + k.getStokId());
            }
        }
        Map<Long, BigDecimal> agirlikHaritasi = stokHaritasi.values().stream()
                .filter(s -> s.getAgirlik() != null)
                .collect(Collectors.toMap(Stok::getId, Stok::getAgirlik));

        // Kaynak baglari (siparis/irsaliye) yalnizca ayni sirket + ayni cari ve
        // henuz faturaya baglanmamis irsaliye icin kabul edilir.
        kaynakBaglariniDogrula(dto, sirketId);

        // Kalemde iskonto belirtilmediyse kademeli iskonto motorundan oran çözülür.
        java.time.LocalDate iskontoTarihi = dto.getTarih() != null ? dto.getTarih() : LocalDate.now();
        Long cariId = cariHesap != null ? cariHesap.getId() : null;
        // Birim fiyat KDV DAHİL kabul edilir; KDV matrahtan ayrıştırılır (FaturaTutar).
        List<FaturaKalem> kalemler = new ArrayList<>();
        List<com.raspel.erp.util.FaturaTutar.Satir> satirlar = new ArrayList<>();
        List<PosKampanyaHesaplamaIstek.Kalem> kampanyaKalemleri = new ArrayList<>();
        for (FaturaKalemDTO k : dto.getKalemler()) {
            Stok kalemStok = k.getStokId() != null ? stokHaritasi.get(k.getStokId()) : null;
            // KDV oranı verilmediyse stok kartındaki oran, o da yoksa varsayılan kullanılır.
            BigDecimal kdvOrani = k.getKdvOrani() != null ? k.getKdvOrani()
                    : (kalemStok != null && kalemStok.getKdvOrani() != null ? kalemStok.getKdvOrani() : varsayilanKdvOrani);
            // Birim fiyat verilmediyse/sıfırsa stok satış fiyatı, o da yoksa stok alış fiyatı kullanılır.
            // Belge dönüşümünde (faturaOlusturBelgeden) bu yedek KAPALIDIR: fiyat belgede
            // saklı anlık görüntüdür ve 0 olsa bile güncel stok fiyatıyla değiştirilmez.
            BigDecimal birimFiyat = k.getBirimFiyat();
            if (!belgeFiyatiKoru && (birimFiyat == null || birimFiyat.signum() == 0) && kalemStok != null) {
                if (kalemStok.getSatisFiyati() != null) {
                    birimFiyat = kalemStok.getSatisFiyati();
                } else if (kalemStok.getFiyat() != null) {
                    birimFiyat = kalemStok.getFiyat();
                }
            }
            if (birimFiyat == null) birimFiyat = BigDecimal.ZERO;
            BigDecimal iskontoOrani = k.getIskontoOrani();
            if (iskontoOrani == null) {
                iskontoOrani = iskontoMotoruService.iskontoHesapla(
                        sirketId, k.getStokId(), cariId,
                        kalemStok != null ? kalemStok.getKategori() : null,
                        k.getAdet(), iskontoTarihi);
                if (iskontoOrani == null) iskontoOrani = BigDecimal.ZERO;
            }
            com.raspel.erp.util.FaturaTutar.Satir satir = com.raspel.erp.util.FaturaTutar.satir(
                    birimFiyat, k.getAdet(), iskontoOrani, kdvOrani);
            satirlar.add(satir);
            kampanyaKalemleri.add(PosKampanyaHesaplamaIstek.Kalem.builder()
                    .stokId(k.getStokId()).adet(k.getAdet())
                    .birimFiyat(birimFiyat).kdvOrani(kdvOrani).build());
            kalemler.add(FaturaKalem.builder()
                    .aciklama(k.getAciklama())
                    .adet(k.getAdet())
                    .birimFiyat(birimFiyat)
                    .kdvOrani(kdvOrani)
                    .iskontoOrani(iskontoOrani)
                    .tutar(satir.brut())
                    .stokId(k.getStokId())
                    .agirlik(k.getStokId() != null ? agirlikHaritasi.get(k.getStokId()) : null)
                    .build());
        }

        // Genel iskonto: oncelik genelIskontoTutari, yoksa (POS) indirim alani.
        BigDecimal manuelIndirim = dto.getGenelIskontoTutari() != null ? dto.getGenelIskontoTutari()
                : (dto.getIndirim() != null ? dto.getIndirim() : BigDecimal.ZERO);
        if (manuelIndirim.signum() < 0) {
            throw new BusinessException("İndirim negatif olamaz");
        }
        BigDecimal kampanyaIndirimi = BigDecimal.ZERO;
        BigDecimal hediyeCekiTutari = BigDecimal.ZERO;
        String hediyeCekiKodu = null;
        // POS kampanya/indirim motoru: yalnizca POS'un acikca istedigi satis
        // faturalarinda calisir; tutarlar istemciden degil sunucuda hesaplanir.
        if (tur == Fatura.FaturaTur.SATIS && Boolean.TRUE.equals(dto.getKampanyaUygula())) {
            PosKampanyaHesaplamaIstek hesapIstek = PosKampanyaHesaplamaIstek.builder()
                    .kalemler(kampanyaKalemleri)
                    .kuponKodu(dto.getKuponKodu())
                    .hediyeCekiKodu(dto.getHediyeCekiKodu())
                    .manuelIndirim(manuelIndirim)
                    .cariHesapId(cariHesap != null ? cariHesap.getId() : null)
                    .build();
            PosKampanyaHesaplamaDTO hesap = posKampanyaMotoruService.hesapla(sirketId, hesapIstek);
            if (dto.getKuponKodu() != null && !dto.getKuponKodu().isBlank()) {
                PosKampanyaHesaplamaDTO.KuponSonuc kupon = hesap.getKupon();
                if (kupon == null || !kupon.isGecerli() || !kupon.isUygulandi()) {
                    throw new BusinessException(kupon != null && kupon.getMesaj() != null
                            ? kupon.getMesaj() : "Kupon bu sepet için geçerli değil");
                }
            }
            if (hesap.isYoneticiOnayiGerekli()
                    && !posKampanyaMotoruService.yoneticiOnayiDogrula(sirketId, dto.getYoneticiOnayToken())) {
                throw new BusinessException("Manuel indirim yönetici onay eşiğini aşıyor. Yönetici onayı gerekli.");
            }
            kampanyaIndirimi = hesap.getKampanyaIndirimi() != null
                    ? hesap.getKampanyaIndirimi().max(BigDecimal.ZERO) : BigDecimal.ZERO;
            manuelIndirim = hesap.getManuelIndirim() != null
                    ? hesap.getManuelIndirim().max(BigDecimal.ZERO) : BigDecimal.ZERO;
            if (dto.getHediyeCekiKodu() != null && !dto.getHediyeCekiKodu().isBlank()) {
                PosKampanyaHesaplamaDTO.HediyeCekiSonuc cek = hesap.getHediyeCeki();
                if (cek == null || !cek.isGecerli()) {
                    throw new BusinessException(cek != null && cek.getMesaj() != null
                            ? cek.getMesaj() : "Hediye çeki geçersiz");
                }
                BigDecimal brutToplamHesap = satirlar.stream()
                        .map(com.raspel.erp.util.FaturaTutar.Satir::brut)
                        .reduce(BigDecimal.ZERO, BigDecimal::add);
                BigDecimal kalanHesap = brutToplamHesap.subtract(kampanyaIndirimi)
                        .subtract(manuelIndirim).max(BigDecimal.ZERO);
                BigDecimal ustSinir = kalanHesap.min(cek.getKullanilacakTutar() != null
                        ? cek.getKullanilacakTutar() : BigDecimal.ZERO);
                hediyeCekiTutari = hediyeCekiService.kullan(
                        dto.getHediyeCekiKodu(), sirketId, ustSinir);
                hediyeCekiKodu = dto.getHediyeCekiKodu().trim().toUpperCase(java.util.Locale.ROOT);
            }
        }
        BigDecimal sadakatKullanilan = BigDecimal.ZERO;
        BigDecimal sadakatKazanilan = BigDecimal.ZERO;
        boolean kesilecekFatura = dto.getDurum() != null
                && "KESILDI".equalsIgnoreCase(dto.getDurum().trim());
        if (tur == Fatura.FaturaTur.SATIS && Boolean.TRUE.equals(dto.getKampanyaUygula())
                && kesilecekFatura) {
            if ("VERESIYE".equalsIgnoreCase(dto.getOdemeYontemi()) && cariHesap == null) {
                throw new BusinessException("Veresiye satış için cari hesap seçilmelidir");
            }
            if (cariHesap != null && dto.getSadakatKullanPuan() != null
                    && dto.getSadakatKullanPuan().signum() > 0) {
                BigDecimal brutHesap = satirlar.stream()
                        .map(com.raspel.erp.util.FaturaTutar.Satir::brut)
                        .reduce(BigDecimal.ZERO, BigDecimal::add);
                BigDecimal kalanPuan = brutHesap.subtract(kampanyaIndirimi).subtract(manuelIndirim)
                        .subtract(hediyeCekiTutari).max(BigDecimal.ZERO);
                BigDecimal istek = dto.getSadakatKullanPuan().min(kalanPuan);
                if (istek.signum() > 0) {
                    sadakatKullanilan = sadakatService.puanKullan(cariHesap.getId(), istek,
                        "Satış faturası puan kullanımı", "FATURA", null);
                }
            }
        }
        BigDecimal genelIskonto = manuelIndirim.add(kampanyaIndirimi)
                .add(hediyeCekiTutari).add(sadakatKullanilan);
        com.raspel.erp.util.FaturaTutar.Belge belge = com.raspel.erp.util.FaturaTutar.belge(satirlar, genelIskonto);
        BigDecimal araToplam = belge.araToplam();
        BigDecimal kdv = belge.kdv();
        BigDecimal genelToplam = belge.genelToplam();
        if (tur == Fatura.FaturaTur.SATIS && Boolean.TRUE.equals(dto.getKampanyaUygula())
                && kesilecekFatura && cariHesap != null && genelToplam.signum() > 0) {
            // Sade sadakat: her 10 TL net satış için 1 puan (indirimler sonrası toplam).
            sadakatKazanilan = sadakatService.puanKazandir(cariHesap.getId(), genelToplam,
                    "Satış faturası puan kazancı", "FATURA", null);
        }

        BigDecimal degisimKrediTutari = BigDecimal.ZERO;
        Long kullanilanDegisimKrediId = null;
        if (tur == Fatura.FaturaTur.SATIS && kesilecekFatura && dto.getDegisimKrediId() != null) {
            if (cariHesap == null) {
                throw new BusinessException("Değişim kredisi için cari hesap seçilmelidir");
            }
            if (degisimKrediService == null) {
                throw new BusinessException("Değişim kredisi servisi kullanılamıyor");
            }
            DegisimKrediDTO krediSonuc = degisimKrediService.kullan(
                    dto.getDegisimKrediId(), cariHesap.getId(), sirketId, genelToplam);
            degisimKrediTutari = krediSonuc != null && krediSonuc.getUygulananTutar() != null
                    ? krediSonuc.getUygulananTutar() : BigDecimal.ZERO;
            if (degisimKrediTutari.signum() > 0) kullanilanDegisimKrediId = dto.getDegisimKrediId();
        }

        if (!cokluOdeme && cariHesap != null && Boolean.TRUE.equals(dto.getKampanyaUygula())
                && "VERESIYE".equalsIgnoreCase(dto.getOdemeYontemi())
                && dto.getOdenenTutar() != null && dto.getOdenenTutar().signum() > 0) {
            throw new BusinessException("Veresiye satışta peşin tahsilat alınamaz");
        }

        BigDecimal krediSonrasiKalan = genelToplam.subtract(degisimKrediTutari).max(BigDecimal.ZERO);
        BigDecimal nakitOdenen;
        BigDecimal odenenTutar;
        BigDecimal kalanTutar;
        // Ödeme durumu her zaman hesaplanır; istemciden gelen değere güvenilmez.
        String odemeDurumu;
        String odemeYontemiSonuc;
        List<FaturaOdemeDTO> odemeSatirlari;
        if (cokluOdeme) {
            odemeSatirlari = OdemeTenderHesaplayici.normalize(
                    dto.getOdemeler(), tur == Fatura.FaturaTur.SATIS, cariHesap != null, krediSonrasiKalan);
            OdemeTenderHesaplayici.Ozet ozet = OdemeTenderHesaplayici.ozetle(
                    odemeSatirlari, genelToplam, degisimKrediTutari);
            odenenTutar = ozet.odenenTutar();
            kalanTutar = ozet.kalanTutar();
            odemeDurumu = ozet.odemeDurumu();
            odemeYontemiSonuc = ozet.odemeYontemi();
            nakitOdenen = ozet.nakitOdenen();
        } else {
            nakitOdenen = dto.getOdenenTutar() != null ? dto.getOdenenTutar() : BigDecimal.ZERO;
            if (nakitOdenen.signum() < 0) nakitOdenen = BigDecimal.ZERO;
            nakitOdenen = nakitOdenen.min(krediSonrasiKalan);
            odenenTutar = nakitOdenen.add(degisimKrediTutari).min(genelToplam);
            kalanTutar = genelToplam.subtract(odenenTutar);
            odemeDurumu = kalanTutar.compareTo(BigDecimal.ZERO) <= 0 ? "ODENDI"
                    : odenenTutar.compareTo(BigDecimal.ZERO) > 0 ? "KISMI_ODENDI" : "ODENMEDI";
            odemeYontemiSonuc = dto.getOdemeYontemi();
            odemeSatirlari = List.of();
        }

        Fatura.FaturaDurum faturaDurum;
        try {
            faturaDurum = dto.getDurum() != null
                    ? Fatura.FaturaDurum.valueOf(dto.getDurum().toUpperCase())
                    : Fatura.FaturaDurum.TASLAK;
        } catch (IllegalArgumentException e) {
            throw new BusinessException("Geçersiz durum: " + dto.getDurum());
        }

        // POS terminali: kart tahsilatının geçtiği terminal kaydedilir; komisyon terminal
        // oranından hesaplanır ve tutar bankaya doğrudan aktarılmaz (POS gün sonu net aktarır).
        Long posTerminaliId = dto.getPosTerminaliId();
        String posAd = null;
        BigDecimal komisyonTutar = dto.getKomisyonTutar();
        String taksitKurumFatura = dto.getTaksitKurum();
        BigDecimal taksitTutarFatura = dto.getTaksitTutar();
        Long kasaIdFatura = dto.getKasaId();
        Long bankaIdFatura = dto.getBankaId();
        if (cokluOdeme) {
            // Karma ödeme: her tender satırının POS/kasa/banka çözümlemesi ve komisyonu.
            tenderHesaplariCoz(odemeSatirlari, dto, sirketId);
            posTerminaliId = null;
            posAd = null;
            komisyonTutar = BigDecimal.ZERO;
            taksitKurumFatura = null;
            taksitTutarFatura = null;
            kasaIdFatura = null;
            bankaIdFatura = null;
            for (FaturaOdemeDTO satir : odemeSatirlari) {
                if (satir.getKomisyonTutar() != null && satir.getKomisyonTutar().signum() > 0) {
                    komisyonTutar = komisyonTutar.add(satir.getKomisyonTutar());
                }
                if (satir.getPosTerminaliId() != null && posTerminaliId == null) {
                    posTerminaliId = satir.getPosTerminaliId();
                    posAd = satir.getPosAd();
                }
                if (kasaIdFatura == null && satir.getKasaId() != null) kasaIdFatura = satir.getKasaId();
                if (bankaIdFatura == null && satir.getBankaId() != null) bankaIdFatura = satir.getBankaId();
                if (taksitKurumFatura == null && "TAKSIT".equals(satir.getOdemeYontemi())) {
                    taksitKurumFatura = satir.getTaksitKurum();
                    taksitTutarFatura = satir.getTaksitTutar();
                }
            }
            if (komisyonTutar.signum() == 0) komisyonTutar = null;
        } else if (posTerminaliId != null) {
            final Long secilenPosId = posTerminaliId;
            var pos = posTerminaliRepository.findById(secilenPosId)
                    .orElseThrow(() -> new ResourceNotFoundException("POS Terminali", secilenPosId));
            if (pos.getSirketId() != null && sirketId != null && !pos.getSirketId().equals(sirketId)) {
                throw new BusinessException("POS terminali bu şirkete ait değil");
            }
            posAd = pos.getAd();
            if (komisyonTutar == null && pos.getKomisyonOrani() != null && odenenTutar.signum() > 0) {
                komisyonTutar = odenenTutar
                        .multiply(pos.getKomisyonOrani())
                        .divide(BigDecimal.valueOf(100), 2, java.math.RoundingMode.HALF_UP);
            }
        }

        Long faturaSubeId = faturaSubeIdCoz(dto, null);
        Fatura fatura = Fatura.builder()
                .subeId(faturaSubeId)
                .faturaNumarasi(faturaNo)
                .tarih(dto.getTarih() != null ? dto.getTarih() : LocalDate.now())
                .vadeTarihi(vadeTarihiHesapla(dto, cariHesap))
                .tur(tur)
                .durum(faturaDurum)
                .cariHesap(cariHesap)
                .aciklama(dto.getAciklama())
                .araToplam(araToplam)
                .kdv(kdv)
                .genelToplam(genelToplam)
                .genelIskontoTutari(genelIskonto)
                .kampanyaIndirimi(kampanyaIndirimi)
                .hediyeCekiKodu(hediyeCekiKodu)
                .hediyeCekiTutari(hediyeCekiTutari)
                .sadakatKullanilanPuan(sadakatKullanilan)
                .sadakatKazanilanPuan(sadakatKazanilan)
                .degisimKrediId(kullanilanDegisimKrediId)
                .degisimKrediTutari(degisimKrediTutari)
                .odemeDurumu(odemeDurumu)
                .odenenTutar(odenenTutar)
                .kalanTutar(kalanTutar)
                .masrafMerkezi(faturaMasrafMerkezi)
                .projeId(faturaProjeId)
                .sirketId(sirketId)
                .olusturanKullaniciId(kullaniciId)
                .olusturanKullaniciAdi(displayName)
                .stokIslendi(stokZatenIslendi)
                .satinalmaSiparisId(dto.getSatinalmaSiparisId())
                .teslimEden(dto.getTeslimEden())
                .teslimDurumu(dto.getTeslimDurumu() != null ? dto.getTeslimDurumu() : "BEKLIYOR")
                .teslimNotu(dto.getTeslimNotu())
                .teslimFotograf(dto.getTeslimFotograf())
                .depoId(dto.getDepoId())
                .paraBirimi(dto.getParaBirimi() != null ? dto.getParaBirimi() : "TRY")
                .kur(kurCoz(dto))
                .odemeYontemi(odemeYontemiSonuc)
                .taksitKurum(taksitKurumFatura)
                .taksitTutar(taksitTutarFatura)
                .kasaId(kasaIdFatura)
                .bankaId(bankaIdFatura)
                .kartaBankaAktar(dto.getKartaBankaAktar())
                .posTerminaliId(posTerminaliId)
                .posAd(posAd)
                .komisyonTutar(komisyonTutar)
                .valorTarihi(dto.getValorTarihi())
                .irsaliyeId(dto.getIrsaliyeId())
                .siparisId(dto.getSiparisId())
                .build();

        kalemler.forEach(k -> k.setFatura(fatura));
        fatura.setKalemler(kalemler);

        // Kredi limiti sunucu tarafında zorlanır: açık hesap satışında müşterinin borcu
        // (negatif bakiye) + faturanın kalanı limiti aşamaz. Aşım yalnızca açık onay
        // bayrağı ile geçilebilir; bu durumda denetim izi için uyarı loglanır.
        if (tur == Fatura.FaturaTur.SATIS && faturaDurum == Fatura.FaturaDurum.KESILDI
                && cariHesap != null && cariHesap.getKrediLimiti() != null
                && cariHesap.getKrediLimiti().signum() > 0) {
            if (Boolean.TRUE.equals(dto.getKrediLimitiGormezdenGel())) {
                log.warn("Kredi limiti onayla aşılıyor: cari={}, kullanıcı={}, limit={}",
                        cariHesap.getId(), kullaniciId, cariHesap.getKrediLimiti());
                if (istisnaOlayYayinlayici != null && sirketId != null) {
                    BigDecimal kalanTLOnay = tlKarsiliginaCevir(fatura, kalanTutar);
                    BigDecimal mevcutBakiyeOnay = cariHesap.getBakiye() != null
                            ? cariHesap.getBakiye() : BigDecimal.ZERO;
                    BigDecimal mevcutBorcOnay = mevcutBakiyeOnay.signum() < 0
                            ? mevcutBakiyeOnay.negate() : BigDecimal.ZERO;
                    BigDecimal projeBorcOnay = mevcutBorcOnay.add(kalanTLOnay);
                    if (projeBorcOnay.compareTo(cariHesap.getKrediLimiti()) > 0) {
                        istisnaOlayYayinlayici.krediLimitiAsimi(sirketId, cariHesap.getId(), cariHesap.getAd(),
                                mevcutBorcOnay, cariHesap.getKrediLimiti(),
                                projeBorcOnay.subtract(cariHesap.getKrediLimiti()), projeBorcOnay,
                                "FATURA", null, fatura.getFaturaNumarasi(), "ONAYLI_ASIM", kullaniciId);
                    }
                }
            } else {
                BigDecimal kalanTL = tlKarsiliginaCevir(fatura, kalanTutar);
                BigDecimal mevcutBakiye = cariHesap.getBakiye() != null
                        ? cariHesap.getBakiye() : BigDecimal.ZERO;
                BigDecimal yeniBakiye = mevcutBakiye.subtract(kalanTL);
                BigDecimal borc = yeniBakiye.signum() < 0 ? yeniBakiye.negate() : BigDecimal.ZERO;
                if (borc.compareTo(cariHesap.getKrediLimiti()) > 0) {
                    BigDecimal mevcutBorc = mevcutBakiye.signum() < 0
                            ? mevcutBakiye.negate() : BigDecimal.ZERO;
                    if (istisnaOlayYayinlayici != null && sirketId != null) {
                        BigDecimal limit = cariHesap.getKrediLimiti();
                        istisnaOlayYayinlayici.krediLimitiAsimi(sirketId, cariHesap.getId(), cariHesap.getAd(),
                                mevcutBorc, limit, borc.subtract(limit), borc,
                                "FATURA", null, fatura.getFaturaNumarasi(), "ENGELLENDI", kullaniciId);
                    }
                    throw new BusinessException("KREDI_LIMITI", "Kredi limiti aşıldı: " + cariHesap.getAd()
                            + " - Mevcut borç: " + mevcutBorc
                            + " TL, bu fatura ile: " + borc
                            + " TL, limit: " + cariHesap.getKrediLimiti()
                            + " TL. Devam etmek için kredi limiti onayı gerekir.");
                }
            }
        }

        Fatura kaydedilen = faturaRepository.save(fatura);
        if (istisnaOlayYayinlayici != null && kaydedilen != null && kaydedilen.getId() != null
                && tur == Fatura.FaturaTur.SATIS && faturaDurum == Fatura.FaturaDurum.KESILDI) {
            final Long istisnaSirketId = sirketId;
            final Long istisnaFaturaId = kaydedilen.getId();
            final Long istisnaKullaniciId = kullaniciId;
            com.raspel.erp.support.AfterCommitExecutor.calistir(() ->
                    istisnaOlayYayinlayici.yuksekIskontoKontrol(istisnaSirketId, istisnaFaturaId, istisnaKullaniciId));
        }

        if (cokluOdeme) {
            List<FaturaOdeme> odemeKayitlari = new ArrayList<>();
            for (FaturaOdemeDTO satir : odemeSatirlari) {
                odemeKayitlari.add(FaturaOdeme.builder()
                        .faturaId(kaydedilen.getId())
                        .sirketId(sirketId)
                        .sira(satir.getSira())
                        .odemeYontemi(satir.getOdemeYontemi())
                        .tutar(satir.getTutar())
                        .kasaId(satir.getKasaId())
                        .bankaId(satir.getBankaId())
                        .posTerminaliId(satir.getPosTerminaliId())
                        .posAd(satir.getPosAd())
                        .taksitKurum(satir.getTaksitKurum())
                        .taksitTutar(satir.getTaksitTutar())
                        .taksitSayisi(satir.getTaksitSayisi())
                        .periyotAy(satir.getPeriyotAy())
                        .komisyonTutar(satir.getKomisyonTutar())
                        .valorTarihi(satir.getValorTarihi())
                        .aciklama(satir.getAciklama())
                        .build());
            }
            if (faturaOdemeRepository != null) {
                faturaOdemeRepository.saveAll(odemeKayitlari);
            }
        }

        faturaGecmisService.kaydet(kaydedilen, FaturaGecmisService.OLUSTUR,
                "Fatura oluşturuldu (" + kaydedilen.getDurum() + ")",
                null, faturaGecmisService.snapshot(kaydedilen));

        if (faturaDurum == Fatura.FaturaDurum.KESILDI) {
            // İrsaliye zaten stok çıkışı yaptıysa fatura tekrar düşmemeli (çift düşüm önlenir).
            if (stokZatenIslendi) {
                log.info("Fatura #{} için stok işlenmedi (stok başka adımda işlendi)", fatura.getFaturaNumarasi());
            } else if (!irsaliyeStokDurumu.stokIslenmis(dto.getIrsaliyeId())) {
                List<Long> kritik = stokHareketleriIsle(fatura, stokYonu(tur), "Fatura #" + fatura.getFaturaNumarasi());
                if (tur == Fatura.FaturaTur.SATIS) {
                    kritikStokUyarisiGonder(kritik, sirketId);
                }
            } else {
                log.info("Fatura #{} irsaliye #{} üzerinden oluşturuldu; stok hareketi irsaliyede yapıldığı için tekrar düşülmedi",
                        fatura.getFaturaNumarasi(), dto.getIrsaliyeId());
            }
            cariBakiyeGuncelle(fatura, false);

            // Muhasebe entegrasyonu (iskelet): satış/alış faturası yevmiye fişi üretir.
            // Hata iş akışını bloklamaz; OtomatikMuhasebeService içinde loglanır.
            if (kaydedilen.getSirketId() != null) {
                if (tur == Fatura.FaturaTur.SATIS) {
                    otomatikMuhasebeService.satisFaturaIsle(kaydedilen);
                } else if (tur == Fatura.FaturaTur.ALIS) {
                    otomatikMuhasebeService.alisFaturaIsle(kaydedilen);
                }
            }
        }

        // E-posta, DB transaction'ı commit edildikten SONRA gönderilir; boylece SMTP
        // gecikmesi transaction'i/kilitleri acik tutmaz. (Testte aktif transaction
        // yoksa AfterCommitExecutor gorevi hemen calistirir.)
        // Yalnizca KESILDI durumundaki faturalarda ve isteniyorsa gonderilir; TASLAK/TEKLIF
        // icin musteriye e-posta gitmez (yanlislikla kesilmemis belge bildirilmez).
        String emailGonderimDurumu = null;
        boolean emailIsteniyor = !Boolean.FALSE.equals(dto.getEmailGonder())
                && faturaDurum == Fatura.FaturaDurum.KESILDI;
        if (emailIsteniyor && sirketId != null && cariHesap != null && cariHesap.getEmail() != null && !cariHesap.getEmail().isBlank()) {
            final String[] durum = new String[1];
            final String emailAdres = cariHesap.getEmail();
            final String emailFaturaNo = faturaNo;
            final String emailTutar = genelToplam.toString();
            com.raspel.erp.support.AfterCommitExecutor.calistir(() -> {
                boolean gonderildi = emailService.faturaBildirimiGonder(emailAdres, emailFaturaNo, emailTutar);
                durum[0] = gonderildi ? "GONDERILDI" : "GONDERILEMEDI";
                if (!gonderildi) {
                    log.warn("Fatura bildirim e-postası gönderilemedi (SMTP yapılandırılmamış veya hata): {}", emailFaturaNo);
                }
            });
            emailGonderimDurumu = durum[0] != null ? durum[0] : "GONDERILIYOR";
        }

        log.info("Fatura oluşturuldu - No: {}, ID: {}", faturaNo, kaydedilen.getId());
        if (sirketId != null) {
            Long bildirimSirketId = sirketId;
            String bildirimCariAd = cariHesap != null ? cariHesap.getAd() : null;
            java.math.BigDecimal bildirimTutar = genelToplam;
            com.raspel.erp.support.AfterCommitExecutor.calistir(() -> bildirimService.bildirimGonder(bildirimSirketId, "FATURA",
                    "Yeni Fatura: " + faturaNo,
                    "Tutar: " + bildirimTutar + " ₺" + (bildirimCariAd != null ? " - " + bildirimCariAd : ""),
                    displayName));
        }

        // Tahsilat/ödeme yapılmışsa seçili hesaba işle (kasa öncelikli).
        // Satışta tahsilat hesaba GİRİŞ, alışta tedarikçiye ödeme ÇIKIŞ olarak yazılır.
        // Karma ödemede her tender kendi kasa/banka/POS hesabına yazılır.
        if (cokluOdeme) {
            for (FaturaOdemeDTO satir : odemeSatirlari) {
                tenderHareketiYaz(kaydedilen, satir, tahsilatGirisiMi(kaydedilen));
            }
        } else if (nakitOdenen.compareTo(BigDecimal.ZERO) > 0) {
            hesabaYaz(kaydedilen, nakitOdenen, tahsilatGirisiMi(kaydedilen));
        }

        // TAKSİT satışı: kalan tutar için taksit planı oluştur (nakit/banka hareketi yoktur).
        // Karma ödemede TAKSIT tenderi tahsil edilmiş sayılır ve ayrıca plan üretilmez.
        if (!cokluOdeme && "TAKSIT".equalsIgnoreCase(kaydedilen.getOdemeYontemi())
                && cariHesap != null && kalanTutar.compareTo(BigDecimal.ZERO) > 0) {
            int taksitSayisi = dto.getTaksitSayisi() != null && dto.getTaksitSayisi() > 0 ? dto.getTaksitSayisi() : 1;
            taksitService.planOlustur(com.raspel.erp.dto.finans.TaksitPlanDTO.builder()
                    .cariId(cariHesap.getId())
                    .toplamTutar(kalanTutar)
                    .taksitSayisi(taksitSayisi)
                    .periyotAy(dto.getPeriyotAy())
                    .kurum(dto.getTaksitKurum())
                    .faturaId(kaydedilen.getId())
                    .baslangicTarihi(kaydedilen.getVadeTarihi())
                    .aciklama("Fatura " + kaydedilen.getFaturaNumarasi())
                    .build(), sirketId);
        }

        FaturaDTO sonuc = entityDTOyeCevir(kaydedilen);
        sonuc.setEmailGonderimDurumu(emailGonderimDurumu);
        dashboardYayinService.yayinla(sirketId, "FATURA", "Yeni fatura: " + faturaNo);
        return sonuc;
    }

    /**
     * Peşin ödemenin kasa/banka yönünü belirler: satışta tahsilat (GİRİŞ), alışta
     * tedarikçiye ödeme (ÇIKIŞ). Fatura türü ALIS değilse satış kabul edilir.
     */
    private boolean tahsilatGirisiMi(Fatura fatura) {
        return fatura.getTur() != Fatura.FaturaTur.ALIS;
    }

    /**
     * Faturaya bağlı peşin tahsilat/ödemeyi seçili hesaba (kasa öncelikli) yazar.
     * Tutar fatura para birimindedir; kasa/banka TL tutulduğu için kayıt kuruyla
     * TL karşılığına çevrilir (cari bakiyedeki çevrimle aynı kur).
     *
     * @param giris true ise hesaba para girer (tahsilat), false ise çıkar (ödeme)
     */
    private void hesabaYaz(Fatura fatura, BigDecimal tutar, boolean giris) {
        if (tutar == null || tutar.signum() <= 0) return;
        BigDecimal tlTutar = tlKarsiliginaCevir(fatura, tutar);
        if (tlTutar == null || tlTutar.signum() <= 0) return;
        // Kasa/banka bakiyesi 2 haneli TL tutulur; döviz çevrimi kuruş hassasiyetinde yuvarlanır.
        tlTutar = tlTutar.setScale(2, RoundingMode.HALF_UP);
        if (fatura.getKasaId() != null) {
            kasaHareketiYaz(fatura, fatura.getKasaId(), tlTutar, giris,
                    "FATURA", hesapAciklamasi(fatura, giris));
        } else if (fatura.getBankaId() != null && fatura.getPosTerminaliId() == null) {
            // HAVALE ve (POS gün sonu dışı) KART tahsilatı banka hesabına aktarılır.
            // POS terminaline bağlı kart satışı bekler: tutar POS gün sonunda komisyon
            // düşülerek bankaya aktarılır; burada bankaya yazılırsa çift giriş olur.
            bankaHareketiYaz(fatura, fatura.getBankaId(), tlTutar, giris,
                    "FATURA", hesapAciklamasi(fatura, giris));
        }
    }

    /**
     * Karma ödeme tenderlarının hesap alanlarını çözer: satırda hesap seçilmemişse
     * üst düzey (geriye uyumlu) fatura alanlarından yönteme göre yedek alınır.
     * POS terminaline bağlı satırlarda terminal doğrulanır, adı ve komisyonu hesaplanır.
     */
    private void tenderHesaplariCoz(List<FaturaOdemeDTO> satirlar, FaturaDTO dto, Long sirketId) {
        Map<Long, com.raspel.erp.entity.finans.PosTerminali> posCache = new HashMap<>();
        for (FaturaOdemeDTO s : satirlar) {
            String yontem = s.getOdemeYontemi();
            if ("VERESIYE".equals(yontem)) continue;
            if (s.getKasaId() == null && s.getBankaId() == null && s.getPosTerminaliId() == null) {
                if ("NAKIT".equals(yontem) || "TAKSIT".equals(yontem)) {
                    if (dto.getKasaId() != null || (dto.getBankaId() != null && dto.getPosTerminaliId() == null)) {
                        s.setKasaId(dto.getKasaId());
                        s.setBankaId(dto.getBankaId());
                    }
                    s.setPosTerminaliId(dto.getPosTerminaliId());
                } else if ("HAVALE".equals(yontem)) {
                    s.setKasaId(dto.getKasaId() != null ? dto.getKasaId() : null);
                    s.setBankaId(dto.getBankaId());
                    s.setPosTerminaliId(dto.getPosTerminaliId() != null && dto.getKasaId() != null
                            ? null : dto.getPosTerminaliId());
                } else { // KART
                    s.setKasaId(dto.getKasaId());
                    s.setBankaId(dto.getBankaId());
                    s.setPosTerminaliId(dto.getPosTerminaliId());
                }
            }
            if (s.getPosTerminaliId() != null) {
                Long posId = s.getPosTerminaliId();
                var pos = posCache.computeIfAbsent(posId, id -> posTerminaliRepository.findById(id).orElse(null));
                if (pos == null) throw new ResourceNotFoundException("POS Terminali", posId);
                if (pos.getSirketId() != null && sirketId != null && !pos.getSirketId().equals(sirketId)) {
                    throw new BusinessException("POS terminali bu şirkete ait değil");
                }
                s.setPosAd(pos.getAd());
                if (s.getKomisyonTutar() == null && pos.getKomisyonOrani() != null) {
                    s.setKomisyonTutar(s.getTutar().multiply(pos.getKomisyonOrani())
                            .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP));
                }
            }
            if ("TAKSIT".equals(yontem)) {
                if (s.getTaksitKurum() == null) s.setTaksitKurum(dto.getTaksitKurum());
                if (s.getTaksitSayisi() == null) s.setTaksitSayisi(dto.getTaksitSayisi());
                if (s.getPeriyotAy() == null) s.setPeriyotAy(dto.getPeriyotAy());
                if (s.getTaksitTutar() == null && s.getTaksitSayisi() != null && s.getTaksitSayisi() > 0) {
                    s.setTaksitTutar(s.getTutar().divide(BigDecimal.valueOf(s.getTaksitSayisi()),
                            2, RoundingMode.HALF_UP));
                }
            }
        }
    }

    /**
     * Tek bir tender satırının kasa/banka hareketini yazar. VERESIYE ve POS
     * terminaline bağlı kart/taksit satırları anlık kasa/banka hareketi üretmez
     * (POS gün sonu aktarımı bekler).
     */
    private void tenderHareketiYaz(Fatura fatura, FaturaOdemeDTO satir, boolean giris) {
        if (satir == null || satir.getTutar() == null || satir.getTutar().signum() <= 0) return;
        String yontem = satir.getOdemeYontemi();
        if ("VERESIYE".equals(yontem)) return;
        BigDecimal tlTutar = tlKarsiliginaCevir(fatura, satir.getTutar());
        if (tlTutar == null || tlTutar.signum() <= 0) return;
        tlTutar = tlTutar.setScale(2, RoundingMode.HALF_UP);
        String aciklama = hesapAciklamasi(fatura, giris) + " (" + yontem + ")";
        if (satir.getKasaId() != null) {
            kasaHareketiYaz(fatura, satir.getKasaId(), tlTutar, giris, "FATURA", aciklama);
        } else if (satir.getBankaId() != null && satir.getPosTerminaliId() == null) {
            bankaHareketiYaz(fatura, satir.getBankaId(), tlTutar, giris, "FATURA", aciklama);
        }
    }

    private String hesapAciklamasi(Fatura fatura, boolean giris) {
        return (giris ? "Satış: " : "Alış ödemesi: ") + fatura.getFaturaNumarasi();
    }

    /**
     * Kasa hareketi yazar: kilitleme + tenant kontrolü + bakiye düzeltmesi.
     * Tutar TL'dir (döviz çevrimi çağıran katmanda yapılır).
     */
    private void kasaHareketiYaz(Fatura fatura, Long kasaId, BigDecimal tlTutar, boolean giris,
                                 String kaynakTip, String aciklama) {
        Kasa kasa = kasaRepository.findByIdForUpdate(kasaId)
                .orElseThrow(() -> new BusinessException("Kasa bulunamadı: " + kasaId));
        tenantChecker.check(kasa.getSirketId(), "Kasa");
        dovizKurYardimcisi.tryHesapZorunlu(kasa, "fatura peşin ödeme/tahsilat");
        BigDecimal mevcut = kasa.getBakiye() != null ? kasa.getBakiye() : BigDecimal.ZERO;
        kasa.setBakiye(giris ? mevcut.add(tlTutar) : mevcut.subtract(tlTutar));
        kasaRepository.save(kasa);
        kasaHareketRepository.save(KasaHareket.builder()
                .kasa(kasa)
                .tur(giris ? "GELIR" : "GIDER")
                .tutar(tlTutar)
                .hareketTarihi(fatura.getTarih() != null ? fatura.getTarih() : LocalDate.now())
                .aciklama(aciklama)
                .faturaId(fatura.getId())
                .kaynakTip(kaynakTip)
                .build());
    }

    /**
     * Banka hareketi yazar: kilitleme + tenant kontrolü + bakiye düzeltmesi.
     * Tutar TL'dir; giriş alacak, çıkış borç tarafına yazılır.
     */
    private void bankaHareketiYaz(Fatura fatura, Long bankaId, BigDecimal tlTutar, boolean giris,
                                  String kaynakTip, String aciklama) {
        com.raspel.erp.entity.finans.Banka banka = bankaRepository.findByIdForUpdate(bankaId)
                .orElseThrow(() -> new BusinessException("Banka bulunamadı: " + bankaId));
        tenantChecker.check(banka.getSirketId(), "Banka");
        dovizKurYardimcisi.tryHesapZorunlu(banka, "fatura peşin ödeme/tahsilat");
        BigDecimal mevcut = banka.getBakiye() != null ? banka.getBakiye() : BigDecimal.ZERO;
        banka.setBakiye(giris ? mevcut.add(tlTutar) : mevcut.subtract(tlTutar));
        bankaRepository.save(banka);
        bankaHareketiRepository.save(com.raspel.erp.entity.finans.BankaHareketi.builder()
                .bankaId(banka.getId())
                .tarih(fatura.getTarih() != null ? fatura.getTarih() : LocalDate.now())
                .aciklama(aciklama)
                .borc(giris ? BigDecimal.ZERO : tlTutar)
                .alacak(giris ? tlTutar : BigDecimal.ZERO)
                .bakiye(banka.getBakiye())
                .eslestirildi(false)
                .sirketId(fatura.getSirketId())
                .kaynakFaturaId(fatura.getId())
                .kaynakTip(kaynakTip)
                .build());
    }

    /**
     * Faturaya ait peşin tahsilat/ödeme (odenenTutar) için kasa/banka hareketini bir kez
     * kaydeder. İptal ters kayıtları da aynı faturaya bağlı olduğu için "kayıt var mı"
     * yerine NET etki kontrol edilir: net sıfırdan farklıysa (satışta artı, alışta eksi)
     * hareket zaten vardır. Böylece iptalden geri alınan faturada peşin tahsilat
     * yeniden kaydedilir, mükerrer kayıt oluşmaz.
     */
    private void tahsilatKaydetGerekirse(Fatura fatura) {
        if (fatura.getId() == null) return;
        List<FaturaOdeme> odemeler = faturaOdemeRepository != null
                ? faturaOdemeRepository.findByFaturaIdOrderBySiraAsc(fatura.getId()) : List.of();
        if (odemeler != null && !odemeler.isEmpty()) {
            // Karma ödeme: iptalden geri alınan faturada tender bazında yeniden yazılır.
            if (kasaNetEtkisi(fatura).signum() != 0 || bankaNetEtkisi(fatura).signum() != 0) return;
            for (FaturaOdeme o : odemeler) {
                if ("VERESIYE".equalsIgnoreCase(o.getOdemeYontemi())) continue;
                FaturaOdemeDTO satir = FaturaOdemeDTO.builder()
                        .odemeYontemi(o.getOdemeYontemi())
                        .tutar(o.getTutar())
                        .kasaId(o.getKasaId())
                        .bankaId(o.getBankaId())
                        .posTerminaliId(o.getPosTerminaliId())
                        .build();
                tenderHareketiYaz(fatura, satir, tahsilatGirisiMi(fatura));
            }
            return;
        }
        BigDecimal odenen = nakitOdenen(fatura);
        if (odenen.signum() <= 0) return;
        if (kasaNetEtkisi(fatura).signum() != 0 || bankaNetEtkisi(fatura).signum() != 0) return;
        hesabaYaz(fatura, odenen, tahsilatGirisiMi(fatura));
    }

    /** Faturadaki nakit/kart tahsilat kısmı (değişim kredisi hariç). */
    private BigDecimal nakitOdenen(Fatura fatura) {
        BigDecimal odenen = fatura.getOdenenTutar() != null ? fatura.getOdenenTutar() : BigDecimal.ZERO;
        BigDecimal kredi = fatura.getDegisimKrediTutari() != null ? fatura.getDegisimKrediTutari() : BigDecimal.ZERO;
        return odenen.subtract(kredi).max(BigDecimal.ZERO);
    }

    /** Faturaya bağlı kasa hareketlerinin net etkisi (GELIR artı, GIDER eksi). */
    private BigDecimal kasaNetEtkisi(Fatura fatura) {
        BigDecimal net = BigDecimal.ZERO;
        for (KasaHareket kh : kasaHareketRepository.findByFaturaId(fatura.getId())) {
            BigDecimal t = kh.getTutar() != null ? kh.getTutar() : BigDecimal.ZERO;
            if ("GELIR".equals(kh.getTur())) {
                net = net.add(t);
            } else if ("GIDER".equals(kh.getTur())) {
                net = net.subtract(t);
            }
        }
        return net;
    }

    /** Faturaya bağlı banka hareketlerinin net etkisi (alacak artı, borç eksi). */
    private BigDecimal bankaNetEtkisi(Fatura fatura) {
        BigDecimal net = BigDecimal.ZERO;
        for (com.raspel.erp.entity.finans.BankaHareketi bh : bankaHareketiRepository.findByKaynakFaturaId(fatura.getId())) {
            BigDecimal alacak = bh.getAlacak() != null ? bh.getAlacak() : BigDecimal.ZERO;
            BigDecimal borc = bh.getBorc() != null ? bh.getBorc() : BigDecimal.ZERO;
            net = net.add(alacak.subtract(borc));
        }
        return net;
    }

    /**
     * Fatura oluşturulurken kasaya/bankaya yazılan tahsilat veya ödemeyi geri alır
     * (iptal/geri alma). Hesap bazında net etki ters çevrilir: satışta (net giriş)
     * ters GIDER/borç, alışta (net çıkış) ters GELIR/alacak yazılır ve bakiye
     * düzeltilir. Net etki sıfırsa (zaten geri alınmış) kayıt üretilmez (idempotent).
     */
    private void kasaBankaTersKayit(Fatura fatura) {
        if (fatura.getId() == null) return;

        Map<Long, BigDecimal> kasaNetleri = new java.util.LinkedHashMap<>();
        for (KasaHareket kh : kasaHareketRepository.findByFaturaId(fatura.getId())) {
            if (kh.getKasa() == null || kh.getKasa().getId() == null) continue;
            BigDecimal t = kh.getTutar() != null ? kh.getTutar() : BigDecimal.ZERO;
            BigDecimal yonlu;
            if ("GELIR".equals(kh.getTur())) {
                yonlu = t;
            } else if ("GIDER".equals(kh.getTur())) {
                yonlu = t.negate();
            } else {
                continue;
            }
            kasaNetleri.merge(kh.getKasa().getId(), yonlu, BigDecimal::add);
        }
        kasaNetleri.forEach((kasaId, net) -> {
            if (net.signum() == 0) return;
            // Net giriş varsa çıkışla, net çıkış varsa girişle ters çevrilir.
            kasaHareketiYaz(fatura, kasaId, net.abs(), net.signum() < 0,
                    "FATURA_IPTAL", "Fatura iptal: " + fatura.getFaturaNumarasi());
        });

        Map<Long, BigDecimal> bankaNetleri = new java.util.LinkedHashMap<>();
        for (com.raspel.erp.entity.finans.BankaHareketi bh : bankaHareketiRepository.findByKaynakFaturaId(fatura.getId())) {
            if (bh.getBankaId() == null) continue;
            BigDecimal alacak = bh.getAlacak() != null ? bh.getAlacak() : BigDecimal.ZERO;
            BigDecimal borc = bh.getBorc() != null ? bh.getBorc() : BigDecimal.ZERO;
            bankaNetleri.merge(bh.getBankaId(), alacak.subtract(borc), BigDecimal::add);
        }
        bankaNetleri.forEach((bankaId, net) -> {
            if (net.signum() == 0) return;
            // Net alacak varsa borçla, net borç varsa alacakla ters çevrilir.
            bankaHareketiYaz(fatura, bankaId, net.abs(), net.signum() < 0,
                    "FATURA_IPTAL", "Fatura iptal: " + fatura.getFaturaNumarasi());
        });
    }

    /** Fatura PDF'ini cari hesabın e-posta adresine gönderir. Gönderilemezse hata fırlatır. */
    public void gonderEmail(Long id) {
        Fatura fatura = faturaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Fatura", id));
        tenantChecker.check(fatura.getSirketId(), "Fatura");
        if (fatura.getCariHesap() == null || fatura.getCariHesap().getEmail() == null
                || fatura.getCariHesap().getEmail().isBlank()) {
            throw new BusinessException("Bu faturanın cari hesabında e-posta adresi tanımlı değil");
        }
        byte[] pdf = pdfRaporService.faturaRaporu(id);
        boolean gonderildi = emailService.faturaPdfGonder(
                fatura.getCariHesap().getEmail(),
                pdf,
                fatura.getFaturaNumarasi(),
                fatura.getGenelToplam() != null ? fatura.getGenelToplam().toString() : "0.00",
                fatura.getCariHesap().getAd());
        if (!gonderildi) {
            throw new BusinessException("E-posta gönderilemedi: SMTP yapılandırılmamış veya gönderim hatası");
        }
        try {
            if (fatura.getSirketId() != null) {
                Long bildirimSirketId = fatura.getSirketId();
                String alici = fatura.getCariHesap().getEmail();
                com.raspel.erp.support.AfterCommitExecutor.calistir(() -> bildirimService.bildirimGonder(bildirimSirketId, "FATURA",
                        "Fatura e-posta ile gönderildi: " + fatura.getFaturaNumarasi(),
                        "Alıcı: " + alici));
            }
        } catch (Exception e) {
            log.warn("Fatura gönderim bildirimi başarısız: {}", e.getMessage());
        }
    }

    /**
     * Fatura durum geçiş matrisi. Finansal etki (stok + cari + kasa/banka + yevmiye)
     * {@code KESILDI} durumuna girişte uygulanır, {@code KESILDI} durumundan
     * <b>her</b> çıkışta ters kayıtla geri alınır. {@code KESILDI -> TEKLIF}
     * bilinçli olarak reddedilir: teklif, finansal etkisi geri alınmış bir belge
     * değildir; ters kayıt yalnızca iptal/geri alma yollarında üretilir.
     */
    private static final Map<Fatura.FaturaDurum, Set<Fatura.FaturaDurum>> FATURA_GECIS_MATRISI = Map.of(
            Fatura.FaturaDurum.TASLAK, Set.of(Fatura.FaturaDurum.TASLAK, Fatura.FaturaDurum.TEKLIF,
                    Fatura.FaturaDurum.KESILDI, Fatura.FaturaDurum.IPTAL),
            Fatura.FaturaDurum.TEKLIF, Set.of(Fatura.FaturaDurum.TEKLIF, Fatura.FaturaDurum.TASLAK,
                    Fatura.FaturaDurum.KESILDI, Fatura.FaturaDurum.IPTAL),
            Fatura.FaturaDurum.KESILDI, Set.of(Fatura.FaturaDurum.KESILDI, Fatura.FaturaDurum.TASLAK,
                    Fatura.FaturaDurum.IPTAL),
            Fatura.FaturaDurum.IPTAL, Set.of(Fatura.FaturaDurum.IPTAL, Fatura.FaturaDurum.KESILDI)
    );

    /** Reddedilen geçiş için kullanıcıya ne yapması gerektiğini söyleyen mesaj. */
    private String gecisRedMesaji(Fatura.FaturaDurum eski, Fatura.FaturaDurum yeni) {
        if (eski == Fatura.FaturaDurum.IPTAL) {
            return "İptal edilmiş fatura yalnızca 'İptali Geri Al' (yeniden kes) işlemiyle değiştirilebilir";
        }
        if (eski == Fatura.FaturaDurum.KESILDI && yeni == Fatura.FaturaDurum.TEKLIF) {
            return "Kesilmiş fatura teklife dönüştürülemez. Stok, cari, kasa/banka ve yevmiye etkisi "
                    + "yalnızca iptal ile ters kayıt üretilerek geri alınır; düzeltme için faturayı iptal edin.";
        }
        return "Geçersiz fatura durum geçişi: " + eski + " → " + yeni;
    }

    @CacheEvict(value = "faturalar", allEntries = true)
    public FaturaDTO faturaDurumGuncelle(Long id, String yeniDurum) {
        Fatura fatura = faturaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Fatura", id));
        tenantChecker.check(fatura.getSirketId(), "Fatura");
        donemService.kilitKontrol(fatura.getSirketId(), fatura.getTarih(), "fatura durum güncelleme");

        Fatura.FaturaDurum durum;
        try {
            durum = Fatura.FaturaDurum.valueOf(yeniDurum.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new BusinessException("Geçersiz durum: " + yeniDurum);
        }

        Fatura.FaturaDurum eskiDurumEnum = fatura.getDurum() != null
                ? fatura.getDurum() : Fatura.FaturaDurum.TASLAK;
        if (!FATURA_GECIS_MATRISI.getOrDefault(eskiDurumEnum, Set.of()).contains(durum)) {
            throw new BusinessException(gecisRedMesaji(eskiDurumEnum, durum));
        }
        // Aynı duruma geçiş etkisizdir (idempotent): ters/yeniden kayıt üretilmez.
        if (eskiDurumEnum == durum) {
            return entityDTOyeCevir(fatura);
        }

        String eskiDurum = fatura.getDurum() != null ? fatura.getDurum().name() : null;
        String durumOncekiSnapshot = faturaGecmisService.snapshot(fatura);

        // KESILDI'dan her cikis (TASLAK/IPTAL): stok, cari, kasa/banka ve yevmiye
        // etkisi ters kayitla geri alinir.
        boolean geriAliniyor = eskiDurumEnum == Fatura.FaturaDurum.KESILDI;
        // İrsaliye stoğu zaten işlediyse bu fatura stoğu hiç düşürmemiştir; ters kayıt
        // da üretilmemelidir (aksi halde stok bir kez daha şişer).
        boolean stokFaturadaIslendi = !Boolean.TRUE.equals(fatura.getStokIslendi())
                && !irsaliyeStokDurumu.stokIslenmis(fatura.getIrsaliyeId());

        // Faturaya bağlı tahsilat/ödeme hareketleri varsa önce onlar silinmelidir;
        // aksi halde cari ve kasa/banka ters kaydı tutarsız olur. Fatura oluşturulurken
        // yapılan peşin tahsilat (kasa/banka hareketi) ise aşağıda otomatik geri alınır.
        if (geriAliniyor && hareketRepository.countByFaturaId(id) > 0) {
            throw new BusinessException("Faturaya bağlı tahsilat/ödeme hareketleri var. Önce onları silin.");
        }

        if (durum == Fatura.FaturaDurum.KESILDI) {
            // İrsaliye zaten stok işlediyse fatura tekrar düşmemeli (çift düşüm önlenir).
            if (stokFaturadaIslendi) {
                List<Long> kritik = stokHareketleriIsle(fatura, stokYonu(fatura.getTur()), "Fatura #" + fatura.getFaturaNumarasi());
                if (fatura.getTur() == Fatura.FaturaTur.SATIS) {
                    kritikStokUyarisiGonder(kritik, fatura.getSirketId());
                }
            } else {
                log.info("Fatura #{} irsaliye üzerinden oluşturuldu; stok tekrar işlenmedi",
                        fatura.getFaturaNumarasi());
            }
            cariBakiyeGuncelle(fatura, false);
            // Peşin tahsilat varsa kasa/banka girişini (idempotent) kaydet.
            tahsilatKaydetGerekirse(fatura);
            if (fatura.getSirketId() != null) {
                if (fatura.getTur() == Fatura.FaturaTur.SATIS) {
                    otomatikMuhasebeService.satisFaturaIsle(fatura);
                } else if (fatura.getTur() == Fatura.FaturaTur.ALIS) {
                    otomatikMuhasebeService.alisFaturaIsle(fatura);
                }
            }
        } else if (geriAliniyor) {
            // İrsaliye stoğu zaten işlediyse bu fatura irsaliyeye bağlıdır ve ters kayıt
            // yapılmaz (irsaliye iptalinde stok geri eklenir; burada tekrar eklenirse şişer).
            if (stokFaturadaIslendi) {
                stokHareketleriIsle(fatura, tersStokYonu(fatura.getTur()), "Fatura geri alındı #" + fatura.getFaturaNumarasi());
                // Stok geri eklendi; FEFO ile tüketilen seri kalan miktarları da
                // geri yüklenir (aksi halde seri defteri stoktan kopar).
                if (fatura.getTur() == Fatura.FaturaTur.SATIS) {
                    stokSeriService.tuketimleriGeriYukle("FATURA", fatura.getId());
                }
            }
            cariBakiyeGuncelle(fatura, true);
            // Peşin tahsilat kasa/banka hareketini de geri al.
            kasaBankaTersKayit(fatura);
            // Oluşturulmuş otomatik yevmiye fişini iptal et.
            if (fatura.getSirketId() != null) {
                otomatikMuhasebeService.kaynakFisIptal(fatura.getSirketId(),
                        fatura.getTur() == Fatura.FaturaTur.ALIS
                                ? com.raspel.erp.service.muhasebe.OtomatikMuhasebeService.KAYNAK_ALIS_FATURA
                                : com.raspel.erp.service.muhasebe.OtomatikMuhasebeService.KAYNAK_SATIS_FATURA,
                        fatura.getId());
            }
        }

        // Hediye ceki bakiyesi fatura durumu ile birlikte hareket eder:
        // iptal edilen faturada kullanilan tutar ceke geri yuklenir, iptalden
        // geri alinan faturada ayni tutar tekrar dusulur.
        if (fatura.getHediyeCekiKodu() != null && fatura.getHediyeCekiTutari() != null
                && fatura.getHediyeCekiTutari().signum() > 0) {
            if (durum == Fatura.FaturaDurum.IPTAL && eskiDurumEnum != Fatura.FaturaDurum.IPTAL) {
                hediyeCekiService.geriYukle(fatura.getHediyeCekiKodu(), fatura.getSirketId(),
                        fatura.getHediyeCekiTutari());
            } else if (durum == Fatura.FaturaDurum.KESILDI && eskiDurumEnum == Fatura.FaturaDurum.IPTAL) {
                hediyeCekiService.kullan(fatura.getHediyeCekiKodu(), fatura.getSirketId(),
                        fatura.getHediyeCekiTutari());
            }
        }
        // Sadakat puanı fatura durumuyla birlikte hareket eder: iptalde kullanılan
        // puan geri verilir, kazanılan puan geri alınır; iptalden geri almada tersi.
        if (fatura.getCariHesap() != null && fatura.getSirketId() != null) {
            Long sadakatCariId = fatura.getCariHesap().getId();
            BigDecimal kullanilanPuan = fatura.getSadakatKullanilanPuan() != null
                    ? fatura.getSadakatKullanilanPuan() : BigDecimal.ZERO;
            BigDecimal kazanilanPuan = fatura.getSadakatKazanilanPuan() != null
                    ? fatura.getSadakatKazanilanPuan() : BigDecimal.ZERO;
            if (kullanilanPuan.signum() > 0 || kazanilanPuan.signum() > 0) {
                if (durum == Fatura.FaturaDurum.IPTAL && eskiDurumEnum != Fatura.FaturaDurum.IPTAL) {
                    sadakatService.puanGeriVer(sadakatCariId, kullanilanPuan);
                    sadakatService.puanGeriAl(sadakatCariId, kazanilanPuan);
                } else if (durum == Fatura.FaturaDurum.KESILDI && eskiDurumEnum == Fatura.FaturaDurum.IPTAL) {
                    if (kullanilanPuan.signum() > 0) sadakatService.puanKullan(sadakatCariId, kullanilanPuan);
                    sadakatService.puanEkle(sadakatCariId, kazanilanPuan);
                }
            }
        }
        // Değişim kredisi fatura durumuyla birlikte hareket eder: iptalde kullanılan
        // kredi geri yüklenir, iptalden geri almada yeniden mahsup edilir.
        if (fatura.getDegisimKrediId() != null && fatura.getDegisimKrediTutari() != null
                && fatura.getDegisimKrediTutari().signum() > 0 && degisimKrediService != null) {
            if (durum == Fatura.FaturaDurum.IPTAL && eskiDurumEnum != Fatura.FaturaDurum.IPTAL) {
                degisimKrediService.kullanimiGeriAl(fatura.getDegisimKrediId(), fatura.getDegisimKrediTutari());
            } else if (durum == Fatura.FaturaDurum.KESILDI && eskiDurumEnum == Fatura.FaturaDurum.IPTAL) {
                Long cariId = fatura.getCariHesap() != null ? fatura.getCariHesap().getId() : null;
                DegisimKrediDTO geri = degisimKrediService.kullan(fatura.getDegisimKrediId(), cariId,
                        fatura.getSirketId(), fatura.getDegisimKrediTutari());
                BigDecimal uygulanan = geri != null && geri.getUygulananTutar() != null
                        ? geri.getUygulananTutar() : BigDecimal.ZERO;
                if (uygulanan.compareTo(fatura.getDegisimKrediTutari()) != 0) {
                    throw new BusinessException("Değişim kredisi geri yüklenemedi; kredi başka satışta kullanılmış olabilir");
                }
            }
        }
        fatura.setDurum(durum);
        Fatura guncellenen = faturaRepository.save(fatura);
        // Satinalma siparisi faturanin durumunu izler: fatura iptal edilirse siparis
        // tekrar teslim alinmis/verilmis duruma doner (aksi halde sonsuza kadar
        // FATURALANDI kalip yeniden faturalanamaz gibi gorunuyordu); yeniden
        // kesilirse tekrar FATURALANDI olur.
        if (fatura.getTur() == Fatura.FaturaTur.ALIS && fatura.getSatinalmaSiparisId() != null) {
            satinalmaSiparisRepository.findById(fatura.getSatinalmaSiparisId()).ifPresent(s -> {
                if (durum == Fatura.FaturaDurum.IPTAL) {
                    s.setDurum(Boolean.TRUE.equals(fatura.getStokIslendi())
                            ? "TESLIM_ALINDI" : "SIPARIS_VERILDI");
                } else if (durum == Fatura.FaturaDurum.KESILDI) {
                    s.setDurum("FATURALANDI");
                }
                satinalmaSiparisRepository.save(s);
            });
        }
        // İptal edilen faturanın bekleyen taksitleri kalırsa tahsilat ekranında
        // hayalet satır oluşur; yalnız ödenmemiş/hareketsiz kalemler temizlenir.
        if (durum == Fatura.FaturaDurum.IPTAL && eskiDurumEnum != Fatura.FaturaDurum.IPTAL) {
            taksitService.faturaTaksitleriniTemizle(fatura.getId(), fatura.getSirketId());
        }
        log.info("Fatura durumu güncellendi - ID: {}, Durum: {}", id, durum);
        faturaGecmisService.kaydet(guncellenen, FaturaGecmisService.DURUM,
                "Durum: " + eskiDurum + " → " + durum,
                durumOncekiSnapshot, faturaGecmisService.snapshot(guncellenen));
        dashboardYayinService.yayinla(guncellenen.getSirketId(), "FATURA",
                "Fatura durumu: " + guncellenen.getFaturaNumarasi() + " → " + durum);
        return entityDTOyeCevir(guncellenen);
    }

    /**
     * Faturayı KDV-dahil modele göre yeniden hesaplar. Geçmiş (eski semantikle kayıtlı)
     * faturaların düzeltilmesi için güvenli, fatura-numarası/ID bazlı araç.
     *
     * @param kaydet false ise yalnızca önizleme (dry-run) döner; true ise kalem tutarları,
     *               araToplam/kdv/genelToplam ve ödeme durumu güncellenip geçmişe yazılır.
     */
    @Transactional
    public FaturaDTO faturaYenidenHesapla(Long id, boolean kaydet) {
        Fatura fatura = faturaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Fatura", id));
        tenantChecker.check(fatura.getSirketId(), "Fatura");
        donemService.kilitKontrol(fatura.getSirketId(), fatura.getTarih(), "fatura yeniden hesaplama");

        List<com.raspel.erp.util.FaturaTutar.Satir> satirlar = new ArrayList<>();
        for (FaturaKalem k : fatura.getKalemler()) {
            satirlar.add(com.raspel.erp.util.FaturaTutar.satir(
                    k.getBirimFiyat(), k.getAdet(), k.getIskontoOrani(), k.getKdvOrani()));
        }
        BigDecimal genelIskonto = fatura.getGenelIskontoTutari() != null ? fatura.getGenelIskontoTutari() : BigDecimal.ZERO;
        com.raspel.erp.util.FaturaTutar.Belge belge = com.raspel.erp.util.FaturaTutar.belge(satirlar, genelIskonto);

        BigDecimal odenen = fatura.getOdenenTutar() != null ? fatura.getOdenenTutar() : BigDecimal.ZERO;
        if (odenen.compareTo(belge.genelToplam()) > 0) odenen = belge.genelToplam();
        BigDecimal kalan = belge.genelToplam().subtract(odenen);
        String odemeDurumu = kalan.signum() <= 0 ? "ODENDI" : odenen.signum() > 0 ? "KISMI_ODENDI" : "ODENMEDI";

        if (!kaydet) {
            FaturaDTO onizleme = entityDTOyeCevir(fatura);
            onizleme.setAraToplam(belge.araToplam());
            onizleme.setKdv(belge.kdv());
            onizleme.setGenelToplam(belge.genelToplam());
            onizleme.setOdenenTutar(odenen);
            onizleme.setKalanTutar(kalan);
            onizleme.setOdemeDurumu(odemeDurumu);
            return onizleme;
        }

        String oncekiSnapshot = faturaGecmisService.snapshot(fatura);
        int i = 0;
        for (FaturaKalem k : fatura.getKalemler()) {
            k.setTutar(satirlar.get(i++).brut());
        }
        fatura.setAraToplam(belge.araToplam());
        fatura.setKdv(belge.kdv());
        fatura.setGenelToplam(belge.genelToplam());
        fatura.setOdenenTutar(odenen);
        fatura.setKalanTutar(kalan);
        fatura.setOdemeDurumu(odemeDurumu);
        Fatura kaydedilen = faturaRepository.save(fatura);
        faturaGecmisService.kaydet(kaydedilen, FaturaGecmisService.GUNCELLE,
                "Yeniden hesaplama (KDV dahil model)",
                oncekiSnapshot, faturaGecmisService.snapshot(kaydedilen));
        cacheYardimci.commitSonrasiTemizle("faturalar", "dashboard");
        log.info("Fatura yeniden hesaplandı - ID: {}, eski genelToplam: {}, yeni: {}",
                id, oncekiSnapshot, belge.genelToplam());
        return entityDTOyeCevir(kaydedilen);
    }

    /**
     * Geçmiş faturaları KDV-dahil modele göre toplu yeniden hesaplar. {@code kaydet=false}
     * iken yalnızca önizleme döner (dry-run); hiçbir kayıt değişmez. {@code kaydet=true}
     * iken yalnızca tutarı değişen ve dönemi kilitli olmayan faturalar güncellenir; her
     * güncelleme için geçmiş kaydı (snapshot) alınır (geri alınabilirlik).
     *
     * @param tur yalnızca belirli fatura türü (SATIS/ALIS); null ise tümü
     */
    @Transactional
    public FaturaTopluHesaplaDTO faturaTopluYenidenHesapla(Long sirketId, LocalDate bas, LocalDate bit,
                                                            String tur, boolean kaydet) {
        if (sirketId == null) {
            throw new BusinessException("Şirket bağlamı bulunamadı");
        }
        Fatura.FaturaTur turEnum = null;
        if (tur != null && !tur.isBlank()) {
            try {
                turEnum = Fatura.FaturaTur.valueOf(tur.trim().toUpperCase());
            } catch (IllegalArgumentException e) {
                throw new BusinessException("Geçersiz fatura türü: " + tur);
            }
        }

        long taranan = 0, degisecek = 0, kilitli = 0, odemeAsan = 0;
        BigDecimal eskiToplam = BigDecimal.ZERO;
        BigDecimal yeniToplam = BigDecimal.ZERO;
        List<FaturaTopluHesaplaDTO.Ornek> ornekler = new ArrayList<>();
        boolean degisti = false;

        // Kilitli donemleri tek seferde al (fatura basina sorgu = N+1 onlenir).
        List<com.raspel.erp.entity.sistem.Donem> kilitliDonemler = donemService.kilitliDonemler(sirketId);

        long sonId = 0L;
        int boyut = 500;
        while (true) {
            List<Long> idler = faturaRepository.faturaIdleriniGetir(
                    sirketId, sonId, bas, bit, turEnum, org.springframework.data.domain.PageRequest.of(0, boyut));
            if (idler.isEmpty()) break;

            List<Fatura> faturalar = faturaRepository.kalemlerleGetir(idler);
            for (Fatura fatura : faturalar) {
                taranan++;

                List<com.raspel.erp.util.FaturaTutar.Satir> satirlar = new ArrayList<>();
                for (FaturaKalem k : fatura.getKalemler()) {
                    satirlar.add(com.raspel.erp.util.FaturaTutar.satir(
                            k.getBirimFiyat(), k.getAdet(), k.getIskontoOrani(), k.getKdvOrani()));
                }
                BigDecimal genelIskonto = fatura.getGenelIskontoTutari() != null
                        ? fatura.getGenelIskontoTutari() : BigDecimal.ZERO;
                com.raspel.erp.util.FaturaTutar.Belge belge =
                        com.raspel.erp.util.FaturaTutar.belge(satirlar, genelIskonto);

                BigDecimal mevcutAra = fatura.getAraToplam() != null ? fatura.getAraToplam() : BigDecimal.ZERO;
                BigDecimal mevcutKdv = fatura.getKdv() != null ? fatura.getKdv() : BigDecimal.ZERO;
                BigDecimal mevcutGenel = fatura.getGenelToplam() != null ? fatura.getGenelToplam() : BigDecimal.ZERO;

                boolean degisir = mevcutGenel.compareTo(belge.genelToplam()) != 0
                        || mevcutAra.compareTo(belge.araToplam()) != 0
                        || mevcutKdv.compareTo(belge.kdv()) != 0;
                if (!degisir) continue;

                if (fatura.getTarih() != null && kilitliDonemler.stream().anyMatch(d ->
                        !fatura.getTarih().isBefore(d.getBaslangic())
                                && !fatura.getTarih().isAfter(d.getBitis()))) {
                    kilitli++;
                    continue;
                }

                degisecek++;
                eskiToplam = eskiToplam.add(mevcutGenel);
                yeniToplam = yeniToplam.add(belge.genelToplam());

                BigDecimal odenen = fatura.getOdenenTutar() != null ? fatura.getOdenenTutar() : BigDecimal.ZERO;
                if (odenen.compareTo(belge.genelToplam()) > 0) odemeAsan++;

                if (ornekler.size() < 20) {
                    ornekler.add(FaturaTopluHesaplaDTO.Ornek.builder()
                            .id(fatura.getId())
                            .faturaNumarasi(fatura.getFaturaNumarasi())
                            .tarih(fatura.getTarih() != null ? fatura.getTarih().toString() : null)
                            .eskiGenelToplam(mevcutGenel)
                            .yeniGenelToplam(belge.genelToplam())
                            .build());
                }

                if (kaydet) {
                    String oncekiSnapshot = faturaGecmisService.snapshot(fatura);
                    int i = 0;
                    for (FaturaKalem k : fatura.getKalemler()) {
                        k.setTutar(satirlar.get(i++).brut());
                    }
                    BigDecimal yeniOdenen = odenen.compareTo(belge.genelToplam()) > 0 ? belge.genelToplam() : odenen;
                    BigDecimal yeniKalan = belge.genelToplam().subtract(yeniOdenen);
                    String odemeDurumu = yeniKalan.signum() <= 0 ? "ODENDI"
                            : yeniOdenen.signum() > 0 ? "KISMI_ODENDI" : "ODENMEDI";
                    fatura.setAraToplam(belge.araToplam());
                    fatura.setKdv(belge.kdv());
                    fatura.setGenelToplam(belge.genelToplam());
                    fatura.setOdenenTutar(yeniOdenen);
                    fatura.setKalanTutar(yeniKalan);
                    fatura.setOdemeDurumu(odemeDurumu);
                    Fatura kaydedilen = faturaRepository.save(fatura);
                    faturaGecmisService.kaydet(kaydedilen, FaturaGecmisService.GUNCELLE,
                            "Toplu yeniden hesaplama (KDV dahil model)",
                            oncekiSnapshot, faturaGecmisService.snapshot(kaydedilen));
                    degisti = true;
                }
            }

            sonId = idler.get(idler.size() - 1);
            entityManager.flush();
            entityManager.clear();
            if (idler.size() < boyut) break;
        }

        if (kaydet && degisti) {
            cacheYardimci.commitSonrasiTemizle("faturalar", "dashboard");
        }
        log.info("Toplu yeniden hesaplama - sirket: {}, kaydet: {}, taranan: {}, degisecek: {}, kilitli: {}",
                sirketId, kaydet, taranan, degisecek, kilitli);

        return FaturaTopluHesaplaDTO.builder()
                .kaydet(kaydet)
                .taranan(taranan)
                .degisecek(degisecek)
                .kilitliAtlanan(kilitli)
                .odemeAsan(odemeAsan)
                .eskiToplam(eskiToplam)
                .yeniToplam(yeniToplam)
                .ornekler(ornekler)
                .build();
    }

    @CacheEvict(value = "faturalar", allEntries = true)
    public FaturaDTO faturaGuncelle(Long id, FaturaDTO dto) {
        log.info("Fatura düzenleniyor - ID: {}", id);
        Fatura fatura = faturaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Fatura", id));
        tenantChecker.check(fatura.getSirketId(), "Fatura");
        // PUT (tam güncelleme): masraf merkezi/proje doğrulanır; null temizler.
        String yeniMasrafMerkezi = normalizeMasrafMerkezi(dto.getMasrafMerkezi());
        Long yeniProjeId = projeDogrula(dto.getProjeId(), fatura.getSirketId());
        donemService.kilitKontrol(fatura.getSirketId(), fatura.getTarih(), "fatura düzenleme");
        // Yeni tarih de kilitli döneme denk gelmemeli (eski tarih kontrolü tek başına yetmez).
        if (dto.getTarih() != null) {
            donemService.kilitKontrol(fatura.getSirketId(), dto.getTarih(), "fatura düzenleme");
        }

        if (fatura.getDurum() == Fatura.FaturaDurum.IPTAL) {
            throw new BusinessException("İptal edilmiş fatura düzenlenemez");
        }
        boolean kesilmisti = fatura.getDurum() == Fatura.FaturaDurum.KESILDI;

        // Ödeme (tahsilat) yapılmış kesilmiş fatura revize edilemez (bakiye tutarsızlığı önlenir)
        if (kesilmisti && fatura.getOdenenTutar() != null
                && fatura.getOdenenTutar().compareTo(BigDecimal.ZERO) > 0) {
            throw new BusinessException("Ödeme yapılmış fatura revize edilemez. Önce tahsilat/ödeme hareketlerini silin.");
        }

        String duzenlemeOncekiSnapshot = faturaGecmisService.snapshot(fatura);

        // Kesilmiş faturanın eski durumu (stok + bakiye geri alma için)
        Map<Long, BigDecimal> eskiMiktarlar = new HashMap<>();
        BigDecimal eskiGenelToplam = fatura.getGenelToplam();
        Fatura.FaturaTur eskiTur = fatura.getTur();
        String eskiParaBirimi = fatura.getParaBirimi();
        Long eskiCariId = fatura.getCariHesap() != null ? fatura.getCariHesap().getId() : null;
        if (kesilmisti) {
            for (FaturaKalem k : fatura.getKalemler()) {
                if (k.getStokId() == null) continue;
                eskiMiktarlar.merge(k.getStokId(), (k.getAdet() != null ? k.getAdet() : BigDecimal.ZERO), BigDecimal::add);
            }
        }

        CariHesap cariHesap = null;
        if (dto.getCariHesapId() != null) {
            cariHesap = cariHesapRepository.findById(dto.getCariHesapId())
                    .orElseThrow(() -> new ResourceNotFoundException("Cari hesap", dto.getCariHesapId()));
            tenantChecker.check(cariHesap.getSirketId(), "Cari hesap");
            if (fatura.getSirketId() != null && cariHesap.getSirketId() != null && !fatura.getSirketId().equals(cariHesap.getSirketId())) {
                throw new ResourceNotFoundException("Cari hesap bu sirkete ait degil");
            }
            if (Boolean.FALSE.equals(cariHesap.getAktif())) {
                throw new BusinessException("Pasif cari hesap ile işlem yapılamaz: " + cariHesap.getAd());
            }
        }

        Fatura.FaturaTur tur;
        try {
            tur = Fatura.FaturaTur.valueOf(dto.getTur().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new BusinessException("Geçersiz fatura türü: " + dto.getTur());
        }

        List<Long> stokIdler = dto.getKalemler().stream()
                .map(FaturaKalemDTO::getStokId)
                .filter(sid -> sid != null)
                .distinct()
                .collect(Collectors.toList());
        Map<Long, BigDecimal> agirlikHaritasi = stokIdler.isEmpty() ? Map.of()
                : stokRepository.findAllById(stokIdler).stream()
                        .filter(s -> s.getAgirlik() != null)
                        .collect(Collectors.toMap(Stok::getId, Stok::getAgirlik));
        Map<Long, Stok> stokHaritasi = stokIdler.isEmpty() ? Map.of()
                : stokRepository.findAllById(stokIdler).stream()
                        .collect(Collectors.toMap(Stok::getId, s -> s, (a, b) -> a));
        // Güvenlik: güncellenen faturanın şirketi dışındaki stoklar reddedilir.
        for (Stok s : stokRepository.findAllById(stokIdler)) {
            tenantChecker.check(s.getSirketId(), "Stok");
            if (fatura.getSirketId() != null && s.getSirketId() != null && !fatura.getSirketId().equals(s.getSirketId())) {
                throw new ResourceNotFoundException("Stok bu sirkete ait degil");
            }
        }
        for (FaturaKalemDTO k : dto.getKalemler()) {
            if (k.getStokId() != null && !stokHaritasi.containsKey(k.getStokId())) {
                throw new ResourceNotFoundException("Stok bulunamadı: " + k.getStokId());
            }
        }

        // Birim fiyat KDV DAHİL kabul edilir; KDV matrahtan ayrıştırılır (FaturaTutar).
        List<FaturaKalem> yeniKalemler = new ArrayList<>();
        List<com.raspel.erp.util.FaturaTutar.Satir> yeniSatirlar = new ArrayList<>();
        for (FaturaKalemDTO k : dto.getKalemler()) {
            Stok kalemStok = k.getStokId() != null ? stokHaritasi.get(k.getStokId()) : null;
            BigDecimal kdvOrani = k.getKdvOrani() != null ? k.getKdvOrani()
                    : (kalemStok != null && kalemStok.getKdvOrani() != null ? kalemStok.getKdvOrani() : varsayilanKdvOrani);
            BigDecimal birimFiyat = k.getBirimFiyat();
            if ((birimFiyat == null || birimFiyat.signum() == 0) && kalemStok != null) {
                if (kalemStok.getSatisFiyati() != null) {
                    birimFiyat = kalemStok.getSatisFiyati();
                } else if (kalemStok.getFiyat() != null) {
                    birimFiyat = kalemStok.getFiyat();
                }
            }
            if (birimFiyat == null) birimFiyat = BigDecimal.ZERO;
            BigDecimal iskontoOrani = k.getIskontoOrani() != null ? k.getIskontoOrani() : BigDecimal.ZERO;
            com.raspel.erp.util.FaturaTutar.Satir satir = com.raspel.erp.util.FaturaTutar.satir(
                    birimFiyat, k.getAdet(), iskontoOrani, kdvOrani);
            yeniSatirlar.add(satir);
            yeniKalemler.add(FaturaKalem.builder()
                    .aciklama(k.getAciklama())
                    .adet(k.getAdet())
                    .birimFiyat(birimFiyat)
                    .kdvOrani(kdvOrani)
                    .iskontoOrani(iskontoOrani)
                    .tutar(satir.brut())
                    .stokId(k.getStokId())
                    .agirlik(k.getStokId() != null ? agirlikHaritasi.get(k.getStokId()) : null)
                    .build());
        }

        BigDecimal genelIskonto = dto.getGenelIskontoTutari() != null ? dto.getGenelIskontoTutari()
                : (dto.getIndirim() != null ? dto.getIndirim() : BigDecimal.ZERO);
        com.raspel.erp.util.FaturaTutar.Belge belge = com.raspel.erp.util.FaturaTutar.belge(yeniSatirlar, genelIskonto);
        BigDecimal araToplam = belge.araToplam();
        BigDecimal kdv = belge.kdv();
        BigDecimal genelToplam = belge.genelToplam();

        boolean cokluOdeme = dto.getOdemeler() != null && !dto.getOdemeler().isEmpty();
        BigDecimal odenenTutar;
        BigDecimal kalanTutar;
        String odemeDurumu;
        String odemeYontemiGuncelle = fatura.getOdemeYontemi();
        List<FaturaOdemeDTO> odemeSatirlari = List.of();
        if (cokluOdeme) {
            BigDecimal degisimKredi = fatura.getDegisimKrediTutari() != null
                    ? fatura.getDegisimKrediTutari() : BigDecimal.ZERO;
            odemeSatirlari = OdemeTenderHesaplayici.normalize(dto.getOdemeler(),
                    tur == Fatura.FaturaTur.SATIS, cariHesap != null,
                    genelToplam.subtract(degisimKredi).max(BigDecimal.ZERO));
            OdemeTenderHesaplayici.Ozet ozet = OdemeTenderHesaplayici.ozetle(
                    odemeSatirlari, genelToplam, degisimKredi);
            odenenTutar = ozet.odenenTutar();
            kalanTutar = ozet.kalanTutar();
            odemeDurumu = ozet.odemeDurumu();
            odemeYontemiGuncelle = ozet.odemeYontemi();
            tenderHesaplariCoz(odemeSatirlari, dto, fatura.getSirketId());
        } else {
            odenenTutar = dto.getOdenenTutar() != null ? dto.getOdenenTutar() : BigDecimal.ZERO;
            if (odenenTutar.signum() < 0) odenenTutar = BigDecimal.ZERO;
            if (odenenTutar.compareTo(genelToplam) > 0) odenenTutar = genelToplam;
            kalanTutar = genelToplam.subtract(odenenTutar);
            // Ödeme durumu her zaman hesaplanır; istemciden gelen değere güvenilmez.
            odemeDurumu = kalanTutar.compareTo(BigDecimal.ZERO) <= 0 ? "ODENDI"
                    : odenenTutar.compareTo(BigDecimal.ZERO) > 0 ? "KISMI_ODENDI" : "ODENMEDI";
        }

        fatura.setCariHesap(cariHesap);
        fatura.setTur(tur);
        fatura.setTarih(dto.getTarih() != null ? dto.getTarih() : fatura.getTarih());
        fatura.setVadeTarihi(vadeTarihiHesapla(dto, cariHesap));
        fatura.setAciklama(dto.getAciklama());
        fatura.setMasrafMerkezi(yeniMasrafMerkezi);
        fatura.setProjeId(yeniProjeId);
        if (dto.getTeslimEden() != null) fatura.setTeslimEden(dto.getTeslimEden());
        if (dto.getTeslimDurumu() != null) fatura.setTeslimDurumu(dto.getTeslimDurumu());
        if (dto.getTeslimNotu() != null) fatura.setTeslimNotu(dto.getTeslimNotu());
        if (dto.getTeslimFotograf() != null) fatura.setTeslimFotograf(dto.getTeslimFotograf());
        Long eskiDepoId = fatura.getDepoId();
        if (dto.getDepoId() != null) {
            if (!dto.getDepoId().equals(eskiDepoId)) {
                Long yeniSube = faturaSubeIdCoz(dto, null);
                if (fatura.getSubeId() != null && yeniSube != null && !fatura.getSubeId().equals(yeniSube)) {
                    throw new org.springframework.security.access.AccessDeniedException("Fatura subesi degistirilemez");
                }
                if (fatura.getSubeId() == null && yeniSube != null) {
                    fatura.setSubeId(yeniSube);
                }
            }
            fatura.setDepoId(dto.getDepoId());
        }
        if (dto.getParaBirimi() != null) fatura.setParaBirimi(dto.getParaBirimi());
        fatura.setAraToplam(araToplam);
        fatura.setKdv(kdv);
        fatura.setGenelToplam(genelToplam);
        fatura.setGenelIskontoTutari(genelIskonto);
        fatura.setOdemeDurumu(odemeDurumu);
        fatura.setOdenenTutar(odenenTutar);
        fatura.setKalanTutar(kalanTutar);
        if (cokluOdeme) {
            fatura.setOdemeYontemi(odemeYontemiGuncelle);
        } else if (dto.getOdemeYontemi() != null) {
            fatura.setOdemeYontemi(dto.getOdemeYontemi());
        }

        fatura.getKalemler().clear();
        yeniKalemler.forEach(k -> k.setFatura(fatura));
        fatura.getKalemler().addAll(yeniKalemler);

        if (kesilmisti) {
            // Stok farkını işle (revize)
            Map<Long, BigDecimal> yeniMiktarlar = new HashMap<>();
            for (FaturaKalem k : yeniKalemler) {
                if (k.getStokId() == null) continue;
                yeniMiktarlar.merge(k.getStokId(), (k.getAdet() != null ? k.getAdet() : BigDecimal.ZERO), BigDecimal::add);
            }
            // Irsaliye stogu zaten islediyse revizyonda da tekrar dusulmez.
            if (irsaliyeStokDurumu.stokIslenmis(fatura.getIrsaliyeId())) {
                log.info("Fatura #{} revizesinde stok farki islenmedi; stok irsaliyede islenmis",
                        fatura.getFaturaNumarasi());
            } else {
                stokFarkiIsle(fatura, eskiMiktarlar, yeniMiktarlar, tur, eskiDepoId);
            }

            // Cari bakiye farkını işle (revize). Defter satırı varsa mutabakat
            // korunur: eski satırlar iptal edilir, yeni toplamlarla yeniden yazılır.
            BigDecimal eskiDefterEtkisi = hareketService.kaynakHareketleriniIptalEt(
                    Hareket.KAYNAK_FATURA, fatura.getId());
            if (eskiDefterEtkisi == null || eskiDefterEtkisi.signum() == 0) {
                // Defter öncesi (legacy) fatura: eski genel-toplam hesabı korunur.
                bakiyeUygula(eskiCariId, eskiTur, eskiGenelToplam, eskiParaBirimi, true);
            } else if (eskiCariId != null) {
                cariHesapService.bakiyeGuncelle(eskiCariId, eskiDefterEtkisi.negate());
            }
            Long yeniCariId = cariHesap != null ? cariHesap.getId() : null;
            if (yeniCariId != null) {
                cariHareketleriYaz(fatura, tur != Fatura.FaturaTur.ALIS);
                cariHesapService.bakiyeGuncelle(yeniCariId, defterEtkisi(fatura));
            }
        }

        Fatura guncellenen = faturaRepository.save(fatura);
        if (cokluOdeme && faturaOdemeRepository != null) {
            faturaOdemeRepository.deleteByFaturaId(guncellenen.getId());
            List<FaturaOdeme> odemeKayitlari = new ArrayList<>();
            for (FaturaOdemeDTO satir : odemeSatirlari) {
                odemeKayitlari.add(FaturaOdeme.builder()
                        .faturaId(guncellenen.getId())
                        .sirketId(guncellenen.getSirketId())
                        .sira(satir.getSira())
                        .odemeYontemi(satir.getOdemeYontemi())
                        .tutar(satir.getTutar())
                        .kasaId(satir.getKasaId())
                        .bankaId(satir.getBankaId())
                        .posTerminaliId(satir.getPosTerminaliId())
                        .posAd(satir.getPosAd())
                        .taksitKurum(satir.getTaksitKurum())
                        .taksitTutar(satir.getTaksitTutar())
                        .taksitSayisi(satir.getTaksitSayisi())
                        .periyotAy(satir.getPeriyotAy())
                        .komisyonTutar(satir.getKomisyonTutar())
                        .valorTarihi(satir.getValorTarihi())
                        .aciklama(satir.getAciklama())
                        .build());
            }
            faturaOdemeRepository.saveAll(odemeKayitlari);
        }
        log.info("Fatura düzenlendi - ID: {}, No: {}", id, guncellenen.getFaturaNumarasi());
        String duzenlemeYeniSnapshot = faturaGecmisService.snapshot(guncellenen);
        faturaGecmisService.kaydet(guncellenen, FaturaGecmisService.GUNCELLE,
                faturaGecmisService.diffOzet(duzenlemeOncekiSnapshot, duzenlemeYeniSnapshot),
                duzenlemeOncekiSnapshot, duzenlemeYeniSnapshot);
        dashboardYayinService.yayinla(guncellenen.getSirketId(), "FATURA",
                "Fatura güncellendi: " + guncellenen.getFaturaNumarasi());
        return entityDTOyeCevir(guncellenen);
    }

    @CacheEvict(value = "faturalar", allEntries = true)
    public void faturaSil(Long id) {
        Fatura fatura = faturaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Fatura", id));
        tenantChecker.check(fatura.getSirketId(), "Fatura");
        // Kilit kontrolü bugüne değil, belgenin kendi tarihine göre yapılır: kilitli
        // döneme ait eski bir fişin bugün silinmesi dönem kapanışını bozar.
        donemService.kilitKontrol(fatura.getSirketId(),
                fatura.getTarih() != null ? fatura.getTarih() : LocalDate.now(), "fatura silme");
        if (fatura.getDurum() == Fatura.FaturaDurum.KESILDI) {
            throw new BusinessException("Kesilmiş fatura silinemez");
        }
        // Bağlı kasa/banka/cari hareketi varsa silme tutarsızlık (yetim hareket)
        // yaratır; durum güncellemede olduğu gibi burada da engellenir.
        boolean bagliHareketVar = !kasaHareketRepository.findByFaturaId(id).isEmpty()
                || !bankaHareketiRepository.findByKaynakFaturaId(id).isEmpty()
                || hareketRepository.countByFaturaId(id) > 0;
        if (bagliHareketVar) {
            throw new BusinessException("Bu fişe bağlı kasa/banka/cari hareketleri var; fişi silmeden önce ilgili hareketleri iptal edin.");
        }
        String silmeOncesiSnapshot = faturaGecmisService.snapshot(fatura);
        Long silinenSirketId = fatura.getSirketId();
        String silinenFaturaNo = fatura.getFaturaNumarasi();
        faturaRepository.deleteById(id);
        faturaGecmisService.kaydet(fatura, FaturaGecmisService.SIL, "Fatura silindi", silmeOncesiSnapshot, null);
        dashboardYayinService.yayinla(silinenSirketId, "FATURA", "Fatura silindi: " + silinenFaturaNo);
    }

    /**
     * Kaynak baglari (siparis/irsaliye) yalnizca ayni sirket + ayni cari ve henuz
     * faturaya baglanmamis irsaliye icin kabul edilir.
     */
    private void kaynakBaglariniDogrula(FaturaDTO dto, Long sirketId) {
        if (dto.getIrsaliyeId() != null) {
            com.raspel.erp.entity.muhasebe.Irsaliye irsaliye = irsaliyeRepository
                    .findById(dto.getIrsaliyeId())
                    .orElseThrow(() -> new ResourceNotFoundException("Irsaliye", dto.getIrsaliyeId()));
            if (!java.util.Objects.equals(irsaliye.getSirketId(), sirketId)) {
                throw new BusinessException("İrsaliye bu şirkete ait değil");
            }
            if (irsaliye.getFaturaId() != null) {
                throw new BusinessException("İrsaliye zaten bir faturaya bağlı");
            }
            if (irsaliye.getCariHesapId() != null && dto.getCariHesapId() != null
                    && !irsaliye.getCariHesapId().equals(dto.getCariHesapId())) {
                throw new BusinessException("İrsaliye carisi fatura carisiyle uyuşmuyor");
            }
        }
        if (dto.getSiparisId() != null) {
            com.raspel.erp.entity.ticaret.Siparis siparis = siparisRepository
                    .findById(dto.getSiparisId())
                    .orElseThrow(() -> new ResourceNotFoundException("Siparis", dto.getSiparisId()));
            if (!java.util.Objects.equals(siparis.getSirketId(), sirketId)) {
                throw new BusinessException("Sipariş bu şirkete ait değil");
            }
            if (siparis.getCariHesapId() != null && dto.getCariHesapId() != null
                    && !siparis.getCariHesapId().equals(dto.getCariHesapId())) {
                throw new BusinessException("Sipariş carisi fatura carisiyle uyuşmuyor");
            }
        }
    }

    private String stokYonu(Fatura.FaturaTur tur) {
        return tur == Fatura.FaturaTur.ALIS ? "GIRIS" : "CIKIS";
    }

    private String tersStokYonu(Fatura.FaturaTur tur) {
        return tur == Fatura.FaturaTur.ALIS ? "CIKIS" : "GIRIS";
    }

    private boolean negatifStokIzinli(Long sirketId) {
        if (sirketId == null) return false;
        try {
            return sirketRepository.findById(sirketId)
                    .map(s -> Boolean.TRUE.equals(s.getNegatifStokIzni()))
                    .orElse(false);
        } catch (Exception e) {
            log.warn("Negatif stok izni okunamadı (sirket {}): {}", sirketId, e.getMessage());
            return false;
        }
    }

    /**
     * Faturanın cari hesap bakiyesine etkisini uygular.
     * Kullanıcı görünümü: pozitif = alacak, negatif = borç.
     * Satış faturası müşteriyi borçlandırır (bakiye eksi), alış faturası tedarikçiye borç olarak artar.
     * ters=true iptal/geri alma için işareti çevirir.
     *
     * <p><b>Defter = bakiye:</b> bakiyeye uygulanan tutar, aynı işlemde yazılan
     * cari defter satırlarının toplamıdır:
     * <ul>
     *   <li>fatura borç/alacak satırı: genel toplam (TL karşılığı)</li>
     *   <li>peşin tahsilat/ödeme satırı: ödenen tutar (TL karşılığı)</li>
     * </ul>
     * Böylece {@code cari.bakiye == SUM(hareket etkisi)} korunur; ekstrede fatura
     * ve peşin tahsilat ayrı satırlar olarak görünür. İptalde satırlar soft-iptal
     * edilir ve bakiye tam olarak o satırların etkisi kadar geri alınır.
     */
    private void cariBakiyeGuncelle(Fatura fatura, boolean ters) {
        if (fatura.getCariHesap() == null) return;
        Long cariId = fatura.getCariHesap().getId();
        boolean satis = fatura.getTur() != Fatura.FaturaTur.ALIS;

        if (ters) {
            BigDecimal defterEtkisi = fatura.getId() != null
                    ? hareketService.kaynakHareketleriniIptalEt(Hareket.KAYNAK_FATURA, fatura.getId())
                    : BigDecimal.ZERO;
            if (defterEtkisi == null || defterEtkisi.signum() == 0) {
                // Bu değişiklikten önce kesilmiş faturada defter satırı yoktur:
                // eski davranış (kalan tutar üzerinden ters kayıt) korunur.
                cariHesapService.bakiyeGuncelle(cariId, kalanEtkisi(fatura).negate());
            } else {
                cariHesapService.bakiyeGuncelle(cariId, defterEtkisi.negate());
            }
            cacheYardimci.commitSonrasiTemizle("cariHesaplar", "dashboard");
            return;
        }

        cariHareketleriYaz(fatura, satis);
        cariHesapService.bakiyeGuncelle(cariId, defterEtkisi(fatura));
    }

    /**
     * Faturanın cari defter satırlarını yazar (idempotent: aynı fatura+tür için
     * ikinci kez yazılmaz).
     */
    private void cariHareketleriYaz(Fatura fatura, boolean satis) {
        if (fatura.getId() == null || fatura.getCariHesap() == null) return;
        Long cariId = fatura.getCariHesap().getId();
        String no = fatura.getFaturaNumarasi() != null ? fatura.getFaturaNumarasi() : ("#" + fatura.getId());
        LocalDate tarih = fatura.getTarih() != null ? fatura.getTarih() : LocalDate.now();

        hareketService.kaynakHareketiYaz(cariId,
                satis ? Hareket.HareketTuru.BORC : Hareket.HareketTuru.ALACAK,
                paraTl(fatura, fatura.getGenelToplam()),
                tarih,
                (satis ? "Satış faturası: " : "Alış faturası: ") + no,
                Hareket.KAYNAK_FATURA, fatura.getId(), fatura.getSirketId());

        BigDecimal odenenTl = paraTl(fatura, fatura.getOdenenTutar());
        if (odenenTl.signum() > 0) {
            hareketService.kaynakHareketiYaz(cariId,
                    satis ? Hareket.HareketTuru.TAHSILAT : Hareket.HareketTuru.ODEME,
                    odenenTl, tarih,
                    (satis ? "Peşin tahsilat: " : "Peşin ödeme: ") + no,
                    Hareket.KAYNAK_FATURA, fatura.getId(), fatura.getSirketId());
        }
    }

    /**
     * Defter satırlarının işaretli toplamı: fatura borcu/alacağı eksi peşin
     * ödenen kısım (± işaret fatura türüne göre). Bakiyeye uygulanan tutar budur;
     * defter satırlarıyla birebir aynı yuvarlanmış bileşenlerden hesaplanır.
     */
    private BigDecimal defterEtkisi(Fatura fatura) {
        BigDecimal toplamTl = paraTl(fatura, fatura.getGenelToplam());
        BigDecimal odenenTl = paraTl(fatura, fatura.getOdenenTutar());
        return fatura.getTur() == Fatura.FaturaTur.ALIS
                ? toplamTl.subtract(odenenTl)
                : odenenTl.subtract(toplamTl);
    }

    /** Eski (defter öncesi) hesap: kalan tutar üzerinden işaretli bakiye etkisi. */
    private BigDecimal kalanEtkisi(Fatura fatura) {
        BigDecimal kalanTl = paraTl(fatura, fatura.getKalanTutar());
        return fatura.getTur() == Fatura.FaturaTur.ALIS ? kalanTl : kalanTl.negate();
    }

    /**
     * Fatura para birimindeki tutarın TL karşılığı. Sadece 2 haneden fazla
     * hassasiyet (canlı kur çevrimi) kırpılır; böylece defter satırı ile bakiyeye
     * uygulanan tutar birebir aynı değeri taşır (kuruş kayması olmaz).
     */
    private BigDecimal paraTl(Fatura fatura, BigDecimal tutar) {
        BigDecimal deger = tutar != null ? tutar : BigDecimal.ZERO;
        BigDecimal tl = tlKarsiliginaCevir(fatura, deger);
        return tl.scale() > 2 ? tl.setScale(2, RoundingMode.HALF_UP) : tl;
    }

    /**
     * Cari bakiyesine açık değerlerle etki uygular (revize için kullanılır).
     * Dövizli tutar TL karşılığına çevrilir.
     */
    private void bakiyeUygula(Long cariId, Fatura.FaturaTur tur, BigDecimal tutar, String paraBirimi, boolean ters) {
        if (cariId == null) return;
        BigDecimal deger = tlKarsiliginaCevir(tutar != null ? tutar : BigDecimal.ZERO, paraBirimi);
        if (tur == Fatura.FaturaTur.SATIS) {
            deger = deger.negate();
        }
        if (ters) {
            deger = deger.negate();
        }
        cariHesapService.bakiyeGuncelle(cariId, deger);
    }

    /**
     * Revize edilen faturanın eski/yeni kalem miktarları arasındaki farkı stoğa işler.
     * Maliyet fiyatına dokunmaz; yalnızca miktarı düzeltir ve hareket kaydı oluşturur.
     */
    private void stokFarkiIsle(Fatura fatura, Map<Long, BigDecimal> eski, Map<Long, BigDecimal> yeni,
                               Fatura.FaturaTur tur, Long eskiDepoId) {
        Set<Long> stokIdler = new HashSet<>();
        stokIdler.addAll(eski.keySet());
        stokIdler.addAll(yeni.keySet());

        List<StokHareket> hareketler = new ArrayList<>();
        for (Long stokId : stokIdler) {
            BigDecimal eskiAdet = eski.getOrDefault(stokId, BigDecimal.ZERO);
            BigDecimal yeniAdet = yeni.getOrDefault(stokId, BigDecimal.ZERO);
            BigDecimal delta = yeniAdet.subtract(eskiAdet);

            // Depo degistiyse miktar ayni kalsa bile depo kirilimi tasinmalidir.
            Long yeniDepoId = depoStokService.coz(fatura.getDepoId(), fatura.getSirketId());
            Long eskiDepo = eskiDepoId != null
                    ? depoStokService.coz(eskiDepoId, fatura.getSirketId())
                    : null;
            boolean depoDegisti = eskiDepo != null && yeniDepoId != null && !eskiDepo.equals(yeniDepoId);
            if (delta.compareTo(BigDecimal.ZERO) == 0 && !depoDegisti) continue;

            // SATIS'te miktar artınca stok düşer; ALIS'te artınca stok artar.
            BigDecimal stokDegisim = tur == Fatura.FaturaTur.SATIS ? delta.negate() : delta;

            if (delta.compareTo(BigDecimal.ZERO) != 0) {
                Stok stok = stokRepository.findByIdForUpdate(stokId)
                        .orElseThrow(() -> new ResourceNotFoundException("Stok", stokId));
                // Güvenlik: revize edilen faturanın şirketi dışındaki stoklara dokunulamaz.
                tenantChecker.check(stok.getSirketId(), "Stok");
                if (fatura.getSirketId() != null && stok.getSirketId() != null && !fatura.getSirketId().equals(stok.getSirketId())) {
                    throw new ResourceNotFoundException("Stok bu sirkete ait degil");
                }
                BigDecimal yeniMiktar = (stok.getMiktar() != null ? stok.getMiktar() : BigDecimal.ZERO).add(stokDegisim);
                if (yeniMiktar.compareTo(BigDecimal.ZERO) < 0) {
                    if (negatifStokIzinli(fatura.getSirketId())) {
                        log.warn("Negatif stok izni açık; revize ile stok eksiye düşüyor. Ürün: {}", stok.getAd());
                    } else {
                        throw new BusinessException("Yetersiz stok! Ürün: " + stok.getAd()
                                + ", Mevcut: " + stok.getMiktar() + ", Revize sonrası: " + yeniMiktar);
                    }
                }
                BigDecimal oncekiMiktar = yeniMiktar.subtract(stokDegisim);
                stok.setMiktar(yeniMiktar);
                stokRepository.save(stok);
                if (stokDegisim.signum() > 0) {
                    maliyetService.girisIsle(stok, oncekiMiktar, stokDegisim, null,
                            fatura.getSirketId(), "FATURA", fatura.getId());
                } else {
                    maliyetService.cikisIsle(stok, stokDegisim.abs(), yeniMiktar,
                            fatura.getSirketId(), "FATURA", fatura.getId());
                }

                String hareketTuru = stokDegisim.compareTo(BigDecimal.ZERO) >= 0 ? "GIRIS" : "CIKIS";
                hareketler.add(StokHareket.builder()
                        .stok(stok).tur(hareketTuru)
                        .miktar(stokDegisim.abs())
                        .hareketTarihi(fatura.getTarih() != null ? fatura.getTarih() : LocalDate.now())
                        .aciklama("Fatura revize #" + fatura.getFaturaNumarasi())
                        .cariHesap(fatura.getCariHesap())
                        .depoId(fatura.getDepoId())
                        .kaynakTip("FATURA").kaynakId(fatura.getId())
                        .build());
            }

            // Depo kirilimi da revizyonla senkron kalsin. Depo degistiyse eski
            // depodan eski adet geri alinir, yeni depoya yeni adet uygulanir.
            if (depoDegisti) {
                if (eskiAdet.signum() > 0) {
                    BigDecimal geriAl = tur == Fatura.FaturaTur.SATIS ? eskiAdet : eskiAdet.negate();
                    depoStokService.guncelle(eskiDepo, stokId, geriAl);
                }
                if (yeniAdet.signum() > 0) {
                    BigDecimal uygula = tur == Fatura.FaturaTur.SATIS ? yeniAdet.negate() : yeniAdet;
                    depoStokService.guncelle(yeniDepoId, stokId, uygula);
                }
            } else {
                Long hedefDepo = yeniDepoId != null ? yeniDepoId : eskiDepo;
                if (hedefDepo != null) {
                    depoStokService.guncelle(hedefDepo, stokId, stokDegisim);
                }
            }
        }
        if (!hareketler.isEmpty()) {
            stokHareketRepository.saveAll(hareketler);
        }
        cacheYardimci.commitSonrasiTemizle("stoklar", "dashboard");
    }

    /**
     * Fatura para birimi TRY değilse birim fiyatı TL karşılığına çevirir (stok maliyeti TL tutulur).
     * Kur servisi başarısız olursa ham fiyat korunur.
     */
    private BigDecimal tlKarsiliginaCevir(Fatura fatura, BigDecimal tutar) {
        if (tutar == null) return BigDecimal.ZERO;
        String paraBirimi = fatura.getParaBirimi();
        if (paraBirimi == null || "TRY".equalsIgnoreCase(paraBirimi)) return tutar;
        // Fatura kaydinda saklanan kur varsa onu kullan: iptal/revizyon gibi ters
        // kayitlar ayni kurla hesaplanmali; canli kur degisince TL tarafi sapmasin.
        BigDecimal kayitliKur = fatura.getKur();
        if (kayitliKur != null && kayitliKur.signum() > 0) {
            return tutar.multiply(kayitliKur).setScale(2, java.math.RoundingMode.HALF_UP);
        }
        return tlKarsiliginaCevir(tutar, paraBirimi);
    }

    /** Dövizli faturada kayıt kuru: DTO'da verilmişse o, yoksa TCMB satış kuru; TL'de null. */
    private BigDecimal kurCoz(FaturaDTO dto) {
        String pb = dto.getParaBirimi() != null ? dto.getParaBirimi() : "TRY";
        if ("TRY".equalsIgnoreCase(pb)) return null;
        if (dto.getKur() != null && dto.getKur().signum() > 0) return dto.getKur();
        try {
            BigDecimal kur = tcmbKurService.cevir(BigDecimal.ONE, pb, "TRY");
            return kur != null && kur.signum() > 0 ? kur : null;
        } catch (Exception e) {
            log.warn("Kayıt kuru alınamadı ({}): {}", pb, e.getMessage());
            return null;
        }
    }

    private BigDecimal tlKarsiliginaCevir(BigDecimal tutar, String paraBirimi) {
        if (tutar == null) return BigDecimal.ZERO;
        if (paraBirimi == null || "TRY".equalsIgnoreCase(paraBirimi)) return tutar;
        try {
            return tcmbKurService.cevir(tutar, paraBirimi, "TRY");
        } catch (Exception e) {
            log.warn("Döviz kuru çevirilemedi ({}), ham fiyat kullanılıyor: {}", paraBirimi, e.getMessage());
            return tutar;
        }
    }

    private List<Long> stokHareketleriIsle(Fatura fatura, String tur, String aciklama) {
        java.time.LocalDate hareketTarihi = fatura.getTarih() != null ? fatura.getTarih() : LocalDate.now();
        return stokHareketleriIsle(fatura, tur, aciklama, hareketTarihi);
    }

    private List<Long> stokHareketleriIsle(Fatura fatura, String tur, String aciklama, java.time.LocalDate hareketTarihi) {
        List<Long> kritikStokIds = new ArrayList<>();
        List<StokHareket> hareketler = new ArrayList<>();
        // Hareket indeksi -> FEFO tüketim kırılımı. saveAll sonrası hareket id'si
        // oluşunca tüketim defterine bağlanır (iptalde geri yüklemek için).
        java.util.Map<Integer, List<com.raspel.erp.service.envanter.StokSeriService.TuketimDetay>> seriTuketimleri =
                new java.util.HashMap<>();
        // Depo bazli senkron: faturada depo secilmisse o, yoksa varsayilan aktif depo.
        Long depoId = depoStokService.coz(fatura.getDepoId(), fatura.getSirketId());
        for (FaturaKalem k : fatura.getKalemler()) {
            if (k.getStokId() == null) continue;
            Stok stok = stokRepository.findByIdForUpdate(k.getStokId())
                    .orElseThrow(() -> new ResourceNotFoundException("Stok", k.getStokId()));
            // Güvenlik: faturanın şirketi dışındaki stoklara dokunulamaz.
            tenantChecker.check(stok.getSirketId(), "Stok");
            if (fatura.getSirketId() != null && stok.getSirketId() != null && !fatura.getSirketId().equals(stok.getSirketId())) {
                throw new ResourceNotFoundException("Stok bu sirkete ait degil");
            }
            Long seriId = null;
            if ("CIKIS".equals(tur)) {
                BigDecimal adet = (k.getAdet() != null ? k.getAdet() : BigDecimal.ZERO);
                if (stok.getMiktar().compareTo(adet) < 0) {
                    if (negatifStokIzinli(fatura.getSirketId())) {
                        log.warn("Negatif stok izni açık; stok eksiye düşüyor. Ürün: {} - Mevcut: {}, İstenen: {}",
                                stok.getAd(), stok.getMiktar(), adet);
                    } else {
                        throw new BusinessException("Yetersiz stok! Ürün: " + stok.getAd()
                                + ", Mevcut: " + stok.getMiktar() + ", İstenen: " + adet);
                    }
                }
                stok.setMiktar(stok.getMiktar().subtract(adet));
                // FEFO seri/lot tüketimi (seri takibi varsa)
                var tuketilenSeriler = stokSeriService.fefoTuketDetay(k.getStokId(), depoId, adet);
                if (tuketilenSeriler.size() == 1) seriId = tuketilenSeriler.get(0).seriId();
                if (!tuketilenSeriler.isEmpty()) {
                    seriTuketimleri.put(hareketler.size(), tuketilenSeriler);
                }
                // COGS anlık görüntüsü: satış anındaki ağırlıklı ortalama birim maliyet
                BigDecimal birimMaliyet = maliyetService.cikisIsle(stok, adet, stok.getMiktar(),
                        fatura.getSirketId(), "FATURA", fatura.getId());
                if (birimMaliyet == null) birimMaliyet = BigDecimal.ZERO;
                k.setBirimMaliyet(birimMaliyet);
                k.setMaliyetTutar(birimMaliyet.multiply(adet).setScale(2, RoundingMode.HALF_UP));
                faturaKalemRepository.save(k);
            } else {
                BigDecimal eskiMiktar = stok.getMiktar() != null ? stok.getMiktar() : BigDecimal.ZERO;
                BigDecimal yeniMiktar = (k.getAdet() != null ? k.getAdet() : BigDecimal.ZERO);
                BigDecimal yeniBirimFiyat = k.getBirimFiyat() != null ? k.getBirimFiyat() : BigDecimal.ZERO;
                yeniBirimFiyat = tlKarsiliginaCevir(fatura, yeniBirimFiyat);
                BigDecimal eskiFiyat = stok.getFiyat() != null ? stok.getFiyat() : BigDecimal.ZERO;

                stok.setMiktar(eskiMiktar.add(yeniMiktar));

                // Bu dal GIRIS uretir; ancak satis faturasi iptali de buradan gecer.
                // Alis fiyati/tedarikci yalnizca gercek alis girisinde guncellenir; aksi
                // halde satis iptali stok kartinin alis fiyatini ve tedarikcisini satis
                // fiyati/musterisi ile ezer.
                if (fatura.getTur() == Fatura.FaturaTur.ALIS) {
                    BigDecimal toplamMiktar = eskiMiktar.add(yeniMiktar);
                    BigDecimal agirlikliOrtalama;
                    if (toplamMiktar.compareTo(BigDecimal.ZERO) > 0) {
                        agirlikliOrtalama = eskiMiktar.multiply(eskiFiyat)
                                .add(yeniMiktar.multiply(yeniBirimFiyat))
                                .divide(toplamMiktar, 2, RoundingMode.HALF_UP);
                    } else {
                        agirlikliOrtalama = yeniBirimFiyat;
                    }
                    stok.setFiyat(agirlikliOrtalama);
                    stok.setTedarikciFiyat(yeniBirimFiyat);
                    if (fatura.getCariHesap() != null) {
                        stok.setTedarikciId(fatura.getCariHesap().getId());
                    }
                }
                // Ağırlıklı ortalama maliyet motoru. İade/geri alma girişlerinde orijinal
                // kalem maliyeti varsa o kullanılır; normal alışta alış birim fiyatı,
                // satış iptalinde ise satış anındaki COGS (yoksa güncel ortalama) kullanılır.
                BigDecimal girisBirimMaliyet;
                if (fatura.getTur() == Fatura.FaturaTur.ALIS) {
                    girisBirimMaliyet = k.getBirimMaliyet() != null ? k.getBirimMaliyet() : yeniBirimFiyat;
                } else {
                    girisBirimMaliyet = k.getBirimMaliyet() != null
                            ? k.getBirimMaliyet() : maliyetService.ortalamaMaliyet(stok);
                }
                maliyetService.girisIsle(stok, eskiMiktar, yeniMiktar, girisBirimMaliyet,
                        fatura.getSirketId(), "FATURA", fatura.getId());
            }
            stokRepository.save(stok);
            // Depo stok senkronu (giris/çikis)
            BigDecimal depoDelta = "CIKIS".equals(tur)
                    ? (k.getAdet() != null ? k.getAdet() : BigDecimal.ZERO).negate()
                    : (k.getAdet() != null ? k.getAdet() : BigDecimal.ZERO);
            depoStokService.guncelle(depoId, k.getStokId(), depoDelta);

            if (stok.getMinMiktar() != null && stok.getMiktar().compareTo(stok.getMinMiktar()) < 0) {
                log.warn("Kritik stok seviyesi! {} - Mevcut: {}, Minimum: {}", stok.getAd(), stok.getMiktar(), stok.getMinMiktar());
                kritikStokIds.add(stok.getId());
            }

            hareketler.add(StokHareket.builder()
                    .stok(stok).tur(tur)
                    .miktar((k.getAdet() != null ? k.getAdet() : BigDecimal.ZERO))
                    .hareketTarihi(hareketTarihi)
                    .aciklama(aciklama)
                    .cariHesap(fatura.getCariHesap())
                    .depoId(depoId)
                    .seriId(seriId)
                    .kaynakTip("FATURA").kaynakId(fatura.getId())
                    .build());
        }
        // Hareketleri tek batch'te kaydet (kalem başına ayrı INSERT yerine)
        if (!hareketler.isEmpty()) {
            stokHareketRepository.saveAll(hareketler);
        }
        // FEFO tüketimlerini kaydedilen hareketlere bağla (iptalde geri yüklenir).
        if (!seriTuketimleri.isEmpty()) {
            seriTuketimleri.forEach((indeks, tuketimler) -> {
                Long hareketId = hareketler.get(indeks).getId();
                stokSeriService.tuketimKaydet(hareketId, tuketimler, fatura.getSirketId());
            });
        }
        cacheYardimci.commitSonrasiTemizle("stoklar", "dashboard");
        return kritikStokIds;
    }

    private void kritikStokUyarisiGonder(List<Long> kritikStokIds, Long sirketId) {
        if (kritikStokIds == null || kritikStokIds.isEmpty()) return;
        try {
            String sirketEmail = null;
            if (sirketId != null) {
                sirketEmail = sirketRepository.findById(sirketId).map(Sirket::getEmail).orElse(null);
            }
            // Kritik stoklar tek sorguda yuklenir; kalem basina findById cagirmak N+1 uretir.
            for (Stok stok : stokRepository.findAllById(new LinkedHashSet<>(kritikStokIds))) {
                if (stok == null) continue;
                if (sirketId != null) {
                    Long bildirimSirketId = sirketId;
                    com.raspel.erp.support.AfterCommitExecutor.calistir(() -> bildirimService.bildirimGonder(bildirimSirketId, "STOK",
                            "Kritik Stok: " + stok.getAd(),
                            "Mevcut: " + stok.getMiktar() + ", Minimum: " + stok.getMinMiktar()));
                }
                if (sirketEmail != null && !sirketEmail.isBlank()) {
                    String bildirimEmail = sirketEmail;
                    com.raspel.erp.support.AfterCommitExecutor.calistir(() -> emailService.stokUyarisiGonder(bildirimEmail, stok.getAd(),
                            stok.getMiktar() != null ? stok.getMiktar().toString() : "0",
                            stok.getBirim() != null ? stok.getBirim() : ""));
                }
            }
        } catch (Exception e) {
            log.warn("Kritik stok uyarısı gönderilemedi: {}", e.getMessage());
        }
    }

    /**
     * Faturanın vade tarihini hesaplar.
     * Öncelik: DTO'da açıkça verilen vade tarihi -> Cari hesabın ödeme vadesi -> Fatura tarihi.
     */
    private LocalDate vadeTarihiHesapla(FaturaDTO dto, CariHesap cariHesap) {
        if (dto.getVadeTarihi() != null) return dto.getVadeTarihi();
        LocalDate tarih = dto.getTarih() != null ? dto.getTarih() : LocalDate.now();
        if (cariHesap != null && cariHesap.getOdemeVadesi() != null) {
            return tarih.plusDays(cariHesap.getOdemeVadesi());
        }
        return tarih;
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

    private FaturaDTO entityDTOyeCevir(Fatura fatura) {
        Map<Long, Stok> stokHaritasi = stokRepository.findAllById(
                fatura.getKalemler().stream()
                        .map(FaturaKalem::getStokId)
                        .filter(id -> id != null)
                        .collect(Collectors.toList())
        ).stream().collect(Collectors.toMap(Stok::getId, s -> s, (s1, s2) -> s1));
        Map<Long, String> depoHaritasi = fatura.getDepoId() == null ? Map.of()
                : depoRepository.findAllById(List.of(fatura.getDepoId())).stream()
                        .collect(Collectors.toMap(com.raspel.erp.entity.sube.Depo::getId, com.raspel.erp.entity.sube.Depo::getAd, (a, b) -> a));
        List<FaturaOdeme> odemeKayitlari = fatura.getId() != null && faturaOdemeRepository != null
                ? faturaOdemeRepository.findByFaturaIdOrderBySiraAsc(fatura.getId()) : List.of();
        if (odemeKayitlari == null) odemeKayitlari = List.of();
        Set<Long> kasaIdler = new HashSet<>();
        if (fatura.getKasaId() != null) kasaIdler.add(fatura.getKasaId());
        Set<Long> bankaIdler = new HashSet<>();
        for (FaturaOdeme o : odemeKayitlari) {
            if (o.getKasaId() != null) kasaIdler.add(o.getKasaId());
            if (o.getBankaId() != null) bankaIdler.add(o.getBankaId());
        }
        Map<Long, String> kasaHaritasi = kasaIdler.isEmpty() ? Map.of()
                : kasaRepository.findAllById(kasaIdler).stream()
                        .collect(Collectors.toMap(Kasa::getId, Kasa::getAd, (a, b) -> a));
        Map<Long, String> bankaHaritasi = bankaIdler.isEmpty() ? Map.of()
                : bankaRepository.findAllById(bankaIdler).stream()
                        .collect(Collectors.toMap(com.raspel.erp.entity.finans.Banka::getId,
                                com.raspel.erp.entity.finans.Banka::getAd, (a, b) -> a));
        List<FaturaOdemeDTO> odemeler = odemeKayitlari.stream()
                .map(o -> odemeDTOyaCevir(o, kasaHaritasi, bankaHaritasi))
                .collect(Collectors.toList());
        Map<Long, Teslimat> teslimatlar = teslimatHaritasi(List.of(fatura.getId()));
        return entityDTOyeCevir(fatura, stokHaritasi, depoHaritasi, kasaHaritasi, bankaHaritasi,
                teslimatlar, driverAdHaritasi(teslimatlar.values()), odemeler);
    }

    private FaturaOdemeDTO odemeDTOyaCevir(FaturaOdeme o, Map<Long, String> kasaHaritasi,
                                           Map<Long, String> bankaHaritasi) {
        return FaturaOdemeDTO.builder()
                .id(o.getId())
                .sira(o.getSira())
                .odemeYontemi(o.getOdemeYontemi())
                .tutar(o.getTutar())
                .kasaId(o.getKasaId())
                .kasaAd(o.getKasaId() != null ? kasaHaritasi.get(o.getKasaId()) : null)
                .bankaId(o.getBankaId())
                .bankaAd(o.getBankaId() != null ? bankaHaritasi.get(o.getBankaId()) : null)
                .posTerminaliId(o.getPosTerminaliId())
                .posAd(o.getPosAd())
                .taksitKurum(o.getTaksitKurum())
                .taksitTutar(o.getTaksitTutar())
                .taksitSayisi(o.getTaksitSayisi())
                .periyotAy(o.getPeriyotAy())
                .komisyonTutar(o.getKomisyonTutar())
                .valorTarihi(o.getValorTarihi())
                .aciklama(o.getAciklama())
                .build();
    }

    /** Fatura id'leri icin teslimat kayitlarini tek sorguda getirir. */
    private Map<Long, Teslimat> teslimatHaritasi(Collection<Long> faturaIdler) {
        if (faturaIdler == null || faturaIdler.isEmpty()) return Map.of();
        return teslimatRepository.findByFaturaIdIn(faturaIdler).stream()
                .collect(Collectors.toMap(Teslimat::getFaturaId, t -> t, (a, b) -> a));
    }

    /** Teslimatlarin sofor adlarini tek sorguda getirir. */
    private Map<Long, String> driverAdHaritasi(Collection<Teslimat> teslimatlar) {
        Set<Long> driverIdler = teslimatlar.stream()
                .map(Teslimat::getDriverId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        if (driverIdler.isEmpty()) return Map.of();
        return personelRepository.findAllById(driverIdler).stream()
                .collect(Collectors.toMap(
                        com.raspel.erp.entity.ik.Personel::getId,
                        p -> {
                            String ad = p.getAd() == null ? "" : p.getAd().trim();
                            String soyad = p.getSoyad() == null ? "" : p.getSoyad().trim();
                            return (ad + " " + soyad).trim();
                        },
                        (a, b) -> a));
    }

    /**
     * Sayfa içindeki tüm faturaların kalemlerindeki stokları tek sorguda yükler,
     * böylece fatura başına ayrı stok sorgusu (N+1) çalışmaz.
     */
    private Page<FaturaDTO> sayfaDTOyaCevir(Page<Fatura> sayfa) {
        Set<Long> stokIdler = new HashSet<>();
        Set<Long> depoIdler = new HashSet<>();
        Set<Long> kasaIdler = new HashSet<>();
        for (Fatura f : sayfa.getContent()) {
            for (FaturaKalem k : f.getKalemler()) {
                if (k.getStokId() != null) stokIdler.add(k.getStokId());
            }
            if (f.getDepoId() != null) depoIdler.add(f.getDepoId());
            if (f.getKasaId() != null) kasaIdler.add(f.getKasaId());
        }
        Map<Long, Stok> stokHaritasi = stokIdler.isEmpty() ? Map.of()
                : stokRepository.findAllById(stokIdler).stream()
                        .collect(Collectors.toMap(Stok::getId, s -> s, (s1, s2) -> s1));
        // Depo ve kasa adlari sayfa basina tek sorguda (fatura basina 2 sorgu yerine).
        Map<Long, String> depoHaritasi = depoIdler.isEmpty() ? Map.of()
                : depoRepository.findAllById(depoIdler).stream()
                        .collect(Collectors.toMap(com.raspel.erp.entity.sube.Depo::getId, com.raspel.erp.entity.sube.Depo::getAd, (a, b) -> a));
        Map<Long, String> kasaHaritasi = kasaIdler.isEmpty() ? Map.of()
                : kasaRepository.findAllById(kasaIdler).stream()
                        .collect(Collectors.toMap(Kasa::getId, Kasa::getAd, (a, b) -> a));
        // Teslimat durumu + sofor adi sayfa basina tek sorguyla (fatura basina sorgu yok).
        Set<Long> faturaIdler = sayfa.getContent().stream().map(Fatura::getId).collect(Collectors.toSet());
        Map<Long, Teslimat> teslimatHaritasi = teslimatHaritasi(faturaIdler);
        Map<Long, String> driverAdlari = driverAdHaritasi(teslimatHaritasi.values());
        List<FaturaOdeme> odemeKayitlari = faturaIdler.isEmpty() || faturaOdemeRepository == null
                ? List.of() : faturaOdemeRepository.findByFaturaIdInOrderByFaturaIdAscSiraAsc(faturaIdler);
        if (odemeKayitlari == null) odemeKayitlari = List.of();
        Set<Long> bankaIdler = new HashSet<>();
        for (FaturaOdeme o : odemeKayitlari) {
            if (o.getKasaId() != null) kasaIdler.add(o.getKasaId());
            if (o.getBankaId() != null) bankaIdler.add(o.getBankaId());
        }
        Map<Long, String> kasaHaritasiSon = kasaIdler.isEmpty() ? Map.of()
                : kasaRepository.findAllById(kasaIdler).stream()
                        .collect(Collectors.toMap(Kasa::getId, Kasa::getAd, (a, b) -> a));
        Map<Long, String> bankaHaritasi = bankaIdler.isEmpty() ? Map.of()
                : bankaRepository.findAllById(bankaIdler).stream()
                        .collect(Collectors.toMap(com.raspel.erp.entity.finans.Banka::getId,
                                com.raspel.erp.entity.finans.Banka::getAd, (a, b) -> a));
        Map<Long, List<FaturaOdemeDTO>> odemelerMap = new HashMap<>();
        for (FaturaOdeme o : odemeKayitlari) {
            odemelerMap.computeIfAbsent(o.getFaturaId(), k -> new ArrayList<>())
                    .add(odemeDTOyaCevir(o, kasaHaritasiSon, bankaHaritasi));
        }
        return sayfa.map(f -> entityDTOyeCevir(f, stokHaritasi, depoHaritasi, kasaHaritasiSon, bankaHaritasi,
                teslimatHaritasi, driverAdlari, odemelerMap.getOrDefault(f.getId(), List.of())));
    }

    private FaturaDTO entityDTOyeCevir(Fatura fatura, Map<Long, Stok> stokHaritasi,
                                       Map<Long, String> depoHaritasi, Map<Long, String> kasaHaritasi,
                                       Map<Long, String> bankaHaritasi,
                                       Map<Long, Teslimat> teslimatHaritasi,
                                       Map<Long, String> driverAdlari,
                                       List<FaturaOdemeDTO> odemeler) {

        List<FaturaKalemDTO> kalemDTO = fatura.getKalemler().stream().map(k -> {
            String stokAd = null;
            String stokKodu = null;
            if (k.getStokId() != null && stokHaritasi.containsKey(k.getStokId())) {
                Stok s = stokHaritasi.get(k.getStokId());
                stokAd = s.getAd();
                stokKodu = s.getStokKodu();
            }
            return FaturaKalemDTO.builder()
                    .id(k.getId())
                    .aciklama(k.getAciklama())
                    .adet(k.getAdet())
                    .birimFiyat(k.getBirimFiyat())
                    .kdvOrani(k.getKdvOrani())
                    .iskontoOrani(k.getIskontoOrani())
                    .tutar(k.getTutar())
                    .stokId(k.getStokId())
                    .stokAd(stokAd)
                    .stokKodu(stokKodu)
                    .agirlik(k.getAgirlik())
                    .build();
        }).collect(Collectors.toList());

        BigDecimal toplamAgirlik = fatura.getKalemler().stream()
                .map(k -> k.getAgirlik() != null
                        ? k.getAgirlik().multiply((k.getAdet() != null ? k.getAdet() : BigDecimal.ZERO))
                        : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Teslimat teslimat = fatura.getId() != null ? teslimatHaritasi.get(fatura.getId()) : null;

        return FaturaDTO.builder()
                .id(fatura.getId())
                .faturaNumarasi(fatura.getFaturaNumarasi())
                .tarih(fatura.getTarih())
                .vadeTarihi(fatura.getVadeTarihi())
                .tur(fatura.getTur().name())
                .durum(fatura.getDurum().name())
                .cariHesapId(fatura.getCariHesap() != null ? fatura.getCariHesap().getId() : null)
                .cariHesapAd(fatura.getCariHesap() != null ? fatura.getCariHesap().getAd() : null)
                .aciklama(fatura.getAciklama())
                .araToplam(fatura.getAraToplam())
                .kdv(fatura.getKdv())
                .genelToplam(fatura.getGenelToplam())
                .genelIskontoTutari(fatura.getGenelIskontoTutari())
                .kampanyaIndirimi(fatura.getKampanyaIndirimi())
                .hediyeCekiKodu(fatura.getHediyeCekiKodu())
                .hediyeCekiTutari(fatura.getHediyeCekiTutari())
                .sadakatKullanilanPuan(fatura.getSadakatKullanilanPuan())
                .sadakatKazanilanPuan(fatura.getSadakatKazanilanPuan())
                .degisimKrediId(fatura.getDegisimKrediId())
                .degisimKrediTutari(fatura.getDegisimKrediTutari())
                .toplamAgirlik(toplamAgirlik)
                .odemeDurumu(fatura.getOdemeDurumu())
                .odenenTutar(fatura.getOdenenTutar())
                .kalanTutar(fatura.getKalanTutar())
                .kalemler(kalemDTO)
                .olusturmaTarihi(fatura.getOlusturmaTarihi())
                .olusturanKullaniciId(fatura.getOlusturanKullaniciId())
                .olusturanKullaniciAdi(fatura.getOlusturanKullaniciAdi())
                .teslimEden(fatura.getTeslimEden())
                .teslimDurumu(fatura.getTeslimDurumu())
                .teslimNotu(fatura.getTeslimNotu())
                .teslimFotograf(fatura.getTeslimFotograf())
                .teslimatVar(teslimat != null)
                .teslimatDurum(teslimat != null ? teslimat.getDurum() : null)
                .driverAd(teslimat != null && teslimat.getDriverId() != null
                        ? driverAdlari.get(teslimat.getDriverId())
                        : null)
                .depoId(fatura.getDepoId())
                .subeId(fatura.getSubeId())
                .masrafMerkezi(fatura.getMasrafMerkezi())
                .projeId(fatura.getProjeId())
                .depoAd(fatura.getDepoId() != null ? depoHaritasi.get(fatura.getDepoId()) : null)
                .paraBirimi(fatura.getParaBirimi())
                .odemeYontemi(fatura.getOdemeYontemi())
                .taksitKurum(fatura.getTaksitKurum())
                .bankaId(fatura.getBankaId())
                .kartaBankaAktar(fatura.getKartaBankaAktar())
                .posTerminaliId(fatura.getPosTerminaliId())
                .posAd(fatura.getPosAd())
                .komisyonTutar(fatura.getKomisyonTutar())
                .valorTarihi(fatura.getValorTarihi())
                .kur(fatura.getKur())
                .taksitTutar(fatura.getTaksitTutar())
                .kasaId(fatura.getKasaId())
                .kasaAd(fatura.getKasaId() != null ? kasaHaritasi.get(fatura.getKasaId()) : null)
                .irsaliyeId(fatura.getIrsaliyeId())
                .siparisId(fatura.getSiparisId())
                .stokIslendi(fatura.getStokIslendi())
                .satinalmaSiparisId(fatura.getSatinalmaSiparisId())
                .odemeler(odemeler)
                .build();
    }

    /**
     * Liste ekranı KPI şeridi için özet: gerçekleşmiş (KESİLDİ) faturaların
     * adet / ciro / tahsil edilen / kalan toplamları.
     */
    @Transactional(readOnly = true)
    public com.raspel.erp.dto.ticaret.FaturaOzetDTO ozet(Long sirketId, String tur, LocalDate baslangic, LocalDate bitis) {
        return ozet(sirketId, null, tur, null, null, null, null, baslangic, bitis);
    }

    /**
     * Filtre-duyarlı KPI özeti. Durum filtresi verilmezse finansal tutarlılık
     * için varsayılan KESİLDİ kabul edilir; açıkça durum seçilirse o durum
     * kullanılır.
     */
    @Transactional(readOnly = true)
    public com.raspel.erp.dto.ticaret.FaturaOzetDTO ozet(Long sirketId, String q, String tur, String durum,
                                                         String odemeDurumu, Boolean vadesiGecen,
                                                         Boolean teslimatVar, LocalDate baslangic, LocalDate bitis) {
        return ozet(sirketId, null, q, tur, durum, odemeDurumu, vadesiGecen, teslimatVar, baslangic, bitis);
    }

    /** Sube kapsamli fatura ozeti (KPI seridi). */
    @Transactional(readOnly = true)
    public com.raspel.erp.dto.ticaret.FaturaOzetDTO ozet(Long sirketId, Long subeId, String q, String tur,
                                                         String durum, String odemeDurumu, Boolean vadesiGecen,
                                                         Boolean teslimatVar, LocalDate baslangic, LocalDate bitis) {
        Fatura.FaturaTur turEnum;
        try {
            turEnum = tur != null ? Fatura.FaturaTur.valueOf(tur) : Fatura.FaturaTur.SATIS;
        } catch (IllegalArgumentException e) {
            turEnum = Fatura.FaturaTur.SATIS;
        }

        Fatura.FaturaDurum durumEnum;
        try {
            durumEnum = (durum != null && !durum.isBlank())
                    ? Fatura.FaturaDurum.valueOf(durum)
                    : Fatura.FaturaDurum.KESILDI;
        } catch (IllegalArgumentException e) {
            durumEnum = Fatura.FaturaDurum.KESILDI;
        }

        String like = com.raspel.erp.util.AramaTemizleyici.like(q);
        String odeme = (odemeDurumu == null || odemeDurumu.isBlank()) ? null : odemeDurumu;
        Object[] r = subeId == null
                ? faturaRepository.ozetFiltreli(sirketId, like, baslangic, bitis,
                        turEnum, durumEnum, odeme, vadesiGecen, teslimatVar, LocalDate.now())
                : faturaRepository.ozetFiltreliKapsamli(sirketId, subeId, like, baslangic, bitis,
                        turEnum, durumEnum, odeme, vadesiGecen, teslimatVar, LocalDate.now());
        return ozetDTO(r);
    }

    private com.raspel.erp.dto.ticaret.FaturaOzetDTO ozetDTO(Object[] r) {
        if (r == null || r.length == 0) {
            return com.raspel.erp.dto.ticaret.FaturaOzetDTO.builder()
                    .adet(0L).ciro(BigDecimal.ZERO).tahsilEdilen(BigDecimal.ZERO).kalan(BigDecimal.ZERO).build();
        }
        Object[] satir = (r[0] instanceof Object[]) ? (Object[]) r[0] : r;
        long adet = satir[0] != null ? ((Number) satir[0]).longValue() : 0L;
        BigDecimal ciro = satir[1] != null ? (BigDecimal) satir[1] : BigDecimal.ZERO;
        BigDecimal tahsil = satir[2] != null ? (BigDecimal) satir[2] : BigDecimal.ZERO;
        BigDecimal kalan = satir[3] != null ? (BigDecimal) satir[3] : BigDecimal.ZERO;
        return com.raspel.erp.dto.ticaret.FaturaOzetDTO.builder()
                .adet(adet).ciro(ciro).tahsilEdilen(tahsil).kalan(kalan).build();
    }
}