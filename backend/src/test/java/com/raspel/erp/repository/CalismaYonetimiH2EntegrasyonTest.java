package com.raspel.erp.repository;

import com.raspel.erp.entity.calisma.*;
import com.raspel.erp.entity.sistem.Kullanici;
import com.raspel.erp.entity.sistem.OnayKarar;
import com.raspel.erp.entity.sistem.SohbetMesaj;
import com.raspel.erp.entity.sistem.SohbetOda;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.repository.calisma.*;
import com.raspel.erp.repository.sistem.KullaniciRepository;
import com.raspel.erp.repository.sistem.OnayKararRepository;
import com.raspel.erp.repository.sistem.SohbetMesajRepository;
import com.raspel.erp.repository.sistem.SohbetOdaRepository;
import com.raspel.erp.service.calisma.CalismaService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class CalismaYonetimiH2EntegrasyonTest {

    private static final Long S = 99123L;
    private static final Long BASKA_S = 99124L;

    @Autowired private CalismaService service;
    @Autowired private KullaniciRepository kullaniciRepository;
    @Autowired private DepartmanRepository departmanRepository;
    @Autowired private CalismaGorevRepository gorevRepository;
    @Autowired private GorevAtananRepository atananRepository;
    @Autowired private GorevKontrolMaddesiRepository kontrolRepository;
    @Autowired private GorevYorumRepository yorumRepository;
    @Autowired private GorevEkRepository ekRepository;
    @Autowired private GorevGecmisRepository gecmisRepository;
    @Autowired private OnayKararRepository onayKararRepository;
    @Autowired private SohbetOdaRepository sohbetOdaRepository;
    @Autowired private SohbetMesajRepository sohbetMesajRepository;

    private Kullanici kullanici(String ad, String role, Long departmanId, Long sirketId) {
        return kullaniciRepository.save(Kullanici.builder()
                .username(ad.toLowerCase().replace(' ', '_') + "_" + System.nanoTime())
                .displayName(ad).password("{noop}x").role(role)
                .sirketId(sirketId).departmanId(departmanId).active(true).build());
    }

    private Departman departman(String ad, Long yoneticiId) {
        return departmanRepository.save(Departman.builder()
                .sirketId(S).ad(ad + "_" + System.nanoTime()).kod("DEPO").aktif(true)
                .yoneticiKullaniciId(yoneticiId).build());
    }

    private Map<String, Object> gorevBody(String baslik, Long departmanId, Long sorumluId) {
        Map<String, Object> b = new LinkedHashMap<>();
        b.put("baslik", baslik);
        b.put("departmanId", departmanId);
        b.put("sorumluKullaniciId", sorumluId);
        b.put("oncelik", "YUKSEK");
        b.put("baslangicTarihi", LocalDate.now().toString());
        b.put("sonTeslimTarihi", LocalDate.now().plusDays(3).toString());
        return b;
    }

    @Test
    void topluGorevOnIkiAltGorevVeIlerlemeYuzdesi() {
        Kullanici mudur = kullanici("Depo Müdürü", "USER", null, S);
        Departman depo = departman("Depo", mudur.getId());
        Kullanici personel = kullanici("Depo Personeli", "USER", depo.getId(), S);
        mudur.setDepartmanId(depo.getId());
        kullaniciRepository.save(mudur);

        Map<String, Object> body = gorevBody("12 sipariş hazırlama", depo.getId(), personel.getId());
        List<Map<String, Object>> altlar = new ArrayList<>();
        for (int i = 1; i <= 12; i++) altlar.add(Map.of("baslik", "Sipariş #" + i + " hazırla"));
        body.put("altGorevler", altlar);
        body.put("onayGerekli", true);

        Map<String, Object> ana = service.topluGorevOlustur(S, mudur.getId(), body);
        Long anaId = (Long) ana.get("id");
        assertEquals(12L, ana.get("altGorevSayisi"));
        assertEquals(0, ana.get("ilerlemeYuzde"));

        List<Map<String, Object>> altListe = service.gorevler(S, personel.getId(), null, null, null, null, null,
                "hazırla", null, null, null, null, null);
        Long altId = altListe.stream().filter(g -> "Sipariş #1 hazırla".equals(g.get("baslik")))
                .map(g -> (Long) g.get("id")).findFirst().orElseThrow();

        service.durumGuncelle(S, personel.getId(), altId, "DEVAM_EDIYOR");
        Map<String, Object> tamam = service.durumGuncelle(S, personel.getId(), altId, "TAMAMLANDI");
        assertEquals("TAMAMLANDI", tamam.get("durum"));

        Map<String, Object> anaDetay = service.gorevDetay(S, mudur.getId(), anaId);
        assertEquals(8, anaDetay.get("ilerlemeYuzde"));
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> altGorunen = (List<Map<String, Object>>) anaDetay.get("altGorevler");
        assertEquals(12, altGorunen.size());
        assertEquals(Boolean.FALSE, anaDetay.get("gecikti"));
    }

    @Test
    void kontrolMaddeleriBagimlilikDonguVeEngeli() {
        Kullanici mudur = kullanici("Müdür", "USER", null, S);
        Departman depo = departman("Depo2", mudur.getId());
        mudur.setDepartmanId(depo.getId()); kullaniciRepository.save(mudur);
        Kullanici personel = kullanici("Personel", "USER", depo.getId(), S);

        Map<String, Object> b = gorevBody("Kontrol görevi", depo.getId(), personel.getId());
        b.put("kontrolMaddeleri", List.of("Adım 1", "Adım 2"));
        Map<String, Object> g1 = service.gorevOlustur(S, mudur.getId(), b);
        Long g1Id = (Long) g1.get("id");
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> maddeler = (List<Map<String, Object>>) g1.get("kontrolMaddeleri");
        assertEquals(2, maddeler.size());
        service.kontrolGuncelle(S, personel.getId(), g1Id, (Long) maddeler.get(0).get("id"),
                Map.of("tamamlandi", true));
        assertEquals(50, service.gorevDetay(S, mudur.getId(), g1Id).get("ilerlemeYuzde"));

        // Bağımlılık: g2 -> g1
        Map<String, Object> g2 = service.gorevOlustur(S, mudur.getId(), gorevBody("Bağımlı görev", depo.getId(), personel.getId()));
        Long g2Id = (Long) g2.get("id");
        service.bagimlilikEkle(S, mudur.getId(), g2Id, g1Id);
        assertThrows(BusinessException.class, () -> service.durumGuncelle(S, personel.getId(), g2Id, "DEVAM_EDIYOR"));
        // döngü engeli: g1 -> g2 eklemek
        assertThrows(BusinessException.class, () -> service.bagimlilikEkle(S, mudur.getId(), g1Id, g2Id));

        service.kontrolGuncelle(S, personel.getId(), g1Id, (Long) maddeler.get(1).get("id"), Map.of("tamamlandi", true));
        assertEquals(100, service.gorevDetay(S, mudur.getId(), g1Id).get("ilerlemeYuzde"));
        service.durumGuncelle(S, personel.getId(), g1Id, "TAMAMLANDI");
        assertEquals("DEVAM_EDIYOR", service.durumGuncelle(S, personel.getId(), g2Id, "DEVAM_EDIYOR").get("durum"));
    }

    @Test
    void onayAkisiMakerCheckerVeReddetme() {
        Kullanici mudur = kullanici("Müdür3", "USER", null, S);
        Departman depo = departman("Depo3", mudur.getId());
        mudur.setDepartmanId(depo.getId()); kullaniciRepository.save(mudur);
        Kullanici personel = kullanici("Personel3", "USER", depo.getId(), S);

        Map<String, Object> b = gorevBody("Onaylı görev", depo.getId(), personel.getId());
        b.put("onayGerekli", true);
        Long gid = (Long) service.gorevOlustur(S, mudur.getId(), b).get("id");
        service.durumGuncelle(S, personel.getId(), gid, "DEVAM_EDIYOR");
        Map<String, Object> bekleyen = service.durumGuncelle(S, personel.getId(), gid, "TAMAMLANDI");
        assertEquals("ONAY_BEKLIYOR", bekleyen.get("durum"));
        assertEquals("BEKLIYOR", bekleyen.get("onayDurumu"));

        Map<String, Object> onayListe = service.onayBekleyenler(S, mudur.getId()).stream()
                .filter(x -> gid.equals(x.get("id"))).findFirst().orElse(null);
        assertNotNull(onayListe);
        assertTrue(service.onayBekleyenler(S, personel.getId()).stream().noneMatch(x -> gid.equals(x.get("id"))));

        assertThrows(BusinessException.class, () -> service.onayla(S, personel.getId(), gid, "kendi"));
        Map<String, Object> onayli = service.onayla(S, mudur.getId(), gid, "uygun");
        assertEquals("TAMAMLANDI", onayli.get("durum"));
        assertEquals("ONAYLANDI", onayli.get("onayDurumu"));
        List<OnayKarar> kararlar = onayKararRepository.findBySirketIdOrderByOlusturmaTarihiDesc(S, org.springframework.data.domain.PageRequest.of(0, 20));
        assertTrue(kararlar.stream().anyMatch(k -> "GOREV_TAMAMLAMA".equals(k.getTur()) && "ONAY".equals(k.getKarar())));

        // Reddetme
        Map<String, Object> b2 = gorevBody("Reddedilecek görev", depo.getId(), personel.getId());
        b2.put("onayGerekli", true);
        Long g2 = (Long) service.gorevOlustur(S, mudur.getId(), b2).get("id");
        service.onayaGonder(S, personel.getId(), g2);
        assertThrows(BusinessException.class, () -> service.reddet(S, mudur.getId(), g2, ""));
        Map<String, Object> red = service.reddet(S, mudur.getId(), g2, "eksik teslim");
        assertEquals("DEVAM_EDIYOR", red.get("durum"));
        assertEquals("REDDEDILDI", red.get("onayDurumu"));
        assertEquals("eksik teslim", red.get("redGerekcesi"));
    }

    @Test
    void gorunurlukTenantIzolasyonuVeYetkisizAtamaEngeli() {
        Kullanici mudur = kullanici("Müdür4", "USER", null, S);
        Departman depo = departman("Depo4", mudur.getId());
        mudur.setDepartmanId(depo.getId()); kullaniciRepository.save(mudur);
        Kullanici personel = kullanici("Personel4", "USER", depo.getId(), S);
        Kullanici baskaDept = kullanici("Diğer", "USER", null, S);
        Kullanici yabanci = kullanici("Yabancı", "ADMIN", null, BASKA_S);

        // Personel kendisine görev açar
        Map<String, Object> kendi = service.gorevOlustur(S, personel.getId(), gorevBody("Kendi görevim", depo.getId(), personel.getId()));
        Long kendiId = (Long) kendi.get("id");
        assertNotNull(kendiId);
        // Personel başkasına atayamaz
        Map<String, Object> b = gorevBody("Başkasına", depo.getId(), baskaDept.getId());
        assertThrows(BusinessException.class, () -> service.gorevOlustur(S, personel.getId(), b));

        // Müdürün departman görevi başka departmandaki kullanıcıya görünmez
        Map<String, Object> deptGorev = service.gorevOlustur(S, mudur.getId(), gorevBody("Departman görevi", depo.getId(), personel.getId()));
        Long deptGorevId = (Long) deptGorev.get("id");
        assertThrows(BusinessException.class, () -> service.gorevDetay(S, baskaDept.getId(), deptGorevId));
        assertThrows(BusinessException.class, () -> service.gorevDetay(S, yabanci.getId(), deptGorevId));
        assertTrue(service.gorevler(S, baskaDept.getId(), null, null, null, null, null, null,
                null, null, null, null, null).stream().noneMatch(g -> deptGorevId.equals(g.get("id"))));

        // Kişisel görev aynı departmandaki başkasına görünmez
        Map<String, Object> kisiselBody = gorevBody("Kişisel", depo.getId(), personel.getId());
        kisiselBody.put("gorunurluk", "KISISEL");
        Long kisiselId = (Long) service.gorevOlustur(S, personel.getId(), kisiselBody).get("id");
        // personel aynı departmanda; başka kullanıcı (müdür) yönetici olduğu için görebilir; departman üyesi göremez
        Kullanici ayniDept = kullanici("Aynı", "USER", depo.getId(), S);
        assertThrows(BusinessException.class, () -> service.gorevDetay(S, ayniDept.getId(), kisiselId));
    }

    @Test
    void yorumEkGecmisVeIndirme() {
        Kullanici mudur = kullanici("Müdür5", "USER", null, S);
        Departman depo = departman("Depo5", mudur.getId());
        mudur.setDepartmanId(depo.getId()); kullaniciRepository.save(mudur);
        Kullanici personel = kullanici("Personel5", "USER", depo.getId(), S);
        Long gid = (Long) service.gorevOlustur(S, mudur.getId(), gorevBody("Ekli görev", depo.getId(), personel.getId())).get("id");

        Map<String, Object> yorum = service.yorumEkle(S, personel.getId(), gid, "İlk yorum");
        Long yorumId = (Long) yorum.get("id");
        assertEquals(1, service.yorumlar(S, mudur.getId(), gid).size());
        service.yorumGuncelle(S, personel.getId(), gid, yorumId, "Düzenlendi");
        assertThrows(BusinessException.class, () -> service.yorumGuncelle(S, mudur.getId(), gid, yorumId, "Müdür değiştiremez"));
        assertThrows(BusinessException.class, () -> service.yorumSil(S, baskaKullanici(S).getId(), gid, yorumId));

        MockMultipartFile dosya = new MockMultipartFile("dosya", "rapor.txt", "text/plain", "merhaba".getBytes());
        Map<String, Object> ek = service.ekYukle(S, personel.getId(), gid, dosya);
        Long ekId = (Long) ek.get("id");
        assertEquals("rapor.txt", ek.get("dosyaAdi"));
        CalismaService.EkDosya indirilen = service.ekIndir(S, mudur.getId(), gid, ekId);
        assertEquals("merhaba", new String(indirilen.icerik()));
        assertThrows(BusinessException.class, () -> service.ekYukle(S, personel.getId(), gid,
                new MockMultipartFile("dosya", "virus.exe", "application/octet-stream", "x".getBytes())));

        List<Map<String, Object>> gecmis = service.gecmis(S, mudur.getId(), gid);
        assertTrue(gecmis.stream().anyMatch(h -> "OLUSTURULDU".equals(h.get("olay"))));
        assertTrue(gecmis.stream().anyMatch(h -> "YORUM_EKLENDI".equals(h.get("olay"))));
        assertTrue(gecmis.stream().anyMatch(h -> "EK_YUKLENDI".equals(h.get("olay"))));
    }

    private Kullanici baskaKullanici(Long sirketId) {
        return kullaniciRepository.save(Kullanici.builder()
                .username("baska_" + System.nanoTime()).displayName("Başka").password("{noop}x")
                .role("USER").sirketId(sirketId).active(true).build());
    }

    @Test
    void tekrarlayanGorevUretimiVeGunlukBakim() {
        Kullanici mudur = kullanici("Müdür6", "USER", null, S);
        Departman depo = departman("Depo6", mudur.getId());
        mudur.setDepartmanId(depo.getId()); kullaniciRepository.save(mudur);
        Kullanici personel = kullanici("Personel6", "USER", depo.getId(), S);

        Map<String, Object> b = gorevBody("Günlük sayım", depo.getId(), personel.getId());
        b.put("tekrarTip", "GUNLUK");
        b.put("tekrarAralik", 1);
        Long kokId = (Long) service.gorevOlustur(S, mudur.getId(), b).get("id");
        CalismaGorev kok = gorevRepository.findByIdAndSirketId(kokId, S).orElseThrow();
        assertTrue(kok.getTekrarKok());
        // üretimi tetiklemek için sonraki tarihi bugüne çek
        kok.setTekrarSonrakiTarih(LocalDate.now());
        gorevRepository.save(kok);

        service.gunlukBakim(S);
        List<CalismaGorev> tum = gorevRepository.findBySirketId(S);
        List<CalismaGorev> uretilen = tum.stream().filter(g -> kokId.equals(g.getTekrarKokId())).toList();
        assertEquals(1, uretilen.size());
        assertEquals("YAPILACAK", uretilen.get(0).getDurum());
        assertEquals(personel.getId(), uretilen.get(0).getSorumluKullaniciId());
        assertTrue(atananRepository.findBySirketIdAndGorevIdOrderByIdAsc(S, uretilen.get(0).getId())
                .stream().anyMatch(a -> a.getKullaniciId().equals(personel.getId())));

        // ikinci çağrı aynı gün mükerrer üretmez
        service.gunlukBakim(S);
        assertEquals(1, gorevRepository.findBySirketId(S).stream().filter(g -> kokId.equals(g.getTekrarKokId())).count());
    }

    @Test
    void ozetIsYukuPerformansKanbanTakvimGantt() {
        Kullanici mudur = kullanici("Müdür7", "USER", null, S);
        Departman depo = departman("Depo7", mudur.getId());
        mudur.setDepartmanId(depo.getId()); kullaniciRepository.save(mudur);
        Kullanici personel = kullanici("Personel7", "USER", depo.getId(), S);
        Long gid = (Long) service.gorevOlustur(S, mudur.getId(), gorevBody("Rapor görevi", depo.getId(), personel.getId())).get("id");
        service.durumGuncelle(S, personel.getId(), gid, "DEVAM_EDIYOR");

        Map<String, Object> ozet = service.ozet(S, mudur.getId());
        assertTrue(((Number) ozet.get("acik")).longValue() >= 1);
        Map<String, Object> kanban = service.kanban(S, mudur.getId(), Map.of("departmanId", depo.getId()));
        assertTrue(((Map<?, ?>) kanban.get("kolonlar")).containsKey("DEVAM_EDIYOR"));
        assertFalse(service.takvim(S, mudur.getId(), LocalDate.now().minusDays(1), LocalDate.now().plusDays(10)).isEmpty());
        assertFalse(service.gantt(S, mudur.getId(), LocalDate.now().minusDays(1), LocalDate.now().plusDays(10)).isEmpty());
        Map<String, Object> yuk = service.isYuku(S, mudur.getId());
        assertTrue(yuk.containsKey("satirlar"));
        Map<String, Object> perf = service.performans(S, mudur.getId(), LocalDate.now().minusDays(30), LocalDate.now(), depo.getId());
        assertTrue(perf.containsKey("satirlar"));
    }

    @Test
    void sohbetMesajindanGorevVeGorevSohbetOdası() {
        Kullanici mudur = kullanici("Müdür8", "USER", null, S);
        Departman depo = departman("Depo8", mudur.getId());
        mudur.setDepartmanId(depo.getId()); kullaniciRepository.save(mudur);
        SohbetOda oda = sohbetOdaRepository.save(SohbetOda.builder()
                .sirketId(S).ad("Depo Sohbet").olusturanKullaniciId(mudur.getId())
                .tur("DEPARTMAN").departmanKodu("DEPO").build());
        SohbetMesaj mesaj = sohbetMesajRepository.save(SohbetMesaj.builder()
                .sirketId(S).odaId(oda.getId()).kullaniciId(mudur.getId())
                .kullaniciAd("Müdür").mesaj("Yarın 12 sipariş hazırlanacak").build());
        sohbetOdaUyeRepository.save(com.raspel.erp.entity.sistem.SohbetOdaUye.builder()
                .odaId(oda.getId()).kullaniciId(mudur.getId()).rol("OWNER").build());
        Map<String, Object> gorev = service.sohbettenGorev(S, mudur.getId(), mesaj.getId(), Map.of("departmanId", depo.getId()));
        assertEquals("SOHBET", gorev.get("kaynakTur"));
        assertEquals(mesaj.getId(), ((Number) gorev.get("kaynakId")).longValue());
        assertTrue(String.valueOf(gorev.get("baslik")).contains("12 sipariş"));
        Long gid = (Long) gorev.get("id");
        var dto = service.gorevSohbetOdasi(S, mudur.getId(), gid);
        assertNotNull(dto);
        assertEquals("GOREV", dto.getBaglamTuru());
        assertEquals(gid, dto.getBaglamId());
        assertNotNull(sohbetOdaRepository.findBySirketIdAndBaglamTuruAndBaglamId(S, "GOREV", gid).orElse(null));
    }

    @Autowired private com.raspel.erp.repository.sistem.SohbetOdaUyeRepository sohbetOdaUyeRepository;
}
