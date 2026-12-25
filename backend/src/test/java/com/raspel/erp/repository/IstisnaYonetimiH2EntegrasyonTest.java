package com.raspel.erp.repository;

import com.raspel.erp.entity.finans.BankaEkstreSatiri;
import com.raspel.erp.entity.finans.CariHesap;
import com.raspel.erp.entity.finans.KasaVardiya;
import com.raspel.erp.entity.envanter.Stok;
import com.raspel.erp.entity.istisna.*;
import com.raspel.erp.entity.sistem.Bildirim;
import com.raspel.erp.entity.sistem.Kullanici;
import com.raspel.erp.entity.ticaret.Fatura;
import com.raspel.erp.entity.ticaret.FaturaKalem;
import com.raspel.erp.entity.ticaret.SatinalmaSiparis;
import com.raspel.erp.entity.ticaret.Siparis;
import com.raspel.erp.entity.ticaret.Teslimat;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.repository.envanter.StokRepository;
import com.raspel.erp.repository.finans.BankaEkstreSatiriRepository;
import com.raspel.erp.repository.finans.CariHesapRepository;
import com.raspel.erp.repository.finans.KasaVardiyaRepository;
import com.raspel.erp.repository.istisna.*;
import com.raspel.erp.repository.sistem.BildirimRepository;
import com.raspel.erp.repository.sistem.KullaniciRepository;
import com.raspel.erp.repository.ticaret.SatinalmaSiparisRepository;
import com.raspel.erp.repository.ticaret.SiparisRepository;
import com.raspel.erp.repository.ticaret.TeslimatRepository;
import com.raspel.erp.service.istisna.*;
import com.raspel.erp.service.sistem.HataMerkeziService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.test.annotation.DirtiesContext;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class IstisnaYonetimiH2EntegrasyonTest {

    private static final Long T1 = 99101L;
    private static final Long T2 = 99102L;
    private static final Long T3 = 99103L;
    private static final Long T4 = 99104L;
    private static final Long T5 = 99105L;
    private static final Long T6 = 99106L;
    private static final Long T7 = 99107L;
    private static final Long T8 = 99108L;

    @Autowired private IstisnaKuralService kuralService;
    @Autowired private IstisnaEskalasyonService eskalasyonService;
    @Autowired private IstisnaVakaService vakaService;
    @Autowired private IstisnaTespitServisi tespitServisi;
    @Autowired private IstisnaOlayYayinlayici olayYayinlayici;
    @Autowired private YuksekIskontoTespitci yuksekIskontoTespitci;
    @Autowired private HataMerkeziService hataMerkeziService;

    @Autowired private IstisnaKuraliRepository kuralRepo;
    @Autowired private IstisnaKaydiRepository vakaRepo;
    @Autowired private IstisnaAdimiRepository adimRepo;
    @Autowired private IstisnaGecmisiRepository gecmisRepo;
    @Autowired private IstisnaEskalasyonPolitikasiRepository politikaRepo;

    @Autowired private KullaniciRepository kullaniciRepo;
    @Autowired private BildirimRepository bildirimRepo;
    @Autowired private StokRepository stokRepo;
    @Autowired private CariHesapRepository cariRepo;
    @Autowired private SiparisRepository siparisRepo;
    @Autowired private SatinalmaSiparisRepository satinalmaSiparisRepo;
    @Autowired private TeslimatRepository teslimatRepo;
    @Autowired private KasaVardiyaRepository kasaVardiyaRepo;
    @Autowired private BankaEkstreSatiriRepository bankaEkstreSatiriRepo;

    private Kullanici kullanici(Long sirketId, String ad, String rol) {
        return kullaniciRepo.save(Kullanici.builder()
                .username(ad.toLowerCase().replace(' ', '_') + "_" + sirketId + "_" + System.nanoTime())
                .displayName(ad).password("{noop}x").role(rol).sirketId(sirketId).active(true).build());
    }

    private IstisnaKaydi acikVaka(Long sirketId, String anahtar) {
        return vakaRepo.findBySirketIdAndAcikAnahtar(sirketId, anahtar).orElse(null);
    }

    private static BigDecimal b(String s) {
        return new BigDecimal(s);
    }

    // ------------------------------------------------------------------ 1

    @Test
    void varsayilanKurallarPolitikaVeKuralGuncelleme() {
        List<Map<String, Object>> kurallar = kuralService.liste(T1);
        assertEquals(9, kurallar.size(), "Varsayilan 9 istisna kurali tohumlanmali");
        List<String> kodlar = kurallar.stream().map(m -> String.valueOf(m.get("kod"))).toList();
        assertTrue(kodlar.containsAll(List.of("NEGATIF_STOK", "KREDI_LIMITI_ASIMI", "SIPARIS_HAZIRLIK_GECIKMESI",
                "TEDARIK_TESLIMAT_GECIKMESI", "KASA_BANKA_UYUSMAZLIGI", "YUKSEK_ISKONTO",
                "SENKRONIZASYON_HATASI", "KASA_SAYIM_FARKI", "TESLIMAT_GECIKMESI")));
        for (Map<String, Object> k : kurallar) {
            assertFalse(((List<?>) k.get("adimlar")).isEmpty(), k.get("kod") + " icin cozum adimlari olmali");
            assertNotNull(k.get("kosul"));
        }

        List<Map<String, Object>> politikalar = eskalasyonService.politikalar(T1);
        assertEquals(1, politikalar.size());
        Map<String, Object> standart = politikalar.get(0);
        assertEquals("Standart", standart.get("ad"));
        assertEquals(Boolean.TRUE, standart.get("varsayilan"));
        List<?> seviyeler = (List<?>) standart.get("seviyeler");
        assertEquals(4, seviyeler.size());
        @SuppressWarnings("unchecked")
        Map<String, Object> sonSeviye = (Map<String, Object>) seviyeler.get(3);
        assertEquals("GECIKME_DAKIKA", sonSeviye.get("tetikTipi"));
        assertEquals(240, ((Number) sonSeviye.get("tetikDeger")).intValue());
        assertEquals("ADMIN", sonSeviye.get("hedefTip"));
        assertEquals(Boolean.TRUE, sonSeviye.get("onemYukselt"));
        assertEquals("TUMU", sonSeviye.get("bildirimKanali"));

        IstisnaKurali iskonto = kuralRepo.findBySirketIdAndKod(T1, "YUKSEK_ISKONTO").orElseThrow();
        Map<String, Object> guncellenen = kuralService.guncelle(T1, 1L, iskonto.getId(), Map.of(
                "varsayilanOnem", "YUKSEK",
                "slaDakika", 90,
                "kosul", Map.of("maxIskontoYuzde", 15, "minIskontoTutar", 1000, "gun", 10),
                "adimlar", List.of(Map.of("baslik", "Yeni adim", "zorunlu", true))));
        assertEquals("YUKSEK", guncellenen.get("varsayilanOnem"));
        assertEquals(90, guncellenen.get("slaDakika"));
        assertTrue(((List<?>) guncellenen.get("adimlar")).size() == 1);
        IstisnaKurali guncelKural = kuralRepo.findById(iskonto.getId()).orElseThrow();
        Map<String, Object> kosul = IstisnaSabitleri.jsonMap(new com.fasterxml.jackson.databind.ObjectMapper(),
                guncelKural.getKosulJson());
        assertEquals(15, ((Number) kosul.get("maxIskontoYuzde")).intValue());
        assertThrows(BusinessException.class,
                () -> kuralService.guncelle(T1, 1L, iskonto.getId(), Map.of("varsayilanOnem", "GECERSIZ")));

        // Transient fatura ile iskonto esigi (kural: %15 veya 1000 TL)
        Fatura f = new Fatura();
        f.setFaturaNumarasi("IST-FTR-1");
        f.setGenelToplam(b("700"));
        FaturaKalem k1 = new FaturaKalem();
        k1.setBirimFiyat(b("100"));
        k1.setAdet(b("10"));
        f.setKalemler(List.of(k1));
        IstisnaAdayi aday = yuksekIskontoTespitci.adayOlustur(f, guncelKural);
        assertNotNull(aday, "Iskonto esigi asilinca aday olusmali");
        assertEquals("YUKSEK_ISKONTO:FATURA:null", aday.getOlayAnahtari());
        f.setGenelToplam(b("950"));
        assertNull(yuksekIskontoTespitci.adayOlustur(f, guncelKural), "Esik altindaki iskonto aday olusturmamali");

        // Ozel politika olusturma/silme
        Map<String, Object> yeniPolitika = eskalasyonService.politikaKaydet(T1, 1L, Map.of(
                "ad", "Hizli", "aciklama", "Test", "varsayilan", false, "aktif", true,
                "seviyeler", List.of(Map.of("seviye", 1, "tetikTipi", "SURE_YUZDE", "tetikDeger", 60,
                        "hedefTip", "ADMIN", "bildirimKanali", "UYGULAMA", "onemYukselt", false))));
        Long ozelId = ((Number) yeniPolitika.get("id")).longValue();
        assertEquals(2, eskalasyonService.politikalar(T1).size());
        eskalasyonService.politikaSil(T1, 1L, ozelId);
        assertEquals(1, eskalasyonService.politikalar(T1).size());
        assertThrows(BusinessException.class, () -> eskalasyonService.politikaKaydet(T1, 1L, Map.of(
                "ad", "Bozuk", "seviyeler", List.of(Map.of("seviye", 1, "tetikTipi", "YANLIS",
                        "tetikDeger", 50, "hedefTip", "ADMIN")))));
    }

    // ------------------------------------------------------------------ 2

    @Test
    void periyodikTaramaTespitEderVeKaynakDuzelinceIsaretler() {
        kuralService.kurallariHazirla(T2);

        Stok stok = stokRepo.save(Stok.builder().stokKodu("IST-T2-STOK").ad("Test Negatif Stok")
                .fiyat(BigDecimal.ONE).miktar(b("-5")).sirketId(T2).build());
        CariHesap cari = new CariHesap();
        cari.setAd("Limit Asan Cari");
        cari.setBakiye(b("-1500"));
        cari.setKrediLimiti(b("1000"));
        cari.setAktif(true);
        cari.setSirketId(T2);
        cari = cariRepo.save(cari);

        Siparis siparis = Siparis.builder().siparisNo("IST-T2-SIP").tarih(LocalDate.now().minusDays(2))
                .cariHesapId(cari.getId()).tur("SATIS").durum("HAZIRLANIYOR")
                .hazirlanmaSonTarihi(LocalDate.now().minusDays(1)).sirketId(T2).build();
        siparis = siparisRepo.save(siparis);

        SatinalmaSiparis satinalma = SatinalmaSiparis.builder().siparisNo("IST-T2-SAT")
                .tarih(LocalDate.now().minusDays(10)).cariHesapId(cari.getId()).durum("SIPARIS_VERILDI")
                .araToplam(b("100")).kdv(b("20")).genelToplam(b("120")).sirketId(T2).build();
        satinalma = satinalmaSiparisRepo.save(satinalma);

        KasaVardiya vardiya = KasaVardiya.builder().kasaId(1L).sirketId(T2).kullaniciId(1L)
                .acilisZamani(LocalDateTime.now().minusHours(2)).kapanisZamani(LocalDateTime.now())
                .durum("KAPANDI").acilisSayim(b("1000")).kapanisSayim(b("900")).beklenenNakit(b("1000"))
                .fark(b("-100")).farkAciklama("Eksik nakit").build();
        vardiya = kasaVardiyaRepo.save(vardiya);

        Teslimat teslimat = Teslimat.builder().sirketId(T2).faturaNumarasi("IST-T2-FTR")
                .musteriAdi("Gecikmis Musteri").durum("BEKLEMEDE")
                .beklenenTeslimTarihi(LocalDate.now().minusDays(1)).build();
        teslimat = teslimatRepo.save(teslimat);

        BankaEkstreSatiri ekstre = BankaEkstreSatiri.builder().ekstreId(11L).sirketId(T2).bankaId(21L)
                .tarih(LocalDate.now().minusDays(10)).borc(b("500")).alacak(BigDecimal.ZERO)
                .aciklama("Eslesmemis odeme").eslesmeDurumu("ESLESMEDI").build();
        ekstre = bankaEkstreSatiriRepo.save(ekstre);

        Map<String, Object> tarama = tespitServisi.tara(T2, null);
        assertEquals(9, ((Number) tarama.get("tarananKural")).intValue());

        IstisnaKaydi negatif = acikVaka(T2, "NEGATIF_STOK:STOK:" + stok.getId());
        IstisnaKaydi kredi = acikVaka(T2, "KREDI_LIMITI:CARI:" + cari.getId());
        IstisnaKaydi siparisVaka = acikVaka(T2, "SIPARIS_HAZIRLIK:" + siparis.getId());
        IstisnaKaydi tedarikVaka = acikVaka(T2, "TEDARIK_TESLIMAT:" + satinalma.getId());
        IstisnaKaydi sayimVaka = acikVaka(T2, "KASA_SAYIM:" + vardiya.getId());
        IstisnaKaydi teslimatVaka = acikVaka(T2, "TESLIMAT_GECIKME:" + teslimat.getId());
        IstisnaKaydi ekstreVaka = acikVaka(T2, "KASA_BANKA:EKSTRE:" + ekstre.getId());

        assertNotNull(negatif, "Negatif stok vakasi acilmali");
        assertNotNull(kredi, "Kredi limiti asimi vakasi acilmali");
        assertNotNull(siparisVaka, "Siparis hazirlik gecikmesi vakasi acilmali");
        assertNotNull(tedarikVaka, "Tedarik teslimat gecikmesi vakasi acilmali");
        assertNotNull(sayimVaka, "Kasa sayim farki vakasi acilmali");
        assertNotNull(teslimatVaka, "Teslimat gecikmesi vakasi acilmali");
        assertNotNull(ekstreVaka, "Eslesmemis banka ekstresi vakasi acilmali");

        assertEquals("ACIK", negatif.getDurum());
        assertEquals("USER", negatif.getSorumluRol());
        assertEquals("YUKSEK", negatif.getOnem());
        assertNotNull(negatif.getVakaNo());
        assertTrue(negatif.getVakaNo().startsWith("IST-"));
        assertNotNull(negatif.getSonTarih());
        assertNotNull(negatif.getSlaUyariTarihi());

        Map<String, Object> detay = vakaService.detay(T2, negatif.getId());
        assertEquals(5, ((List<?>) detay.get("adimlar")).size(), "NEGATIF_STOK sablon adimlari kopyalanmali");
        assertTrue(((List<?>) detay.get("gecmis")).size() >= 1);
        assertTrue(((Map<?, ?>) detay.get("kanit")).containsKey("stokId"));

        // Kaynaklari duzelt
        stok.setMiktar(b("10"));
        stokRepo.save(stok);
        cari.setBakiye(BigDecimal.ZERO);
        cariRepo.save(cari);
        siparis.setDurum("TESLIM_EDILDI");
        siparisRepo.save(siparis);
        satinalma.setDurum("TESLIM_ALINDI");
        satinalmaSiparisRepo.save(satinalma);
        vardiya.setFark(BigDecimal.ZERO);
        kasaVardiyaRepo.save(vardiya);
        teslimat.setDurum("TESLIM_EDILDI");
        teslimatRepo.save(teslimat);
        ekstre.setEslesmeDurumu("ESLESTI");
        bankaEkstreSatiriRepo.save(ekstre);

        tespitServisi.tara(T2, null);
        for (IstisnaKaydi v : List.of(negatif, kredi, siparisVaka, tedarikVaka, sayimVaka, teslimatVaka, ekstreVaka)) {
            IstisnaKaydi guncel = vakaRepo.findById(v.getId()).orElseThrow();
            assertTrue(Boolean.TRUE.equals(guncel.getKaynakDuzeldi()),
                    v.getKuralKodu() + " vakasinda kaynakDuzeldi isaretlenmeli");
            assertEquals("ACIK", guncel.getDurum(), "otomatik kapatma kapali kurallarda durum degismemeli");
        }
    }

    // ------------------------------------------------------------------ 3

    @Test
    void olayTabanliKrediLimitiTekVakadaBirlestirilir() {
        olayYayinlayici.krediLimitiAsimi(T3, 501L, "Test Cari", b("1500"), b("1000"), b("500"), b("1500"),
                "FATURA", 10L, "FTR-1", "ENGELLENDI", 1L);
        IstisnaKaydi vaka = acikVaka(T3, "KREDI_LIMITI:CARI:501");
        assertNotNull(vaka, "Olay tabanli kredi limiti istisnasi acilmali");
        assertEquals("YUKSEK", vaka.getOnem());
        assertEquals("MUHASEBE", vaka.getSorumluRol());
        assertEquals(1, vaka.getTekrarSayisi());

        olayYayinlayici.krediLimitiAsimi(T3, 501L, "Test Cari", b("1700"), b("1000"), b("700"), b("1700"),
                "FATURA", 11L, "FTR-2", "ENGELLENDI", 1L);
        assertEquals(1, vakaRepo.findBySirketIdAndDurumIn(T3, IstisnaSabitleri.ACIK_DURUMLAR).size(),
                "Ikinci olay yeni vaka acmamali");
        IstisnaKaydi ayni = acikVaka(T3, "KREDI_LIMITI:CARI:501");
        assertNotNull(ayni);
        assertEquals(vaka.getId(), ayni.getId());
        assertEquals(2, ayni.getTekrarSayisi());
        assertTrue(ayni.getKanitJson().contains("FTR-2"));
        assertTrue(gecmisRepo.findByIstisnaIdOrderByOlusturmaTarihiDescIdDesc(vaka.getId()).stream()
                .anyMatch(g -> "TEKRAR_TESPIT".equals(g.getIslem())));
    }

    // ------------------------------------------------------------------ 4

    @Test
    void vakaYasamDongusuAdimZorunluluguKapatmaYenidenAcmaVeSlaUzatma() {
        kuralService.kurallariHazirla(T4);
        Kullanici muhasebe = kullanici(T4, "Muhasebe Kullanici", "MUHASEBE");

        olayYayinlayici.krediLimitiAsimi(T4, 601L, "Yasam Cari", b("1500"), b("1000"), b("500"), b("1500"),
                "FATURA", null, "FTR-YASAM", "ENGELLENDI", muhasebe.getId());
        IstisnaKaydi vaka = acikVaka(T4, "KREDI_LIMITI:CARI:601");
        assertNotNull(vaka);
        Long id = vaka.getId();

        Map<String, Object> ustlenen = vakaService.ustlen(T4, muhasebe.getId(), id);
        assertEquals("ATANDI", ustlenen.get("durum"));
        assertEquals(muhasebe.getId(), ((Number) ustlenen.get("sorumluKullaniciId")).longValue());

        Map<String, Object> inceleniyor = vakaService.durumGuncelle(T4, muhasebe.getId(), id,
                Map.of("durum", "INCELENIYOR"), false);
        assertEquals("INCELENIYOR", inceleniyor.get("durum"));
        assertNotNull(inceleniyor.get("ilkYanitTarihi"));

        BusinessException zorunluHata = assertThrows(BusinessException.class, () -> vakaService.durumGuncelle(
                T4, muhasebe.getId(), id, Map.of("durum", "COZULDU", "cozumAciklamasi", "Duzeltildi"), false));
        assertTrue(zorunluHata.getMessage().contains("Zorunlu"));

        // Beklemeye alma nedeni zorunlu
        assertThrows(BusinessException.class, () -> vakaService.durumGuncelle(
                T4, muhasebe.getId(), id, Map.of("durum", "BEKLEMEDE"), false));
        Map<String, Object> beklemede = vakaService.durumGuncelle(T4, muhasebe.getId(), id,
                Map.of("durum", "BEKLEMEDE", "beklemeNedeni", "Musteri odemesi bekleniyor"), false);
        assertEquals("BEKLEMEDE", beklemede.get("durum"));
        vakaService.durumGuncelle(T4, muhasebe.getId(), id, Map.of("durum", "INCELENIYOR"), false);

        // Zorunlu adimlari tamamla
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> adimlar = (List<Map<String, Object>>) vakaService.detay(T4, id).get("adimlar");
        for (Map<String, Object> adim : adimlar) {
            if (Boolean.TRUE.equals(adim.get("zorunlu"))) {
                vakaService.adimTamamla(T4, muhasebe.getId(), id,
                        ((Number) adim.get("id")).longValue(), Map.of("tamamlandi", true, "not", "Kontrol edildi"));
            }
        }
        vakaService.adimEkle(T4, muhasebe.getId(), id, Map.of("baslik", "Musteri bilgilendirildi"));
        Map<String, Object> yorum = vakaService.yorumEkle(T4, muhasebe.getId(), id, Map.of("not", "Cari ekstre kontrol edildi"));
        assertEquals("YORUM", yorum.get("islem"));

        Map<String, Object> cozuldu = vakaService.durumGuncelle(T4, muhasebe.getId(), id,
                Map.of("durum", "COZULDU", "cozumAciklamasi", "Limit revize edildi ve tahsilat alindi"), false);
        assertEquals("COZULDU", cozuldu.get("durum"));
        assertNotNull(cozuldu.get("cozumTarihi"));

        Map<String, Object> kapatildi = vakaService.durumGuncelle(T4, muhasebe.getId(), id,
                Map.of("durum", "KAPATILDI", "gerekce", "Dogrulandi"), false);
        assertEquals("KAPATILDI", kapatildi.get("durum"));
        IstisnaKaydi kapali = vakaRepo.findById(id).orElseThrow();
        assertNull(kapali.getAcikAnahtar());
        assertNotNull(kapali.getKapanisTarihi());

        Map<String, Object> yeniden = vakaService.yenidenAc(T4, muhasebe.getId(), id, Map.of("gerekce", "Ayni sorun tekrar etti"));
        assertEquals("ATANDI", yeniden.get("durum"));
        assertEquals("KREDI_LIMITI:CARI:601", vakaRepo.findById(id).orElseThrow().getAcikAnahtar());

        assertThrows(BusinessException.class, () -> vakaService.durumGuncelle(
                T4, muhasebe.getId(), id, Map.of("durum", "YOK_SAYILDI"), false));
        Map<String, Object> uzatildi = vakaService.sonTarihUzat(T4, muhasebe.getId(), id,
                Map.of("ekDakika", 120, "gerekce", "Musteri yaniti bekleniyor"));
        assertNotNull(uzatildi.get("sonTarih"));
        assertTrue(gecmisRepo.findByIstisnaIdOrderByOlusturmaTarihiDescIdDesc(id).stream()
                .anyMatch(g -> "SLA_UZATILDI".equals(g.getIslem())));
        assertThrows(BusinessException.class, () -> vakaService.sonTarihUzat(T4, muhasebe.getId(), id, Map.of("ekDakika", 60)));

        // Gecersiz gecis: acik vakada dogrudan kapatma
        assertThrows(BusinessException.class, () -> vakaService.durumGuncelle(
                T4, muhasebe.getId(), id, Map.of("durum", "KAPATILDI", "gerekce", "x"), false));
    }

    // ------------------------------------------------------------------ 5

    @Test
    void slaDoluncaEskalasyonKademeleriTekKeztetiklenir() {
        kuralService.kurallariHazirla(T5);
        Kullanici muhasebe = kullanici(T5, "Eskalasyon Muhasebe", "MUHASEBE");
        Kullanici admin = kullanici(T5, "Eskalasyon Admin", "ADMIN");

        olayYayinlayici.krediLimitiAsimi(T5, 701L, "Eskalasyon Cari", b("1500"), b("1000"), b("500"), b("1500"),
                "FATURA", null, "FTR-ESK", "ENGELLENDI", muhasebe.getId());
        IstisnaKaydi vaka = acikVaka(T5, "KREDI_LIMITI:CARI:701");
        assertNotNull(vaka);
        LocalDateTime t0 = vaka.getIlkTespit();
        Long id = vaka.getId();

        assertEquals(0, eskalasyonService.degerlendir(T5, t0.plusMinutes(100)));
        assertEquals(0, vakaRepo.findById(id).orElseThrow().getSonEskalasyonSeviyesi());

        // %50 sahipsiz -> seviye 1 (rol kuyrugu)
        assertEquals(1, eskalasyonService.degerlendir(T5, t0.plusMinutes(250)));
        IstisnaKaydi s1 = vakaRepo.findById(id).orElseThrow();
        assertEquals(1, s1.getSonEskalasyonSeviyesi());
        assertEquals(1, bildirimSayisi(T5, muhasebe.getId()));

        // %75 -> seviye 2 (sorumlu; sahipsiz oldugu icin rol kuyrugu)
        assertEquals(1, eskalasyonService.degerlendir(T5, t0.plusMinutes(370)));
        assertEquals(2, vakaRepo.findById(id).orElseThrow().getSonEskalasyonSeviyesi());
        assertEquals(2, bildirimSayisi(T5, muhasebe.getId()));

        // Ayni anda tekrar cagri: idempotent, yeni bildirim yok
        assertEquals(0, eskalasyonService.degerlendir(T5, t0.plusMinutes(370)));
        assertEquals(2, bildirimSayisi(T5, muhasebe.getId()));

        // %100 -> seviye 3 (sorumlu + admin)
        assertEquals(1, eskalasyonService.degerlendir(T5, t0.plusMinutes(485)));
        assertEquals(3, vakaRepo.findById(id).orElseThrow().getSonEskalasyonSeviyesi());
        assertEquals(3, bildirimSayisi(T5, muhasebe.getId()));
        assertEquals(1, bildirimSayisi(T5, admin.getId()));

        // SLA + 4 saat -> seviye 4 (admin, onem yukselt, tum kanallar)
        assertEquals(1, eskalasyonService.degerlendir(T5, t0.plusMinutes(485).plusHours(4).plusMinutes(1)));
        IstisnaKaydi s4 = vakaRepo.findById(id).orElseThrow();
        assertEquals(4, s4.getSonEskalasyonSeviyesi());
        assertEquals("KRITIK", s4.getOnem());
        assertNotNull(s4.getSonEskalasyonTarihi());
        assertEquals(2, bildirimSayisi(T5, admin.getId()));
        assertTrue(gecmisRepo.findByIstisnaIdOrderByOlusturmaTarihiDescIdDesc(id).stream()
                .filter(g -> "ESKALASYON".equals(g.getIslem())).count() >= 4);
    }

    private long bildirimSayisi(Long sirketId, Long kullaniciId) {
        List<Bildirim> liste = bildirimRepo.findTop50BySirketIdOrderByOlusturmaTarihiDesc(sirketId);
        return liste.stream().filter(x -> "ISTISNA".equals(x.getTur()) && kullaniciId.equals(x.getKullaniciId())).count();
    }

    // ------------------------------------------------------------------ 6

    @Test
    void hataMerkezindenSenkronizasyonIstisnasiOlusurVeBasaridaKapanir() {
        kuralService.kurallariHazirla(T6);
        hataMerkeziService.kaydet("ENTEGRASYON", T6, 1L, "ERROR", "SENKRONIZASYON",
                "Pazaryeri baglanti hatasi", "POST /api/entegrasyon/pazaryeri/stok/99",
                "java.lang.RuntimeException: baglanti", "corr-sync-t6", null, "TestAgent", "POST",
                "/api/entegrasyon/pazaryeri/stok/99", 500);

        IstisnaKaydi vaka = acikVaka(T6, "SENKRONIZASYON:PAZARYERI");
        assertNotNull(vaka, "Entegrasyon hatasi istisna merkezine dusmeli");
        assertEquals("SENKRONIZASYON_HATASI", vaka.getKuralKodu());
        assertEquals("ENTEGRASYON", vaka.getKaynakTuru());
        assertEquals("PAZARYERI", vaka.getKaynakNo());
        assertEquals("corr-sync-t6", vaka.getCorrelationId());
        assertEquals("ACIK", vaka.getDurum());
        Long id = vaka.getId();

        olayYayinlayici.senkronizasyonBasarili(T6, "pazaryeri");
        IstisnaKaydi kapali = vakaRepo.findById(id).orElseThrow();
        assertEquals("KAPATILDI", kapali.getDurum());
        assertNull(kapali.getAcikAnahtar());
        assertTrue(Boolean.TRUE.equals(kapali.getKaynakDuzeldi()));
        assertTrue(kapali.getKapanisNedeni() != null && kapali.getKapanisNedeni().contains("otomatik"));
        Map<String, Object> detay = vakaService.detay(T6, id);
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> gecmis = (List<Map<String, Object>>) detay.get("gecmis");
        assertTrue(gecmis.stream().anyMatch(g -> "OTOMATIK_KAPATILDI".equals(g.get("islem"))));
    }

    // ------------------------------------------------------------------ 7

    @Test
    void listeOzetBenimAtamaGuncellemeVeKaynakIstisnalari() {
        kuralService.kurallariHazirla(T7);
        Kullanici admin = kullanici(T7, "Liste Admin", "ADMIN");
        Kullanici muhasebe = kullanici(T7, "Liste Muhasebe", "MUHASEBE");
        Kullanici kullanici = kullanici(T7, "Liste User", "USER");

        olayYayinlayici.krediLimitiAsimi(T7, 801L, "Cari A", b("1500"), b("1000"), b("500"), b("1500"),
                "FATURA", 10L, "FTR-A", "ENGELLENDI", admin.getId());
        olayYayinlayici.krediLimitiAsimi(T7, 802L, "Cari B", b("2500"), b("1000"), b("1500"), b("2500"),
                "FATURA", 11L, "FTR-B", "ENGELLENDI", admin.getId());
        IstisnaKaydi cariA = acikVaka(T7, "KREDI_LIMITI:CARI:801");
        IstisnaKaydi cariB = acikVaka(T7, "KREDI_LIMITI:CARI:802");
        assertNotNull(cariA);
        assertNotNull(cariB);

        Map<String, Object> manuelBody = new LinkedHashMap<>();
        manuelBody.put("baslik", "Manuel stok sayim istisnasi");
        manuelBody.put("aciklama", "Elle acilan vaka");
        manuelBody.put("kategori", "STOK");
        manuelBody.put("onem", "DUSUK");
        manuelBody.put("sorumluKullaniciId", kullanici.getId());
        manuelBody.put("adimlar", List.of(Map.of("baslik", "Adim 1", "zorunlu", true)));
        Map<String, Object> manuel = vakaService.manuelOlustur(T7, admin.getId(), manuelBody);
        assertEquals("ATANDI", manuel.get("durum"));
        assertEquals("MANUEL", manuel.get("kaynak"));
        assertEquals("STOK", manuel.get("kategori"));
        assertEquals("DUSUK", manuel.get("onem"));
        assertTrue(String.valueOf(manuel.get("vakaNo")).startsWith("IST-"));
        assertEquals(1, ((List<?>) manuel.get("adimlar")).size());
        long manuelId = ((Number) manuel.get("id")).longValue();
        assertThrows(BusinessException.class, () -> vakaService.manuelOlustur(T7, admin.getId(), Map.of("baslik", " ")));

        Page<Map<String, Object>> hepsi = vakaService.liste(T7, IstisnaFiltre.builder().build(), 0, 20);
        assertEquals(3, hepsi.getTotalElements());
        assertEquals(2, vakaService.liste(T7, IstisnaFiltre.builder().kuralKodu("KREDI_LIMITI_ASIMI").build(), 0, 20)
                .getTotalElements());
        assertEquals(1, vakaService.liste(T7, IstisnaFiltre.builder().onem("DUSUK").build(), 0, 20).getTotalElements());
        assertEquals(1, vakaService.liste(T7, IstisnaFiltre.builder().q("Manuel stok").build(), 0, 20).getTotalElements());
        assertEquals(1, vakaService.liste(T7, IstisnaFiltre.builder().kapsam("benim").kullaniciId(kullanici.getId()).build(), 0, 20)
                .getTotalElements());
        assertEquals(2, vakaService.liste(T7, IstisnaFiltre.builder().kapsam("rolum").kullaniciId(muhasebe.getId()).build(), 0, 20)
                .getTotalElements());
        assertEquals(0, vakaService.liste(T7, IstisnaFiltre.builder().kapsam("eskalasyonda").build(), 0, 20).getTotalElements());
        assertEquals(3, vakaService.liste(T7, IstisnaFiltre.builder().durum("ACIK").build(), 0, 20).getTotalElements());
        assertEquals(1, vakaService.liste(T7, IstisnaFiltre.builder().durum("ATANDI").build(), 0, 20).getTotalElements());
        assertEquals(3, vakaService.liste(T7, IstisnaFiltre.builder().siralama("OLUSTURMA").build(), 0, 20).getTotalElements());
        assertEquals(3, vakaService.liste(T7, IstisnaFiltre.builder().baslangic(LocalDate.now()).bitis(LocalDate.now()).build(), 0, 20)
                .getTotalElements());

        Map<String, Object> ozetKullanici = vakaService.ozet(T7, kullanici.getId());
        assertEquals(3L, ((Number) ozetKullanici.get("acik")).longValue());
        assertEquals(3L, ((Number) ozetKullanici.get("aktif")).longValue());
        assertEquals(1L, ((Number) ozetKullanici.get("banaAtanan")).longValue());
        assertEquals(3L, ((Number) ozetKullanici.get("toplam")).longValue());
        assertEquals("USER", ozetKullanici.get("kullaniciRol"));
        Map<String, Object> ozetMuhasebe = vakaService.ozet(T7, muhasebe.getId());
        assertEquals(2L, ((Number) ozetMuhasebe.get("rolumde")).longValue());

        Page<Map<String, Object>> benimMuhasebe = vakaService.benim(T7, muhasebe.getId(), 0, 20);
        assertEquals(2, benimMuhasebe.getTotalElements());
        Page<Map<String, Object>> benimKullanici = vakaService.benim(T7, kullanici.getId(), 0, 20);
        assertEquals(1, benimKullanici.getTotalElements());

        List<Map<String, Object>> kullanicilar = vakaService.kullanicilar(T7);
        assertEquals(3, kullanicilar.size());
        List<String> roller = vakaService.roller(T7);
        assertTrue(roller.containsAll(List.of("ADMIN", "USER", "MUHASEBE")));

        List<Map<String, Object>> kaynak = vakaService.kaynakIstisnalari(T7, "fatura", 10L);
        assertEquals(1, kaynak.size());
        assertEquals(cariA.getId(), ((Number) kaynak.get(0).get("id")).longValue());

        Map<String, Object> atandi = vakaService.ata(T7, admin.getId(), cariA.getId(),
                Map.of("sorumluKullaniciId", kullanici.getId()));
        assertEquals("ATANDI", atandi.get("durum"));
        assertEquals(kullanici.getId(), ((Number) atandi.get("sorumluKullaniciId")).longValue());

        Map<String, Object> kuyrukBody = new LinkedHashMap<>();
        kuyrukBody.put("sorumluKullaniciId", null);
        kuyrukBody.put("sorumluRol", "MUHASEBE");
        Map<String, Object> kuyrukta = vakaService.ata(T7, admin.getId(), cariA.getId(), kuyrukBody);
        assertEquals("ACIK", kuyrukta.get("durum"));
        assertNull(kuyrukta.get("sorumluKullaniciId"));
        assertEquals("MUHASEBE", kuyrukta.get("sorumluRol"));
        assertThrows(BusinessException.class, () -> vakaService.ustlen(T7, kullanici.getId(), cariA.getId()));
        Map<String, Object> ustlenen = vakaService.ustlen(T7, muhasebe.getId(), cariA.getId());
        assertEquals("ATANDI", ustlenen.get("durum"));
        assertEquals(muhasebe.getId(), ((Number) ustlenen.get("sorumluKullaniciId")).longValue());

        Map<String, Object> guncel = vakaService.guncelle(T7, muhasebe.getId(), cariA.getId(),
                Map.of("baslik", "Guncel baslik", "aciklama", "Guncel aciklama", "kategori", "FINANS"));
        assertEquals("Guncel baslik", guncel.get("baslik"));
        assertEquals("FINANS", guncel.get("kategori"));
        assertThrows(BusinessException.class, () -> vakaService.guncelle(T7, muhasebe.getId(), cariA.getId(),
                Map.of("kategori", "OLMAYAN")));

        Map<String, Object> manuelDetay = vakaService.detay(T7, manuelId);
        assertEquals("Manuel stok sayim istisnasi", manuelDetay.get("baslik"));
        assertThrows(BusinessException.class, () -> vakaService.manuelOlustur(T7, admin.getId(),
                Map.of("baslik", "Kotu kategori", "kategori", "YOK")));
        assertThrows(BusinessException.class, () -> vakaService.manuelOlustur(T7, admin.getId(),
                Map.of("baslik", "Gecmis tarih", "sonTarih", LocalDateTime.now().minusMinutes(5).toString())));
    }

    // ------------------------------------------------------------------ 8

    @Test
    void teslimatGecikmesiOlayiVakaAcarVeTekrarBirlestirir() {
        kuralService.kurallariHazirla(T8);
        Teslimat t = teslimatRepo.save(Teslimat.builder().sirketId(T8).faturaNumarasi("IST-T8-FTR")
                .musteriAdi("Olay Musteri").durum("YOLDA")
                .beklenenTeslimTarihi(LocalDate.now().minusDays(2)).build());
        olayYayinlayici.teslimatGecikmesi(T8, t.getId());
        IstisnaKaydi vaka = acikVaka(T8, "TESLIMAT_GECIKME:" + t.getId());
        assertNotNull(vaka, "Teslimat gecikmesi olayi vaka acmali");
        assertEquals("TESLIMAT_GECIKMESI", vaka.getKuralKodu());
        assertEquals("TESLIMAT", vaka.getKaynakTuru());

        olayYayinlayici.teslimatGecikmesi(T8, t.getId());
        IstisnaKaydi ayni = acikVaka(T8, "TESLIMAT_GECIKME:" + t.getId());
        assertNotNull(ayni);
        assertEquals(vaka.getId(), ayni.getId());
        assertEquals(2, ayni.getTekrarSayisi());
    }
}
