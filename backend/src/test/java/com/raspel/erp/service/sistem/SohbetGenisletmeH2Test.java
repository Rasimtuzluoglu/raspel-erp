package com.raspel.erp.service.sistem;

import com.raspel.erp.dto.sistem.SohbetBaglantilariDTO;
import com.raspel.erp.dto.sistem.SohbetDosyaDTO;
import com.raspel.erp.dto.sistem.SohbetGorevDTO;
import com.raspel.erp.dto.sistem.SohbetGorevIstekDTO;
import com.raspel.erp.dto.sistem.SohbetHatirlaticiDTO;
import com.raspel.erp.dto.sistem.SohbetHatirlaticiIstekDTO;
import com.raspel.erp.dto.sistem.SohbetOdaDTO;
import com.raspel.erp.dto.sistem.SohbetOkuyanSayilariIstekDTO;
import com.raspel.erp.entity.sistem.Kullanici;
import com.raspel.erp.entity.sistem.SohbetDosya;
import com.raspel.erp.entity.sistem.SohbetMesaj;
import com.raspel.erp.entity.sistem.SohbetOda;
import com.raspel.erp.entity.sistem.SohbetOdaUye;
import com.raspel.erp.entity.ticaret.Fatura;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.repository.finans.CariHesapRepository;
import com.raspel.erp.repository.muhasebe.IrsaliyeRepository;
import com.raspel.erp.repository.sistem.AjandaGorevRepository;
import com.raspel.erp.repository.sistem.KullaniciRepository;
import com.raspel.erp.repository.sistem.SohbetDosyaRepository;
import com.raspel.erp.repository.sistem.SohbetMesajBaglantiRepository;
import com.raspel.erp.repository.sistem.SohbetMesajRepository;
import com.raspel.erp.repository.sistem.SohbetOdaRepository;
import com.raspel.erp.repository.sistem.SohbetOdaUyeRepository;
import com.raspel.erp.repository.ticaret.FaturaRepository;
import com.raspel.erp.repository.ticaret.SiparisRepository;
import com.raspel.erp.repository.ticaret.TeklifRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = {
        "management.health.redis.enabled=false",
        "management.health.rabbit.enabled=false",
        "management.health.db.enabled=false"
})
@ActiveProfiles("test")
@Transactional
class SohbetGenisletmeH2Test {

    @Autowired private KullaniciRepository kullaniciRepository;
    @Autowired private SohbetOdaRepository odaRepository;
    @Autowired private SohbetOdaUyeRepository uyeRepository;
    @Autowired private SohbetMesajRepository mesajRepository;
    @Autowired private SohbetDosyaRepository dosyaRepository;
    @Autowired private SohbetMesajBaglantiRepository baglantiRepository;
    @Autowired private AjandaGorevRepository ajandaGorevRepository;
    @Autowired private FaturaRepository faturaRepository;
    @Autowired private CariHesapRepository cariHesapRepository;
    @Autowired private SiparisRepository siparisRepository;
    @Autowired private TeklifRepository teklifRepository;
    @Autowired private IrsaliyeRepository irsaliyeRepository;
    @Autowired private SohbetDepartmanService departmanService;
    @Autowired private SohbetErisimService erisimService;
    @Autowired private SohbetBaglamService baglamService;
    @Autowired private SohbetEtkilesimService etkilesimService;
    @Autowired private SohbetEylemService eylemService;
    @Autowired private SohbetDosyaService dosyaService;
    @Autowired private SohbetOdaService odaService;

    private static long sayac = 100_000L;

    private Kullanici kullanici(Long sirketId, String ad, String rol, String departman) {
        long n = ++sayac;
        String kullaniciAdi = "sohbet_test_" + n;
        // username/displayName unique olmali; sirketId test icin serbest.
        Kullanici k = Kullanici.builder()
                .username(kullaniciAdi + "_" + System.nanoTime())
                .password("x")
                .displayName(ad + " " + n)
                .sirketId(sirketId)
                .role(rol)
                .departman(departman)
                .active(true)
                .build();
        return kullaniciRepository.save(k);
    }

    private SohbetOda oda(Long sirketId, Kullanici kurucu, String ad, String tur) {
        SohbetOda o = odaRepository.save(SohbetOda.builder()
                .sirketId(sirketId).ad(ad).olusturanKullaniciId(kurucu.getId())
                .ozel(false).tur(tur).build());
        uyeRepository.save(SohbetOdaUye.builder().odaId(o.getId()).kullaniciId(kurucu.getId()).rol("OWNER").build());
        return o;
    }

    private SohbetMesaj mesaj(Long sirketId, SohbetOda oda, Kullanici k, String metin) {
        return mesajRepository.save(SohbetMesaj.builder()
                .sirketId(sirketId).odaId(oda != null ? oda.getId() : null)
                .kullaniciId(k.getId()).kullaniciAd(k.getDisplayName())
                .mesaj(metin).tur("METIN").build());
    }

    @Test
    void departmanKanallariOlusturulurVeUyeliklerSenkronlanir() {
        Long sirketId = 991001L;
        Kullanici depo = kullanici(sirketId, "Depo", "USER", "DEPO");
        Kullanici admin = kullanici(sirketId, "Admin", "ADMIN", null);

        departmanService.hazirla(sirketId, depo.getId());
        List<SohbetOda> odalar = odaRepository.findBySirketIdOrderByAd(sirketId);
        assertEquals(4, odalar.stream().filter(o -> "DEPARTMAN".equals(o.getTur())).count());
        SohbetOda depoOdasi = odalar.stream().filter(o -> "DEPO".equals(o.getDepartmanKodu())).findFirst().orElseThrow();
        SohbetOda satisOdasi = odalar.stream().filter(o -> "SATIS".equals(o.getDepartmanKodu())).findFirst().orElseThrow();
        assertTrue(uyeRepository.existsByOdaIdAndKullaniciId(depoOdasi.getId(), depo.getId()));
        assertFalse(uyeRepository.existsByOdaIdAndKullaniciId(satisOdasi.getId(), depo.getId()));

        departmanService.hazirla(sirketId, admin.getId());
        assertTrue(uyeRepository.existsByOdaIdAndKullaniciId(satisOdasi.getId(), admin.getId()));
        assertTrue(uyeRepository.existsByOdaIdAndKullaniciId(depoOdasi.getId(), admin.getId()));
    }

    @Test
    void konuyaBagliSohbetAyniOdayiDondururVeEtiketlenir() {
        Long sirketId = 991002L;
        Kullanici admin = kullanici(sirketId, "Admin", "ADMIN", null);
        Fatura fatura = faturaRepository.save(Fatura.builder()
                .sirketId(sirketId).faturaNumarasi("F-TEST-" + (++sayac))
                .tarih(LocalDate.now()).tur(Fatura.FaturaTur.SATIS)
                .durum(Fatura.FaturaDurum.KESILDI)
                .araToplam(java.math.BigDecimal.ZERO).kdv(java.math.BigDecimal.ZERO)
                .genelToplam(java.math.BigDecimal.ZERO).build());

        SohbetOdaDTO ilk = baglamService.konuOdasiOlusturVeyaBul("FATURA", fatura.getId(), sirketId, admin.getId());
        SohbetOdaDTO ikinci = baglamService.konuOdasiOlusturVeyaBul("fatura", fatura.getId(), sirketId, admin.getId());
        assertEquals(ilk.getId(), ikinci.getId());
        assertEquals("KONU", ilk.getTur());
        assertEquals("FATURA", ilk.getBaglamTuru());
        assertEquals(fatura.getId(), ilk.getBaglamId());
        assertNotNull(ilk.getBaglamEtiket());
        assertTrue(ilk.getBaglamEtiket().contains("F-TEST-"));
        assertEquals("/faturalar/" + fatura.getId(), ilk.getBaglamUrl());

        // Baska sirketin kaydi icin oda acilmaz.
        Long digerSirket = 991003L;
        Kullanici digerAdmin = kullanici(digerSirket, "Diger", "ADMIN", null);
        assertThrows(com.raspel.erp.exception.ResourceNotFoundException.class,
                () -> baglamService.konuOdasiOlusturVeyaBul("FATURA", fatura.getId(), digerSirket, digerAdmin.getId()));
    }

    @Test
    void sabitlemeOkunduBilgisiAramaVeDosyaMerkeziCalisir() {
        Long sirketId = 991004L;
        Kullanici admin = kullanici(sirketId, "Admin", "ADMIN", null);
        Kullanici uye = kullanici(sirketId, "Uye", "USER", null);
        Kullanici disarida = kullanici(sirketId, "Disarida", "USER", null);
        SohbetOda oda = oda(sirketId, admin, "Test Odasi", "STANDART");
        uyeRepository.save(SohbetOdaUye.builder().odaId(oda.getId()).kullaniciId(uye.getId()).rol("MEMBER").build());

        SohbetMesaj m1 = mesaj(sirketId, oda, admin, "merhaba ekip");
        SohbetMesaj m2 = mesaj(sirketId, oda, admin, "ikinci mesaj");
        // Uye mesajlari okumus gibi isaretle.
        SohbetOdaUye uyelik = uyeRepository.findByOdaIdAndKullaniciId(oda.getId(), uye.getId()).orElseThrow();
        uyelik.setSonOkuma(Instant.now().plusSeconds(1));
        uyeRepository.save(uyelik);

        var sabit = etkilesimService.sabitle(oda.getId(), m1.getId(), sirketId, admin.getId());
        assertEquals(m1.getId(), sabit.getMesajId());
        assertEquals(1, etkilesimService.sabitler(oda.getId(), sirketId, admin.getId()).size());
        // Uye sabitleyemez.
        assertThrows(BusinessException.class,
                () -> etkilesimService.sabitle(oda.getId(), m2.getId(), sirketId, uye.getId()));
        etkilesimService.sabitleKaldir(oda.getId(), m1.getId(), sirketId, admin.getId());
        assertTrue(etkilesimService.sabitler(oda.getId(), sirketId, admin.getId()).isEmpty());

        var okuyanlar = etkilesimService.okuyanlar(m1.getId(), sirketId, admin.getId());
        assertEquals(1, okuyanlar.size());
        assertEquals(uye.getId(), okuyanlar.get(0).getKullaniciId());
        Map<Long, Integer> sayilar = etkilesimService.okuyanSayilari(
                SohbetOkuyanSayilariIstekDTO.builder().odaId(oda.getId())
                        .mesajIdler(List.of(m1.getId(), m2.getId())).build(), sirketId, admin.getId());
        assertEquals(1, sayilar.get(m1.getId()));
        assertEquals(1, sayilar.get(m2.getId()));
        assertEquals(1, etkilesimService.okuyanlar(m1.getId(), sirketId, uye.getId()).size());
        assertThrows(BusinessException.class,
                () -> etkilesimService.okuyanlar(m1.getId(), sirketId, disarida.getId()));

        var arama = etkilesimService.ara("merhaba", oda.getId(), null, null, null, null, null, null, null, null, sirketId, admin.getId());
        assertEquals(1, arama.size());
        assertEquals(m1.getId(), arama.get(0).getId());
        assertEquals(oda.getAd(), arama.get(0).getOdaAd());
        var disaridaArama = etkilesimService.ara("merhaba", null, null, null, null, null, null, null, null, null, sirketId, disarida.getId());
        assertTrue(disaridaArama.isEmpty());

        dosyaService.yuklemeKaydet("/api/uploads/sohbet/test.png", sirketId, oda.getId(), admin.getId(),
                "test.png", "image/png", 12L);
        SohbetMesaj dosyali = mesajRepository.save(SohbetMesaj.builder()
                .sirketId(sirketId).odaId(oda.getId()).kullaniciId(admin.getId()).kullaniciAd(admin.getDisplayName())
                .mesaj("").dosyaUrl("/api/uploads/sohbet/test.png").tur("METIN").build());
        dosyaService.mesajlaBagla(dosyali.getDosyaUrl(), dosyali, sirketId);
        List<SohbetDosyaDTO> dosyalar = dosyaService.dosyalar(sirketId, admin.getId(), "GORSEL",
                oda.getId(), null, false, null, null, null, null, null, 20);
        assertEquals(1, dosyalar.size());
        assertEquals("test.png", dosyalar.get(0).getDosyaAdi());
        SohbetDosyaDTO arsivli = dosyaService.arsivle(dosyalar.get(0).getId(), true, sirketId, admin.getId());
        assertTrue(arsivli.getArsivli());
        assertThrows(BusinessException.class,
                () -> dosyaService.arsivle(dosyalar.get(0).getId(), false, sirketId, uye.getId()));
        assertTrue(dosyaService.dosyalar(sirketId, admin.getId(), null, oda.getId(),
                null, false, null, null, null, null, null, 20).isEmpty());
        assertEquals(1, dosyaService.dosyalar(sirketId, admin.getId(), null, oda.getId(),
                null, true, null, null, null, null, null, 20).size());
    }

    @Test
    void mesajdanGorevVeHatirlaticiOlusturulurVeTakipEdilir() {
        Long sirketId = 991005L;
        Kullanici admin = kullanici(sirketId, "Admin", "ADMIN", null);
        Kullanici uye = kullanici(sirketId, "Uye", "USER", null);
        SohbetOda oda = oda(sirketId, admin, "Gorev Odasi", "STANDART");
        uyeRepository.save(SohbetOdaUye.builder().odaId(oda.getId()).kullaniciId(uye.getId()).rol("MEMBER").build());
        SohbetMesaj m = mesaj(sirketId, oda, admin, "Bu teklifi hazirla");

        SohbetGorevDTO gorev = eylemService.gorevOlustur(m.getId(), SohbetGorevIstekDTO.builder()
                .baslik("Teklif hazirla").aciklama("Musteriye gonder")
                .bitisTarihi(LocalDate.now().plusDays(2)).oncelik("YUKSEK")
                .kullaniciId(uye.getId()).build(), sirketId, admin.getId());
        assertNotNull(gorev.getGorevId());
        assertEquals("BEKLIYOR", gorev.getDurum());
        assertEquals(uye.getDisplayName(), gorev.getAtananKullaniciAd());
        assertTrue(ajandaGorevRepository.findById(gorev.getGorevId()).isPresent());

        SohbetHatirlaticiDTO hatirlatici = eylemService.hatirlaticiOlustur(m.getId(), SohbetHatirlaticiIstekDTO.builder()
                .baslik("Teklifi takip et").hatirlatmaZamani(LocalDateTime.now().plusHours(2))
                .kullaniciId(uye.getId()).build(), sirketId, admin.getId());
        assertNotNull(hatirlatici.getHatirlaticiId());
        // Gecmis hatirlatici reddedilir.
        assertThrows(BusinessException.class, () -> eylemService.hatirlaticiOlustur(m.getId(),
                SohbetHatirlaticiIstekDTO.builder().hatirlatmaZamani(LocalDateTime.now().minusHours(1)).build(),
                sirketId, admin.getId()));

        SohbetBaglantilariDTO baglantilar = eylemService.baglantilar(oda.getId(), sirketId, admin.getId());
        assertEquals(1, baglantilar.getGorevler().size());
        assertEquals(1, baglantilar.getHatirlaticilar().size());
        assertEquals(2, baglantiRepository.findByMesajIdOrderByOlusturmaTarihiAsc(m.getId()).size());

        // Gorevi yalnizca atanan kullanici tamamlar.
        assertThrows(BusinessException.class,
                () -> eylemService.gorevTamamla(gorev.getGorevId(), sirketId, admin.getId()));
        SohbetGorevDTO tamam = eylemService.gorevTamamla(gorev.getGorevId(), sirketId, uye.getId());
        assertEquals("TAMAMLANDI", tamam.getDurum());

        // Baska sirket kullanicisi hedef olamaz.
        Kullanici diger = kullanici(991006L, "Diger", "USER", null);
        assertThrows(BusinessException.class, () -> eylemService.gorevOlustur(m.getId(),
                SohbetGorevIstekDTO.builder().baslik("x").kullaniciId(diger.getId()).build(), sirketId, admin.getId()));
    }

    @Test
    void duyuruModundaYalnizcaYoneticilerMesajGonderebilir() {
        Long sirketId = 991007L;
        Kullanici admin = kullanici(sirketId, "Admin", "ADMIN", null);
        Kullanici uye = kullanici(sirketId, "Uye", "USER", null);
        SohbetOda oda = odaRepository.save(SohbetOda.builder()
                .sirketId(sirketId).ad("Duyuru Kanali").olusturanKullaniciId(admin.getId())
                .ozel(false).tur("STANDART").duyuruModu(true).build());
        uyeRepository.save(SohbetOdaUye.builder().odaId(oda.getId()).kullaniciId(admin.getId()).rol("OWNER").build());
        uyeRepository.save(SohbetOdaUye.builder().odaId(oda.getId()).kullaniciId(uye.getId()).rol("MEMBER").build());

        assertThrows(BusinessException.class, () -> odaService.mesajGonder(oda.getId(),
                com.raspel.erp.dto.sistem.SohbetMesajDTO.builder().mesaj("uye mesaji").build(),
                sirketId, uye.getId(), uye.getDisplayName()));

        var kayit = odaService.mesajGonder(oda.getId(),
                com.raspel.erp.dto.sistem.SohbetMesajDTO.builder().mesaj("duyuru mesaji").icNot(true).build(),
                sirketId, admin.getId(), admin.getDisplayName());
        assertEquals("duyuru mesaji", kayit.getMesaj());
        assertTrue(Boolean.TRUE.equals(kayit.getIcNot()));
    }
}
