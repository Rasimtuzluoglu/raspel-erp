package com.raspel.erp.service.envanter;

import com.raspel.erp.config.TenantChecker;
import com.raspel.erp.config.CacheYardimci;
import com.raspel.erp.dto.envanter.StokDTO;
import com.raspel.erp.dto.envanter.StokHareketDTO;
import com.raspel.erp.dto.envanter.KritikStokDTO;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import com.raspel.erp.service.sistem.BildirimService;
import com.raspel.erp.entity.finans.CariHesap;
import com.raspel.erp.repository.finans.CariHesapRepository;
import com.raspel.erp.entity.finans.Hareket;
import com.raspel.erp.entity.envanter.Stok;
import com.raspel.erp.entity.envanter.StokHareket;
import com.raspel.erp.entity.envanter.StokFiyat;
import com.raspel.erp.dto.envanter.StokFiyatDTO;
import com.raspel.erp.repository.envanter.StokHareketRepository;
import com.raspel.erp.repository.envanter.StokRepository;
import com.raspel.erp.repository.envanter.StokFiyatRepository;

@Service
@Transactional
@RequiredArgsConstructor
@Slf4j
public class StokService {

    private static final BigDecimal YUZ = BigDecimal.valueOf(100);

    private final StokRepository stokRepository;
    private final StokHareketRepository stokHareketRepository;
    private final CariHesapRepository cariHesapRepository;
    private final BildirimService bildirimService;
    private final com.raspel.erp.service.sistem.DashboardYayinService dashboardYayinService;
        private final TenantChecker tenantChecker;
    private final CacheYardimci cacheYardimci;
    private final StokFiyatRepository stokFiyatRepository;
    private final com.raspel.erp.service.sube.DepoStokService depoStokService;
    private final com.raspel.erp.repository.sube.DepoRepository depoRepository;
    private final com.raspel.erp.repository.envanter.StokSeriRepository stokSeriRepository;
    private final com.raspel.erp.service.envanter.MaliyetService maliyetService;
    private final BarkodUretService barkodUretService;
    private final com.raspel.erp.service.sistem.KategoriService kategoriService;
    private final com.raspel.erp.service.sistem.TcmbKurService tcmbKurService;

    // ---------- OZET (KPI) ----------

    /**
     * Stok liste ekrani ust ozeti: toplam urun, kritik adet, toplam stok
     * degeri ve kategori sayisi. Tum degerler tek/az sayida sorguyle gelir.
     */
    @Transactional(readOnly = true)
    public com.raspel.erp.dto.envanter.StokOzetDTO ozet(Long sirketId) {
        if (sirketId == null) {
            return com.raspel.erp.dto.envanter.StokOzetDTO.builder()
                    .toplamUrun(0).kritikSayi(0)
                    .toplamDeger(BigDecimal.ZERO).kategoriSayisi(0)
                    .build();
        }
        long toplam = stokRepository.countBySirketId(sirketId);
        long kritik = stokRepository.countKritikStokBySirketId(sirketId);
        BigDecimal deger = stokRepository.toplamStokDegeriBySirketId(sirketId);
        long kategori = stokRepository.kategoriDagilimi(sirketId).size();
        return com.raspel.erp.dto.envanter.StokOzetDTO.builder()
                .toplamUrun(toplam)
                .kritikSayi(kritik)
                .toplamDeger(deger != null ? deger : BigDecimal.ZERO)
                .kategoriSayisi(kategori)
                .build();
    }

    // ---------- ÇOKLU FİYAT ----------

    @Transactional(readOnly = true)
    public List<StokFiyatDTO> fiyatlariGetir(Long stokId) {
        Stok stok = stokRepository.findById(stokId)
                .orElseThrow(() -> new ResourceNotFoundException("Stok", stokId));
        tenantChecker.check(stok.getSirketId(), "Stok");
        return stokFiyatRepository.findByStokIdOrderByFiyatAsc(stokId)
                .stream().map(this::fiyatEntityToDTO).collect(Collectors.toList());
    }

    /**
     * Birden fazla stok icin fiyat tanimlarini tek sorguda getirir.
     * Hizli Satis gibi N adet stok fiyati isteyen akislarda N HTTP/DB istegini
     * tek istege indirir. Yalnizca istege bagli sirkete ait stoklar doner.
     */
    @Transactional(readOnly = true)
    public Map<Long, List<StokFiyatDTO>> fiyatlariTopluGetir(List<Long> stokIdler, Long sirketId) {
        Map<Long, List<StokFiyatDTO>> sonuc = new java.util.LinkedHashMap<>();
        if (stokIdler == null || stokIdler.isEmpty()) {
            return sonuc;
        }
        List<Long> izinli = stokRepository.findAllById(stokIdler).stream()
                .filter(s -> sirketId == null || sirketId.equals(s.getSirketId()))
                .map(Stok::getId)
                .collect(Collectors.toList());
        for (Long id : izinli) {
            sonuc.put(id, new ArrayList<>());
        }
        if (!izinli.isEmpty()) {
            stokFiyatRepository.findByStokIdInOrderByFiyatAsc(izinli).forEach(f ->
                    sonuc.computeIfAbsent(f.getStokId(), k -> new ArrayList<>()).add(fiyatEntityToDTO(f)));
        }
        return sonuc;
    }

    public StokFiyatDTO fiyatEkle(Long stokId, StokFiyatDTO dto, Long sirketId) {
        Stok stok = stokRepository.findById(stokId)
                .orElseThrow(() -> new ResourceNotFoundException("Stok", stokId));
        tenantChecker.check(stok.getSirketId(), "Stok");
        if (dto.getAd() == null || dto.getAd().isBlank()) {
            throw new BusinessException("Fiyat adı boş olamaz");
        }
        StokFiyat fiyat = StokFiyat.builder()
                .stokId(stokId)
                .ad(dto.getAd())
                .fiyat(dto.getFiyat() != null ? dto.getFiyat() : BigDecimal.ZERO)
                .sirketId(sirketId)
                .build();
        return fiyatEntityToDTO(stokFiyatRepository.save(fiyat));
    }

    public StokFiyatDTO fiyatGuncelle(Long id, StokFiyatDTO dto) {
        StokFiyat fiyat = stokFiyatRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("StokFiyat", id));
        Stok stok = stokRepository.findById(fiyat.getStokId())
                .orElseThrow(() -> new ResourceNotFoundException("Stok", fiyat.getStokId()));
        tenantChecker.check(stok.getSirketId(), "Stok");
        if (dto.getAd() != null && !dto.getAd().isBlank()) fiyat.setAd(dto.getAd());
        if (dto.getFiyat() != null) fiyat.setFiyat(dto.getFiyat());
        return fiyatEntityToDTO(stokFiyatRepository.save(fiyat));
    }

    public void fiyatSil(Long id) {
        StokFiyat fiyat = stokFiyatRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("StokFiyat", id));
        Stok stok = stokRepository.findById(fiyat.getStokId())
                .orElseThrow(() -> new ResourceNotFoundException("Stok", fiyat.getStokId()));
        tenantChecker.check(stok.getSirketId(), "Stok");
        stokFiyatRepository.deleteById(id);
    }

    private StokFiyatDTO fiyatEntityToDTO(StokFiyat f) {
        return StokFiyatDTO.builder()
                .id(f.getId()).stokId(f.getStokId()).ad(f.getAd()).fiyat(f.getFiyat())
                .sirketId(f.getSirketId()).olusturmaTarihi(f.getOlusturmaTarihi())
                .build();
    }

    @Transactional(readOnly = true)
    public Page<StokDTO> tumunuGetir(Long sirketId, Pageable pageable) {
        Page<Stok> page = stokRepository.findBySirketIdOrderByAd(sirketId, pageable);
        Map<Long, String> tedarikciAdlari = tedarikciAdlari(page.getContent());
        Map<Long, List<StokFiyatDTO>> fiyatlar = fiyatHaritasi(page.getContent());
        return page.map(s -> entityToDTO(s, tedarikciAdlari, fiyatlar));
    }

    /**
     * Sunucu tarafında filtrelenmiş, aranmış ve sayfalanmış stok listesi.
     * 5000+ kayıt için tüm kayıtları çekmek yerine sorgu seviyesinde filtre uygular.
     */
    @Transactional(readOnly = true)
    public Page<StokDTO> filtreli(Long sirketId, String q, String kategori, String marka,
                                  String stokGrubu, BigDecimal minFiyat, BigDecimal maxFiyat, Long depoId,
                                  Boolean sadeceStokta, Pageable pageable) {
        Page<Stok> page = stokRepository.filtreli(sirketId, likeDeseni(q), esitMiDeseni(kategori),
                likeDeseni(marka), esitMiDeseni(stokGrubu), minFiyat, maxFiyat, depoId, sadeceStokta, pageable);
        Map<Long, String> tedarikciAdlari = tedarikciAdlari(page.getContent());
        Map<Long, List<StokFiyatDTO>> fiyatlar = fiyatHaritasi(page.getContent());
        return page.map(s -> entityToDTO(s, tedarikciAdlari, fiyatlar));
    }

    /**
     * Kategori, üretim tipi ve marka dağılımı (değer + ürün sayısı), tüm
     * katalogdan. Liste ekranındaki grup çipleri ve POS filtre seçenekleri bu
     * veriyi kullanır; önceden sayfa satırlarından hesaplandığı için hem eksik
     * hem yanlış bilgi gösteriyordu.
     */
    @Transactional(readOnly = true)
    public Map<String, Object> gruplamaDagilimi(Long sirketId) {
        Map<String, Object> sonuc = new java.util.LinkedHashMap<>();
        if (sirketId == null) {
            sonuc.put("kategoriler", List.of());
            sonuc.put("stokGruplari", List.of());
            sonuc.put("markalar", List.of());
            return sonuc;
        }
        sonuc.put("kategoriler", dagilimHaritasi(stokRepository.kategoriDagilimi(sirketId)));
        sonuc.put("stokGruplari", dagilimHaritasi(stokRepository.stokGrubuDagilimi(sirketId)));
        sonuc.put("markalar", dagilimHaritasi(stokRepository.markaDagilimi(sirketId)));
        return sonuc;
    }

    private List<Map<String, Object>> dagilimHaritasi(List<Object[]> satirlar) {
        List<Map<String, Object>> liste = new ArrayList<>();
        for (Object[] satir : satirlar) {
            String deger = (String) satir[0];
            if (deger == null || deger.isBlank()) continue;
            Map<String, Object> m = new java.util.LinkedHashMap<>();
            m.put("deger", deger);
            m.put("adet", satir[1] instanceof Number n ? n.longValue() : 0L);
            liste.add(m);
        }
        return liste;
    }

    private String bosIseNull(String s) {
        return (s == null || s.isBlank()) ? null : s;
    }

    /**
     * Sınıflandırma filtresi (kategori / üretim tipi) karşılaştırma değeri.
     * Sorgu tarafı `lower(kolon) = :deger` ile karşılaştırdığı için gelen metin
     * de küçük harfe indirilir; aksi halde "Gıda" seçilip 0 kayıt dönüyordu.
     */
    private String esitMiDeseni(String s) {
        return bosIseNull(s) == null ? null : s.trim().toLowerCase(java.util.Locale.forLanguageTag("tr"));
    }

    /**
     * LIKE deseni üretir: joker karakterler kaçışlanır, minimum uzunluk uygulanır.
     *
     * <p>Eski uygulama {@code "%" + s + "%"} idi; kullanıcı "%" yazdığında tüm
     * stok tablosu dönerdi. Ayrıca 1 karakterli arama neredeyse tüm kayıtları
     * getiriyordu.
     */
    private String likeDeseni(String s) {
        return com.raspel.erp.util.AramaTemizleyici.like(s);
    }

    @Transactional(readOnly = true)
    public List<StokDTO> ara(String q, Long sirketId) {
        if (sirketId == null) return List.of();
        List<Stok> sonuc = stokRepository.findBySirketIdAndBarkod(sirketId, q);
        if (sonuc.isEmpty()) {
            sonuc = stokRepository.findBySirketIdAndAdContainingIgnoreCase(sirketId, q);
        }
        Map<Long, String> tedarikciAdlari = tedarikciAdlari(sonuc);
        Map<Long, List<StokFiyatDTO>> fiyatlar = fiyatHaritasi(sonuc);
        return sonuc.stream().map(s -> entityToDTO(s, tedarikciAdlari, fiyatlar)).collect(Collectors.toList());
    }

    /**
     * En çok satan ürünleri (CIKIS hareket miktarına göre) tam StokDTO olarak döner.
     * POS ekranında hızlı erişim paneli için kullanılır.
     */
    @Transactional(readOnly = true)
    public List<StokDTO> enCokSatanlar(Long sirketId, int limit) {
        if (sirketId == null) return List.of();
        List<Map<String, Object>> satislar = stokHareketRepository.enCokSatanlarBySirket(sirketId);
        int cap = limit > 0 ? Math.min(limit, 50) : 12;
        // Tek sorguda stok kodu -> stok eslesmesi (satir basina sorgu yok).
        List<String> kodlar = satislar.stream().limit(cap)
                .map(m -> m.get("stokKodu"))
                .filter(java.util.Objects::nonNull)
                .map(Object::toString)
                .distinct()
                .collect(Collectors.toList());
        if (kodlar.isEmpty()) return List.of();
        Map<String, Stok> stokHaritasi = stokRepository.findBySirketIdAndStokKoduIn(sirketId, kodlar)
                .stream().collect(Collectors.toMap(Stok::getStokKodu, s -> s, (a, b) -> a));
        List<Stok> secilen = kodlar.stream().map(stokHaritasi::get)
                .filter(java.util.Objects::nonNull).collect(Collectors.toList());
        Map<Long, String> tedarikciAdlari = tedarikciAdlari(secilen);
        Map<Long, List<StokFiyatDTO>> fiyatlar = fiyatHaritasi(secilen);
        return secilen.stream().map(s -> entityToDTO(s, tedarikciAdlari, fiyatlar)).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public StokDTO barkodIleBul(String barkod, Long sirketId) {
        if (sirketId == null) return null;
        List<Stok> eslesenler = stokRepository.findBySirketIdAndBarkod(sirketId, barkod);
        if (eslesenler.size() > 1) {
            log.warn("Barkod '{}' sirket '{}' icin {} stok ile eslesiyor; ilki secildi (V88 unique kısıt sonrası bu durum olmamalı)",
                    barkod, sirketId, eslesenler.size());
        }
        Stok bulunan = eslesenler.stream().findFirst().orElse(null);
        if (bulunan == null) {
            // Barkodu bos urunlerin etiketinde stok kodu kodlanir; etiket taramasi
            // (QR/barkod) stok koduyla da urunu bulabilmeli.
            bulunan = stokRepository.findBySirketIdAndStokKodu(sirketId, barkod).orElse(null);
        }
        return bulunan != null ? entityToDTO(bulunan, tekTedarikciAdi(bulunan)) : null;
    }

    /** Boş/null stok kodunu trim eder; zorunlu olduğundan eksikse STK-<8hex> üretir. */
    private String normalizeStokKodu(String kod) {
        String k = kod == null ? null : kod.trim();
        return (k == null || k.isEmpty())
                ? "STK-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase()
                : k;
    }

    /** Boş/null barkodu NULL'a indirir (barkod opsiyonel). */
    private String normalizeBarkod(String barkod) {
        if (barkod == null) return null;
        String b = barkod.trim();
        return b.isEmpty() ? null : b;
    }

    /**
     * Tenant kontrolü yapılmış ham Stok entity'si döner (etiket/QR üretimi için).
     */
    @Transactional(readOnly = true)
    public Stok entityGetir(Long id) {
        Stok stok = stokRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Stok", id));
        tenantChecker.check(stok.getSirketId(), "Stok");
        return stok;
    }

    @Transactional(readOnly = true)
    @Cacheable(value = "stoklar", key = "T(com.raspel.erp.config.TenantChecker).tenantKey(#id)")
    public StokDTO getir(Long id) {
        Stok stok = stokRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Stok", id));
        tenantChecker.check(stok.getSirketId(), "Stok");
        return entityToDTO(stok, tekTedarikciAdi(stok));
    }

    @CacheEvict(value = "stoklar", allEntries = true)
    public StokDTO olustur(StokDTO dto, Long sirketId) {
        String stokKodu = normalizeStokKodu(dto.getStokKodu());
        String barkod = normalizeBarkod(dto.getBarkod());
        // Barkod opsiyonel; bos birakilirsa sirket ici EAN-13 otomatik uretilir.
        if (barkod == null) barkod = barkodUretService.ean13Uret(sirketId);
        // Kategori adi registry'de get-or-create edilir; legacy ad senkron tutulur.
        com.raspel.erp.entity.sistem.Kategori kategori = kategoriService.resolve(
                sirketId, com.raspel.erp.entity.sistem.KategoriKapsam.STOK, dto.getKategori());
        Stok s = Stok.builder().stokKodu(stokKodu).ad(dto.getAd())
                .birim(dto.getBirim()).fiyat(dto.getFiyat()).satisFiyati(dto.getSatisFiyati())
                .miktar(dto.getMiktar() != null ? dto.getMiktar() : BigDecimal.ZERO)
                .minMiktar(dto.getMinMiktar()).kdvOrani(dto.getKdvOrani()).stokGrubu(dto.getStokGrubu())
                .barkod(barkod).rafNo(dto.getRafNo()).marka(dto.getMarka())
                .agirlik(dto.getAgirlik())
                .kategori(kategori != null ? kategori.getAd() : dto.getKategori())
                .kategoriId(kategori != null ? kategori.getId() : null)
                .aciklama(dto.getAciklama()).fotoUrl(dto.getFotoUrl()).fotoThumbUrl(dto.getFotoThumbUrl()).birim2(dto.getBirim2())
                .cevrimKatsayisi(dto.getCevrimKatsayisi()).tedarikciId(dto.getTedarikciId())
                .tedarikciStokKodu(dto.getTedarikciStokKodu()).tedarikciFiyat(dto.getTedarikciFiyat())
                .maliyetYontemi(dto.getMaliyetYontemi()).varsayilanDepoId(dto.getVarsayilanDepoId())
                .sirketId(sirketId).build();
        Stok kaydedilen = stokRepository.save(s);
        acilisHareketiKaydet(kaydedilen, sirketId);
        return entityToDTO(kaydedilen, tekTedarikciAdi(kaydedilen));
    }

    /**
     * Yeni stok kartinda acilis miktari varsa stok defterine ACILIS (GIRIS)
     * hareketi yazar, maliyet ve depo kirilimini gunceller. Boylece stok
     * kartindaki miktar ile hareket defteri toplami her zaman tutarli kalir.
     */
    private void acilisHareketiKaydet(Stok stok, Long sirketId) {
        if (stok == null || stok.getMiktar() == null || stok.getMiktar().signum() <= 0) return;
        BigDecimal miktar = stok.getMiktar();
        Long depoId = depoStokService.coz(stok.getVarsayilanDepoId(), sirketId);
        maliyetService.girisIsle(stok, BigDecimal.ZERO, miktar, null, sirketId, "ACILIS", null);
        if (stok.getId() != null) {
            depoStokService.guncelle(depoId, stok.getId(), miktar);
        }
        stokHareketRepository.save(StokHareket.builder()
                .stok(stok)
                .tur("GIRIS")
                .miktar(miktar)
                .hareketTarihi(java.time.LocalDate.now())
                .aciklama("Açılış stoğu")
                .depoId(depoId)
                .kaynakTip("ACILIS")
                .build());
    }

    @CacheEvict(value = "stoklar", allEntries = true)
    public int topluOlustur(List<StokDTO> dtolar, Long sirketId) {
        // Ayni toplu islemde uretilen barkodlar henuz DB'de olmadigindan
        // mukerrer uretimi onlemek icin ayrica takip edilir.
        Set<String> uretilenler = new java.util.HashSet<>();
        List<Stok> stoklar = dtolar.stream()
                .map(dto -> {
                    String barkod = normalizeBarkod(dto.getBarkod());
                    if (barkod == null) {
                        barkod = barkodUretService.ean13Uret(sirketId, uretilenler);
                        uretilenler.add(barkod);
                    }
                    com.raspel.erp.entity.sistem.Kategori kategori = kategoriService.resolve(
                            sirketId, com.raspel.erp.entity.sistem.KategoriKapsam.STOK, dto.getKategori());
                    return Stok.builder().stokKodu(normalizeStokKodu(dto.getStokKodu())).ad(dto.getAd())
                            .birim(dto.getBirim()).fiyat(dto.getFiyat()).satisFiyati(dto.getSatisFiyati())
                            .miktar(dto.getMiktar() != null ? dto.getMiktar() : BigDecimal.ZERO)
                            .minMiktar(dto.getMinMiktar()).kdvOrani(dto.getKdvOrani()).stokGrubu(dto.getStokGrubu())
                            .barkod(barkod).rafNo(dto.getRafNo()).marka(dto.getMarka())
                            .agirlik(dto.getAgirlik())
                            .kategori(kategori != null ? kategori.getAd() : dto.getKategori())
                            .kategoriId(kategori != null ? kategori.getId() : null)
                            .aciklama(dto.getAciklama()).birim2(dto.getBirim2())
                            .cevrimKatsayisi(dto.getCevrimKatsayisi()).tedarikciId(dto.getTedarikciId())
                            .tedarikciStokKodu(dto.getTedarikciStokKodu()).tedarikciFiyat(dto.getTedarikciFiyat())
                            .maliyetYontemi(dto.getMaliyetYontemi()).sirketId(sirketId).build();
                })
                .collect(Collectors.toList());
        List<Stok> kaydedilenler = stokRepository.saveAll(stoklar);
        for (Stok stok : kaydedilenler) {
            acilisHareketiKaydet(stok, sirketId);
        }
        return kaydedilenler.size();
    }

    /**
     * Barkodu bos olan stoklara otomatik EAN-13 barkod uretir (tekli veya toplu).
     * Barkodu dolu kayitlara dokunulmaz.
     */
    @CacheEvict(value = "stoklar", allEntries = true)
    public int barkodUret(List<Long> idler, Long sirketId) {
        if (idler == null || idler.isEmpty()) return 0;
        int uretildi = 0;
        Set<String> uretilenler = new java.util.HashSet<>();
        for (Long id : idler.stream().filter(java.util.Objects::nonNull).distinct().limit(1000).toList()) {
            Stok stok = stokRepository.findById(id).orElse(null);
            if (stok == null) continue;
            tenantChecker.check(stok.getSirketId(), "Stok");
            if (stok.getBarkod() != null && !stok.getBarkod().isBlank()) continue;
            String yeni = barkodUretService.ean13Uret(stok.getSirketId(), uretilenler);
            uretilenler.add(yeni);
            stok.setBarkod(yeni);
            stokRepository.save(stok);
            uretildi++;
        }
        return uretildi;
    }

    /** Kaydetmeden once kullaniciya onerilecek yeni barkod. */
    @Transactional(readOnly = true)
    public String barkodOnerisi(Long sirketId) {
        return barkodUretService.ean13Uret(sirketId);
    }

    @CacheEvict(value = "stoklar", allEntries = true)
    public StokDTO guncelle(Long id, StokDTO dto) {
        Stok s = stokRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Stok", id));
        tenantChecker.check(s.getSirketId(), "Stok");
        if (dto.getStokKodu() != null && !dto.getStokKodu().trim().isEmpty()) {
            s.setStokKodu(dto.getStokKodu().trim());
        }
        s.setAd(dto.getAd()); s.setBirim(dto.getBirim());
        s.setFiyat(dto.getFiyat()); s.setSatisFiyati(dto.getSatisFiyati());
        s.setMinMiktar(dto.getMinMiktar()); s.setKdvOrani(dto.getKdvOrani());
        s.setStokGrubu(dto.getStokGrubu()); s.setBarkod(normalizeBarkod(dto.getBarkod()));
        s.setRafNo(dto.getRafNo()); s.setMarka(dto.getMarka());
        s.setAgirlik(dto.getAgirlik());
        com.raspel.erp.entity.sistem.Kategori kategori = kategoriService.resolve(
                s.getSirketId(), com.raspel.erp.entity.sistem.KategoriKapsam.STOK, dto.getKategori());
        s.setKategori(kategori != null ? kategori.getAd() : dto.getKategori());
        s.setKategoriId(kategori != null ? kategori.getId() : null);
        s.setAciklama(dto.getAciklama());
        if (dto.getFotoUrl() != null) s.setFotoUrl(dto.getFotoUrl());
        if (dto.getFotoThumbUrl() != null) s.setFotoThumbUrl(dto.getFotoThumbUrl());
        if (dto.getBirim2() != null) s.setBirim2(dto.getBirim2());
        if (dto.getCevrimKatsayisi() != null) s.setCevrimKatsayisi(dto.getCevrimKatsayisi());
        if (dto.getTedarikciId() != null) s.setTedarikciId(dto.getTedarikciId());
        if (dto.getTedarikciStokKodu() != null) s.setTedarikciStokKodu(dto.getTedarikciStokKodu());
        if (dto.getTedarikciFiyat() != null) s.setTedarikciFiyat(dto.getTedarikciFiyat());
        if (dto.getMaliyetYontemi() != null) s.setMaliyetYontemi(dto.getMaliyetYontemi());
        if (dto.getVarsayilanDepoId() != null) s.setVarsayilanDepoId(dto.getVarsayilanDepoId());

        // Miktar doğrudan ezilmez: stok hareket defterine "DUZELTME" kaydı düşülür
        BigDecimal yeniMiktar = dto.getMiktar() != null ? dto.getMiktar() : s.getMiktar();
        if (dto.getMiktar() != null && dto.getMiktar().compareTo(s.getMiktar()) != 0) {
            BigDecimal fark = dto.getMiktar().subtract(s.getMiktar());
            if (fark.compareTo(BigDecimal.ZERO) < 0 && s.getMiktar().add(fark).compareTo(BigDecimal.ZERO) < 0) {
                throw new BusinessException("Stok miktarı negatif olamaz. Mevcut: " + s.getMiktar());
            }
            // Yön kaybolmasın: düzeltme de gerçek bir GIRIS/CIKIS hareketidir.
            // Aksi halde "DUZELTME" satırları hep pozitif miktarla yazılıyor ve
            // stok defteri toplamı kart miktarıyla tutarsız kalıyordu.
            String hareketTuru = fark.signum() > 0 ? "GIRIS" : "CIKIS";
            BigDecimal farkMiktari = fark.abs();
            Long depoId = depoStokService.coz(s.getVarsayilanDepoId(), s.getSirketId());
            stokHareketRepository.save(StokHareket.builder()
                    .stok(s)
                    .tur(hareketTuru)
                    .miktar(farkMiktari)
                    .hareketTarihi(java.time.LocalDate.now())
                    .aciklama("Manuel stok düzeltmesi (stok kartı): " + s.getMiktar() + " -> " + dto.getMiktar())
                    .depoId(depoId)
                    .kaynakTip("DUZELTME")
                    .build());
            BigDecimal eskiMiktar = s.getMiktar() != null ? s.getMiktar() : BigDecimal.ZERO;
            s.setMiktar(yeniMiktar);
            if (fark.signum() > 0) {
                maliyetService.girisIsle(s, eskiMiktar, fark, null, s.getSirketId(), "DUZELTME", null);
            } else {
                maliyetService.cikisIsle(s, fark.abs(), yeniMiktar, s.getSirketId(), "DUZELTME", null);
            }
            // Depo bazlı stok da kartla aynı yönde güncellenir (düzeltme stoğu
            // hareket ettirir; depo kırılımı geride kalmamalı).
            depoStokService.guncelle(depoId, s.getId(), fark);
            cacheYardimci.commitSonrasiTemizle("stoklar", "dashboard");
        }

        Stok kaydedilen = stokRepository.save(s);
        return entityToDTO(kaydedilen, tekTedarikciAdi(kaydedilen));
    }

    /**
 * Toplu fiyat güncelleme: tüm stokların fiyatını yüzde oranında artırır/azaltır.
 *
 * <p><b>DÜZELTMELER:</b>
 * <ol>
 *   <li>{@code double} carpan yerine {@link BigDecimal} kullanılıyordu. double
 *       1.1 gibi katsayıları ikili (binary) temsil edemez; {@code BigDecimal.valueOf(carpan)}
 *       her satırda ölçek kaymasına yol açabiliyordu (ör. 100,00 x 1.15 ->
 *       114,99999999999999).</li>
 *   <li>Oran doğrulanmıyordu. Negatif oran (ör. -200) "AZALT" yönünde fiyatı
 *       <b>iki katından fazla artırma</b> gibi değil, tersine işaretli üretebiliyor;
 *       "ARTIR" yönünde -100 oranı fiyatı sıfırlıyor, -150 oranı <b>negatif
 *       fiyat</b> üretiyordu. Negatif fiyat stoğu raporları ve maliyet
 *       hesaplarını bozuyor.</li>
 * </ol>
 */
@CacheEvict(value = "stoklar", allEntries = true)
    public int topluFiyatGuncelle(com.raspel.erp.dto.envanter.TopluFiyatDTO dto, Long sirketId) {
        if (sirketId == null) throw new BusinessException("Şirket bilgisi eksik");

        // DTO orani Double birlestir: once String'e, sonra BigDecimal'e cevir.
        // Double uzerinden direkt carpim yapmamak icin (binary temsil hatasi).
        BigDecimal oran = dto.getOran() == null ? BigDecimal.ZERO
                : new BigDecimal(String.valueOf(dto.getOran()));
        if (oran.signum() < 0) {
            throw new BusinessException("Oran negatif olamaz. Azaltmak için yönü AZALT seçiniz.");
        }
        if (oran.compareTo(YUZ) > 0) {
            // AZALT yönünde %100'den büyük oran fiyati negatife cevirir.
            throw new BusinessException("Azaltma oranı %100'den büyük olamaz.");
        }
        boolean azalt = "AZALT".equalsIgnoreCase(dto.getYon());
        // Yüzde hesabı ölçekli: oran 2 ondalık, bölme 10 ondalık.
        BigDecimal carpan = azalt
                ? BigDecimal.ONE.subtract(oran.divide(YUZ, 10, java.math.RoundingMode.HALF_UP))
                : BigDecimal.ONE.add(oran.divide(YUZ, 10, java.math.RoundingMode.HALF_UP));

        List<Stok> hedef = stokRepository.findBySirketIdOrderByAd(sirketId, Pageable.unpaged()).getContent();
        hedef = hedef.stream()
                .filter(s -> dto.getKategori() == null || dto.getKategori().isBlank() || dto.getKategori().equals(s.getKategori()))
                .filter(s -> dto.getStokGrubu() == null || dto.getStokGrubu().isBlank() || dto.getStokGrubu().equals(s.getStokGrubu()))
                .filter(s -> dto.getMarka() == null || dto.getMarka().isBlank() || dto.getMarka().equals(s.getMarka()))
                .collect(Collectors.toList());

        for (Stok s : hedef) {
            s.setFiyat(carpazFiyat(s.getFiyat(), carpan));
            s.setSatisFiyati(carpazFiyat(s.getSatisFiyati(), carpan));
        }
        stokRepository.saveAll(hedef);
        cacheYardimci.commitSonrasiTemizle("stoklar", "dashboard");
        return hedef.size();
    }

    /** Carpan uygulanmiş fiyat; negatif sonuc sifira daraltilir (veri kaybi olmaz). */
    private BigDecimal carpazFiyat(BigDecimal fiyat, BigDecimal carpan) {
        if (fiyat == null) return null;
        BigDecimal sonuc = fiyat.multiply(carpan).setScale(2, java.math.RoundingMode.HALF_UP);
        return sonuc.signum() < 0 ? BigDecimal.ZERO.setScale(2) : sonuc;
    }

    @CacheEvict(value = "stoklar", allEntries = true)
    public void sil(Long id) {
        Stok s = stokRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Stok", id));
        tenantChecker.check(s.getSirketId(), "Stok");
        if (s.getMiktar() != null && s.getMiktar().compareTo(BigDecimal.ZERO) > 0) {
            throw new BusinessException("Miktarı sıfırdan büyük olan stok kartı silinemez. Mevcut stok: " + s.getMiktar());
        }
        if (stokHareketRepository.countByStokId(id) > 0)
            throw new BusinessException("Bu stoğa ait hareketler var, önce hareketleri silin");
        stokRepository.deleteById(id);
    }

    @Transactional(readOnly = true)
    public List<StokHareketDTO> hareketler(Long stokId) {
        Stok stok = stokRepository.findById(stokId)
                .orElseThrow(() -> new ResourceNotFoundException("Stok", stokId));
        tenantChecker.check(stok.getSirketId(), "Stok");
        // zenginlestir kullanilir: depo/seri adlari tek sorguda toplu cozulur.
        // Bos map gecilirse hareketToDTO her satir icin ayri findByid cagirir (N+1).
        return zenginlestir(stokHareketRepository.findByStokIdOrderByHareketTarihiDesc(stokId));
    }

    @Transactional(readOnly = true)
    public List<StokHareketDTO> tumHareketler(Long sirketId) {
        return zenginlestir(stokHareketRepository.findByStokSirketIdOrderByHareketTarihiDesc(sirketId));
    }

    /** Opt-in sunucu taraflı sayfalama (page/size verildiğinde çağrılır). */
    @Transactional(readOnly = true)
    public Page<StokHareketDTO> tumHareketler(Long sirketId, Pageable pageable) {
        Page<StokHareket> sayfa = stokHareketRepository.findByStokSirketId(sirketId, pageable);
        return new PageImpl<>(zenginlestir(sayfa.getContent()), pageable, sayfa.getTotalElements());
    }

    /** Depo ve seri adlarını tek sorguda toplu çözerek DTO'ya çevirir (N+1 önlenir). */
    private List<StokHareketDTO> zenginlestir(List<StokHareket> hareketler) {
        Set<Long> depoIdler = hareketler.stream().map(StokHareket::getDepoId)
                .filter(java.util.Objects::nonNull).collect(Collectors.toSet());
        Set<Long> seriIdler = hareketler.stream().map(StokHareket::getSeriId)
                .filter(java.util.Objects::nonNull).collect(Collectors.toSet());
        Map<Long, String> depoAdlari = depoIdler.isEmpty() ? Map.of()
                : depoRepository.findAllById(depoIdler).stream()
                        .collect(Collectors.toMap(com.raspel.erp.entity.sube.Depo::getId, com.raspel.erp.entity.sube.Depo::getAd, (a, b) -> a));
        Map<Long, String> seriNolar = seriIdler.isEmpty() ? Map.of()
                : stokSeriRepository.findAllById(seriIdler).stream()
                        .collect(Collectors.toMap(com.raspel.erp.entity.envanter.StokSeri::getId, com.raspel.erp.entity.envanter.StokSeri::getSeriNo, (a, b) -> a));
        return hareketler.stream().map(h -> hareketToDTO(h, depoAdlari, seriNolar)).collect(Collectors.toList());
    }

    public StokHareketDTO hareketEkle(StokHareketDTO dto) {
        return hareketEkle(dto, null, null);
    }

    /**
     * Stok hareketi ekler; girişlerde isteğe bağlı birim maliyet ve para birimi
     * kabul eder. Y5: satınalma teslim alması sipariş kaleminin birim fiyatını
     * geçirmezse ağırlıklı ortalama maliyet mevcut ortalama/liste fiyatında
     * kalıyordu. Para birimi TRY dışındaysa tutar TCMB satış kuru ile TL'ye
     * çevrilir.
     */
    public StokHareketDTO hareketEkle(StokHareketDTO dto, BigDecimal birimFiyat, String paraBirimi) {
        Stok stok = stokRepository.findByIdForUpdate(dto.getStokId())
                .orElseThrow(() -> new ResourceNotFoundException("Stok", dto.getStokId()));
        tenantChecker.check(stok.getSirketId(), "Stok");

        BigDecimal miktar = dto.getMiktar();
        BigDecimal eskiMiktar = stok.getMiktar() != null ? stok.getMiktar() : BigDecimal.ZERO;

        // REDTEAM C3: miktar negatif gonderilirse "yetersiz stok" kontrolu gecer
        // ve GIRIS dalinda stok ARTAR (100 -> 5100). DTO @DecimalMin ekledi ama
        // bu metot ic sistemlerden de cagrildigi icin servis katmaninda da
        // guvenli kalmasi gerekiyor (savunma derinligi).
        if (miktar == null || miktar.signum() <= 0) {
            throw new BusinessException("Miktar pozitif olmalıdır. Yön bilgisi için 'tur' alanını kullanın.");
        }
        if (!"CIKIS".equals(dto.getTur()) && !"GIRIS".equals(dto.getTur())
                && !"DUZELTME".equals(dto.getTur())) {
            throw new BusinessException("Geçersiz hareket türü: " + dto.getTur());
        }

        BigDecimal maliyetFiyati = tlBirimFiyat(birimFiyat, paraBirimi);
        String kaynakTip = dto.getKaynakTip() != null && !dto.getKaynakTip().isBlank()
                ? dto.getKaynakTip() : "MANUEL";
        if ("CIKIS".equals(dto.getTur())) {
            if (stok.getMiktar().compareTo(miktar) < 0)
                throw new BusinessException("Yetersiz stok! Mevcut: " + stok.getMiktar() + ", Çıkış: " + miktar);
            stok.setMiktar(stok.getMiktar().subtract(miktar));
            maliyetService.cikisIsle(stok, miktar, stok.getMiktar(), stok.getSirketId(),
                    kaynakTip, dto.getKaynakId());
        } else {
            stok.setMiktar(stok.getMiktar().add(miktar));
            maliyetService.girisIsle(stok, eskiMiktar, miktar, maliyetFiyati, stok.getSirketId(),
                    kaynakTip, dto.getKaynakId());
        }

        CariHesap cari = null;
        if (dto.getCariHesapId() != null)
            cari = cariHesapRepository.findById(dto.getCariHesapId()).orElse(null);

        Long depoId = depoStokService.coz(dto.getDepoId(), stok.getSirketId());

        StokHareket h = StokHareket.builder().stok(stok).tur(dto.getTur())
                .miktar(dto.getMiktar()).hareketTarihi(dto.getHareketTarihi())
                .aciklama(dto.getAciklama()).cariHesap(cari)
                .depoId(depoId)
                .kaynakTip(kaynakTip)
                .kaynakId(dto.getKaynakId())
                .kullaniciId(dto.getKullaniciId())
                .build();

        stokRepository.save(stok);
        depoStokService.guncelle(depoId, stok.getId(),
                "CIKIS".equals(dto.getTur()) ? miktar.negate() : miktar);
        StokHareketDTO sonuc = hareketToDTO(stokHareketRepository.save(h));
        kritikStokBildirimiGonder(stok);
        cacheYardimci.commitSonrasiTemizle("stoklar", "dashboard");
        dashboardYayinService.yayinla(stok.getSirketId(), "STOK",
                "Stok hareketi: " + stok.getAd() + " " + dto.getTur() + " " + miktar);
        return sonuc;
    }

    /**
     * Maliyet için birim fiyatı TL'ye çevirir. Boş/sıfır fiyat {@code null}
     * döner ve maliyet motoru mevcut ortalamayı kullanır.
     */
    private BigDecimal tlBirimFiyat(BigDecimal birimFiyat, String paraBirimi) {
        if (birimFiyat == null || birimFiyat.signum() <= 0) {
            return null;
        }
        String kod = paraBirimi == null || paraBirimi.isBlank() ? "TRY" : paraBirimi.trim();
        if ("TRY".equalsIgnoreCase(kod) || "TL".equalsIgnoreCase(kod)) {
            return birimFiyat;
        }
        return tcmbKurService.cevir(birimFiyat, kod, "TRY")
                .setScale(4, java.math.RoundingMode.HALF_UP);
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

    @Transactional(readOnly = true)
    public List<KritikStokDTO> kritikStoklar(Long sirketId) {
        List<Stok> stoklar = stokRepository.kritikStoklar(sirketId);
        List<Long> tedarikciIdler = stoklar.stream()
                .map(Stok::getTedarikciId)
                .filter(java.util.Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        Map<Long, String> tedarikciAdlari = tedarikciIdler.isEmpty() ? Map.of()
                : cariHesapRepository.findAllById(tedarikciIdler).stream()
                        .collect(Collectors.toMap(CariHesap::getId, CariHesap::getAd));
        return stoklar.stream().map(s -> KritikStokDTO.builder()
                .id(s.getId()).stokKodu(s.getStokKodu()).ad(s.getAd()).birim(s.getBirim())
                .miktar(s.getMiktar()).minMiktar(s.getMinMiktar())
                .kategori(s.getKategori()).marka(s.getMarka())
                .onerilenSiparisMiktari(s.getMinMiktar().multiply(new BigDecimal("2")).subtract(s.getMiktar())
                        .max(BigDecimal.ZERO))
                .tedarikciAd(s.getTedarikciId() != null ? tedarikciAdlari.get(s.getTedarikciId()) : null)
                .build()).collect(Collectors.toList());
    }

    public void hareketSil(Long hareketId) {
        // Hareket satırını kilitle; aynı hareketin eşzamanlı iki kez silinmesi/terslenmesi önlenir.
        StokHareket h = stokHareketRepository.findByIdForUpdate(hareketId)
                .orElseThrow(() -> new ResourceNotFoundException("Hareket", hareketId));
        // Stok satırını da kilitle: eşzamanlı hareketlerde miktar kaybını önler.
        Stok stok = stokRepository.findByIdForUpdate(h.getStok().getId())
                .orElseThrow(() -> new ResourceNotFoundException("Stok", h.getStok().getId()));
        tenantChecker.check(stok.getSirketId(), "Stok");
        if ("CIKIS".equals(h.getTur())) {
            BigDecimal eskiMiktar = stok.getMiktar() != null ? stok.getMiktar() : BigDecimal.ZERO;
            stok.setMiktar(stok.getMiktar().add(h.getMiktar()));
            maliyetService.girisIsle(stok, eskiMiktar, h.getMiktar(), null, stok.getSirketId(), "MANUEL", null);
        } else {
            stok.setMiktar(stok.getMiktar().subtract(h.getMiktar()));
            maliyetService.cikisIsle(stok, h.getMiktar(), stok.getMiktar(), stok.getSirketId(), "MANUEL", null);
        }
        stokRepository.save(stok);
        // Depo kırılımını da hareketin tersi yönünde düzelt (aksi halde depo stoğu kayar).
        if (h.getDepoId() != null) {
            depoStokService.guncelle(h.getDepoId(), stok.getId(),
                    "CIKIS".equals(h.getTur()) ? h.getMiktar() : h.getMiktar().negate());
        }
        stokHareketRepository.deleteById(hareketId);
        cacheYardimci.commitSonrasiTemizle("stoklar", "dashboard");
        dashboardYayinService.yayinla(stok.getSirketId(), "STOK",
                "Stok hareketi silindi: " + stok.getAd() + " " + h.getTur() + " " + h.getMiktar());
    }

    @Transactional(readOnly = true)
    public long toplamStokAdet(Long sirketId) { return stokRepository.countBySirketId(sirketId); }

    @Transactional(readOnly = true)
    public BigDecimal toplamStokMiktari(Long sirketId) {
        BigDecimal toplam = stokRepository.toplamMiktarBySirketId(sirketId);
        return toplam != null ? toplam : BigDecimal.ZERO;
    }

    /**
     * Satış ekranı için yazarken ürün önerisi (typeahead).
     *
     * <p>Mevcut {@link #ara(String, Long)} bu iş için kullanılmaz: tam barkod
     * sonuç vermeyince {@code LIKE '%q%'} ile tüm katalogu tarıyor ve LİMİT
     * YOK. Kasada tek harf yazınca binlerce kayıt dönüyordu.
     *
     * <p>Önce tam barkod/stok kodu eşleşmesi denenir (barkod okutma akışı tek
     * sonuç vermeli); bu bir eşleşme bulunamazsa genel öneri listesi döner.
     *
     * @param limit en fazla kaç öneri döneceği (üst sınırlanır)
     */
    @Transactional(readOnly = true)
    public List<StokDTO> satisOnerileri(String q, Long sirketId, Integer limit) {
        if (sirketId == null) return List.of();
        String temiz = q == null ? "" : q.trim();
        if (temiz.isEmpty()) return List.of();
        int adet = limit == null || limit <= 0 ? 20 : Math.min(limit, 50);

        // Barkod/stok kodu okutma akisi: tam eslesme varsa SADECE o doner.
        // (Barkod alaninda birden fazla satir donmesi kasa operatorunu yaniltir.)
        Optional<Stok> tam = stokRepository.findBySirketIdAndBarkod(sirketId, temiz)
                .stream().findFirst();
        if (tam.isEmpty()) {
            tam = stokRepository.findBySirketIdAndStokKodu(sirketId, temiz);
        }
        if (tam.isPresent()) {
            List<Stok> tek = List.of(tam.get());
            return List.of(entityToDTO(tam.get(), tedarikciAdlari(tek), fiyatHaritasi(tek)));
        }

        String kucuk = temiz.toLowerCase(java.util.Locale.forLanguageTag("tr"));
        List<Stok> bulunan = stokRepository.satisOnerileri(sirketId, temiz,
                kucuk + "%", "%" + kucuk + "%",
                org.springframework.data.domain.PageRequest.of(0, adet));
        if (bulunan.isEmpty()) return List.of();
        // Oncelik sirasi: tam eslesme -> ad oneki -> icinde gecen.
        bulunan.sort(java.util.Comparator
                .comparingInt((Stok s) -> tamEslesmeMi(s, temiz) ? 0 : adOnekiMi(s, kucuk) ? 1 : 2)
                .thenComparing(Stok::getAd, java.util.Comparator.nullsLast(String::compareToIgnoreCase)));
        // Toplu fiyat/tedarikci haritalari: kalem basina sorgu yapmaz (N+1 yok).
        Map<Long, String> tedarikciler = tedarikciAdlari(bulunan);
        Map<Long, List<StokFiyatDTO>> fiyatlar = fiyatHaritasi(bulunan);
        return bulunan.stream()
                .map(s -> entityToDTO(s, tedarikciler, fiyatlar))
                .collect(java.util.stream.Collectors.toList());
    }

    private boolean tamEslesmeMi(Stok s, String q) {
        return q.equals(s.getBarkod()) || q.equals(s.getStokKodu());
    }

    private boolean adOnekiMi(Stok s, String kucukQ) {
        return s.getAd() != null && s.getAd().toLowerCase(java.util.Locale.forLanguageTag("tr")).startsWith(kucukQ);
    }

    @Transactional(readOnly = true)
    public List<com.raspel.erp.dto.envanter.TalepTahminiDTO> talepTahmini(Long sirketId) {
        List<Stok> stoklar = stokRepository.findBySirketIdOrderByAd(sirketId, org.springframework.data.domain.Pageable.unpaged()).getContent();
        Map<Long, String> tedarikciler = tedarikciAdlari(stoklar);

        // Son 90 günün çıkış toplamları tek sorguda (stok bazlı) alınır; her stok için
        // ayrı sorgu (N+1) ve tüm geçmişin belleğe yüklenmesi önlenir.
        java.time.LocalDate ucAyOnce = java.time.LocalDate.now().minusDays(90);
        Map<Long, BigDecimal> cikisHaritasi = new java.util.HashMap<>();
        for (Map<String, Object> satir : stokHareketRepository.sonCikisToplamlari(sirketId, ucAyOnce)) {
            Object id = satir.get("stokId");
            Object toplam = satir.get("toplam");
            if (id instanceof Number n) {
                cikisHaritasi.put(n.longValue(), toplam instanceof BigDecimal b ? b : BigDecimal.ZERO);
            }
        }

        List<com.raspel.erp.dto.envanter.TalepTahminiDTO> tahminler = new ArrayList<>();
        
        for (Stok s : stoklar) {
            // Son 90 gün içindeki çıkış (tüketim) miktarı (önceden hesaplanmış haritadan)
            BigDecimal sonUcAylikCikis = cikisHaritasi.getOrDefault(s.getId(), BigDecimal.ZERO);
            
            BigDecimal gunlukTuketim = sonUcAylikCikis.divide(BigDecimal.valueOf(90), 2, java.math.RoundingMode.HALF_UP);
            if (gunlukTuketim.compareTo(BigDecimal.ZERO) <= 0) {
                // Eğer son 90 günde çıkış yoksa varsayılan minimum tüketim tahmini (örnek 0.5 veya 0)
                gunlukTuketim = s.getMinMiktar() != null && s.getMinMiktar().compareTo(BigDecimal.ZERO) > 0 
                        ? s.getMinMiktar().divide(BigDecimal.valueOf(30), 2, java.math.RoundingMode.HALF_UP) 
                        : BigDecimal.valueOf(0.1);
            }
            
            int tahminiTukenmeGunu = 999;
            if (gunlukTuketim.compareTo(BigDecimal.ZERO) > 0 && s.getMiktar() != null) {
                tahminiTukenmeGunu = s.getMiktar().divide(gunlukTuketim, 0, java.math.RoundingMode.HALF_UP).intValue();
            }
            
            int tedarikSuresi = 5; // Standart ortalama tedarik süresi (gün)
            BigDecimal guvenlikStogu = s.getMinMiktar() != null ? s.getMinMiktar() : gunlukTuketim.multiply(BigDecimal.valueOf(7));
            BigDecimal onerilenSiparis = gunlukTuketim.multiply(BigDecimal.valueOf(30)).add(guvenlikStogu).subtract(s.getMiktar()).max(BigDecimal.ZERO);
            
            String durum = "GUVENLI";
            String oneri = "Stok seviyesi yeterli.";
            
            if (tahminiTukenmeGunu <= tedarikSuresi) {
                durum = "KRITIK";
                oneri = String.format("%s ürünü %d gün içinde tükenecek! Tedarik süresi %d gün olduğu için acil %s %s sipariş verilmelidir.",
                        s.getAd(), tahminiTukenmeGunu, tedarikSuresi, onerilenSiparis.setScale(0, java.math.RoundingMode.HALF_UP), s.getBirim() != null ? s.getBirim() : "Adet");
            } else if (tahminiTukenmeGunu <= 15) {
                durum = "DIKKAT";
                oneri = String.format("%s ürünü %d gün içinde kritik seviyeye düşecek. %s %s sipariş planlanmalı.",
                        s.getAd(), tahminiTukenmeGunu, onerilenSiparis.setScale(0, java.math.RoundingMode.HALF_UP), s.getBirim() != null ? s.getBirim() : "Adet");
            }
            
            tahminler.add(com.raspel.erp.dto.envanter.TalepTahminiDTO.builder()
                    .stokId(s.getId())
                    .stokKodu(s.getStokKodu())
                    .ad(s.getAd())
                    .birim(s.getBirim())
                    .mevcutMiktar(s.getMiktar())
                    .gunlukOrtalamaTuketim(gunlukTuketim)
                    .tahminiTukenmeGunu(tahminiTukenmeGunu)
                    .tedarikSuresiGun(tedarikSuresi)
                    .onerilenSiparisMiktari(onerilenSiparis.setScale(0, java.math.RoundingMode.HALF_UP))
                    .tedarikciAd(s.getTedarikciId() != null ? tedarikciler.get(s.getTedarikciId()) : null)
                    .durum(durum)
                    .proaktifOneri(oneri)
                    .build());
        }
        
        tahminler.sort(Comparator.comparing(com.raspel.erp.dto.envanter.TalepTahminiDTO::getTahminiTukenmeGunu));
        return tahminler;
    }

    private StokDTO entityToDTO(Stok s, Map<Long, String> tedarikciAdlari) {
        // Tekil donusum: yalnizca bu stok icin fiyatlar sorgulanir (liste akislari
        // toplu fiyatHaritasi() ile N+1'den kacinir).
        return entityToDTO(s, tedarikciAdlari, fiyatHaritasi(List.of(s)));
    }

    /** Birden cok stok icin fiyat listelerini TEK sorguda getirir. */
    private Map<Long, List<StokFiyatDTO>> fiyatHaritasi(List<Stok> stoklar) {
        List<Long> idler = stoklar.stream()
                .map(Stok::getId)
                .filter(java.util.Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        if (idler.isEmpty()) return Map.of();
        Map<Long, List<StokFiyatDTO>> sonuc = new HashMap<>();
        try {
            stokFiyatRepository.findByStokIdInOrderByFiyatAsc(idler).forEach(f ->
                    sonuc.computeIfAbsent(f.getStokId(), k -> new ArrayList<>()).add(fiyatEntityToDTO(f)));
        } catch (Exception ignored) {
            // fiyatlar yuklenemezse bos doner; liste yine de gosterilir
        }
        return sonuc;
    }

    private StokDTO entityToDTO(Stok s, Map<Long, String> tedarikciAdlari,
                                Map<Long, List<StokFiyatDTO>> fiyatHaritasi) {
        // Map.of() null anahtar aramasinda NPE firlatir; id null (henuz kaydedilmemis) olabilir.
        List<StokFiyatDTO> fiyatlar = s.getId() != null
                ? fiyatHaritasi.getOrDefault(s.getId(), List.of())
                : List.of();
        return StokDTO.builder().id(s.getId()).stokKodu(s.getStokKodu()).ad(s.getAd())
                .birim(s.getBirim()).fiyat(s.getFiyat()).satisFiyati(s.getSatisFiyati())
                .miktar(s.getMiktar()).minMiktar(s.getMinMiktar()).kdvOrani(s.getKdvOrani())
                .stokGrubu(s.getStokGrubu()).barkod(s.getBarkod()).rafNo(s.getRafNo())
                .marka(s.getMarka()).agirlik(s.getAgirlik()).kategori(s.getKategori())
                .kategoriId(s.getKategoriId())
                .aciklama(s.getAciklama()).fotoUrl(s.getFotoUrl()).fotoThumbUrl(s.getFotoThumbUrl()).birim2(s.getBirim2())
                .cevrimKatsayisi(s.getCevrimKatsayisi()).tedarikciId(s.getTedarikciId())
                .tedarikciAd(s.getTedarikciId() != null ? tedarikciAdlari.get(s.getTedarikciId()) : null)
                .tedarikciStokKodu(s.getTedarikciStokKodu()).tedarikciFiyat(s.getTedarikciFiyat())
                .maliyetYontemi(s.getMaliyetYontemi())
                .varsayilanDepoId(s.getVarsayilanDepoId())
                .fiyatlar(fiyatlar)
                .olusturmaTarihi(s.getOlusturmaTarihi()).build();
    }

    private Map<Long, String> tedarikciAdlari(List<Stok> stoklar) {
        List<Long> idler = stoklar.stream()
                .map(Stok::getTedarikciId)
                .filter(java.util.Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        if (idler.isEmpty()) return Map.of();
        return cariHesapRepository.findAllById(idler).stream()
                .collect(Collectors.toMap(CariHesap::getId, CariHesap::getAd));
    }

    private Map<Long, String> tekTedarikciAdi(Stok s) {
        if (s.getTedarikciId() == null) return Map.of();
        return cariHesapRepository.findById(s.getTedarikciId())
                .map(c -> Map.<Long, String>of(c.getId(), c.getAd()))
                .orElse(Map.of());
    }

    private StokHareketDTO hareketToDTO(StokHareket h) {
        return hareketToDTO(h, Map.of(), Map.of());
    }

    private StokHareketDTO hareketToDTO(StokHareket h, Map<Long, String> depoAdlari, Map<Long, String> seriNolar) {
        BigDecimal agirlik = (h.getStok().getAgirlik() != null && h.getMiktar() != null)
                ? h.getStok().getAgirlik().multiply(h.getMiktar()) : null;
        String depoAd = h.getDepoId() != null
                ? (depoAdlari.containsKey(h.getDepoId()) ? depoAdlari.get(h.getDepoId())
                        : depoRepository.findById(h.getDepoId()).map(d -> d.getAd()).orElse(null))
                : null;
        String seriNo = h.getSeriId() != null
                ? (seriNolar.containsKey(h.getSeriId()) ? seriNolar.get(h.getSeriId())
                        : stokSeriRepository.findById(h.getSeriId()).map(s -> s.getSeriNo()).orElse(null))
                : null;
        return StokHareketDTO.builder().id(h.getId()).stokId(h.getStok().getId())
                .stokAd(h.getStok().getAd()).stokKodu(h.getStok().getStokKodu())
                .tur(h.getTur()).miktar(h.getMiktar()).hareketTarihi(h.getHareketTarihi())
                .aciklama(h.getAciklama())
                .cariHesapId(h.getCariHesap() != null ? h.getCariHesap().getId() : null)
                .cariHesapAd(h.getCariHesap() != null ? h.getCariHesap().getAd() : null)
                .depoId(h.getDepoId())
                .depoAd(depoAd)
                .seriId(h.getSeriId())
                .seriNo(seriNo)
                .kaynakTip(h.getKaynakTip())
                .kaynakId(h.getKaynakId())
                .kullaniciId(h.getKullaniciId())
                .agirlik(agirlik)
                .olusturmaTarihi(h.getOlusturmaTarihi()).build();
    }
}