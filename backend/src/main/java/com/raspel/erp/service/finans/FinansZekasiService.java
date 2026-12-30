package com.raspel.erp.service.finans;

import com.raspel.erp.entity.finans.*;
import com.raspel.erp.entity.ticaret.Fatura;
import com.raspel.erp.entity.ticaret.FaturaOdeme;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.exception.ResourceNotFoundException;
import com.raspel.erp.repository.finans.*;
import com.raspel.erp.repository.ticaret.FaturaOdemeRepository;
import com.raspel.erp.repository.ticaret.FaturaRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

/** Finans zekasi: gunluk nakit pozisyonu, 7/30/90 projeksiyon, tahsilat riski, transfer, POS komisyon, butce ve kredi onayi. */
@Service
@RequiredArgsConstructor
@Slf4j
public class FinansZekasiService {

    private final KasaRepository kasaRepository;
    private final BankaRepository bankaRepository;
    private final KasaHareketRepository kasaHareketRepository;
    private final BankaHareketiRepository bankaHareketiRepository;
    private final FaturaRepository faturaRepository;
    private final FaturaOdemeRepository faturaOdemeRepository;
    private final TaksitRepository taksitRepository;
    private final CekSenetRepository cekSenetRepository;
    private final ButceRepository butceRepository;
    private final CariHesapRepository cariHesapRepository;
    private final BankaTransferiRepository bankaTransferiRepository;
    private final PosKomisyonKuraliRepository posKuralRepository;
    private final MusteriTahsilatSkoruRepository skorRepository;
    private final NakitPlanKalemiRepository nakitPlanRepository;
    private final KrediLimitiIstekRepository krediIstekRepository;
    private final BankaEkstreRepository ekstreRepository;
    private final BankaEkstreSatiriRepository ekstreSatirRepository;
    private final com.raspel.erp.repository.sistem.OnayKararRepository onayKararRepository;
    private final VirmanRepository virmanRepository;
    private final DovizKurYardimcisi dovizKurYardimcisi;

    private static final List<String> EKSTRE_KAYNAK = List.of("EKSTRE");
    private static final List<String> ACIK_CEK_DURUMLARI = List.of("PORTFOY", "TEMINATTA", "PROTESTO");

    // ==================================================================
    // Gunluk nakit pozisyonu
    // ==================================================================

    @Transactional(readOnly = true)
    public Map<String, Object> gunlukPozisyon(Long sirketId, Integer gun) {
        if (sirketId == null) throw new BusinessException("Şirket bilgisi eksik");
        int gunSayisi = gun == null || gun <= 0 ? 30 : Math.min(gun, 180);
        LocalDate bugun = LocalDate.now();
        LocalDate bas = bugun.minusDays(gunSayisi - 1L);

        List<Kasa> kasalar = kasaRepository.findBySirketIdOrderByAd(sirketId);
        List<Banka> bankalar = bankaRepository.findBySirketIdOrderByAd(sirketId);
        BigDecimal kasaToplam = kasalar.stream().map(k -> nz(k.getBakiye())).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal bankaToplam = bankalar.stream().map(b -> nz(b.getBakiye())).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal toplam = kasaToplam.add(bankaToplam);

        Map<LocalDate, BigDecimal> gunlukNet = new HashMap<>();
        Map<LocalDate, BigDecimal> gunlukGiris = new HashMap<>();
        Map<LocalDate, BigDecimal> gunlukCikis = new HashMap<>();
        for (KasaHareket h : kasaHareketRepository.findBySirketIdAndTarihBetween(sirketId, bas, bugun)) {
            LocalDate t = h.getHareketTarihi();
            BigDecimal tutar = nz(h.getTutar());
            boolean giris = "GIRIS".equalsIgnoreCase(h.getTur()) || "TAHSILAT".equalsIgnoreCase(h.getTur());
            if (giris) { gunlukGiris.merge(t, tutar, BigDecimal::add); gunlukNet.merge(t, tutar, BigDecimal::add); }
            else { gunlukCikis.merge(t, tutar, BigDecimal::add); gunlukNet.merge(t, tutar.negate(), BigDecimal::add); }
        }
        for (BankaHareketi h : bankaHareketiRepository.defterHareketleri(sirketId, bas, bugun)) {
            LocalDate t = h.getTarih();
            BigDecimal net = nz(h.getAlacak()).subtract(nz(h.getBorc()));
            if (net.signum() > 0) gunlukGiris.merge(t, net, BigDecimal::add);
            else if (net.signum() < 0) gunlukCikis.merge(t, net.abs(), BigDecimal::add);
            gunlukNet.merge(t, net, BigDecimal::add);
        }

        // Bugunden geriye kapanis bakiyeleri
        Map<LocalDate, BigDecimal> kapanis = new TreeMap<>();
        BigDecimal bakiye = toplam;
        for (int i = 0; i < gunSayisi; i++) {
            LocalDate t = bugun.minusDays(i);
            kapanis.put(t, bakiye);
            bakiye = bakiye.subtract(gunlukNet.getOrDefault(t, BigDecimal.ZERO));
        }
        List<Map<String, Object>> gunluk = new ArrayList<>();
        for (LocalDate t = bas; !t.isAfter(bugun); t = t.plusDays(1)) {
            BigDecimal g = gunlukGiris.getOrDefault(t, BigDecimal.ZERO);
            BigDecimal c = gunlukCikis.getOrDefault(t, BigDecimal.ZERO);
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("tarih", t);
            m.put("giris", para(g));
            m.put("cikis", para(c));
            m.put("net", para(g.subtract(c)));
            m.put("kapanis", para(kapanis.getOrDefault(t, toplam)));
            gunluk.add(m);
        }
        List<Map<String, Object>> hesapListesi = new ArrayList<>();
        for (Kasa k : kasalar) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("tur", "KASA"); m.put("id", k.getId()); m.put("ad", k.getAd()); m.put("bakiye", para(k.getBakiye()));
            hesapListesi.add(m);
        }
        for (Banka b : bankalar) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("tur", "BANKA"); m.put("id", b.getId()); m.put("ad", b.getAd()); m.put("bakiye", para(b.getBakiye()));
            hesapListesi.add(m);
        }
        Map<String, Object> sonuc = new LinkedHashMap<>();
        sonuc.put("tarih", bugun);
        sonuc.put("toplamBakiye", para(toplam));
        sonuc.put("kasaToplam", para(kasaToplam));
        sonuc.put("bankaToplam", para(bankaToplam));
        sonuc.put("hesaplar", hesapListesi);
        sonuc.put("gunluk", gunluk);
        return sonuc;
    }

    // ==================================================================
    // 7 / 30 / 90 gunluk nakit akis projeksiyonu
    // ==================================================================

    @Transactional
    public Map<String, Object> projeksiyon(Long sirketId, Integer gunSayisiParam, String senaryoParam) {
        if (sirketId == null) throw new BusinessException("Şirket bilgisi eksik");
        int gunSayisi = gunSayisiParam == null || gunSayisiParam <= 0 ? 30 : Math.min(gunSayisiParam, 365);
        String senaryo = senaryoParam == null || senaryoParam.isBlank() ? "BAZ" : senaryoParam.trim().toUpperCase(Locale.ROOT);
        if (!List.of("BAZ", "IYIMSER", "KOTUMSER").contains(senaryo)) {
            throw new BusinessException("Geçersiz senaryo: " + senaryoParam);
        }
        LocalDate bugun = LocalDate.now();
        LocalDate bitis = bugun.plusDays(gunSayisi);
        BigDecimal baslangic = nz(kasaRepository.sumBakiyeBySirketId(sirketId)).add(nz(bankaRepository.sumBakiyeBySirketId(sirketId)));

        Map<Long, MusteriTahsilatSkoru> skorlar = skorlariHesapla(sirketId);
        List<KaynakKalem> kalemler = new ArrayList<>();

        List<Fatura> faturalar = faturaRepository.findBySirketIdOrderByTarihDesc(sirketId);
        Set<Long> taksitliFaturaIdleri = new HashSet<>();
        for (Taksit t : taksitRepository.findBySirketIdAndOdemeDurumuNot(sirketId, "ODENDI")) {
            if (t.getFaturaId() != null) taksitliFaturaIdleri.add(t.getFaturaId());
        }
        Set<Long> posFaturaIdleri = new HashSet<>();
        Set<Long> cekliFaturaIdleri = new HashSet<>();
        for (CekSenet cs : cekSenetRepository.findBySirketIdAndDurumInOrderByVadeTarihiAsc(sirketId, ACIK_CEK_DURUMLARI)) {
            if (cs.getFaturaId() != null) cekliFaturaIdleri.add(cs.getFaturaId());
        }
        for (Fatura f : faturalar) {
            if (f.getDurum() != Fatura.FaturaDurum.KESILDI) continue;
            BigDecimal kalan = nz(f.getKalanTutar());
            if (kalan.signum() <= 0) continue;
            boolean satis = f.getTur() == Fatura.FaturaTur.SATIS;
            if (satis && f.getId() != null && taksitliFaturaIdleri.contains(f.getId())) continue;
            if (satis && f.getId() != null && cekliFaturaIdleri.contains(f.getId())) continue;
            if (satis && f.getPosTerminaliId() != null && f.getValorTarihi() != null) {
                posFaturaIdleri.add(f.getId());
                continue;
            }
            LocalDate vade = f.getVadeTarihi() != null ? f.getVadeTarihi() : f.getTarih();
            if (vade == null) continue;
            LocalDate t = vade.isBefore(bugun) ? bugun : vade;
            if (t.isAfter(bitis)) continue;
            BigDecimal p = satis ? olasilik(skorlar.get(f.getCariHesap() != null ? f.getCariHesap().getId() : null)) : BigDecimal.ONE;
            kalemler.add(new KaynakKalem(t, satis ? "GIRIS" : "CIKIS", kalan, satis ? p : BigDecimal.ONE,
                    satis ? "SATIS_FATURA" : "ALIS_FATURA", f.getId(),
                    (satis ? "Satış faturası " : "Alış faturası ") + f.getFaturaNumarasi(), satis ? "TAHMINI" : "KESIN"));
        }

        // Taksitler
        for (Taksit t : taksitRepository.bekleyenTaksitler(sirketId, bitis)) {
            LocalDate vade = t.getVadeTarihi() != null ? t.getVadeTarihi() : bugun;
            LocalDate tarih = vade.isBefore(bugun) ? bugun : vade;
            if (tarih.isAfter(bitis)) continue;
            Long cariId = t.getCariHesap() != null ? t.getCariHesap().getId() : null;
            kalemler.add(new KaynakKalem(tarih, "GIRIS", nz(t.getTutar()), olasilik(skorlar.get(cariId)),
                    "TAKSIT", t.getId(), "Taksit " + t.getPlanNo() + " #" + t.getTaksitNo(), "TAHMINI"));
        }

        // Cek/senet portfoyu
        for (CekSenet c : cekSenetRepository.findBySirketIdAndDurumInOrderByVadeTarihiAsc(sirketId, ACIK_CEK_DURUMLARI)) {
            LocalDate vade = c.getVadeTarihi() != null ? c.getVadeTarihi() : bugun;
            LocalDate tarih = vade.isBefore(bugun) ? bugun : vade;
            if (tarih.isAfter(bitis)) continue;
            BigDecimal p = "PROTESTO".equals(c.getDurum()) ? new BigDecimal("0.10")
                    : "TEMINATTA".equals(c.getDurum()) ? new BigDecimal("0.50") : olasilik(skorlar.get(c.getCariHesapId()));
            kalemler.add(new KaynakKalem(tarih, "GIRIS", nz(c.getTutar()), p, "CEK_SENET", c.getId(),
                    (c.getTur() != null ? c.getTur() : "Çek") + " " + (c.getCekNo() != null ? c.getCekNo() : "#" + c.getId())
                            + " (" + c.getDurum() + ")", "TAHMINI"));
        }

        // POS valor alacaklari
        for (Fatura f : faturalar) {
            if (f.getDurum() != Fatura.FaturaDurum.KESILDI || f.getTur() != Fatura.FaturaTur.SATIS) continue;
            if (f.getPosTerminaliId() == null || f.getValorTarihi() == null) continue;
            LocalDate tarih = f.getValorTarihi().isBefore(bugun) ? bugun : f.getValorTarihi();
            if (tarih.isAfter(bitis)) continue;
            if (!bankaHareketiRepository.findByKaynakFaturaId(f.getId()).isEmpty()) continue;
            BigDecimal net = nz(f.getGenelToplam()).subtract(nz(f.getKomisyonTutar())).max(BigDecimal.ZERO);
            if (net.signum() <= 0) continue;
            kalemler.add(new KaynakKalem(tarih, "GIRIS", net, BigDecimal.ONE, "POS_VALOR", f.getId(),
                    "POS valör: " + f.getFaturaNumarasi(), "KESIN"));
        }

        // Butce (onayli gelir/gider)
        for (int yil = bugun.getYear(); yil <= bitis.getYear(); yil++) {
            for (Butce b : butceRepository.findBySirketIdAndYilAndDurumOrderByKategoriAscAyAsc(sirketId, yil, "ONAYLANDI")) {
                if (b.getAy() == null || b.getAy() < 1 || b.getAy() > 12) continue;
                YearMonth ym = YearMonth.of(yil, b.getAy());
                int gun = b.getNakitYayilimGunu() != null ? Math.max(1, Math.min(b.getNakitYayilimGunu(), ym.lengthOfMonth())) : 1;
                LocalDate tarih = ym.atDay(gun);
                if (tarih.isBefore(bugun)) tarih = bugun;
                if (tarih.isAfter(bitis)) continue;
                String yon = "GELIR".equalsIgnoreCase(b.getTur()) ? "GIRIS" : "CIKIS";
                kalemler.add(new KaynakKalem(tarih, yon, nz(b.getTutar()), BigDecimal.ONE, "BUTCE", b.getId(),
                        "Bütçe: " + (b.getKategori() != null ? b.getKategori() : b.getAd()), "PLAN"));
            }
        }

        // Manuel nakit plan kalemleri
        List<NakitPlanKalemi> planlar = nakitPlanRepository.findBySirketIdOrderByTarihAscIdAsc(sirketId);
        for (NakitPlanKalemi p : planlar) {
            if (!Boolean.TRUE.equals(p.getAktif()) || p.getTarih() == null) continue;
            List<LocalDate> tarihler = planTarihleri(p, bugun, bitis);
            for (LocalDate t : tarihler) {
                kalemler.add(new KaynakKalem(t, "GELIR".equalsIgnoreCase(p.getTur()) ? "GIRIS" : "CIKIS",
                        nz(p.getTutar()), BigDecimal.ONE, "NAKIT_PLAN", p.getId(), p.getAciklama(), "PLAN"));
            }
        }

        kalemler.sort(Comparator.comparing(KaynakKalem::tarih).thenComparing(KaynakKalem::kaynakTip));

        Map<LocalDate, BigDecimal> gunlukGiris = new HashMap<>();
        Map<LocalDate, BigDecimal> gunlukCikis = new HashMap<>();
        Map<String, BigDecimal> kategoriToplam = new LinkedHashMap<>();
        List<Map<String, Object>> kaynakListe = new ArrayList<>();
        for (KaynakKalem k : kalemler) {
            BigDecimal beklenen = beklenenTutar(k, senaryo);
            if (beklenen.signum() <= 0) continue;
            if ("GIRIS".equals(k.yon())) gunlukGiris.merge(k.tarih(), beklenen, BigDecimal::add);
            else gunlukCikis.merge(k.tarih(), beklenen, BigDecimal::add);
            kategoriToplam.merge(k.kaynakTip(), beklenen, BigDecimal::add);
            Map<String, Object> km = new LinkedHashMap<>();
            km.put("tarih", k.tarih()); km.put("yon", k.yon()); km.put("kaynakTip", k.kaynakTip());
            km.put("kaynakId", k.kaynakId()); km.put("aciklama", k.aciklama());
            km.put("tutar", para(k.tutar())); km.put("olasilik", k.olasilik());
            km.put("beklenenTutar", para(beklenen)); km.put("kesinlik", k.kesinlik());
            kaynakListe.add(km);
        }
        List<Map<String, Object>> gunluk = new ArrayList<>();
        BigDecimal kumulatif = baslangic;
        BigDecimal toplamGiris = BigDecimal.ZERO, toplamCikis = BigDecimal.ZERO;
        BigDecimal enDusuk = baslangic;
        LocalDate enDusukTarih = bugun;
        int acikGun = 0;
        for (int i = 0; i <= gunSayisi; i++) {
            LocalDate t = bugun.plusDays(i);
            BigDecimal g = gunlukGiris.getOrDefault(t, BigDecimal.ZERO);
            BigDecimal c = gunlukCikis.getOrDefault(t, BigDecimal.ZERO);
            BigDecimal net = g.subtract(c);
            kumulatif = kumulatif.add(net);
            toplamGiris = toplamGiris.add(g);
            toplamCikis = toplamCikis.add(c);
            if (kumulatif.compareTo(enDusuk) < 0) { enDusuk = kumulatif; enDusukTarih = t; }
            if (kumulatif.signum() < 0) acikGun++;
            Map<String, Object> gm = new LinkedHashMap<>();
            gm.put("tarih", t); gm.put("giris", para(g)); gm.put("cikis", para(c));
            gm.put("net", para(net)); gm.put("kumulatif", para(kumulatif));
            gm.put("olaySayisi", kalemler.stream().filter(k -> k.tarih().equals(t)).count());
            gunluk.add(gm);
        }
        Map<String, Object> sonuc = new LinkedHashMap<>();
        sonuc.put("senaryo", senaryo);
        sonuc.put("gunSayisi", gunSayisi);
        sonuc.put("baslangicTarihi", bugun);
        sonuc.put("bitisTarihi", bitis);
        sonuc.put("baslangicBakiyesi", para(baslangic));
        sonuc.put("toplamBeklenenGiris", para(toplamGiris));
        sonuc.put("toplamBeklenenCikis", para(toplamCikis));
        sonuc.put("tahminiBitisBakiyesi", para(kumulatif));
        sonuc.put("enDusukBakiye", para(enDusuk));
        sonuc.put("enDusukTarih", enDusukTarih);
        sonuc.put("acikGunSayisi", acikGun);
        sonuc.put("gunluk", gunluk);
        sonuc.put("kaynaklar", kaynakListe);
        sonuc.put("kategoriToplamlari", kategoriToplam);
        return sonuc;
    }

    // ==================================================================
    // Musteri tahsilat skoru, risk ve performans
    // ==================================================================

    public record MusteriSkorSatiri(Long cariId, String cariAd, int skor, String riskSinifi, BigDecimal olasilik,
                                    BigDecimal acikAlacak, BigDecimal vadesiGecmisAlacak, BigDecimal ortalamaGecikmeGun,
                                    int faturaSayisi, int odemeliFaturaSayisi, BigDecimal krediLimiti, BigDecimal bakiye,
                                    int gecikmisFaturaSayisi) {}

    private Map<Long, MusteriTahsilatSkoru> skorlariHesapla(Long sirketId) {
        LocalDate bugun = LocalDate.now();
        List<com.raspel.erp.entity.finans.CariHesap> cariler = cariHesapRepository.findBySirketIdOrderByAdAsc(sirketId);
        List<Fatura> faturalar = faturaRepository.findBySirketIdOrderByTarihDesc(sirketId);
        Map<Long, List<Fatura>> cariFaturalar = new HashMap<>();
        for (Fatura f : faturalar) {
            if (f.getDurum() != Fatura.FaturaDurum.KESILDI || f.getTur() != Fatura.FaturaTur.SATIS) continue;
            Long cid = f.getCariHesap() != null ? f.getCariHesap().getId() : null;
            if (cid == null) continue;
            cariFaturalar.computeIfAbsent(cid, k -> new ArrayList<>()).add(f);
        }
        Map<Long, MusteriTahsilatSkoru> sonuc = new HashMap<>();
        for (com.raspel.erp.entity.finans.CariHesap c : cariler) {
            List<Fatura> liste = cariFaturalar.getOrDefault(c.getId(), List.of());
            MusteriSkorSatiri s = skorHesapla(c, liste, bugun);
            // Okuma uçları saf hesaplama yapar; snapshot yazımı eşzamanlı isteklerde
            // unique constraint yarışına ve 409'a yol açmamalı.
            MusteriTahsilatSkoru skor = MusteriTahsilatSkoru.builder()
                    .sirketId(sirketId).cariId(c.getId())
                    .skor(s.skor()).riskSinifi(s.riskSinifi()).tahsilatOlasiligi(s.olasilik())
                    .ortalamaGecikmeGun(s.ortalamaGecikmeGun()).acikAlacak(s.acikAlacak())
                    .vadesiGecmisAlacak(s.vadesiGecmisAlacak()).faturaSayisi(s.faturaSayisi())
                    .odemeliFaturaSayisi(s.odemeliFaturaSayisi()).hesaplamaTarihi(LocalDateTime.now())
                    .build();
            sonuc.put(c.getId(), skor);
        }
        return sonuc;
    }

    private MusteriTahsilatSkoru skorEntity(Long sirketId, com.raspel.erp.entity.finans.CariHesap cari, List<Fatura> faturalar) {
        MusteriSkorSatiri s = skorHesapla(cari, faturalar, LocalDate.now());
        return MusteriTahsilatSkoru.builder()
                .sirketId(sirketId).cariId(cari.getId())
                .skor(s.skor()).riskSinifi(s.riskSinifi()).tahsilatOlasiligi(s.olasilik())
                .ortalamaGecikmeGun(s.ortalamaGecikmeGun()).acikAlacak(s.acikAlacak())
                .vadesiGecmisAlacak(s.vadesiGecmisAlacak()).faturaSayisi(s.faturaSayisi())
                .odemeliFaturaSayisi(s.odemeliFaturaSayisi()).hesaplamaTarihi(LocalDateTime.now())
                .build();
    }

    private MusteriSkorSatiri skorHesapla(com.raspel.erp.entity.finans.CariHesap c, List<Fatura> faturalar, LocalDate bugun) {
        BigDecimal acik = BigDecimal.ZERO, gecmis = BigDecimal.ZERO;
        long gecikmeToplam = 0;
        int gecikmisAdet = 0, odemeli = 0;
        for (Fatura f : faturalar) {
            if ("ODENDI".equalsIgnoreCase(f.getOdemeDurumu())) odemeli++;
            BigDecimal kalan = nz(f.getKalanTutar()).max(BigDecimal.ZERO);
            if (kalan.signum() <= 0) continue;
            acik = acik.add(kalan);
            LocalDate vade = f.getVadeTarihi() != null ? f.getVadeTarihi() : f.getTarih();
            if (vade != null && vade.isBefore(bugun)) {
                gecmis = gecmis.add(kalan);
                gecikmeToplam += ChronoUnit.DAYS.between(vade, bugun);
                gecikmisAdet++;
            }
        }
        int skor = 100;
        BigDecimal olasilik = BigDecimal.ONE;
        BigDecimal ortGecikme = gecikmisAdet > 0
                ? BigDecimal.valueOf(gecikmeToplam).divide(BigDecimal.valueOf(gecikmisAdet), 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;
        if (acik.signum() > 0) {
            BigDecimal oran = gecmis.divide(acik, 4, RoundingMode.HALF_UP);
            skor -= oran.multiply(new BigDecimal("35")).intValue();
            skor -= Math.min(25, ortGecikme.intValue() / 2);
            if (ortGecikme.compareTo(new BigDecimal("90")) > 0) skor -= 15;
            else if (ortGecikme.compareTo(new BigDecimal("60")) > 0) skor -= 8;
        }
        BigDecimal borc = nz(c.getBakiye()).signum() < 0 ? nz(c.getBakiye()).negate() : BigDecimal.ZERO;
        if (c.getKrediLimiti() != null && c.getKrediLimiti().signum() > 0) {
            BigDecimal kullanim = borc.divide(c.getKrediLimiti(), 4, RoundingMode.HALF_UP);
            if (kullanim.compareTo(new BigDecimal("0.8")) > 0) skor -= 10;
            else if (kullanim.compareTo(new BigDecimal("0.6")) > 0) skor -= 4;
        }
        if (!faturalar.isEmpty()) skor += (int) Math.round(odemeli * 5.0 / faturalar.size());
        skor = Math.max(0, Math.min(100, skor));
        olasilik = BigDecimal.valueOf(skor).divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP);
        String risk = skor >= 80 ? "DUSUK" : skor >= 60 ? "ORTA" : skor >= 40 ? "YUKSEK" : "KRITIK";
        return new MusteriSkorSatiri(c.getId(), c.getAd(), skor, risk, olasilik, para(acik), para(gecmis),
                ortGecikme, faturalar.size(), odemeli, c.getKrediLimiti(), c.getBakiye(), gecikmisAdet);
    }

    @Transactional
    public List<Map<String, Object>> tahsilatSkorlari(Long sirketId) {
        Map<Long, MusteriTahsilatSkoru> map = skorlariHesapla(sirketId);
        List<Map<String, Object>> sonuc = new ArrayList<>();
        for (MusteriTahsilatSkoru s : map.values()) {
            sonuc.add(skorMap(s, cariHesapRepository.findById(s.getCariId()).orElse(null)));
        }
        sonuc.sort(Comparator.comparingInt(m -> (Integer) m.get("skor")));
        return sonuc;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> musteriPerformansi(Long sirketId, Long cariId) {
        com.raspel.erp.entity.finans.CariHesap cari = cariHesapRepository.findById(cariId)
                .orElseThrow(() -> new ResourceNotFoundException("CariHesap", cariId));
        if (!Objects.equals(sirketId, cari.getSirketId())) throw new BusinessException("Bu müşteriye erişim yetkiniz yok");
        List<Fatura> cariFaturalar = faturaRepository
                .findBySirketIdAndCariHesapIdOrderByTarihDesc(sirketId, cariId, org.springframework.data.domain.PageRequest.of(0, 500))
                .getContent().stream()
                .filter(f -> f.getDurum() == Fatura.FaturaDurum.KESILDI && f.getTur() == Fatura.FaturaTur.SATIS)
                .toList();
        MusteriTahsilatSkoru s = skorEntity(sirketId, cari, cariFaturalar);
        Map<String, Object> m = skorMap(s, cari);
        BigDecimal son90 = BigDecimal.ZERO;
        LocalDate bugun = LocalDate.now();
        for (Fatura f : cariFaturalar) {
            if (f.getTarih() != null && !f.getTarih().isBefore(bugun.minusDays(90))) son90 = son90.add(nz(f.getGenelToplam()));
        }
        BigDecimal gunlukSatis = son90.divide(BigDecimal.valueOf(90), 4, RoundingMode.HALF_UP);
        BigDecimal dso = gunlukSatis.signum() > 0 ? s.getAcikAlacak().divide(gunlukSatis, 1, RoundingMode.HALF_UP) : null;
        m.put("dsoGun", dso);
        m.put("son90Satis", para(son90));
        return m;
    }

    private Map<String, Object> skorMap(MusteriTahsilatSkoru s, com.raspel.erp.entity.finans.CariHesap cari) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", s.getId()); m.put("cariId", s.getCariId());
        m.put("cariAd", cari != null ? cari.getAd() : null);
        m.put("skor", s.getSkor()); m.put("riskSinifi", s.getRiskSinifi());
        m.put("tahsilatOlasiligi", s.getTahsilatOlasiligi());
        m.put("acikAlacak", para(s.getAcikAlacak())); m.put("vadesiGecmisAlacak", para(s.getVadesiGecmisAlacak()));
        m.put("ortalamaGecikmeGun", s.getOrtalamaGecikmeGun());
        m.put("faturaSayisi", s.getFaturaSayisi()); m.put("odemeliFaturaSayisi", s.getOdemeliFaturaSayisi());
        m.put("krediLimiti", cari != null ? cari.getKrediLimiti() : null);
        m.put("bakiye", cari != null ? cari.getBakiye() : null);
        m.put("hesaplamaTarihi", s.getHesaplamaTarihi());
        return m;
    }

    @Transactional
    public Map<String, Object> riskOzeti(Long sirketId) {
        LocalDate bugun = LocalDate.now();
        Map<String, BigDecimal> kovalar = new LinkedHashMap<>();
        Map<String, Integer> adet = new LinkedHashMap<>();
        for (String k : List.of("VADESI_GECMEMIS", "1-30_GUN", "31-60_GUN", "61-90_GUN", "90+_GUN")) { kovalar.put(k, BigDecimal.ZERO); adet.put(k, 0); }
        List<Fatura> faturalar = faturaRepository.findBySirketIdOrderByTarihDesc(sirketId);
        for (Fatura f : faturalar) {
            if (f.getDurum() != Fatura.FaturaDurum.KESILDI || f.getTur() != Fatura.FaturaTur.SATIS) continue;
            BigDecimal kalan = nz(f.getKalanTutar());
            if (kalan.signum() <= 0) continue;
            LocalDate vade = f.getVadeTarihi() != null ? f.getVadeTarihi() : f.getTarih();
            long gun = vade == null || !vade.isBefore(bugun) ? 0 : ChronoUnit.DAYS.between(vade, bugun);
            String k = gun <= 0 ? "VADESI_GECMEMIS" : gun <= 30 ? "1-30_GUN" : gun <= 60 ? "31-60_GUN" : gun <= 90 ? "61-90_GUN" : "90+_GUN";
            kovalar.merge(k, kalan, BigDecimal::add); adet.merge(k, 1, Integer::sum);
        }
        Map<Long, MusteriTahsilatSkoru> skorlar = skorlariHesapla(sirketId);
        Map<String, Integer> riskDagilim = new LinkedHashMap<>();
        for (String r : List.of("DUSUK", "ORTA", "YUKSEK", "KRITIK")) riskDagilim.put(r, 0);
        for (MusteriTahsilatSkoru s : skorlar.values()) riskDagilim.merge(s.getRiskSinifi(), 1, Integer::sum);
        Map<String, Object> sonuc = new LinkedHashMap<>();
        sonuc.put("yaslandirma", kovalar);
        sonuc.put("yaslandirmaAdet", adet);
        sonuc.put("riskDagilimi", riskDagilim);
        sonuc.put("toplamAcikAlacak", para(kovalar.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add)));
        sonuc.put("toplamVadesiGecmis", para(kovalar.entrySet().stream().filter(e -> !"VADESI_GECMEMIS".equals(e.getKey()))
                .map(Map.Entry::getValue).reduce(BigDecimal.ZERO, BigDecimal::add)));
        return sonuc;
    }

    // ==================================================================
    // Banka transferleri
    // ==================================================================

    @Transactional(readOnly = true)
    public List<Map<String, Object>> transferListesi(Long sirketId, String durum) {
        List<BankaTransferi> liste = durum != null && !durum.isBlank()
                ? bankaTransferiRepository.findBySirketIdAndDurumOrderByOlusturmaTarihiDesc(sirketId, durum.trim().toUpperCase())
                : bankaTransferiRepository.findBySirketIdOrderByOlusturmaTarihiDesc(sirketId);
        Map<Long, String> bankaAdlari = bankaRepository.findBySirketIdOrderByAd(sirketId).stream()
                .collect(Collectors.toMap(Banka::getId, Banka::getAd, (a, b) -> a));
        return liste.stream().map(t -> transferMap(t, bankaAdlari)).toList();
    }

    @Transactional
    public Map<String, Object> transferOlustur(Long sirketId, Long kaynakBankaId, Long hedefBankaId,
                                               BigDecimal tutar, LocalDate tarih, LocalDate valor, String aciklama, Long kullaniciId) {
        if (kaynakBankaId == null || hedefBankaId == null) throw new BusinessException("Kaynak ve hedef banka zorunludur");
        if (Objects.equals(kaynakBankaId, hedefBankaId)) throw new BusinessException("Kaynak ve hedef banka aynı olamaz");
        if (tutar == null || tutar.signum() <= 0) throw new BusinessException("Transfer tutarı pozitif olmalıdır");
        Banka kaynak = bankaRepository.findById(kaynakBankaId).orElseThrow(() -> new ResourceNotFoundException("Banka", kaynakBankaId));
        Banka hedef = bankaRepository.findById(hedefBankaId).orElseThrow(() -> new ResourceNotFoundException("Banka", hedefBankaId));
        if (!Objects.equals(sirketId, kaynak.getSirketId()) || !Objects.equals(sirketId, hedef.getSirketId())) {
            throw new BusinessException("Banka hesapları bu şirkete ait değil");
        }
        dovizKurYardimcisi.tryHesapZorunlu(kaynak, "banka transferi");
        dovizKurYardimcisi.tryHesapZorunlu(hedef, "banka transferi");
        if (nz(kaynak.getBakiye()).compareTo(tutar) < 0) {
            throw new BusinessException("Kaynak banka bakiyesi yetersiz. Bakiye: " + kaynak.getBakiye());
        }
        BankaTransferi t = bankaTransferiRepository.save(BankaTransferi.builder()
                .sirketId(sirketId).kaynakBankaId(kaynakBankaId).hedefBankaId(hedefBankaId)
                .tutar(para(tutar)).paraBirimi("TRY")
                .transferTarihi(tarih != null ? tarih : LocalDate.now())
                .valorTarihi(valor != null ? valor : (tarih != null ? tarih : LocalDate.now()))
                .aciklama(aciklama).durum("ONAY_BEKLIYOR").talepEdenId(kullaniciId).build());
        return transferMap(t, Map.of(kaynak.getId(), kaynak.getAd(), hedef.getId(), hedef.getAd()));
    }

    @Transactional
    public Map<String, Object> transferKarar(Long sirketId, Long id, boolean onay, String gerekce, Long kullaniciId) {
        BankaTransferi t = bankaTransferiRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Banka transferi", id));
        if (!Objects.equals(sirketId, t.getSirketId())) throw new BusinessException("Bu transfere erişim yetkiniz yok");
        if (!"ONAY_BEKLIYOR".equals(t.getDurum())) throw new BusinessException("Transfer zaten karara bağlanmış");
        if (kullaniciId != null && kullaniciId.equals(t.getTalepEdenId())) throw new BusinessException("Kendi transfer talebinizi onaylayamazsınız");
        Banka kaynak = bankaRepository.findByIdForUpdate(t.getKaynakBankaId()).orElseThrow(() -> new ResourceNotFoundException("Banka", t.getKaynakBankaId()));
        Banka hedef = bankaRepository.findByIdForUpdate(t.getHedefBankaId()).orElseThrow(() -> new ResourceNotFoundException("Banka", t.getHedefBankaId()));
        dovizKurYardimcisi.tryHesapZorunlu(kaynak, "banka transferi");
        dovizKurYardimcisi.tryHesapZorunlu(hedef, "banka transferi");
        if (onay) {
            if (nz(kaynak.getBakiye()).compareTo(t.getTutar()) < 0) throw new BusinessException("Kaynak banka bakiyesi yetersiz");
            kaynak.setBakiye(nz(kaynak.getBakiye()).subtract(t.getTutar()));
            hedef.setBakiye(nz(hedef.getBakiye()).add(t.getTutar()));
            bankaRepository.save(kaynak); bankaRepository.save(hedef);
            BankaHareketi cikis = bankaHareketiRepository.save(BankaHareketi.builder()
                    .bankaId(kaynak.getId()).sirketId(sirketId).tarih(t.getTransferTarihi()).valorTarihi(t.getValorTarihi())
                    .aciklama("Banka transferi çıkışı" + (t.getAciklama() != null ? ": " + t.getAciklama() : ""))
                    .borc(t.getTutar()).alacak(BigDecimal.ZERO).eslestirildi(true)
                    .kaynak("DEFTER").kaynakTip("BANKA_TRANSFERI").kaynakId(t.getId()).transferId(t.getId()).build());
            BankaHareketi giris = bankaHareketiRepository.save(BankaHareketi.builder()
                    .bankaId(hedef.getId()).sirketId(sirketId).tarih(t.getTransferTarihi()).valorTarihi(t.getValorTarihi())
                    .aciklama("Banka transferi girişi" + (t.getAciklama() != null ? ": " + t.getAciklama() : ""))
                    .borc(BigDecimal.ZERO).alacak(t.getTutar()).eslestirildi(true)
                    .kaynak("DEFTER").kaynakTip("BANKA_TRANSFERI").kaynakId(t.getId()).transferId(t.getId()).build());
            t.setKaynakHareketId(cikis.getId()); t.setHedefHareketId(giris.getId());
            t.setDurum("ONAYLANDI");
        } else {
            t.setDurum("REDDEDILDI"); t.setRedGerekcesi(gerekce);
        }
        t.setOnaylayanId(kullaniciId); t.setOnayTarihi(LocalDateTime.now());
        bankaTransferiRepository.save(t);
        Virman senkronize = virmanRepository
                .findBySirketIdAndReferansTipAndReferansId(sirketId, "BANKA_TRANSFERI", t.getId())
                .orElse(null);
        if (senkronize != null) {
            if (onay) {
                senkronize.setDurum("TAMAMLANDI");
                senkronize.setKaynakHareketId(t.getKaynakHareketId());
                senkronize.setHedefHareketId(t.getHedefHareketId());
            } else {
                senkronize.setDurum("REDDEDILDI");
            }
            virmanRepository.save(senkronize);
        }
        onayKaydet(sirketId, "BANKA_TRANSFERI", t.getId(), onay ? "ONAY" : "RED", gerekce, kullaniciId);
        return transferMap(t, Map.of(kaynak.getId(), kaynak.getAd(), hedef.getId(), hedef.getAd()));
    }

    @Transactional
    public Map<String, Object> transferIptal(Long sirketId, Long id) {
        BankaTransferi t = bankaTransferiRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Banka transferi", id));
        if (!Objects.equals(sirketId, t.getSirketId())) throw new BusinessException("Bu transfere erişim yetkiniz yok");
        if (!List.of("ONAY_BEKLIYOR", "REDDEDILDI").contains(t.getDurum())) throw new BusinessException("Yalnızca onay bekleyen/reddedilen transfer iptal edilebilir");
        t.setDurum("IPTAL"); bankaTransferiRepository.save(t);
        virmanRepository.findBySirketIdAndReferansTipAndReferansId(sirketId, "BANKA_TRANSFERI", t.getId())
                .ifPresent(v -> {
                    v.setDurum("IPTAL");
                    virmanRepository.save(v);
                });
        return transferMap(t, Map.of());
    }

    private Map<String, Object> transferMap(BankaTransferi t, Map<Long, String> adlar) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", t.getId()); m.put("kaynakBankaId", t.getKaynakBankaId()); m.put("hedefBankaId", t.getHedefBankaId());
        m.put("kaynakBankaAd", adlar.get(t.getKaynakBankaId())); m.put("hedefBankaAd", adlar.get(t.getHedefBankaId()));
        m.put("tutar", para(t.getTutar())); m.put("transferTarihi", t.getTransferTarihi());
        m.put("valorTarihi", t.getValorTarihi()); m.put("aciklama", t.getAciklama()); m.put("durum", t.getDurum());
        m.put("talepEdenId", t.getTalepEdenId()); m.put("onaylayanId", t.getOnaylayanId());
        m.put("onayTarihi", t.getOnayTarihi()); m.put("redGerekcesi", t.getRedGerekcesi());
        m.put("kaynakHareketId", t.getKaynakHareketId()); m.put("hedefHareketId", t.getHedefHareketId());
        m.put("olusturmaTarihi", t.getOlusturmaTarihi());
        return m;
    }

    // ==================================================================
    // POS komisyon
    // ==================================================================

    @Transactional(readOnly = true)
    public List<Map<String, Object>> posKurallari(Long sirketId) {
        return posKuralRepository.findBySirketIdOrderByOncelikAscIdAsc(sirketId).stream().map(this::posKuralMap).toList();
    }

    @Transactional
    public Map<String, Object> posKuralKaydet(Long sirketId, Map<String, Object> body) {
        if (body == null) throw new BusinessException("Kural bilgisi zorunludur");
        Long id = longVal(body, "id");
        PosKomisyonKurali k = id != null ? posKuralRepository.findByIdAndSirketId(id, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("POS komisyon kuralı", id))
                : PosKomisyonKurali.builder().sirketId(sirketId).build();
        if (body.get("posId") != null) k.setPosId(longVal(body, "posId"));
        if (body.get("bankaId") != null) k.setBankaId(longVal(body, "bankaId"));
        if (body.get("kartMarka") != null) k.setKartMarka(String.valueOf(body.get("kartMarka")).trim().toUpperCase());
        if (body.get("taksitSayisi") != null) k.setTaksitSayisi(intVal(body, "taksitSayisi"));
        if (body.get("komisyonOrani") != null) k.setKomisyonOrani(decVal(body, "komisyonOrani"));
        if (body.get("sabitUcret") != null) k.setSabitUcret(decVal(body, "sabitUcret"));
        if (body.get("valorGunu") != null) k.setValorGunu(Math.max(0, intVal(body, "valorGunu")));
        if (body.get("oncelik") != null) k.setOncelik(Math.max(1, intVal(body, "oncelik")));
        if (body.get("aktif") != null) k.setAktif(Boolean.parseBoolean(String.valueOf(body.get("aktif"))));
        if (body.get("aciklama") != null) k.setAciklama(String.valueOf(body.get("aciklama")));
        return posKuralMap(posKuralRepository.save(k));
    }

    @Transactional
    public void posKuralSil(Long sirketId, Long id) {
        PosKomisyonKurali k = posKuralRepository.findByIdAndSirketId(id, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("POS komisyon kuralı", id));
        posKuralRepository.delete(k);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> komisyonHesapla(Long sirketId, Map<String, Object> body) {
        BigDecimal tutar = decVal(body, "tutar");
        if (tutar == null || tutar.signum() <= 0) throw new BusinessException("Tutar pozitif olmalıdır");
        Long posId = longVal(body, "posId");
        Long bankaId = longVal(body, "bankaId");
        String marka = body.get("kartMarka") != null ? String.valueOf(body.get("kartMarka")).trim().toUpperCase(Locale.ROOT) : null;
        Integer taksit = intVal(body, "taksitSayisi");
        PosKomisyonKurali secilen = posKularSec(sirketId, posId, bankaId, marka, taksit);
        if (secilen == null && posId != null) {
            // Terminalin varsayilan orani
            return Map.of("bulundu", false, "komisyon", BigDecimal.ZERO, "netTutar", para(tutar), "kuralYok", true);
        }
        BigDecimal oran = secilen != null ? nz(secilen.getKomisyonOrani()) : BigDecimal.ZERO;
        BigDecimal sabit = secilen != null ? nz(secilen.getSabitUcret()) : BigDecimal.ZERO;
        BigDecimal komisyon = tutar.multiply(oran).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP).add(sabit);
        int valorGun = secilen != null && secilen.getValorGunu() != null ? secilen.getValorGunu() : 1;
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("bulundu", secilen != null); m.put("kuralId", secilen != null ? secilen.getId() : null);
        m.put("komisyonOrani", oran); m.put("sabitUcret", para(sabit)); m.put("komisyon", para(komisyon));
        m.put("netTutar", para(tutar.subtract(komisyon).max(BigDecimal.ZERO))); m.put("valorGunu", valorGun);
        m.put("valorTarihi", LocalDate.now().plusDays(valorGun));
        return m;
    }

    private PosKomisyonKurali posKularSec(Long sirketId, Long posId, Long bankaId, String marka, Integer taksit) {
        List<PosKomisyonKurali> kurallar = posKuralRepository.findBySirketIdAndAktifTrueOrderByOncelikAscIdAsc(sirketId);
        PosKomisyonKurali enIyi = null;
        int enIyiPuan = -1;
        for (PosKomisyonKurali k : kurallar) {
            if (k.getPosId() != null && !Objects.equals(k.getPosId(), posId)) continue;
            if (k.getPosId() == null && k.getBankaId() != null && !Objects.equals(k.getBankaId(), bankaId)) continue;
            if (k.getKartMarka() != null && !k.getKartMarka().isBlank() && (marka == null || !k.getKartMarka().equalsIgnoreCase(marka))) continue;
            if (k.getTaksitSayisi() != null && !Objects.equals(k.getTaksitSayisi(), taksit == null ? 1 : taksit)) continue;
            int puan = (k.getPosId() != null ? 8 : 0) + (k.getBankaId() != null ? 4 : 0)
                    + (k.getKartMarka() != null && !k.getKartMarka().isBlank() ? 2 : 0)
                    + (k.getTaksitSayisi() != null ? 2 : 0);
            if (puan > enIyiPuan) { enIyiPuan = puan; enIyi = k; }
        }
        return enIyi;
    }

    private Map<String, Object> posKuralMap(PosKomisyonKurali k) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", k.getId()); m.put("posId", k.getPosId()); m.put("bankaId", k.getBankaId());
        m.put("kartMarka", k.getKartMarka()); m.put("taksitSayisi", k.getTaksitSayisi());
        m.put("komisyonOrani", k.getKomisyonOrani()); m.put("sabitUcret", para(k.getSabitUcret()));
        m.put("valorGunu", k.getValorGunu()); m.put("oncelik", k.getOncelik()); m.put("aktif", k.getAktif());
        m.put("aciklama", k.getAciklama());
        return m;
    }

    // ==================================================================
    // Nakit plan kalemleri
    // ==================================================================

    @Transactional(readOnly = true)
    public List<Map<String, Object>> planKalemleri(Long sirketId) {
        return nakitPlanRepository.findBySirketIdOrderByTarihAscIdAsc(sirketId).stream().map(this::planMap).toList();
    }

    @Transactional
    public Map<String, Object> planKalemiKaydet(Long sirketId, Map<String, Object> body, Long kullaniciId) {
        if (body == null) throw new BusinessException("Plan kalemi bilgisi zorunludur");
        Long id = longVal(body, "id");
        NakitPlanKalemi k = id != null ? nakitPlanRepository.findByIdAndSirketId(id, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Nakit plan kalemi", id))
                : NakitPlanKalemi.builder().sirketId(sirketId).olusturanKullaniciId(kullaniciId).build();
        String tur = body.get("tur") != null ? String.valueOf(body.get("tur")).trim().toUpperCase() : k.getTur();
        if (!List.of("GELIR", "GIDER").contains(tur)) throw new BusinessException("Tür GELIR veya GIDER olmalıdır");
        BigDecimal tutar = decVal(body, "tutar");
        if (tutar == null || tutar.signum() <= 0) throw new BusinessException("Tutar pozitif olmalıdır");
        LocalDate tarih = dateVal(body, "tarih");
        String aciklama = body.get("aciklama") != null ? String.valueOf(body.get("aciklama")).trim() : k.getAciklama();
        if (aciklama == null || aciklama.isBlank()) throw new BusinessException("Açıklama zorunludur");
        k.setTur(tur); k.setTutar(para(tutar)); k.setTarih(tarih != null ? tarih : LocalDate.now());
        k.setAciklama(aciklama);
        if (body.get("kategori") != null) k.setKategori(String.valueOf(body.get("kategori")));
        if (body.get("tekrar") != null) k.setTekrar(String.valueOf(body.get("tekrar")).toUpperCase(Locale.ROOT));
        if (body.get("aktif") != null) k.setAktif(Boolean.parseBoolean(String.valueOf(body.get("aktif"))));
        return planMap(nakitPlanRepository.save(k));
    }

    @Transactional
    public void planKalemiSil(Long sirketId, Long id) {
        NakitPlanKalemi k = nakitPlanRepository.findByIdAndSirketId(id, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Nakit plan kalemi", id));
        nakitPlanRepository.delete(k);
    }

    private Map<String, Object> planMap(NakitPlanKalemi k) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", k.getId()); m.put("tur", k.getTur()); m.put("kategori", k.getKategori());
        m.put("aciklama", k.getAciklama()); m.put("tutar", para(k.getTutar())); m.put("tarih", k.getTarih());
        m.put("tekrar", k.getTekrar()); m.put("aktif", k.getAktif());
        return m;
    }

    private List<LocalDate> planTarihleri(NakitPlanKalemi p, LocalDate bugun, LocalDate bitis) {
        List<LocalDate> sonuc = new ArrayList<>();
        LocalDate t = p.getTarih() != null ? p.getTarih() : bugun;
        String tekrar = p.getTekrar() == null ? "TEK" : p.getTekrar().toUpperCase(Locale.ROOT);
        if ("TEK".equals(tekrar)) {
            LocalDate d = t.isBefore(bugun) ? bugun : t;
            if (!d.isAfter(bitis)) sonuc.add(d);
            return sonuc;
        }
        if ("AYLIK".equals(tekrar)) {
            YearMonth ay = YearMonth.from(t);
            YearMonth sonAy = YearMonth.from(bitis);
            while (!ay.isAfter(sonAy)) {
                int gun = Math.min(t.getDayOfMonth(), ay.lengthOfMonth());
                LocalDate d = ay.atDay(gun);
                if (!d.isBefore(bugun) && !d.isAfter(bitis)) sonuc.add(d);
                ay = ay.plusMonths(1);
            }
        } else if ("HAFTALIK".equals(tekrar)) {
            LocalDate d = t;
            while (d.isBefore(bugun)) d = d.plusWeeks(1);
            while (!d.isAfter(bitis)) { sonuc.add(d); d = d.plusWeeks(1); }
        }
        return sonuc;
    }

    // ==================================================================
    // Butce - nakit gerceklesen karsilastirma
    // ==================================================================

    @Transactional(readOnly = true)
    public Map<String, Object> butceKarsilastirma(Long sirketId, Integer yil, Integer ay) {
        int y = yil != null ? yil : LocalDate.now().getYear();
        int m = ay != null ? ay : LocalDate.now().getMonthValue();
        LocalDate bas = LocalDate.of(y, m, 1);
        LocalDate bit = bas.withDayOfMonth(bas.lengthOfMonth());
        BigDecimal nakitGelir = BigDecimal.ZERO, nakitGider = BigDecimal.ZERO;
        for (KasaHareket h : kasaHareketRepository.findBySirketIdAndTarihBetween(sirketId, bas, bit)) {
            if ("GIRIS".equalsIgnoreCase(h.getTur()) || "TAHSILAT".equalsIgnoreCase(h.getTur())) nakitGelir = nakitGelir.add(nz(h.getTutar()));
            else nakitGider = nakitGider.add(nz(h.getTutar()));
        }
        for (BankaHareketi h : bankaHareketiRepository.defterHareketleri(sirketId, bas, bit)) {
            if (h.getTransferId() != null) continue;
            nakitGelir = nakitGelir.add(nz(h.getAlacak()));
            nakitGider = nakitGider.add(nz(h.getBorc()));
        }
        List<Butce> butceler = butceRepository.findBySirketIdAndYilAndDurumOrderByKategoriAscAyAsc(sirketId, y, "ONAYLANDI").stream()
                .filter(b -> b.getAy() != null && b.getAy() == m).toList();
        BigDecimal butceGelir = BigDecimal.ZERO, butceGider = BigDecimal.ZERO;
        List<Map<String, Object>> satirlar = new ArrayList<>();
        for (Butce b : butceler) {
            if ("GELIR".equalsIgnoreCase(b.getTur())) butceGelir = butceGelir.add(nz(b.getTutar()));
            else butceGider = butceGider.add(nz(b.getTutar()));
            Map<String, Object> sm = new LinkedHashMap<>();
            sm.put("id", b.getId()); sm.put("tur", b.getTur()); sm.put("kategori", b.getKategori());
            sm.put("ad", b.getAd()); sm.put("butce", para(b.getTutar()));
            sm.put("nakitYayilimGunu", b.getNakitYayilimGunu());
            satirlar.add(sm);
        }
        Map<String, Object> sonuc = new LinkedHashMap<>();
        sonuc.put("yil", y); sonuc.put("ay", m);
        sonuc.put("butceGelir", para(butceGelir)); sonuc.put("butceGider", para(butceGider));
        sonuc.put("gerceklesenNakitGelir", para(nakitGelir)); sonuc.put("gerceklesenNakitGider", para(nakitGider));
        sonuc.put("gelirSapma", para(nakitGelir.subtract(butceGelir)));
        sonuc.put("giderSapma", para(nakitGider.subtract(butceGider)));
        sonuc.put("gelirGerçekleşmeYuzde", yuzde(nakitGelir, butceGelir));
        sonuc.put("giderGerçekleşmeYuzde", yuzde(nakitGider, butceGider));
        sonuc.put("kalemler", satirlar);
        return sonuc;
    }

    // ==================================================================
    // Kredi limiti ve onay akisi
    // ==================================================================

    @Transactional
    public Map<String, Object> krediDurumu(Long sirketId, Long cariId) {
        com.raspel.erp.entity.finans.CariHesap c = cariHesapRepository.findById(cariId)
                .orElseThrow(() -> new ResourceNotFoundException("CariHesap", cariId));
        if (!Objects.equals(sirketId, c.getSirketId())) throw new BusinessException("Bu müşteriye erişim yetkiniz yok");
        BigDecimal borc = nz(c.getBakiye()).signum() < 0 ? nz(c.getBakiye()).negate() : BigDecimal.ZERO;
        BigDecimal limit = c.getKrediLimiti();
        BigDecimal kalan = limit != null && limit.signum() > 0 ? limit.subtract(borc) : null;
        MusteriSkorSatiri s = skorHesapla(c, faturaRepository.findBySirketIdAndCariHesapIdOrderByTarihDesc(sirketId, cariId, org.springframework.data.domain.PageRequest.of(0, 500)).getContent(), LocalDate.now());
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("cariId", c.getId()); m.put("cariAd", c.getAd()); m.put("krediLimiti", limit);
        m.put("mevcutBorc", para(borc)); m.put("kullanilabilirLimit", kalan != null ? para(kalan) : null);
        m.put("limitAsildi", limit != null && limit.signum() > 0 && borc.compareTo(limit) > 0);
        m.put("riskSkoru", s.skor()); m.put("riskSinifi", s.riskSinifi()); m.put("tahsilatOlasiligi", s.olasilik());
        return m;
    }

    @Transactional
    public Map<String, Object> krediIstekOlustur(Long sirketId, Map<String, Object> body, Long kullaniciId) {
        Long cariId = longVal(body, "cariId");
        BigDecimal tutar = decVal(body, "tutar");
        if (cariId == null || tutar == null || tutar.signum() <= 0) throw new BusinessException("Müşteri ve pozitif tutar zorunludur");
        com.raspel.erp.entity.finans.CariHesap c = cariHesapRepository.findById(cariId)
                .orElseThrow(() -> new ResourceNotFoundException("CariHesap", cariId));
        if (!Objects.equals(sirketId, c.getSirketId())) throw new BusinessException("Bu müşteriye erişim yetkiniz yok");
        BigDecimal borc = nz(c.getBakiye()).signum() < 0 ? nz(c.getBakiye()).negate() : BigDecimal.ZERO;
        BigDecimal limit = c.getKrediLimiti();
        BigDecimal asim = limit != null && limit.signum() > 0 ? borc.add(tutar).subtract(limit).max(BigDecimal.ZERO) : BigDecimal.ZERO;
        KrediLimitiIstek k = krediIstekRepository.save(KrediLimitiIstek.builder()
                .sirketId(sirketId).cariId(cariId).islemTur(body.get("islemTur") != null ? String.valueOf(body.get("islemTur")).toUpperCase(Locale.ROOT) : "FATURA")
                .islemId(longVal(body, "islemId")).tutar(para(tutar)).mevcutBorc(para(borc)).krediLimiti(limit)
                .asimTutar(para(asim)).gerekce(body.get("gerekce") != null ? String.valueOf(body.get("gerekce")) : null)
                .durum(asim.signum() <= 0 ? "LIMIT_YETERLI" : "BEKLIYOR").talepEdenId(kullaniciId).build());
        return krediIstekMap(k);
    }

    @Transactional
    public Map<String, Object> krediIstekKarar(Long sirketId, Long id, boolean onay, String gerekce, Long kullaniciId) {
        KrediLimitiIstek k = krediIstekRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Kredi limiti isteği", id));
        if (!Objects.equals(sirketId, k.getSirketId())) throw new BusinessException("Bu talebe erişim yetkiniz yok");
        if (!"BEKLIYOR".equals(k.getDurum())) throw new BusinessException("Bu talep zaten karara bağlanmış");
        if (kullaniciId != null && kullaniciId.equals(k.getTalepEdenId())) throw new BusinessException("Kendi kredi limiti talebinizi onaylayamazsınız");
        k.setDurum(onay ? "ONAYLANDI" : "REDDEDILDI");
        k.setKararVerenId(kullaniciId); k.setKararTarihi(LocalDateTime.now()); k.setKararGerekcesi(gerekce);
        krediIstekRepository.save(k);
        onayKaydet(sirketId, "KREDI_LIMITI", k.getId(), onay ? "ONAY" : "RED", gerekce, kullaniciId);
        return krediIstekMap(k);
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> krediIstekleri(Long sirketId, String durum) {
        List<KrediLimitiIstek> liste = krediIstekRepository.findBySirketIdAndDurumOrderByOlusturmaTarihiDesc(sirketId,
                durum != null && !durum.isBlank() ? durum.trim().toUpperCase(Locale.ROOT) : "BEKLIYOR");
        Map<Long, String> adlar = cariHesapRepository.findBySirketIdOrderByAdAsc(sirketId).stream()
                .collect(Collectors.toMap(com.raspel.erp.entity.finans.CariHesap::getId, com.raspel.erp.entity.finans.CariHesap::getAd, (a, b) -> a));
        return liste.stream().map(k -> {
            Map<String, Object> m = krediIstekMap(k);
            m.put("cariAd", adlar.get(k.getCariId()));
            return m;
        }).toList();
    }

    private Map<String, Object> krediIstekMap(KrediLimitiIstek k) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", k.getId()); m.put("cariId", k.getCariId()); m.put("islemTur", k.getIslemTur());
        m.put("islemId", k.getIslemId()); m.put("tutar", para(k.getTutar())); m.put("mevcutBorc", para(k.getMevcutBorc()));
        m.put("krediLimiti", k.getKrediLimiti()); m.put("asimTutar", para(k.getAsimTutar()));
        m.put("gerekce", k.getGerekce()); m.put("durum", k.getDurum());
        m.put("talepEdenId", k.getTalepEdenId()); m.put("kararVerenId", k.getKararVerenId());
        m.put("kararTarihi", k.getKararTarihi()); m.put("kararGerekcesi", k.getKararGerekcesi());
        m.put("olusturmaTarihi", k.getOlusturmaTarihi());
        return m;
    }

    // ==================================================================
    // Banka ekstre ozeti
    // ==================================================================

    @Transactional(readOnly = true)
    public Map<String, Object> mutabakatOzeti(Long sirketId, Long bankaId) {
        Banka banka = bankaRepository.findById(bankaId).orElseThrow(() -> new ResourceNotFoundException("Banka", bankaId));
        if (!Objects.equals(sirketId, banka.getSirketId())) throw new BusinessException("Bu banka hesabına erişim yetkiniz yok");
        List<BankaHareketi> hareketler = bankaHareketiRepository.findByBankaIdOrderByTarihDesc(bankaId).stream()
                .filter(h -> "EKSTRE".equalsIgnoreCase(h.getKaynak() == null ? "" : h.getKaynak())).toList();
        long eslesen = hareketler.stream().filter(h -> Boolean.TRUE.equals(h.getEslestirildi())).count();
        long eslesmeyen = hareketler.size() - eslesen;
        BigDecimal eslesmeyenTutar = hareketler.stream().filter(h -> !Boolean.TRUE.equals(h.getEslestirildi()))
                .map(h -> nz(h.getAlacak()).add(nz(h.getBorc()))).reduce(BigDecimal.ZERO, BigDecimal::add);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("bankaId", bankaId); m.put("bankaAd", banka.getAd()); m.put("bankaBakiye", para(banka.getBakiye()));
        m.put("ekstreSatirSayisi", hareketler.size()); m.put("eslesenSayisi", eslesen);
        m.put("eslesmeyenSayisi", eslesmeyen); m.put("eslesmeyenTutar", para(eslesmeyenTutar));
        m.put("sonEkstreTarihi", hareketler.stream().map(BankaHareketi::getTarih).filter(Objects::nonNull).max(Comparator.naturalOrder()).orElse(null));
        return m;
    }

    private void onayKaydet(Long sirketId, String tur, Long kaynakId, String karar, String gerekce, Long kullaniciId) {
        try {
            onayKararRepository.save(com.raspel.erp.entity.sistem.OnayKarar.builder()
                    .sirketId(sirketId).tur(tur).kaynakId(kaynakId).karar(karar).gerekce(gerekce)
                    .kararVerenId(kullaniciId).build());
        } catch (Exception e) {
            log.warn("Finans onay kaydı yazılamadı: {}", e.getMessage());
        }
    }

    // ==================================================================
    // Yardimcilar
    // ==================================================================

    private record KaynakKalem(LocalDate tarih, String yon, BigDecimal tutar, BigDecimal olasilik,
                               String kaynakTip, Long kaynakId, String aciklama, String kesinlik) {}

    private BigDecimal olasilik(MusteriTahsilatSkoru s) {
        if (s == null || s.getTahsilatOlasiligi() == null) return new BigDecimal("0.75");
        return s.getTahsilatOlasiligi().max(new BigDecimal("0.05")).min(BigDecimal.ONE);
    }

    private BigDecimal beklenenTutar(KaynakKalem k, String senaryo) {
        BigDecimal p = k.olasilik() != null ? k.olasilik() : BigDecimal.ONE;
        if ("IYIMSER".equals(senaryo)) {
            return "GIRIS".equals(k.yon()) ? k.tutar() : k.tutar().multiply(new BigDecimal("0.95"));
        }
        if ("KOTUMSER".equals(senaryo)) {
            return "GIRIS".equals(k.yon())
                    ? k.tutar().multiply(p).multiply(new BigDecimal("0.60"))
                    : k.tutar().multiply(new BigDecimal("1.05"));
        }
        return k.tutar().multiply(p);
    }

    private static BigDecimal nz(BigDecimal v) { return v != null ? v : BigDecimal.ZERO; }
    private static BigDecimal para(BigDecimal v) { return nz(v).setScale(2, RoundingMode.HALF_UP); }
    private static BigDecimal yuzde(BigDecimal pay, BigDecimal payda) {
        return payda.signum() > 0 ? pay.multiply(BigDecimal.valueOf(100)).divide(payda, 1, RoundingMode.HALF_UP) : null;
    }
    private static Long longVal(Map<String, Object> body, String key) {
        if (body == null || body.get(key) == null || String.valueOf(body.get(key)).isBlank()) return null;
        Object v = body.get(key);
        if (v instanceof Number n) return n.longValue();
        try { return Long.parseLong(String.valueOf(v).trim()); } catch (Exception e) { return null; }
    }
    private static Integer intVal(Map<String, Object> body, String key) {
        Long l = longVal(body, key); return l != null ? l.intValue() : null;
    }
    private static BigDecimal decVal(Map<String, Object> body, String key) {
        if (body == null || body.get(key) == null || String.valueOf(body.get(key)).isBlank()) return null;
        Object v = body.get(key);
        if (v instanceof BigDecimal b) return b;
        if (v instanceof Number n) return BigDecimal.valueOf(n.doubleValue());
        try { return new BigDecimal(String.valueOf(v).trim().replace(',', '.')); } catch (Exception e) { return null; }
    }
    private static LocalDate dateVal(Map<String, Object> body, String key) {
        if (body == null || body.get(key) == null || String.valueOf(body.get(key)).isBlank()) return null;
        try { return LocalDate.parse(String.valueOf(body.get(key)).trim().substring(0, 10)); } catch (Exception e) { return null; }
    }
}
