package com.raspel.erp.service.sistem;

import com.raspel.erp.dto.sistem.PerakendeRaporDTO.*;
import com.raspel.erp.entity.envanter.Stok;
import com.raspel.erp.entity.finans.Kasa;
import com.raspel.erp.entity.finans.KasaVardiya;
import com.raspel.erp.entity.sube.Sube;
import com.raspel.erp.entity.ticaret.Fatura;
import com.raspel.erp.entity.ticaret.FaturaKalem;
import com.raspel.erp.entity.ticaret.Iade;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.repository.envanter.StokHareketRepository;
import com.raspel.erp.repository.envanter.StokRepository;
import com.raspel.erp.repository.finans.KasaRepository;
import com.raspel.erp.repository.finans.KasaVardiyaRepository;
import com.raspel.erp.repository.sistem.KullaniciRepository;
import com.raspel.erp.repository.sube.SubeRepository;
import com.raspel.erp.repository.ticaret.FaturaKalemRepository;
import com.raspel.erp.repository.ticaret.FaturaRepository;
import com.raspel.erp.repository.ticaret.IadeRepository;
import com.raspel.erp.service.sube.SubeErisimService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * İP7 perakende rapor paketi. Tüm raporlar şube kapsamını (SubeErisimService.Kapsam)
 * uygular; kısıtlı kullanıcı yalnız yetkili şubelerinin verisini görür.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class PerakendeRaporService {

    private static final BigDecimal YUZ = BigDecimal.valueOf(100);

    private final FaturaRepository faturaRepository;
    private final FaturaKalemRepository faturaKalemRepository;
    private final IadeRepository iadeRepository;
    private final KasaVardiyaRepository vardiyaRepository;
    private final KasaRepository kasaRepository;
    private final SubeRepository subeRepository;
    private final KullaniciRepository kullaniciRepository;
    private final StokRepository stokRepository;
    private final StokHareketRepository stokHareketRepository;

    // ------------------------------------------------------------------ Z raporu

    @Transactional(readOnly = true)
    public ZRaporuDTO zRaporu(Long sirketId, LocalDate baslangic, LocalDate bitis, Long istekSubeId,
                              SubeErisimService.Kapsam kapsam) {
        aralikDogrula(baslangic, bitis);
        istekSubeYetki(kapsam, istekSubeId);
        LocalDate bas = baslangic != null ? baslangic : LocalDate.now();
        LocalDate bit = bitis != null ? bitis : bas;
        LocalDateTime basZ = bas.atStartOfDay();
        LocalDateTime bitZ = bit.plusDays(1).atStartOfDay();

        List<Kasa> kasalar = kasaRepository.findBySirketIdOrderByAd(sirketId);
        Map<Long, Kasa> kasaMap = kasalar == null ? Map.of()
                : kasalar.stream().collect(Collectors.toMap(Kasa::getId, k -> k, (a, b) -> a));
        Map<Long, String> subeAdlari = subeAdHaritasi(sirketId);
        List<KasaVardiya> vardiyalar = vardiyaRepository
                .findBySirketIdAndAcilisZamaniBetweenOrderByAcilisZamaniDesc(sirketId, basZ, bitZ);
        if (vardiyalar == null) vardiyalar = List.of();
        List<KasaVardiya> kapsamVardiyalar = vardiyalar.stream()
                .filter(v -> subeUygun(kasaMap.get(v.getKasaId()) != null ? kasaMap.get(v.getKasaId()).getSubeId() : null,
                        kapsam, istekSubeId))
                .toList();
        Set<Long> kullaniciIdleri = kapsamVardiyalar.stream().map(KasaVardiya::getKullaniciId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, String> kullaniciAdlari = kullaniciAdHaritasi(kullaniciIdleri);

        List<Fatura> faturalar = faturaRepository.findBySirketIdAndTarihBetween(sirketId, bas, bit);
        if (faturalar == null) faturalar = List.of();
        List<Fatura> kapsamFaturalar = faturalar.stream()
                .filter(f -> subeUygun(f.getSubeId(), kapsam, istekSubeId)).toList();
        List<Iade> iadeler = iadeRepository.findBySirketIdAndTarihBetween(sirketId, bas, bit);
        if (iadeler == null) iadeler = List.of();
        List<Iade> kapsamIadeler = iadeler.stream()
                .filter(i -> !"IPTAL".equalsIgnoreCase(i.getDurum()))
                .filter(i -> subeUygun(i.getSubeId(), kapsam, istekSubeId)).toList();

        BigDecimal nakit = sifir(), kart = sifir(), veresiye = sifir(), diger = sifir();
        BigDecimal iadeToplam = sifir(), iptalToplam = sifir(), toplamSatis = sifir();
        int satisAdedi = 0;
        for (Fatura f : kapsamFaturalar) {
            String durum = f.getDurum() != null ? f.getDurum().name() : "";
            if ("IPTAL".equalsIgnoreCase(durum)) {
                iptalToplam = iptalToplam.add(nz(f.getGenelToplam()));
                continue;
            }
            if (!"KESILDI".equalsIgnoreCase(durum)) continue;
            BigDecimal tutar = nz(f.getGenelToplam());
            toplamSatis = toplamSatis.add(tutar);
            satisAdedi++;
            switch (odemeSinifi(f.getOdemeYontemi())) {
                case "NAKIT" -> nakit = nakit.add(tutar);
                case "KART" -> kart = kart.add(tutar);
                case "VERESIYE" -> veresiye = veresiye.add(tutar);
                default -> diger = diger.add(tutar);
            }
        }
        for (Iade i : kapsamIadeler) iadeToplam = iadeToplam.add(nz(i.getTutar()));

        List<VardiyaSatiri> satirlar = new ArrayList<>();
        BigDecimal acilisToplam = sifir(), kapanisToplam = sifir(), nakitFark = sifir();
        int acikSayisi = 0;
        for (KasaVardiya v : kapsamVardiyalar) {
            Kasa kasa = kasaMap.get(v.getKasaId());
            Long subeId = kasa != null ? kasa.getSubeId() : null;
            boolean acik = "ACIK".equalsIgnoreCase(v.getDurum());
            if (acik) acikSayisi++;
            LocalDateTime ust = v.getKapanisZamani() != null ? v.getKapanisZamani() : LocalDateTime.now();
            List<Fatura> vardiyaFaturalari = kapsamFaturalar.stream()
                    .filter(f -> "KESILDI".equalsIgnoreCase(f.getDurum() != null ? f.getDurum().name() : ""))
                    .filter(f -> Objects.equals(f.getKasaId(), v.getKasaId()))
                    .filter(f -> f.getOlusturmaTarihi() != null
                            && !f.getOlusturmaTarihi().isBefore(v.getAcilisZamani())
                            && !f.getOlusturmaTarihi().isAfter(ust))
                    .toList();
            BigDecimal vNakit = sifir(), vKart = sifir(), vVeresiye = sifir(), vDiger = sifir(), vSatis = sifir();
            for (Fatura f : vardiyaFaturalari) {
                BigDecimal tutar = nz(f.getGenelToplam());
                vSatis = vSatis.add(tutar);
                switch (odemeSinifi(f.getOdemeYontemi())) {
                    case "NAKIT" -> vNakit = vNakit.add(tutar);
                    case "KART" -> vKart = vKart.add(tutar);
                    case "VERESIYE" -> vVeresiye = vVeresiye.add(tutar);
                    default -> vDiger = vDiger.add(tutar);
                }
            }
            BigDecimal acilis = nz(v.getAcilisSayim());
            BigDecimal kapanis = nz(v.getKapanisSayim());
            BigDecimal fark = nz(v.getFark());
            acilisToplam = acilisToplam.add(acilis);
            kapanisToplam = kapanisToplam.add(kapanis);
            nakitFark = nakitFark.add(fark);
            satirlar.add(VardiyaSatiri.builder()
                    .vardiyaId(v.getId()).kasaId(v.getKasaId()).kasaAd(kasa != null ? kasa.getAd() : null)
                    .subeId(subeId).subeAd(subeAdlari.get(subeId))
                    .kasiyerId(v.getKullaniciId()).kasiyerAd(kullaniciAdlari.get(v.getKullaniciId()))
                    .acilisZamani(v.getAcilisZamani()).kapanisZamani(v.getKapanisZamani()).durum(v.getDurum())
                    .acilisSayim(acilis).kapanisSayim(kapanis).beklenenNakit(nz(v.getBeklenenNakit())).fark(fark)
                    .satisAdedi(vardiyaFaturalari.size()).satisToplam(vSatis)
                    .nakit(vNakit).kart(vKart).veresiye(vVeresiye).diger(vDiger)
                    .build());
        }
        return ZRaporuDTO.builder()
                .baslangic(bas).bitis(bit).subeId(istekSubeId)
                .vardiyaSayisi(kapsamVardiyalar.size()).acikVardiyaSayisi(acikSayisi).satisAdedi(satisAdedi)
                .toplamSatis(toplamSatis).nakit(nakit).kart(kart).veresiye(veresiye).diger(diger)
                .iade(iadeToplam).iptal(iptalToplam)
                .acilisToplam(acilisToplam).kapanisToplam(kapanisToplam).nakitFark(nakitFark)
                .vardiyalar(satirlar).build();
    }

    // ------------------------------------------------------- Şube performansı

    @Transactional(readOnly = true)
    public List<SubePerformansDTO> subePerformansi(Long sirketId, LocalDate baslangic, LocalDate bitis, Long istekSubeId,
                                                     SubeErisimService.Kapsam kapsam) {
        aralikDogrula(baslangic, bitis);
        istekSubeYetki(kapsam, istekSubeId);
        LocalDate bas = baslangic != null ? baslangic : LocalDate.now().withDayOfMonth(1);
        LocalDate bit = bitis != null ? bitis : LocalDate.now();

        List<Fatura> faturalar = faturaRepository.findBySirketIdAndTarihBetween(sirketId, bas, bit);
        if (faturalar == null) faturalar = List.of();
        List<Fatura> kapsamFaturalar = faturalar.stream()
                .filter(f -> subeUygun(f.getSubeId(), kapsam, istekSubeId)).toList();
        List<Fatura> satislar = kapsamFaturalar.stream()
                .filter(f -> f.getDurum() != null && "KESILDI".equalsIgnoreCase(f.getDurum().name()))
                .filter(f -> f.getTur() == null || f.getTur() == Fatura.FaturaTur.SATIS)
                .toList();
        Map<Long, BigDecimal> maliyetMap = maliyetHaritasi(satislar);
        List<Iade> iadeler = iadeRepository.findBySirketIdAndTarihBetween(sirketId, bas, bit);
        if (iadeler == null) iadeler = List.of();
        Map<Long, BigDecimal> iadeMap = new HashMap<>();
        for (Iade i : iadeler) {
            if ("IPTAL".equalsIgnoreCase(i.getDurum())) continue;
            if (!subeUygun(i.getSubeId(), kapsam, istekSubeId)) continue;
            iadeMap.merge(i.getSubeId(), nz(i.getTutar()), BigDecimal::add);
        }

        List<Sube> subeler = subeRepository.findBySirketIdOrderByAdAsc(sirketId, Pageable.unpaged()).getContent();
        if (subeler == null) subeler = List.of();
        Map<Long, String> adlar = new HashMap<>();
        List<Long> subeIdleri = new ArrayList<>();
        for (Sube s : subeler) {
            if (!subeUygun(s.getId(), kapsam, istekSubeId)) continue;
            adlar.put(s.getId(), s.getAd());
            subeIdleri.add(s.getId());
        }
        // Şube atanmamış eski faturaları da kaybetmemek için "Şubeler" dışı satır ekle.
        if (kapsamFaturalar.stream().anyMatch(f -> f.getSubeId() == null && (kapsam == null || kapsam.tumSubeler()) && istekSubeId == null)) {
            subeIdleri.add(null);
            adlar.put(null, null);
        }
        List<SubePerformansDTO> sonuc = new ArrayList<>();
        for (Long subeId : subeIdleri) {
            List<Fatura> sf = satislar.stream().filter(f -> Objects.equals(f.getSubeId(), subeId)).toList();
            List<Fatura> iptaller = kapsamFaturalar.stream()
                    .filter(f -> Objects.equals(f.getSubeId(), subeId))
                    .filter(f -> f.getDurum() != null && "IPTAL".equalsIgnoreCase(f.getDurum().name())).toList();
            BigDecimal ciro = sf.stream().map(f -> nz(f.getGenelToplam())).reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal maliyet = sf.stream().map(f -> maliyetMap.getOrDefault(f.getId(), BigDecimal.ZERO))
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal brut = ciro.subtract(maliyet);
            BigDecimal ort = sf.isEmpty() ? sifir() : ciro.divide(BigDecimal.valueOf(sf.size()), 2, RoundingMode.HALF_UP);
            BigDecimal marj = ciro.signum() > 0 ? brut.multiply(YUZ).divide(ciro, 1, RoundingMode.HALF_UP) : sifir();
            sonuc.add(SubePerformansDTO.builder()
                    .subeId(subeId).subeAd(adlar.get(subeId))
                    .satisAdedi(sf.size()).ciro(ciro).ortalamaSepet(ort)
                    .maliyet(maliyet).brutKar(brut).marjYuzde(marj)
                    .iadeTutari(iadeMap.getOrDefault(subeId, BigDecimal.ZERO))
                    .iptalAdedi(iptaller.size()).build());
        }
        sonuc.sort((a, b) -> b.getCiro().compareTo(a.getCiro()));
        return sonuc;
    }

    // ----------------------------------------------------------- Stok devir hızı

    @Transactional(readOnly = true)
    public List<StokDevirDTO> stokDevir(Long sirketId, LocalDate baslangic, LocalDate bitis, Integer gunParam) {
        LocalDate bit = bitis != null ? bitis : LocalDate.now();
        LocalDate bas = baslangic != null ? baslangic : bit.minusDays((gunParam != null ? Math.max(1, gunParam) : 30) - 1L);
        aralikDogrula(bas, bit);
        int gun = (int) Math.max(1, java.time.temporal.ChronoUnit.DAYS.between(bas, bit) + 1);
        List<Map<String, Object>> toplamlar = stokHareketRepository.sonCikisToplamlari(sirketId, bas);
        Map<Long, BigDecimal> cikisMap = new HashMap<>();
        if (toplamlar != null) {
            for (Map<String, Object> satir : toplamlar) {
                if (satir == null) continue;
                Object id = satir.get("stokId");
                Object toplam = satir.get("toplam");
                if (id instanceof Number n && toplam instanceof Number t) {
                    cikisMap.put(n.longValue(), BigDecimal.valueOf(t.doubleValue()));
                }
            }
        }
        List<Stok> stoklar = stokRepository.findBySirketIdOrderByAd(sirketId);
        if (stoklar == null) return List.of();
        List<StokDevirDTO> sonuc = new ArrayList<>();
        for (Stok s : stoklar) {
            BigDecimal mevcut = nz(s.getMiktar());
            BigDecimal cikis = cikisMap.getOrDefault(s.getId(), BigDecimal.ZERO);
            BigDecimal hasar = nz(s.getHasarMiktar());
            if (mevcut.signum() == 0 && cikis.signum() == 0 && hasar.signum() == 0) continue;
            BigDecimal gunluk = cikis.divide(BigDecimal.valueOf(gun), 2, RoundingMode.HALF_UP);
            BigDecimal devirGun = gunluk.signum() > 0
                    ? mevcut.divide(gunluk, 1, RoundingMode.HALF_UP)
                    : null;
            BigDecimal toplamStok = mevcut.add(hasar);
            BigDecimal hasarOrani = toplamStok.signum() > 0
                    ? hasar.multiply(YUZ).divide(toplamStok, 1, RoundingMode.HALF_UP) : sifir();
            sonuc.add(StokDevirDTO.builder()
                    .stokId(s.getId()).stokKodu(s.getStokKodu()).ad(s.getAd())
                    .birim(s.getBirim() != null ? s.getBirim() : "Adet")
                    .mevcut(mevcut).donemCikis(cikis).gunlukTuketim(gunluk).devirGun(devirGun)
                    .hasarMiktar(hasar).hasarOrani(hasarOrani).build());
        }
        sonuc.sort(Comparator.comparing((StokDevirDTO s) -> s.getDevirGun() == null ? BigDecimal.valueOf(Long.MAX_VALUE) : s.getDevirGun()));
        return sonuc;
    }

    // ------------------------------------------------------- Kampanya & sadakat

    @Transactional(readOnly = true)
    public KampanyaSadakatDTO kampanyaSadakat(Long sirketId, LocalDate baslangic, LocalDate bitis, Long istekSubeId,
                                               SubeErisimService.Kapsam kapsam) {
        aralikDogrula(baslangic, bitis);
        istekSubeYetki(kapsam, istekSubeId);
        LocalDate bas = baslangic != null ? baslangic : LocalDate.now().withDayOfMonth(1);
        LocalDate bit = bitis != null ? bitis : LocalDate.now();
        List<Fatura> faturalar = faturaRepository.findBySirketIdAndTarihBetween(sirketId, bas, bit);
        if (faturalar == null) faturalar = List.of();
        List<Fatura> gecerli = faturalar.stream()
                .filter(f -> f.getDurum() != null && "KESILDI".equalsIgnoreCase(f.getDurum().name()))
                .filter(f -> f.getTur() == null || f.getTur() == Fatura.FaturaTur.SATIS)
                .filter(f -> subeUygun(f.getSubeId(), kapsam, istekSubeId)).toList();
        BigDecimal ciro = sifir(), kampanya = sifir(), hediye = sifir(), kullanilanPuan = sifir(), kazanilanPuan = sifir(),
                degisim = sifir(), etkiliCiro = sifir();
        int etkilenen = 0;
        for (Fatura f : gecerli) {
            BigDecimal fCiro = nz(f.getGenelToplam());
            BigDecimal k = nz(f.getKampanyaIndirimi());
            BigDecimal h = nz(f.getHediyeCekiTutari());
            BigDecimal kp = nz(f.getSadakatKullanilanPuan());
            BigDecimal kz = nz(f.getSadakatKazanilanPuan());
            BigDecimal dk = nz(f.getDegisimKrediTutari());
            ciro = ciro.add(fCiro);
            kampanya = kampanya.add(k);
            hediye = hediye.add(h);
            kullanilanPuan = kullanilanPuan.add(kp);
            kazanilanPuan = kazanilanPuan.add(kz);
            degisim = degisim.add(dk);
            if (k.signum() > 0 || h.signum() > 0 || kp.signum() > 0 || dk.signum() > 0) {
                etkilenen++;
                etkiliCiro = etkiliCiro.add(fCiro);
            }
        }
        BigDecimal toplamIndirim = kampanya.add(hediye).add(degisim).add(kullanilanPuan);
        BigDecimal indirimOrani = ciro.signum() > 0
                ? toplamIndirim.multiply(YUZ).divide(ciro, 1, RoundingMode.HALF_UP) : sifir();
        BigDecimal netEtki = ciro.subtract(toplamIndirim);
        return KampanyaSadakatDTO.builder()
                .baslangic(bas).bitis(bit).faturaSayisi(gecerli.size()).etkilenenFaturaSayisi(etkilenen)
                .toplamCiro(ciro).kampanyaIndirimi(kampanya).hediyeCekiTutari(hediye)
                .sadakatKullanilanPuan(kullanilanPuan).sadakatKazanilanPuan(kazanilanPuan)
                .degisimKredisiTutari(degisim).kampanyaEtkiliCiro(etkiliCiro)
                .indirimOrani(indirimOrani).netEtki(netEtki).build();
    }

    // ------------------------------------------------------ Kasiyer performansı

    @Transactional(readOnly = true)
    public List<KasiyerPerformansDTO> kasiyerPerformans(Long sirketId, LocalDate baslangic, LocalDate bitis,
                                                         Long istekSubeId, SubeErisimService.Kapsam kapsam) {
        aralikDogrula(baslangic, bitis);
        istekSubeYetki(kapsam, istekSubeId);
        LocalDate bas = baslangic != null ? baslangic : LocalDate.now().withDayOfMonth(1);
        LocalDate bit = bitis != null ? bitis : LocalDate.now();
        List<KasaVardiya> vardiyalar = vardiyaRepository
                .findBySirketIdAndAcilisZamaniBetweenOrderByAcilisZamaniDesc(sirketId,
                        bas.atStartOfDay(), bit.plusDays(1).atStartOfDay());
        if (vardiyalar == null) vardiyalar = List.of();
        List<Kasa> kasalar = kasaRepository.findBySirketIdOrderByAd(sirketId);
        Map<Long, Kasa> kasaMap = kasalar == null ? Map.of()
                : kasalar.stream().collect(Collectors.toMap(Kasa::getId, k -> k, (a, b) -> a));
        List<Fatura> faturalar = faturaRepository.findBySirketIdAndTarihBetween(sirketId, bas, bit);
        if (faturalar == null) faturalar = List.of();
        List<Fatura> kapsamFaturalar = faturalar.stream()
                .filter(f -> subeUygun(f.getSubeId(), kapsam, istekSubeId)).toList();

        Map<Long, BigDecimal> satisMap = new HashMap<>();
        Map<Long, Integer> adetMap = new HashMap<>();
        Map<Long, Integer> iptalMap = new HashMap<>();
        Map<Long, String> adMap = new HashMap<>();
        for (Fatura f : kapsamFaturalar) {
            Long uid = f.getOlusturanKullaniciId();
            if (f.getOlusturanKullaniciAdi() != null && !f.getOlusturanKullaniciAdi().isBlank()) {
                adMap.putIfAbsent(uid, f.getOlusturanKullaniciAdi());
            }
            if (f.getDurum() != null && "IPTAL".equalsIgnoreCase(f.getDurum().name())) {
                if (uid != null) iptalMap.merge(uid, 1, Integer::sum);
                continue;
            }
            if (f.getDurum() == null || !"KESILDI".equalsIgnoreCase(f.getDurum().name())) continue;
            if (uid == null) continue;
            satisMap.merge(uid, nz(f.getGenelToplam()), BigDecimal::add);
            adetMap.merge(uid, 1, Integer::sum);
        }
        Map<Long, Integer> vardiyaSayisi = new HashMap<>();
        Map<Long, BigDecimal> farkMap = new HashMap<>();
        Set<Long> kapsamVardiyaKullanicilari = new HashSet<>();
        for (KasaVardiya v : vardiyalar) {
            Kasa kasa = kasaMap.get(v.getKasaId());
            if (!subeUygun(kasa != null ? kasa.getSubeId() : null, kapsam, istekSubeId)) continue;
            Long uid = v.getKullaniciId();
            if (uid == null) continue;
            kapsamVardiyaKullanicilari.add(uid);
            vardiyaSayisi.merge(uid, 1, Integer::sum);
            farkMap.merge(uid, nz(v.getFark()), BigDecimal::add);
        }
        Set<Long> tumIdler = new LinkedHashSet<>();
        tumIdler.addAll(kapsamVardiyaKullanicilari);
        tumIdler.addAll(satisMap.keySet());
        Map<Long, String> kullaniciAdlari = kullaniciAdHaritasi(tumIdler);
        List<KasiyerPerformansDTO> sonuc = new ArrayList<>();
        for (Long uid : tumIdler) {
            BigDecimal satis = satisMap.getOrDefault(uid, BigDecimal.ZERO);
            int adet = adetMap.getOrDefault(uid, 0);
            BigDecimal ort = adet > 0 ? satis.divide(BigDecimal.valueOf(adet), 2, RoundingMode.HALF_UP) : sifir();
            String ad = kullaniciAdlari.get(uid);
            if ((ad == null || ad.isBlank())) ad = adMap.get(uid);
            sonuc.add(KasiyerPerformansDTO.builder()
                    .kullaniciId(uid).kullaniciAd(ad)
                    .vardiyaSayisi(vardiyaSayisi.getOrDefault(uid, 0))
                    .satisAdedi(adet).satisToplam(satis).ortalamaSepet(ort)
                    .nakitFark(farkMap.getOrDefault(uid, BigDecimal.ZERO))
                    .iptalAdedi(iptalMap.getOrDefault(uid, 0)).build());
        }
        sonuc.sort((a, b) -> b.getSatisToplam().compareTo(a.getSatisToplam()));
        return sonuc;
    }

    // ------------------------------------------------------------- yardımcılar

    private Map<Long, BigDecimal> maliyetHaritasi(List<Fatura> satislar) {
        if (satislar == null || satislar.isEmpty()) return Map.of();
        List<Long> ids = satislar.stream().map(Fatura::getId).filter(Objects::nonNull).toList();
        if (ids.isEmpty()) return Map.of();
        List<FaturaKalem> kalemler = faturaKalemRepository.findByFaturaIdIn(ids);
        if (kalemler == null) return Map.of();
        Map<Long, BigDecimal> sonuc = new HashMap<>();
        for (FaturaKalem k : kalemler) {
            if (k == null || k.getFatura() == null || k.getFatura().getId() == null) continue;
            BigDecimal m = k.getMaliyetTutar();
            if (m == null) m = nz(k.getBirimMaliyet()).multiply(nz(k.getAdet()));
            sonuc.merge(k.getFatura().getId(), nz(m), BigDecimal::add);
        }
        return sonuc;
    }

    private Map<Long, String> subeAdHaritasi(Long sirketId) {
        List<Sube> subeler = subeRepository.findBySirketIdOrderByAdAsc(sirketId, Pageable.unpaged()).getContent();
        if (subeler == null) return Map.of();
        return subeler.stream().filter(s -> s.getId() != null)
                .collect(Collectors.toMap(Sube::getId, s -> s.getAd() != null ? s.getAd() : "", (a, b) -> a));
    }

    private Map<Long, String> kullaniciAdHaritasi(Collection<Long> idler) {
        if (idler == null || idler.isEmpty()) return Map.of();
        var kullanicilar = kullaniciRepository.findAllById(idler);
        if (kullanicilar == null) return Map.of();
        return kullanicilar.stream().filter(k -> k.getId() != null).collect(Collectors.toMap(
                k -> k.getId(),
                k -> k.getDisplayName() != null && !k.getDisplayName().isBlank() ? k.getDisplayName()
                        : (k.getUsername() != null ? k.getUsername() : ""),
                (a, b) -> a));
    }

    private void aralikDogrula(LocalDate bas, LocalDate bit) {
        if (bas != null && bit != null && bit.isBefore(bas)) {
            throw new BusinessException("Bitiş tarihi başlangıç tarihinden önce olamaz");
        }
    }

    private void istekSubeYetki(SubeErisimService.Kapsam kapsam, Long istekSubeId) {
        if (istekSubeId != null && kapsam != null && !kapsam.tumSubeler() && !kapsam.icerir(istekSubeId)) {
            throw new AccessDeniedException("Bu şubenin raporuna erişim yetkiniz yok");
        }
    }

    private boolean subeUygun(Long kayitSubeId, SubeErisimService.Kapsam kapsam, Long istekSubeId) {
        if (istekSubeId != null) return istekSubeId.equals(kayitSubeId);
        if (kapsam == null || kapsam.tumSubeler()) return true;
        return kapsam.icerir(kayitSubeId);
    }

    private static String odemeSinifi(String yontem) {
        String u = yontem == null ? "" : yontem.toUpperCase(Locale.ROOT);
        if (u.contains("NAKIT") || u.contains("CASH")) return "NAKIT";
        if (u.contains("KART") || u.contains("KREDI") || u.contains("POS")) return "KART";
        if (u.contains("VERESIYE") || u.contains("ACIK")) return "VERESIYE";
        return "DIGER";
    }

    private static BigDecimal sifir() {
        return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
    }

    private static BigDecimal nz(BigDecimal v) {
        return v != null ? v : BigDecimal.ZERO;
    }
}
