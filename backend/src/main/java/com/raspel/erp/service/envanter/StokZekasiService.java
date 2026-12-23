package com.raspel.erp.service.envanter;

import com.raspel.erp.config.TenantChecker;
import com.raspel.erp.dto.envanter.*;
import com.raspel.erp.dto.ticaret.SiparisToplamaDTO;
import com.raspel.erp.dto.sube.DepoLokasyonDTO;
import com.raspel.erp.entity.envanter.*;
import com.raspel.erp.entity.sube.Depo;
import com.raspel.erp.entity.sube.DepoLokasyon;
import com.raspel.erp.entity.sube.DepoLokasyonStok;
import com.raspel.erp.entity.ticaret.*;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.exception.ResourceNotFoundException;
import com.raspel.erp.repository.envanter.*;
import com.raspel.erp.repository.sube.*;
import com.raspel.erp.repository.ticaret.*;
import com.raspel.erp.service.sube.DepoStokService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

/** Stok zekasi: uyumluluk/alternatif, rulo, lokasyon, toplama/rezervasyon, sayim oturumu ve raporlar. */
@Service
@RequiredArgsConstructor
@Slf4j
public class StokZekasiService {

    private static final List<String> AKTIF_REZ = List.of("ACIK", "TOPLAMA", "TOPLANDI");
    private final StokRepository stokRepository;
    private final StokIliskisiRepository iliskiRepository;
    private final StokSeriRepository stokSeriRepository;
    private final StokHareketRepository stokHareketRepository;
    private final StokService stokService;
    private final StokSeriService stokSeriService;
    private final StokSayimService stokSayimService;
    private final StokAnalizService stokAnalizService;
    private final DepoLokasyonRepository lokasyonRepository;
    private final DepoLokasyonStokRepository lokasyonStokRepository;
    private final DepoRepository depoRepository;
    private final DepoStokRepository depoStokRepository;
    private final DepoStokService depoStokService;
    private final StokRezervasyonRepository rezervasyonRepository;
    private final SiparisRepository siparisRepository;
    private final SiparisKalemRepository siparisKalemRepository;
    private final SiparisToplamaRepository toplamaRepository;
    private final SiparisToplamaKalemRepository toplamaKalemRepository;
    private final StokSayimRepository stokSayimRepository;
    private final StokSayimOturumRepository sayimOturumRepository;
    private final TenantChecker tenantChecker;

    // ---------------- Uyumluluk / alternatif ----------------

    @Transactional(readOnly = true)
    public List<StokIliskisiDTO> iliskiler(Long sirketId, Long stokId, String tur) {
        if (sirketId == null) return List.of();
        List<StokIliskisi> liste;
        if (stokId != null) {
            liste = iliskiRepository.findBySirketIdOrderByKaynakStokIdAscOncelikAscIdAsc(sirketId).stream()
                    .filter(i -> stokId.equals(i.getKaynakStokId()) || stokId.equals(i.getHedefStokId())).toList();
        } else {
            liste = iliskiRepository.findBySirketIdOrderByKaynakStokIdAscOncelikAscIdAsc(sirketId);
        }
        if (tur != null && !tur.isBlank()) {
            String t = tur.trim().toUpperCase();
            liste = liste.stream().filter(i -> t.equals(i.getTur())).toList();
        }
        return iliskiDTOleri(liste);
    }

    @Transactional
    public StokIliskisiDTO iliskiKaydet(Long sirketId, StokIliskisiDTO dto) {
        if (sirketId == null || dto == null || dto.getKaynakStokId() == null || dto.getHedefStokId() == null) {
            throw new BusinessException("Kaynak ve hedef ürün seçilmelidir");
        }
        if (Objects.equals(dto.getKaynakStokId(), dto.getHedefStokId())) {
            throw new BusinessException("Bir ürün kendisiyle ilişkilendirilemez");
        }
        Stok kaynak = stokBul(sirketId, dto.getKaynakStokId());
        Stok hedef = stokBul(sirketId, dto.getHedefStokId());
        String tur = dto.getTur() == null || dto.getTur().isBlank() ? "UYUMLULUK" : dto.getTur().trim().toUpperCase();
        if (!List.of("UYUMLULUK", "ALTERNATIF").contains(tur)) {
            throw new BusinessException("Geçersiz ilişki türü: " + dto.getTur());
        }
        if (iliskiRepository.existsBySirketIdAndKaynakStokIdAndHedefStokIdAndTur(
                sirketId, kaynak.getId(), hedef.getId(), tur)) {
            throw new BusinessException("Bu ürün ilişkisi zaten tanımlı");
        }
        if ("ALTERNATIF".equals(tur) && iliskiRepository.existsBySirketIdAndKaynakStokIdAndHedefStokIdAndTur(
                sirketId, hedef.getId(), kaynak.getId(), tur)) {
            throw new BusinessException("Ters yönde alternatif ilişkisi zaten tanımlı");
        }
        StokIliskisi kayit = iliskiRepository.save(StokIliskisi.builder()
                .sirketId(sirketId).kaynakStokId(kaynak.getId()).hedefStokId(hedef.getId())
                .tur(tur).oncelik(dto.getOncelik() != null ? Math.max(1, dto.getOncelik()) : 1)
                .aktif(dto.getAktif() == null || dto.getAktif())
                .aciklama(dto.getAciklama() != null ? dto.getAciklama().trim() : null).build());
        return iliskiDTOleri(List.of(kayit)).get(0);
    }

    @Transactional
    public void iliskiSil(Long sirketId, Long id) {
        StokIliskisi i = iliskiRepository.findByIdAndSirketId(id, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Stok ilişkisi", id));
        iliskiRepository.delete(i);
    }

    @Transactional(readOnly = true)
    public List<StokIliskisiDTO> uyumluUrunler(Long sirketId, Long stokId) {
        Stok stok = stokBul(sirketId, stokId);
        return iliskiDTOleri(iliskiRepository
                .findBySirketIdAndKaynakStokIdAndTurAndAktifTrueOrderByOncelikAscIdAsc(sirketId, stok.getId(), "UYUMLULUK"));
    }

    @Transactional(readOnly = true)
    public List<StokIliskisiDTO> alternatifler(Long sirketId, Long stokId) {
        Stok stok = stokBul(sirketId, stokId);
        List<StokIliskisi> rows = iliskiRepository.alternatifler(sirketId, stok.getId());
        // Yon normalize: daima kaynak=stok, hedef=alternatif
        List<StokIliskisi> yonlu = rows.stream().map(i -> {
            if (stok.getId().equals(i.getKaynakStokId())) return i;
            return StokIliskisi.builder().id(i.getId()).sirketId(i.getSirketId())
                    .kaynakStokId(stok.getId()).hedefStokId(i.getKaynakStokId())
                    .tur(i.getTur()).oncelik(i.getOncelik()).aktif(i.getAktif())
                    .aciklama(i.getAciklama()).olusturmaTarihi(i.getOlusturmaTarihi()).build();
        }).sorted(Comparator.comparing(StokIliskisi::getOncelik, Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();
        return iliskiDTOleri(yonlu);
    }

    // ---------------- Rulo ----------------

    @Transactional(readOnly = true)
    public List<StokSeriDTO> rulolar(Long sirketId, Long depoId, Long stokId) {
        if (sirketId == null) return List.of();
        List<StokSeri> rolls = stokSeriRepository.aktifRulolar(sirketId, depoId, stokId);
        Map<Long, Stok> stoklar = stokMap(rolls.stream().map(s -> s.getStok().getId()).collect(Collectors.toSet()));
        return rolls.stream().map(s -> {
            StokSeriDTO dto = seriDTO(s);
            Stok st = stoklar.get(s.getStok().getId());
            if (st != null) { dto.setStokAdi(st.getAd()); }
            return dto;
        }).toList();
    }

    @Transactional
    public StokSeriDTO ruloGiris(Long sirketId, RuloGirisDTO dto, Long kullaniciId) {
        if (dto == null || dto.getStokId() == null) throw new BusinessException("Ürün seçilmelidir");
        if (dto.getUzunluk() == null || dto.getUzunluk().signum() <= 0) {
            throw new BusinessException("Rulo uzunluğu pozitif olmalıdır");
        }
        Stok stok = stokBul(sirketId, dto.getStokId());
        int hane = stok.getOlcumHassasiyeti() != null ? stok.getOlcumHassasiyeti() : 2;
        if (dto.getUzunluk().stripTrailingZeros().scale() > hane) {
            throw new BusinessException("Ölçüm hassasiyeti en fazla " + hane + " ondalık hane olabilir");
        }
        if (!"RULO".equals(stok.getIzlemeTipi())) {
            stok.setIzlemeTipi("RULO");
            if (stok.getBirim() == null || stok.getBirim().isBlank()) stok.setBirim("METRE");
            stokRepository.save(stok);
        }
        Long depoId = depoStokService.coz(dto.getDepoId(), sirketId);
        if (depoId == null) throw new BusinessException("Rulo girişi için depo gereklidir");
        Long lokasyonId = dto.getLokasyonId();
        if (lokasyonId != null) lokasyonDogrula(sirketId, lokasyonId, depoId);
        String seriNo = dto.getSeriNo() != null && !dto.getSeriNo().isBlank()
                ? dto.getSeriNo().trim() : "RUL-" + stok.getId() + "-" + java.util.UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        if (stokSeriRepository.existsByStokIdAndSeriNo(stok.getId(), seriNo)) {
            throw new BusinessException("Bu üründe aynı rulo/seri no zaten kayıtlı: " + seriNo);
        }
        LocalDate tarih = dto.getGirisTarihi() != null ? dto.getGirisTarihi() : LocalDate.now();
        StokHareketDTO hareket = stokService.hareketEkle(StokHareketDTO.builder()
                .stokId(stok.getId()).tur("GIRIS").miktar(dto.getUzunluk()).hareketTarihi(tarih)
                .aciklama(dto.getAciklama() != null ? dto.getAciklama() : "Rulo girişi: " + seriNo)
                .depoId(depoId).kaynakTip("RULO_GIRIS").kullaniciId(kullaniciId).build(),
                dto.getBirimMaliyet(), "TRY");
        StokSeriDTO olusan = stokSeriService.olustur(StokSeriDTO.builder()
                .stokId(stok.getId()).seriNo(seriNo).depoId(depoId).lokasyonId(lokasyonId)
                .miktar(dto.getUzunluk()).girisTarihi(tarih).stokHareketId(hareket.getId()).build());
        if (lokasyonId != null) lokasyonStokDegistir(sirketId, lokasyonId, stok.getId(), dto.getUzunluk());
        return olusan;
    }

    @Transactional
    public Map<String, Object> ruloCikis(Long sirketId, Long stokId, Long depoId, BigDecimal miktar,
                                         Long kullaniciId, String aciklama) {
        if (stokId == null || miktar == null || miktar.signum() <= 0) {
            throw new BusinessException("Geçerli ürün ve pozitif miktar zorunludur");
        }
        Stok stok = stokBul(sirketId, stokId);
        Long depo = depoStokService.coz(depoId, sirketId);
        List<StokSeri> rolls = stokSeriRepository.aktifRulolar(sirketId, depo, stok.getId());
        BigDecimal yeterli = rolls.stream().map(s -> s.getKalanMiktar() != null ? s.getKalanMiktar() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (yeterli.compareTo(miktar) < 0) {
            throw new BusinessException("Yetersiz rulo miktarı. Kullanılabilir: " + yeterli + " " + stok.getBirim());
        }
        List<StokSeriService.TuketimDetay> tuketimler = stokSeriService.fefoTuketDetay(stok.getId(), depo, miktar);
        StokHareketDTO hareket = stokService.hareketEkle(StokHareketDTO.builder()
                .stokId(stok.getId()).tur("CIKIS").miktar(miktar).hareketTarihi(LocalDate.now())
                .aciklama(aciklama != null ? aciklama : "Rulo çıkışı").depoId(depo)
                .kaynakTip("RULO_CIKIS").kullaniciId(kullaniciId).build(), null, "TRY");
        stokSeriService.tuketimKaydet(hareket.getId(), tuketimler, sirketId);
        Map<String, Object> sonuc = new LinkedHashMap<>();
        sonuc.put("hareketId", hareket.getId());
        sonuc.put("tuketilenMiktar", miktar);
        sonuc.put("kalanToplamRulo", yeterli.subtract(miktar));
        sonuc.put("tuketimler", tuketimler.stream().map(t -> Map.of("seriId", t.seriId(), "miktar", t.miktar())).toList());
        return sonuc;
    }

    // ---------------- Lokasyonlar ----------------

    @Transactional(readOnly = true)
    public List<DepoLokasyonDTO> lokasyonlar(Long sirketId, Long depoId) {
        if (sirketId == null) return List.of();
        List<DepoLokasyon> liste = depoId != null
                ? lokasyonRepository.findBySirketIdAndDepoIdOrderByKodAsc(sirketId, depoId)
                : lokasyonRepository.findBySirketIdOrderByDepoIdAscKodAsc(sirketId);
        Map<Long, String> depoAdlari = depoRepository.findAllById(liste.stream().map(DepoLokasyon::getDepoId).collect(Collectors.toSet()))
                .stream().collect(Collectors.toMap(Depo::getId, Depo::getAd, (a, b) -> a));
        return liste.stream().map(l -> {
            List<DepoLokasyonStok> stklar = lokasyonStokRepository.findByLokasyonIdOrderByStokIdAsc(l.getId());
            Map<Long, Stok> stokMap = stokMap(stklar.stream().map(DepoLokasyonStok::getStokId).collect(Collectors.toSet()));
            List<DepoLokasyonDTO.LokasyonStokDTO> stokDTO = stklar.stream().map(ls -> {
                Stok st = stokMap.get(ls.getStokId());
                return DepoLokasyonDTO.LokasyonStokDTO.builder()
                        .stokId(ls.getStokId()).stokKodu(st != null ? st.getStokKodu() : null)
                        .stokAd(st != null ? st.getAd() : null).birim(st != null ? st.getBirim() : null)
                        .miktar(ls.getMiktar()).build();
            }).toList();
            BigDecimal toplam = stklar.stream().map(s -> nz(s.getMiktar())).reduce(BigDecimal.ZERO, BigDecimal::add);
            DepoLokasyonDTO dto = lokasyonDTO(l, depoAdlari.get(l.getDepoId()));
            dto.setToplamMiktar(toplam);
            dto.setStoklar(stokDTO);
            return dto;
        }).toList();
    }

    @Transactional
    public DepoLokasyonDTO lokasyonKaydet(Long sirketId, DepoLokasyonDTO dto) {
        if (dto == null || dto.getDepoId() == null || dto.getKod() == null || dto.getKod().isBlank()) {
            throw new BusinessException("Depo ve lokasyon kodu zorunludur");
        }
        Depo depo = depoBul(sirketId, dto.getDepoId());
        String kod = dto.getKod().trim().toUpperCase();
        DepoLokasyon l = lokasyonRepository.findBySirketIdAndDepoIdAndKod(sirketId, depo.getId(), kod).orElse(null);
        if (l == null) {
            l = DepoLokasyon.builder().sirketId(sirketId).depoId(depo.getId()).kod(kod).build();
        }
        l.setAd(dto.getAd() != null ? dto.getAd().trim() : null);
        l.setKoridor(dto.getKoridor()); l.setRaf(dto.getRaf()); l.setBolum(dto.getBolum());
        l.setBarkod(dto.getBarkod() != null && !dto.getBarkod().isBlank() ? dto.getBarkod().trim() : (l.getBarkod() != null ? l.getBarkod() : "LOK-" + depo.getId() + "-" + kod));
        l.setAktif(dto.getAktif() == null || dto.getAktif());
        return lokasyonDTO(lokasyonRepository.save(l), depo.getAd());
    }

    @Transactional
    public void lokasyonSil(Long sirketId, Long id) {
        DepoLokasyon l = lokasyonRepository.findByIdAndSirketId(id, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Lokasyon", id));
        List<DepoLokasyonStok> stklar = lokasyonStokRepository.findByLokasyonIdOrderByStokIdAsc(id);
        BigDecimal toplam = stklar.stream().map(s -> nz(s.getMiktar())).reduce(BigDecimal.ZERO, BigDecimal::add);
        if (toplam.signum() > 0) throw new BusinessException("Lokasyonda stok bulunuyor; önce transfer/çıkış yapın");
        lokasyonStokRepository.deleteByLokasyonId(id);
        lokasyonRepository.delete(l);
    }

    @Transactional
    public DepoLokasyonDTO.LokasyonStokDTO lokasyonStokAyarla(Long sirketId, Long lokasyonId, Long stokId, BigDecimal miktar) {
        if (miktar == null || miktar.signum() < 0) throw new BusinessException("Miktar negatif olamaz");
        DepoLokasyon l = lokasyonRepository.findByIdAndSirketId(lokasyonId, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Lokasyon", lokasyonId));
        Stok stok = stokBul(sirketId, stokId);
        DepoLokasyonStok ls = lokasyonStokRepository.findByLokasyonIdAndStokId(lokasyonId, stokId)
                .orElseGet(() -> DepoLokasyonStok.builder().sirketId(sirketId).lokasyonId(lokasyonId).stokId(stokId).miktar(BigDecimal.ZERO).build());
        ls.setMiktar(miktar.setScale(2, RoundingMode.HALF_UP));
        lokasyonStokRepository.save(ls);
        return DepoLokasyonDTO.LokasyonStokDTO.builder().stokId(stok.getId()).stokKodu(stok.getStokKodu())
                .stokAd(stok.getAd()).birim(stok.getBirim()).miktar(ls.getMiktar()).build();
    }

    // ---------------- Toplama / rezervasyon ----------------

    @Transactional
    public SiparisToplamaDTO toplamaOlustur(Long sirketId, Long siparisId, Long depoId, Long kullaniciId) {
        Siparis siparis = siparisRepository.findById(siparisId)
                .orElseThrow(() -> new ResourceNotFoundException("Sipariş", siparisId));
        if (!Objects.equals(sirketId, siparis.getSirketId())) throw new BusinessException("Bu siparişe erişim yetkiniz yok");
        if ("IPTAL".equals(siparis.getDurum()) || "FATURA_KESILDI".equals(siparis.getDurum())) {
            throw new BusinessException("Bu sipariş için toplama oluşturulamaz");
        }
        boolean acikVar = toplamaRepository.findBySirketIdAndSiparisIdOrderByOlusturmaTarihiDesc(sirketId, siparisId)
                .stream().anyMatch(t -> List.of("BEKLIYOR", "TOPLANIYOR").contains(t.getDurum()));
        if (acikVar) throw new BusinessException("Bu sipariş için zaten açık toplama görevi var");
        List<SiparisKalem> kalemler = siparisKalemRepository.findBySiparisId(siparisId);
        if (kalemler.isEmpty()) throw new BusinessException("Sipariş kalemi bulunamadı");
        Long depo = depoStokService.coz(depoId, sirketId);
        if (depo == null) throw new BusinessException("Toplama için depo gereklidir");

        SiparisToplama toplama = toplamaRepository.save(SiparisToplama.builder()
                .sirketId(sirketId).siparisId(siparisId).toplamaNo("TOP-" + siparis.getSiparisNo() + "-" + System.currentTimeMillis() % 100000)
                .depoId(depo).durum("BEKLIYOR").olusturanKullaniciId(kullaniciId)
                .aciklama("Sipariş toplama görevi").build());

        for (SiparisKalem k : kalemler) {
            if (k.getStokId() == null || k.getMiktar() == null || k.getMiktar().signum() <= 0) continue;
            Stok stok = stokBul(sirketId, k.getStokId());
            BigDecimal ihtiyac = k.getMiktar();
            if ("RULO".equals(stok.getIzlemeTipi())) {
                List<StokSeri> rolls = stokSeriRepository.aktifRulolar(sirketId, depo, stok.getId());
                Map<Long, BigDecimal> rezerve = rezerveBySeri(sirketId, stok.getId());
                for (StokSeri roll : rolls) {
                    if (ihtiyac.signum() <= 0) break;
                    BigDecimal kalan = nz(roll.getKalanMiktar()).subtract(rezerve.getOrDefault(roll.getId(), BigDecimal.ZERO));
                    if (kalan.signum() <= 0) continue;
                    BigDecimal al = ihtiyac.min(kalan);
                    toplamaKalemRepository.save(SiparisToplamaKalem.builder()
                            .toplamaId(toplama.getId()).siparisKalemId(k.getId()).stokId(stok.getId())
                            .istenenMiktar(al).toplananMiktar(BigDecimal.ZERO).seriId(roll.getId())
                            .lokasyonId(roll.getLokasyonId()).durum("BEKLIYOR").build());
                    rezervasyonRepository.save(StokRezervasyon.builder().sirketId(sirketId).siparisId(siparisId)
                            .siparisKalemId(k.getId()).stokId(stok.getId()).depoId(depo).seriId(roll.getId())
                            .miktar(al).durum("ACIK").build());
                    ihtiyac = ihtiyac.subtract(al);
                }
                if (ihtiyac.signum() > 0) {
                    throw new BusinessException("Yetersiz rulo stoğu: " + stok.getAd() + " (eksik " + ihtiyac + ")");
                }
            } else {
                BigDecimal kullanilabilir = kullanilabilirStok(sirketId, stok.getId(), depo);
                if (kullanilabilir.compareTo(ihtiyac) < 0) {
                    throw new BusinessException("Yetersiz kullanılabilir stok: " + stok.getAd()
                            + " (istenen " + ihtiyac + ", kullanılabilir " + kullanilabilir + ")");
                }
                StokSeri ilkSeri = stokSeriRepository.aktifRulolar(sirketId, depo, stok.getId()).stream().findFirst().orElse(null);
                toplamaKalemRepository.save(SiparisToplamaKalem.builder()
                        .toplamaId(toplama.getId()).siparisKalemId(k.getId()).stokId(stok.getId())
                        .istenenMiktar(ihtiyac).toplananMiktar(BigDecimal.ZERO)
                        .seriId(ilkSeri != null ? ilkSeri.getId() : null).lokasyonId(ilkSeri != null ? ilkSeri.getLokasyonId() : null)
                        .durum("BEKLIYOR").build());
                rezervasyonRepository.save(StokRezervasyon.builder().sirketId(sirketId).siparisId(siparisId)
                        .siparisKalemId(k.getId()).stokId(stok.getId()).depoId(depo).miktar(ihtiyac).durum("ACIK").build());
            }
        }
        if (toplamaKalemRepository.findByToplamaIdOrderByIdAsc(toplama.getId()).isEmpty()) {
            throw new BusinessException("Toplanacak stok kalemi bulunamadı");
        }
        return toplamaDTO(toplama, true);
    }

    @Transactional(readOnly = true)
    public List<SiparisToplamaDTO> toplamalar(Long sirketId, String durum, Long siparisId) {
        if (sirketId == null) return List.of();
        List<SiparisToplama> liste = siparisId != null
                ? toplamaRepository.findBySirketIdAndSiparisIdOrderByOlusturmaTarihiDesc(sirketId, siparisId)
                : (durum != null && !durum.isBlank()
                        ? toplamaRepository.findBySirketIdAndDurumInOrderByOlusturmaTarihiDesc(sirketId, List.of(durum.trim().toUpperCase()))
                        : toplamaRepository.findBySirketIdOrderByOlusturmaTarihiDesc(sirketId));
        return liste.stream().map(t -> toplamaDTO(t, false)).toList();
    }

    @Transactional(readOnly = true)
    public SiparisToplamaDTO toplamaGetir(Long sirketId, Long id) {
        SiparisToplama t = toplamaBul(sirketId, id);
        return toplamaDTO(t, true);
    }

    @Transactional
    public Map<String, Object> toplamaTara(Long sirketId, Long toplamaId, String barkod) {
        if (barkod == null || barkod.isBlank()) throw new BusinessException("Barkod boş olamaz");
        SiparisToplama t = toplamaBul(sirketId, toplamaId);
        if (!List.of("BEKLIYOR", "TOPLANIYOR").contains(t.getDurum())) throw new BusinessException("Toplama görevi aktif değil");
        String kod = barkod.trim();
        Stok stok = stokRepository.findBySirketIdAndBarkod(sirketId, kod).stream().findFirst()
                .orElseGet(() -> stokRepository.findBySirketIdAndStokKodu(sirketId, kod).orElse(null));
        StokSeri seri = null;
        if (stok == null) {
            seri = stokSeriRepository.findFirstByStokSirketIdAndSeriNo(sirketId, kod).orElse(null);
            if (seri != null) stok = seri.getStok();
        }
        if (stok == null) throw new BusinessException("Barkod eşleşen ürün/rulo bulunamadı: " + kod);
        List<SiparisToplamaKalem> kalemler = toplamaKalemRepository.findByToplamaIdOrderByIdAsc(t.getId());
        final Long stokId = stok.getId();
        final Long seriId = seri != null ? seri.getId() : null;
        final boolean ruloMu = "RULO".equals(stok.getIzlemeTipi());
        SiparisToplamaKalem uygun = kalemler.stream()
                .filter(k -> stokId.equals(k.getStokId()))
                .filter(k -> k.getToplananMiktar() == null || k.getToplananMiktar().compareTo(k.getIstenenMiktar()) < 0)
                .filter(k -> seriId == null ? k.getSeriId() == null || !ruloMu || k.getSeriId().equals(seriId)
                        : seriId.equals(k.getSeriId()) || k.getSeriId() == null)
                .findFirst().orElse(null);
        if (uygun == null) {
            boolean urunVar = kalemler.stream().anyMatch(k -> stokId.equals(k.getStokId()));
            throw new BusinessException(urunVar
                    ? "Hatalı rulo/seri: " + kod + " bu sipariş kalemiyle eşleşmiyor"
                    : "Hatalı ürün: " + stok.getAd() + " bu toplama listesinde yok");
        }
        Map<String, Object> cevap = new LinkedHashMap<>();
        cevap.put("basarili", true);
        cevap.put("kalemId", uygun.getId());
        cevap.put("stokId", stok.getId());
        cevap.put("stokAd", stok.getAd());
        cevap.put("seriId", seri != null ? seri.getId() : uygun.getSeriId());
        cevap.put("seriNo", seri != null ? seri.getSeriNo() : null);
        cevap.put("lokasyonId", uygun.getLokasyonId());
        cevap.put("istenenMiktar", uygun.getIstenenMiktar());
        cevap.put("toplananMiktar", nz(uygun.getToplananMiktar()));
        cevap.put("kalanMiktar", uygun.getIstenenMiktar().subtract(nz(uygun.getToplananMiktar())));
        return cevap;
    }

    @Transactional
    public SiparisToplamaDTO.KalemDTO kalemTopla(Long sirketId, Long toplamaId, Long kalemId, BigDecimal miktar,
                                                   Long seriId, Long lokasyonId, String notlar) {
        if (miktar == null || miktar.signum() <= 0) throw new BusinessException("Pozitif miktar girilmelidir");
        SiparisToplama t = toplamaBul(sirketId, toplamaId);
        if (!List.of("BEKLIYOR", "TOPLANIYOR").contains(t.getDurum())) throw new BusinessException("Toplama görevi aktif değil");
        SiparisToplamaKalem k = toplamaKalemRepository.findByIdAndToplamaId(kalemId, toplamaId)
                .orElseThrow(() -> new ResourceNotFoundException("Toplama kalemi", kalemId));
        Stok stok = stokBul(sirketId, k.getStokId());
        if (k.getSeriId() != null && seriId != null && !k.getSeriId().equals(seriId)) {
            throw new BusinessException("Hatalı rulo: bu kalem için seçilen rulo farklı");
        }
        Long secilenSeriId = seriId != null ? seriId : k.getSeriId();
        BigDecimal yeniToplam = nz(k.getToplananMiktar()).add(miktar);
        if (yeniToplam.compareTo(k.getIstenenMiktar()) > 0) {
            throw new BusinessException("Fazla toplama yapılamaz. İstenen: " + k.getIstenenMiktar() + ", yeni: " + yeniToplam);
        }
        StokSeri seri = null;
        if (secilenSeriId != null) {
            seri = stokSeriRepository.findById(secilenSeriId)
                    .orElseThrow(() -> new ResourceNotFoundException("Rulo/seri", secilenSeriId));
            if (!stok.getId().equals(seri.getStok().getId())) throw new BusinessException("Seçilen rulo bu ürüne ait değil");
            if (!List.of("STOKTA", "KISMI").contains(seri.getDurum())) throw new BusinessException("Seçilen rulo stokta değil");
            BigDecimal rollKalan = nz(seri.getKalanMiktar());
            if (rollKalan.compareTo(yeniToplam) < 0) {
                throw new BusinessException("Rulo kalanı yetersiz. Rulo: " + seri.getSeriNo() + ", kalan: " + rollKalan);
            }
            k.setSeriId(seri.getId());
            if (seri.getLokasyonId() != null) k.setLokasyonId(seri.getLokasyonId());
        }
        if (lokasyonId != null) {
            lokasyonDogrula(sirketId, lokasyonId, t.getDepoId());
            k.setLokasyonId(lokasyonId);
        }
        k.setToplananMiktar(yeniToplam);
        k.setDurum(yeniToplam.compareTo(k.getIstenenMiktar()) == 0 ? "TOPLANDI" : "KISMEN_TOPLANDI");
        if (notlar != null) k.setNotlar(notlar);
        toplamaKalemRepository.save(k);
        if ("BEKLIYOR".equals(t.getDurum())) {
            t.setDurum("TOPLANIYOR");
            toplamaRepository.save(t);
        }
        // Rezervasyonu toplama durumuna cek
        rezervasyonRepository.findBySirketIdAndSiparisIdAndDurumIn(sirketId, t.getSiparisId(), List.of("ACIK"))
                .stream().filter(r -> Objects.equals(r.getSeriId(), k.getSeriId()) || (r.getSeriId() == null && Objects.equals(r.getStokId(), k.getStokId())))
                .forEach(r -> { r.setDurum("TOPLAMA"); rezervasyonRepository.save(r); });
        return toplamaDTO(t, true).getKalemler().stream()
                .filter(x -> k.getId().equals(x.getId())).findFirst().orElse(null);
    }

    @Transactional
    public SiparisToplamaDTO toplamaTamamla(Long sirketId, Long toplamaId) {
        SiparisToplama t = toplamaBul(sirketId, toplamaId);
        if (!List.of("BEKLIYOR", "TOPLANIYOR").contains(t.getDurum())) throw new BusinessException("Toplama görevi zaten kapanmış");
        List<SiparisToplamaKalem> kalemler = toplamaKalemRepository.findByToplamaIdOrderByIdAsc(t.getId());
        boolean eksikVar = false;
        for (SiparisToplamaKalem k : kalemler) {
            BigDecimal toplanan = nz(k.getToplananMiktar());
            if (toplanan.compareTo(k.getIstenenMiktar()) < 0) {
                if (k.getFarkNedeni() == null || k.getFarkNedeni().isBlank()) {
                    throw new BusinessException("Eksik toplama için fark nedeni zorunludur: stok #" + k.getStokId());
                }
                k.setDurum("KISMEN_TOPLANDI");
                eksikVar = true;
            } else {
                k.setDurum("TOPLANDI");
            }
            toplamaKalemRepository.save(k);
        }
        t.setDurum(eksikVar ? "KISMEN_TOPLANDI" : "TOPLANDI");
        t.setTamamlanmaTarihi(LocalDateTime.now());
        toplamaRepository.save(t);
        for (StokRezervasyon r : rezervasyonRepository.findBySirketIdAndSiparisIdAndDurumIn(
                sirketId, t.getSiparisId(), List.of("ACIK", "TOPLAMA"))) {
            r.setDurum("TOPLANDI");
            rezervasyonRepository.save(r);
        }
        final String yeniSiparisDurumu = eksikVar ? "KISMEN_TOPLANDI" : "TOPLANDI";
        siparisRepository.findById(t.getSiparisId()).ifPresent(s -> {
            s.setDurum(yeniSiparisDurumu);
            siparisRepository.save(s);
        });
        return toplamaDTO(t, true);
    }

    @Transactional
    public SiparisToplamaDTO toplamaIptal(Long sirketId, Long toplamaId) {
        SiparisToplama t = toplamaBul(sirketId, toplamaId);
        if (!List.of("BEKLIYOR", "TOPLANIYOR").contains(t.getDurum())) throw new BusinessException("Toplama görevi zaten kapanmış");
        t.setDurum("IPTAL"); t.setTamamlanmaTarihi(LocalDateTime.now()); toplamaRepository.save(t);
        for (StokRezervasyon r : rezervasyonRepository.findBySirketIdAndSiparisIdAndDurumIn(
                sirketId, t.getSiparisId(), AKTIF_REZ)) {
            r.setDurum("IPTAL"); r.setKapanmaTarihi(LocalDateTime.now()); rezervasyonRepository.save(r);
        }
        return toplamaDTO(t, true);
    }

    @Transactional
    public SiparisToplamaDTO kalemFarkNedeni(Long sirketId, Long toplamaId, Long kalemId, String neden) {
        SiparisToplama t = toplamaBul(sirketId, toplamaId);
        SiparisToplamaKalem k = toplamaKalemRepository.findByIdAndToplamaId(kalemId, toplamaId)
                .orElseThrow(() -> new ResourceNotFoundException("Toplama kalemi", kalemId));
        k.setFarkNedeni(neden != null ? neden.trim() : null);
        toplamaKalemRepository.save(k);
        return toplamaDTO(t, true);
    }

    // ---------------- Sayim oturumu ----------------

    @Transactional
    public StokSayimOturumDTO sayimOturumuOlustur(Long sirketId, Long depoId, String baslik, Long kullaniciId) {
        if (sirketId == null) throw new BusinessException("Şirket bilgisi eksik");
        Long depo = null;
        if (depoId != null) { depo = depoBul(sirketId, depoId).getId(); }
        Long sonDepo = depo;
        boolean acik = sayimOturumRepository.findBySirketIdAndDurum(sirketId, "ACIK").stream()
                .anyMatch(o -> Objects.equals(o.getDepoId(), sonDepo));
        if (acik) throw new BusinessException("Bu depo için zaten açık sayım oturumu var");
        StokSayimOturum oturum = sayimOturumRepository.save(StokSayimOturum.builder()
                .sirketId(sirketId).depoId(depo).baslik(baslik != null && !baslik.isBlank() ? baslik.trim() : "Sayım " + LocalDate.now())
                .aciklama("Frizli sayım oturumu").olusturanKullaniciId(kullaniciId).build());
        List<Stok> stoklar;
        if (depo != null) {
            List<Long> depoStokIdleri = depoStokRepository.findByDepoId(depo).stream()
                    .map(ds -> ds.getStokId()).distinct().toList();
            stoklar = depoStokIdleri.isEmpty()
                    ? stokRepository.findBySirketIdOrderByAd(sirketId)
                    : stokRepository.findAllById(depoStokIdleri);
        } else {
            stoklar = stokRepository.findBySirketIdOrderByAd(sirketId);
        }
        if (stoklar.isEmpty()) throw new BusinessException("Sayım için stok bulunamadı");
        for (Stok s : stoklar) {
            Optional<com.raspel.erp.entity.sube.DepoStok> ds = depoStokRepository.findByDepoIdAndStokId(depo, s.getId());
            BigDecimal beklenen;
            if (ds.isPresent()) {
                beklenen = nz(ds.get().getMiktar());
            } else if (depoStokRepository.findByStokId(s.getId()).isEmpty()) {
                beklenen = nz(s.getMiktar());
                if (depo != null && beklenen.signum() != 0) {
                    // Eski tek depolu stoklari sayim oturumu icin depoya bagla.
                    depoStokService.guncelle(depo, s.getId(), beklenen);
                }
            } else {
                beklenen = BigDecimal.ZERO;
            }
            stokSayimRepository.save(StokSayim.builder().tarih(LocalDate.now()).stok(s).depoId(depo)
                    .beklenenMiktar(beklenen).sayilanMiktar(BigDecimal.ZERO)
                    .fark(BigDecimal.ZERO.subtract(beklenen)).durum("TASLAK").sirketId(sirketId)
                    .oturumId(oturum.getId()).sayildi(false)
                    .aciklama("Sayım oturumu #" + oturum.getId()).build());
        }
        return sayimOturumDTO(oturum, true);
    }

    @Transactional(readOnly = true)
    public List<StokSayimOturumDTO> sayimOturumlari(Long sirketId) {
        if (sirketId == null) return List.of();
        return sayimOturumRepository.findBySirketIdOrderByBaslangicTarihiDesc(sirketId).stream()
                .map(o -> sayimOturumDTO(o, false)).toList();
    }

    @Transactional(readOnly = true)
    public StokSayimOturumDTO sayimOturumuGetir(Long sirketId, Long id) {
        StokSayimOturum o = sayimOturumBul(sirketId, id);
        return sayimOturumDTO(o, true);
    }

    @Transactional
    public StokSayimDTO sayimOturumuTara(Long sirketId, Long oturumId, String barkod, BigDecimal adet) {
        if (barkod == null || barkod.isBlank()) throw new BusinessException("Barkod boş olamaz");
        StokSayimOturum o = sayimOturumBul(sirketId, oturumId);
        if (!"ACIK".equals(o.getDurum())) throw new BusinessException("Sayım oturumu kapalı");
        String kod = barkod.trim();
        Stok stok = stokRepository.findBySirketIdAndBarkod(sirketId, kod).stream().findFirst()
                .orElseGet(() -> stokRepository.findBySirketIdAndStokKodu(sirketId, kod).orElse(null));
        if (stok == null) throw new BusinessException("Barkod eşleşen stok bulunamadı: " + kod);
        StokSayim line = stokSayimRepository.findFirstByOturumIdAndStokIdOrderByIdAsc(oturumId, stok.getId())
                .orElseThrow(() -> new BusinessException("Bu ürün sayım oturumunda yok: " + stok.getAd()));
        BigDecimal ek = adet != null && adet.signum() > 0 ? adet : BigDecimal.ONE;
        line.setSayilanMiktar(nz(line.getSayilanMiktar()).add(ek));
        line.setSayildi(true);
        line.setFark(line.getSayilanMiktar().subtract(nz(line.getBeklenenMiktar())));
        return stokSayimService.getir(stokSayimRepository.save(line).getId());
    }

    @Transactional
    public StokSayimDTO sayimSatirGuncelle(Long sirketId, Long oturumId, Long satirId, BigDecimal sayilan) {
        if (sayilan == null || sayilan.signum() < 0) throw new BusinessException("Sayılan miktar negatif olamaz");
        StokSayimOturum o = sayimOturumBul(sirketId, oturumId);
        if (!"ACIK".equals(o.getDurum())) throw new BusinessException("Sayım oturumu kapalı");
        StokSayim line = stokSayimRepository.findById(satirId).orElseThrow(() -> new ResourceNotFoundException("Sayım satırı", satirId));
        if (!oturumId.equals(line.getOturumId())) throw new BusinessException("Sayım satırı bu oturuma ait değil");
        line.setSayilanMiktar(sayilan); line.setSayildi(true);
        line.setFark(sayilan.subtract(nz(line.getBeklenenMiktar())));
        return stokSayimService.getir(stokSayimRepository.save(line).getId());
    }

    @Transactional
    public StokSayimOturumDTO sayimOturumuTamamla(Long sirketId, Long oturumId) {
        StokSayimOturum o = sayimOturumBul(sirketId, oturumId);
        if (!"ACIK".equals(o.getDurum())) throw new BusinessException("Sayım oturumu zaten kapanmış");
        List<StokSayim> lines = stokSayimRepository.findByOturumIdOrderByIdAsc(oturumId);
        if (lines.stream().noneMatch(l -> Boolean.TRUE.equals(l.getSayildi()))) {
            throw new BusinessException("En az bir ürün sayılmalıdır");
        }
        for (StokSayim l : lines) {
            if (Boolean.TRUE.equals(l.getSayildi())) {
                stokSayimService.durumGuncelle(l.getId(), "TAMAMLANDI");
            } else {
                l.setDurum("IPTAL");
                stokSayimRepository.save(l);
            }
        }
        o.setDurum("TAMAMLANDI"); o.setBitisTarihi(LocalDateTime.now());
        sayimOturumRepository.save(o);
        return sayimOturumDTO(o, true);
    }

    @Transactional
    public StokSayimOturumDTO sayimOturumuIptal(Long sirketId, Long oturumId) {
        StokSayimOturum o = sayimOturumBul(sirketId, oturumId);
        if (!"ACIK".equals(o.getDurum())) throw new BusinessException("Sayım oturumu zaten kapanmış");
        for (StokSayim l : stokSayimRepository.findByOturumIdOrderByIdAsc(oturumId)) {
            l.setDurum("IPTAL"); stokSayimRepository.save(l);
        }
        o.setDurum("IPTAL"); o.setBitisTarihi(LocalDateTime.now());
        sayimOturumRepository.save(o);
        return sayimOturumDTO(o, true);
    }

    // ---------------- Analitik ----------------

    @Transactional(readOnly = true)
    public Map<String, Object> stokZekasiOzeti(Long sirketId) {
        Map<String, Object> m = new LinkedHashMap<>();
        if (sirketId == null) return m;
        List<Stok> stoklar = stokRepository.findBySirketIdOrderByAd(sirketId);
        BigDecimal deger = stoklar.stream().map(s -> nz(s.getMiktar()).multiply(s.getOrtalamaMaliyet() != null ? s.getOrtalamaMaliyet() : nz(s.getFiyat())))
                .reduce(BigDecimal.ZERO, BigDecimal::add).setScale(2, RoundingMode.HALF_UP);
        long kritik = stoklar.stream().filter(s -> s.getMinMiktar() != null && nz(s.getMiktar()).compareTo(s.getMinMiktar()) <= 0).count();
        long ruloAdet = stokSeriRepository.findByStokSirketIdAndDurumIn(sirketId, List.of("STOKTA", "KISMI")).size();
        BigDecimal ruloKalan = stokSeriRepository.findByStokSirketIdAndDurumIn(sirketId, List.of("STOKTA", "KISMI")).stream()
                .map(s -> nz(s.getKalanMiktar())).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal rezerve = rezervasyonRepository.findBySirketIdAndDurumIn(sirketId, AKTIF_REZ).stream()
                .map(r -> nz(r.getMiktar())).reduce(BigDecimal.ZERO, BigDecimal::add);
        long acikToplama = toplamaRepository.findBySirketIdAndDurumInOrderByOlusturmaTarihiDesc(sirketId, List.of("BEKLIYOR", "TOPLANIYOR")).size();
        long acikSayim = sayimOturumRepository.findBySirketIdAndDurum(sirketId, "ACIK").size();
        long iliski = iliskiRepository.findBySirketIdOrderByKaynakStokIdAscOncelikAscIdAsc(sirketId).size();
        m.put("stokKalemSayisi", stoklar.size());
        m.put("toplamStokDegeri", deger);
        m.put("kritikStokSayisi", kritik);
        m.put("aktifRuloSayisi", ruloAdet);
        m.put("ruloKalanMiktar", ruloKalan);
        m.put("rezerveMiktar", rezerve);
        m.put("acikToplamaSayisi", acikToplama);
        m.put("acikSayimOturumuSayisi", acikSayim);
        m.put("tanimliIliskiSayisi", iliski);
        m.put("lokasyonSayisi", lokasyonRepository.findBySirketIdOrderByDepoIdAscKodAsc(sirketId).size());
        return m;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> yaslandirma(Long sirketId) {
        Map<String, Object> sonuc = new LinkedHashMap<>();
        List<StokYaslandirmaDTO> satirlar = new ArrayList<>();
        Map<String, BigDecimal> aralikDeger = new LinkedHashMap<>();
        for (String k : List.of("0-30", "31-60", "61-90", "90+")) aralikDeger.put(k, BigDecimal.ZERO);
        BigDecimal toplamDeger = BigDecimal.ZERO;
        if (sirketId != null) {
            LocalDate bugun = LocalDate.now();
            for (Stok s : stokRepository.findBySirketIdOrderByAd(sirketId)) {
                if (nz(s.getMiktar()).signum() <= 0) continue;
                List<StokSeri> seriler = stokSeriRepository.findByStokId(s.getId());
                LocalDate enEski = seriler.stream()
                        .filter(x -> List.of("STOKTA", "KISMI").contains(x.getDurum()) && nz(x.getKalanMiktar()).signum() > 0)
                        .map(StokSeri::getGirisTarihi).filter(Objects::nonNull).min(Comparator.naturalOrder())
                        .orElseGet(() -> stokHareketRepository.findByStokIdOrderByHareketTarihiDesc(s.getId()).stream()
                                .filter(h -> "GIRIS".equals(h.getTur()) && h.getHareketTarihi() != null)
                                .map(StokHareket::getHareketTarihi).min(Comparator.naturalOrder()).orElse(null));
                LocalDate sonCikis = stokHareketRepository.findByStokIdOrderByHareketTarihiDesc(s.getId()).stream()
                        .filter(h -> "CIKIS".equals(h.getTur()) && h.getHareketTarihi() != null)
                        .map(StokHareket::getHareketTarihi).max(Comparator.naturalOrder()).orElse(null);
                Integer yas = enEski != null ? (int) Math.max(0, ChronoUnit.DAYS.between(enEski, bugun)) : null;
                Integer hareketsiz;
                if (sonCikis != null) hareketsiz = (int) Math.max(0, ChronoUnit.DAYS.between(sonCikis, bugun));
                else hareketsiz = yas;
                String aralik = yas == null ? "BILINMIYOR" : yas <= 30 ? "0-30" : yas <= 60 ? "31-60" : yas <= 90 ? "61-90" : "90+";
                BigDecimal deger = nz(s.getMiktar()).multiply(s.getOrtalamaMaliyet() != null ? s.getOrtalamaMaliyet() : nz(s.getFiyat()))
                        .setScale(2, RoundingMode.HALF_UP);
                toplamDeger = toplamDeger.add(deger);
                aralikDeger.merge(aralik, deger, BigDecimal::add);
                satirlar.add(StokYaslandirmaDTO.builder().stokId(s.getId()).stokKodu(s.getStokKodu()).ad(s.getAd())
                        .birim(s.getBirim()).izlemeTipi(s.getIzlemeTipi() != null ? s.getIzlemeTipi() : "ADET")
                        .miktar(nz(s.getMiktar())).deger(deger).enEskiGirisTarihi(enEski).yasGun(yas)
                        .sonCikisTarihi(sonCikis).hareketsizGun(hareketsiz).yasAraligi(aralik).build());
            }
        }
        satirlar.sort(Comparator.comparing(StokYaslandirmaDTO::getYasGun, Comparator.nullsLast(Comparator.reverseOrder())));
        sonuc.put("satirlar", satirlar);
        sonuc.put("aralikDegerleri", aralikDeger);
        sonuc.put("toplamDeger", toplamDeger.setScale(2, RoundingMode.HALF_UP));
        sonuc.put("kalemSayisi", satirlar.size());
        return sonuc;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> hareketGecmisi(Long sirketId, Long stokId, LocalDate baslangic, LocalDate bitis) {
        Stok stok = stokBul(sirketId, stokId);
        LocalDate bugun = LocalDate.now();
        LocalDate bas = baslangic != null ? baslangic : bugun.minusYears(5);
        LocalDate bit = bitis != null ? bitis : bugun;
        Map<Long, String> depoAdlari = depoRepository.findAll().stream().collect(Collectors.toMap(Depo::getId, Depo::getAd, (a, b) -> a));
        List<Map<String, Object>> liste = new ArrayList<>();
        for (StokHareket h : stokHareketRepository.findByStokIdOrderByHareketTarihiDesc(stok.getId())) {
            if (h.getHareketTarihi() == null || h.getHareketTarihi().isBefore(bas) || h.getHareketTarihi().isAfter(bit)) continue;
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("kaynak", "STOK_HAREKET");
            m.put("tarih", h.getHareketTarihi());
            m.put("tur", h.getTur());
            m.put("miktar", h.getMiktar());
            m.put("birim", stok.getBirim());
            m.put("aciklama", h.getAciklama());
            m.put("depoId", h.getDepoId());
            m.put("depoAd", h.getDepoId() != null ? depoAdlari.get(h.getDepoId()) : null);
            m.put("kaynakTip", h.getKaynakTip());
            m.put("kaynakId", h.getKaynakId());
            m.put("cariHesapAd", h.getCariHesap() != null ? h.getCariHesap().getAd() : null);
            m.put("seriId", h.getSeriId());
            liste.add(m);
        }
        try {
            for (IslemSatirDTO i : stokAnalizService.islemGecmisi(sirketId, stokId, bas, bit, false, 500)) {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("kaynak", "BELGE");
                m.put("tarih", i.getTarih());
                m.put("tur", i.getTur());
                m.put("miktar", i.getMiktar());
                m.put("birimFiyat", i.getBirimFiyat());
                m.put("tutar", i.getTutar());
                m.put("belgeNo", i.getBelgeNo());
                m.put("cariHesapAd", i.getCariHesapAd());
                m.put("aciklama", "Fatura/iade hareketi");
                liste.add(m);
            }
        } catch (Exception e) {
            log.warn("Belge hareket geçmişi eklenemedi: {}", e.getMessage());
        }
        liste.sort((a, b) -> {
            Object ta = a.get("tarih"); Object tb = b.get("tarih");
            LocalDate da = ta instanceof LocalDate ld ? ld : null;
            LocalDate dbb = tb instanceof LocalDate ld2 ? ld2 : null;
            if (da == null && dbb == null) return 0;
            if (da == null) return 1;
            if (dbb == null) return -1;
            return dbb.compareTo(da);
        });
        return liste;
    }

    // ---------------- Yardimcilar ----------------

    private List<StokIliskisiDTO> iliskiDTOleri(List<StokIliskisi> liste) {
        if (liste == null || liste.isEmpty()) return List.of();
        Set<Long> idler = new HashSet<>();
        for (StokIliskisi i : liste) { idler.add(i.getKaynakStokId()); idler.add(i.getHedefStokId()); }
        Map<Long, Stok> stoklar = stokMap(idler);
        List<StokIliskisiDTO> sonuc = new ArrayList<>();
        for (StokIliskisi i : liste) {
            Stok k = stoklar.get(i.getKaynakStokId());
            Stok h = stoklar.get(i.getHedefStokId());
            sonuc.add(StokIliskisiDTO.builder().id(i.getId()).kaynakStokId(i.getKaynakStokId())
                    .kaynakAd(k != null ? k.getAd() : null).kaynakKod(k != null ? k.getStokKodu() : null)
                    .hedefStokId(i.getHedefStokId()).hedefAd(h != null ? h.getAd() : null)
                    .hedefKod(h != null ? h.getStokKodu() : null).hedefBirim(h != null ? h.getBirim() : null)
                    .hedefMiktar(h != null ? nz(h.getMiktar()) : BigDecimal.ZERO)
                    .hedefFiyat(h != null ? (h.getSatisFiyati() != null ? h.getSatisFiyati() : h.getFiyat()) : null)
                    .tur(i.getTur()).oncelik(i.getOncelik()).aktif(i.getAktif()).aciklama(i.getAciklama())
                    .olusturmaTarihi(i.getOlusturmaTarihi()).build());
        }
        return sonuc;
    }

    private Stok stokBul(Long sirketId, Long stokId) {
        if (sirketId == null || stokId == null) throw new BusinessException("Ürün belirtilmedi");
        Stok s = stokRepository.findById(stokId).orElseThrow(() -> new ResourceNotFoundException("Stok", stokId));
        if (!Objects.equals(sirketId, s.getSirketId())) throw new BusinessException("Bu ürüne erişim yetkiniz yok");
        return s;
    }

    private Depo depoBul(Long sirketId, Long depoId) {
        Depo d = depoRepository.findById(depoId).orElseThrow(() -> new ResourceNotFoundException("Depo", depoId));
        if (sirketId != null && !sirketId.equals(d.getSirketId())) throw new BusinessException("Bu depoya erişim yetkiniz yok");
        return d;
    }

    private DepoLokasyon lokasyonDogrula(Long sirketId, Long lokasyonId, Long depoId) {
        DepoLokasyon l = lokasyonRepository.findByIdAndSirketId(lokasyonId, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Lokasyon", lokasyonId));
        if (depoId != null && !Objects.equals(depoId, l.getDepoId())) throw new BusinessException("Lokasyon bu depoya ait değil");
        if (!Boolean.TRUE.equals(l.getAktif())) throw new BusinessException("Lokasyon pasif");
        return l;
    }

    private void lokasyonStokDegistir(Long sirketId, Long lokasyonId, Long stokId, BigDecimal delta) {
        if (delta == null || delta.signum() == 0) return;
        DepoLokasyonStok ls = lokasyonStokRepository.findByLokasyonIdAndStokId(lokasyonId, stokId)
                .orElseGet(() -> DepoLokasyonStok.builder().sirketId(sirketId).lokasyonId(lokasyonId).stokId(stokId).miktar(BigDecimal.ZERO).build());
        BigDecimal yeni = nz(ls.getMiktar()).add(delta);
        if (yeni.signum() < 0) throw new BusinessException("Lokasyon stoğu negatif olamaz");
        ls.setMiktar(yeni);
        lokasyonStokRepository.save(ls);
    }

    private DepoLokasyonDTO lokasyonDTO(DepoLokasyon l, String depoAd) {
        return DepoLokasyonDTO.builder().id(l.getId()).depoId(l.getDepoId()).depoAd(depoAd).kod(l.getKod())
                .ad(l.getAd()).koridor(l.getKoridor()).raf(l.getRaf()).bolum(l.getBolum()).barkod(l.getBarkod())
                .aktif(l.getAktif()).build();
    }

    private BigDecimal kullanilabilirStok(Long sirketId, Long stokId, Long depoId) {
        Stok stok = stokRepository.findById(stokId).orElse(null);
        if (stok == null) return BigDecimal.ZERO;
        BigDecimal fiziksel;
        if (depoId != null) {
            Optional<com.raspel.erp.entity.sube.DepoStok> ds = depoStokRepository.findByDepoIdAndStokId(depoId, stokId);
            if (ds.isPresent()) {
                fiziksel = nz(ds.get().getMiktar());
            } else if (depoStokRepository.findByStokId(stokId).isEmpty()) {
                // Eski/tek depolu kayitlarda DepoStok satiri olmayabilir; kart miktari esas alinir.
                fiziksel = nz(stok.getMiktar());
            } else {
                fiziksel = BigDecimal.ZERO;
            }
        } else {
            fiziksel = nz(stok.getMiktar());
        }
        BigDecimal rezerve = rezervasyonRepository.findBySirketIdAndStokIdAndDurumIn(sirketId, stokId, AKTIF_REZ).stream()
                .filter(r -> depoId == null || r.getDepoId() == null || depoId.equals(r.getDepoId()))
                .map(r -> nz(r.getMiktar())).reduce(BigDecimal.ZERO, BigDecimal::add);
        return fiziksel.subtract(rezerve).max(BigDecimal.ZERO);
    }

    private Map<Long, BigDecimal> rezerveBySeri(Long sirketId, Long stokId) {
        Map<Long, BigDecimal> m = new HashMap<>();
        for (StokRezervasyon r : rezervasyonRepository.findBySirketIdAndStokIdAndDurumIn(sirketId, stokId, AKTIF_REZ)) {
            if (r.getSeriId() != null) m.merge(r.getSeriId(), nz(r.getMiktar()), BigDecimal::add);
        }
        return m;
    }

    private SiparisToplama toplamaBul(Long sirketId, Long id) {
        SiparisToplama t = toplamaRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Toplama", id));
        if (!Objects.equals(sirketId, t.getSirketId())) throw new BusinessException("Bu toplama görevine erişim yetkiniz yok");
        return t;
    }

    private SiparisToplamaDTO toplamaDTO(SiparisToplama t, boolean kalemli) {
        String siparisNo = siparisRepository.findById(t.getSiparisId()).map(Siparis::getSiparisNo).orElse(null);
        List<SiparisToplamaDTO.KalemDTO> kalemler = List.of();
        if (kalemli) {
            List<SiparisToplamaKalem> ks = toplamaKalemRepository.findByToplamaIdOrderByIdAsc(t.getId());
            Set<Long> stokIdler = ks.stream().map(SiparisToplamaKalem::getStokId).collect(Collectors.toSet());
            Map<Long, Stok> stoklar = stokMap(stokIdler);
            Set<Long> seriIdler = ks.stream().map(SiparisToplamaKalem::getSeriId).filter(Objects::nonNull).collect(Collectors.toSet());
            Map<Long, StokSeri> seriler = new HashMap<>();
            for (StokSeri s : stokSeriRepository.findAllById(seriIdler)) seriler.put(s.getId(), s);
            Set<Long> lokIdler = ks.stream().map(SiparisToplamaKalem::getLokasyonId).filter(Objects::nonNull).collect(Collectors.toSet());
            Map<Long, String> lokKodlari = new HashMap<>();
            for (DepoLokasyon l : lokasyonRepository.findAllById(lokIdler)) lokKodlari.put(l.getId(), l.getKod());
            kalemler = ks.stream().map(k -> {
                Stok st = stoklar.get(k.getStokId());
                StokSeri sr = k.getSeriId() != null ? seriler.get(k.getSeriId()) : null;
                BigDecimal kullanilabilir = kullanilabilirStok(t.getSirketId(), k.getStokId(), t.getDepoId());
                return SiparisToplamaDTO.KalemDTO.builder().id(k.getId()).siparisKalemId(k.getSiparisKalemId())
                        .stokId(k.getStokId()).stokKodu(st != null ? st.getStokKodu() : null)
                        .stokAd(st != null ? st.getAd() : null).birim(st != null ? st.getBirim() : null)
                        .izlemeTipi(st != null ? st.getIzlemeTipi() : "ADET")
                        .istenenMiktar(nz(k.getIstenenMiktar())).toplananMiktar(nz(k.getToplananMiktar()))
                        .kalanMiktar(nz(k.getIstenenMiktar()).subtract(nz(k.getToplananMiktar())))
                        .mevcutStok(st != null ? nz(st.getMiktar()) : BigDecimal.ZERO).kullanilabilirStok(kullanilabilir)
                        .seriId(k.getSeriId()).seriNo(sr != null ? sr.getSeriNo() : null)
                        .lokasyonId(k.getLokasyonId()).lokasyonKod(k.getLokasyonId() != null ? lokKodlari.get(k.getLokasyonId()) : null)
                        .farkNedeni(k.getFarkNedeni()).notlar(k.getNotlar()).durum(k.getDurum()).build();
            }).toList();
        }
        return SiparisToplamaDTO.builder().id(t.getId()).siparisId(t.getSiparisId()).siparisNo(siparisNo)
                .toplamaNo(t.getToplamaNo()).depoId(t.getDepoId()).durum(t.getDurum()).aciklama(t.getAciklama())
                .olusturanKullaniciId(t.getOlusturanKullaniciId()).olusturmaTarihi(t.getOlusturmaTarihi())
                .tamamlanmaTarihi(t.getTamamlanmaTarihi()).kalemler(kalemler).build();
    }

    private StokSayimOturum sayimOturumBul(Long sirketId, Long id) {
        StokSayimOturum o = sayimOturumRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Sayım oturumu", id));
        if (!Objects.equals(sirketId, o.getSirketId())) throw new BusinessException("Bu sayım oturumuna erişim yetkiniz yok");
        return o;
    }

    private StokSayimOturumDTO sayimOturumDTO(StokSayimOturum o, boolean satirli) {
        List<StokSayim> lines = stokSayimRepository.findByOturumIdOrderByIdAsc(o.getId());
        int farkli = (int) lines.stream().filter(l -> nz(l.getFark()).signum() != 0).count();
        BigDecimal toplamFark = lines.stream().map(l -> nz(l.getFark())).reduce(BigDecimal.ZERO, BigDecimal::add);
        List<StokSayimDTO> satirlar = satirli ? lines.stream().map(l -> stokSayimService.getir(l.getId())).toList() : List.of();
        String depoAd = o.getDepoId() != null ? depoRepository.findById(o.getDepoId()).map(Depo::getAd).orElse(null) : null;
        return StokSayimOturumDTO.builder().id(o.getId()).depoId(o.getDepoId()).depoAd(depoAd).baslik(o.getBaslik())
                .durum(o.getDurum()).aciklama(o.getAciklama()).baslangicTarihi(o.getBaslangicTarihi())
                .bitisTarihi(o.getBitisTarihi()).kalemSayisi(lines.size()).farkliKalemSayisi(farkli)
                .toplamFark(toplamFark).satirlar(satirlar).build();
    }

    private StokSeriDTO seriDTO(StokSeri s) {
        return StokSeriDTO.builder().id(s.getId()).stokId(s.getStok() != null ? s.getStok().getId() : null)
                .stokAdi(s.getStok() != null ? s.getStok().getAd() : null).seriNo(s.getSeriNo()).lotNo(s.getLotNo())
                .sonKullanmaTarihi(s.getSonKullanmaTarihi()).depoId(s.getDepoId()).lokasyonId(s.getLokasyonId())
                .miktar(s.getMiktar()).kalanMiktar(s.getKalanMiktar()).durum(s.getDurum())
                .girisTarihi(s.getGirisTarihi()).stokHareketId(s.getStokHareket() != null ? s.getStokHareket().getId() : null)
                .olusturmaTarihi(s.getOlusturmaTarihi()).build();
    }

    private Map<Long, Stok> stokMap(Collection<Long> ids) {
        Map<Long, Stok> m = new HashMap<>();
        if (ids == null || ids.isEmpty()) return m;
        for (Stok s : stokRepository.findAllById(ids)) m.put(s.getId(), s);
        return m;
    }

    private static BigDecimal nz(BigDecimal v) { return v != null ? v : BigDecimal.ZERO; }
}
