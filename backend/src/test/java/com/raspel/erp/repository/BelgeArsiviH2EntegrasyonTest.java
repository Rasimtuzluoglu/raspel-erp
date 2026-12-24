package com.raspel.erp.repository;

import com.raspel.erp.entity.arsiv.*;
import com.raspel.erp.entity.finans.CariHesap;
import com.raspel.erp.entity.sistem.Belge;
import com.raspel.erp.entity.sistem.Kullanici;
import com.raspel.erp.entity.sistem.OnayKarar;
import com.raspel.erp.entity.ticaret.Fatura;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.repository.arsiv.*;
import com.raspel.erp.repository.finans.CariHesapRepository;
import com.raspel.erp.repository.sistem.BelgeRepository;
import com.raspel.erp.repository.sistem.KullaniciRepository;
import com.raspel.erp.repository.sistem.OnayKararRepository;
import com.raspel.erp.repository.ticaret.FaturaRepository;
import com.raspel.erp.service.arsiv.ArsivService;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class BelgeArsiviH2EntegrasyonTest {

    private static final Long S = 77123L;
    private static final Long BASKA_S = 77124L;

    @Autowired private ArsivService service;
    @Autowired private KullaniciRepository kullaniciRepository;
    @Autowired private BelgeRepository belgeRepository;
    @Autowired private ArsivKlasorRepository klasorRepository;
    @Autowired private ArsivEtiketRepository etiketRepository;
    @Autowired private ArsivBelgeSurumRepository surumRepository;
    @Autowired private ArsivBelgeBaglantiRepository baglantiRepository;
    @Autowired private ArsivBelgeYetkiRepository yetkiRepository;
    @Autowired private ArsivBelgeOnayRepository onayRepository;
    @Autowired private ArsivBelgeIndirmeRepository indirmeRepository;
    @Autowired private ArsivButunlukKontrolRepository butunlukRepository;
    @Autowired private ArsivBelgeHatirlatmaRepository hatirlatmaRepository;
    @Autowired private ArsivBelgeMetinRepository metinRepository;
    @Autowired private OnayKararRepository onayKararRepository;
    @Autowired private CariHesapRepository cariHesapRepository;
    @Autowired private FaturaRepository faturaRepository;

    private Kullanici kullanici(String ad, String role, Long sirketId) {
        return kullaniciRepository.save(Kullanici.builder()
                .username(ad.toLowerCase().replace(' ', '_') + "_" + System.nanoTime())
                .displayName(ad).password("{noop}x").role(role).sirketId(sirketId).active(true).build());
    }

    private MockMultipartFile dosya(String ad, String mime, byte[] icerik) {
        return new MockMultipartFile("dosya", ad, mime, icerik);
    }

    private byte[] pdf(String metin) throws Exception {
        try (PDDocument doc = new PDDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PDPage page = new PDPage();
            doc.addPage(page);
            try (PDPageContentStream cs = new PDPageContentStream(doc, page)) {
                cs.beginText();
                cs.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 12);
                cs.newLineAtOffset(72, 700);
                cs.showText(metin);
                cs.endText();
            }
            doc.save(out);
            return out.toByteArray();
        }
    }

    private Map<String, String> params(Object... kv) {
        Map<String, String> p = new LinkedHashMap<>();
        for (int i = 0; i < kv.length; i += 2) p.put(String.valueOf(kv[i]), String.valueOf(kv[i + 1]));
        return p;
    }

    @Test
    void varsayilanGenelKlasorVeOzelKlasorErisimi() {
        Kullanici admin = kullanici("Arsiv Admin", "ADMIN", S);
        Kullanici personel = kullanici("Personel", "USER", S);
        Kullanici diger = kullanici("Diger", "USER", S);
        Kullanici yabanci = kullanici("Yabanci", "ADMIN", BASKA_S);

        Map<String, Object> genel = service.klasorKaydet(S, admin.getId(), Map.of("ad", "Genel2"), null);
        List<Map<String, Object>> agac = service.klasorAgaci(S, personel.getId());
        assertTrue(agac.stream().anyMatch(x -> "Genel".equals(x.get("ad"))));

        // Genel klasore personel yukler; ayni sirketteki diger kullanici okuyabilir
        Map<String, Object> b1 = service.belgeYukle(S, personel.getId(),
                dosya("sozlesme.txt", "text/plain", "merhaba".getBytes(StandardCharsets.UTF_8)),
                params("tur", "SOZLESME", "aciklama", "Deneme sözleşme"), null);
        Long b1Id = (Long) b1.get("id");
        assertNotNull(service.belgeDetay(S, diger.getId(), b1Id));
        assertThrows(BusinessException.class, () -> service.belgeDetay(S, yabanci.getId(), b1Id));

        // Ozel klasor: sadece olusturan + ACL
        Map<String, Object> ozel = service.klasorKaydet(S, personel.getId(), Map.of("ad", "Özel Sözleşmeler"), null);
        Long ozelId = (Long) ozel.get("id");
        assertEquals(Boolean.FALSE, ozel.get("herkeseAcik"));
        Map<String, Object> b2 = service.belgeYukle(S, personel.getId(),
                dosya("ozel.txt", "text/plain", "gizli".getBytes(StandardCharsets.UTF_8)),
                params("klasorId", ozelId, "gizlilik", "GIZLI"), null);
        Long b2Id = (Long) b2.get("id");
        assertThrows(BusinessException.class, () -> service.belgeDetay(S, diger.getId(), b2Id));
        assertThrows(BusinessException.class, () -> service.belgeYukle(S, diger.getId(),
                dosya("x.txt", "text/plain", "x".getBytes(StandardCharsets.UTF_8)), params("klasorId", ozelId), null));

        // Klasor ACL: diger kullaniciya OKUMA izni ver
        service.yetkiKaydet(S, personel.getId(), "KLASOR", ozelId,
                List.of(Map.of("ozneTur", "KULLANICI", "ozneId", diger.getId(), "yetki", "OKUMA", "etki", "IZIN")));
        assertNotNull(service.belgeDetay(S, diger.getId(), b2Id));
        // Belge seviyesi YASAK
        service.yetkiKaydet(S, personel.getId(), "BELGE", b2Id,
                List.of(Map.of("ozneTur", "KULLANICI", "ozneId", diger.getId(), "yetki", "OKUMA", "etki", "YASAK")));
        assertThrows(BusinessException.class, () -> service.belgeDetay(S, diger.getId(), b2Id));
        assertNotNull(service.belgeDetay(S, admin.getId(), b2Id), "ADMIN her belgeyi görebilmeli");

        // Dolu klasor silinemez
        assertThrows(BusinessException.class, () -> service.klasorSil(S, personel.getId(), ozelId));
    }

    @Test
    void surumGecmisiButunlukVeIndirmeKaydi() throws Exception {
        Kullanici admin = kullanici("Admin2", "ADMIN", S);
        Kullanici personel = kullanici("Personel2", "USER", S);
        byte[] pdf1 = pdf("Sozlesme v1");
        Map<String, Object> b = service.belgeYukle(S, personel.getId(),
                dosya("sozlesme.pdf", "application/pdf", pdf1),
                params("tur", "SOZLESME"), null);
        Long id = (Long) b.get("id");
        assertEquals(1, ((List<?>) b.get("surumler")).size());
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> surumler1 = (List<Map<String, Object>>) b.get("surumler");
        Long v1Id = (Long) surumler1.get(0).get("id");

        ArsivService.DosyaCevap onizleme = service.dosyaGetir(S, admin.getId(), id, null, "ONIZLEME", true, "127.0.0.1", "test");
        assertEquals("application/pdf", onizleme.contentType());
        assertTrue(onizleme.inline());

        // Yeni surum
        Map<String, Object> v2 = service.surumYukle(S, personel.getId(), id,
                dosya("sozlesme-v2.txt", "text/plain", "v2 icerik".getBytes(StandardCharsets.UTF_8)), "Revizyon");
        assertEquals(2, ((List<?>) v2.get("surumler")).size());
        assertEquals("sozlesme-v2.txt", v2.get("dosyaAdi"));

        // Eski surumu geri yukle -> yeni surum olusur
        Map<String, Object> v3 = service.surumGeriYukle(S, personel.getId(), id, v1Id);
        assertEquals(3, ((List<?>) v3.get("surumler")).size());
        assertEquals("sozlesme.pdf", v3.get("dosyaAdi"));

        // Indirme gecmisi
        List<Map<String, Object>> gecmis = service.indirmeGecmisi(S, admin.getId(), id);
        assertFalse(gecmis.isEmpty());
        assertTrue(gecmis.stream().anyMatch(x -> "ONIZLEME".equals(x.get("islem"))));

        // Butunluk dogrulama OK
        Map<String, Object> dogru = service.butunlukDogrula(S, admin.getId(), id, null);
        assertEquals("OK", dogru.get("durum"));

        // Depolamadaki dosyayi boz -> HATA ve indirme engeli
        ArsivBelgeSurum guncel = surumRepository.findByIdAndSirketId((Long) dogru.get("surumId"), S).orElseThrow();
        Path dosyaYolu = Path.of("uploads", guncel.getDepolamaKlasoru(), guncel.getDepolamaAdi());
        assertTrue(Files.exists(dosyaYolu));
        Files.write(dosyaYolu, "bozulmus".getBytes(StandardCharsets.UTF_8));
        Map<String, Object> hatali = service.butunlukDogrula(S, admin.getId(), id, null);
        assertEquals("HATA", hatali.get("durum"));
        assertThrows(BusinessException.class, () -> service.dosyaGetir(S, admin.getId(), id, null, "INDIRME", false, "ip", "ua"));

        // Not ekleme / duzenleme / silme
        Map<String, Object> not = service.notEkle(S, personel.getId(), id, Map.of("icerik", "İlk not", "dahili", false));
        Long notId = (Long) not.get("id");
        assertEquals("İlk not güncellendi", service.notGuncelle(S, personel.getId(), id, notId, Map.of("icerik", "İlk not güncellendi")).get("icerik"));
        Kullanici baskaKullanici = kullanici("BaskaNot", "USER", S);
        assertThrows(BusinessException.class, () -> service.notGuncelle(S, baskaKullanici.getId(), id, notId, Map.of("icerik", "x")));
        service.notSil(S, personel.getId(), id, notId);
    }

    @Test
    void cokKademeliOnayMakerCheckerVeReddetme() {
        Kullanici admin = kullanici("Admin3", "ADMIN", S);
        Kullanici yukleyen = kullanici("Yukleyen", "USER", S);
        Kullanici onay1 = kullanici("Onay1", "USER", S);
        Kullanici onay2 = kullanici("Onay2", "USER", S);
        Map<String, Object> b = service.belgeYukle(S, yukleyen.getId(),
                dosya("onay.txt", "text/plain", "icerik".getBytes(StandardCharsets.UTF_8)),
                params("tur", "SOZLESME", "onayGerekli", "true"), null);
        Long id = (Long) b.get("id");

        // Kendini onaylayici secemez
        assertThrows(BusinessException.class, () -> service.onayaGonder(S, yukleyen.getId(), id,
                Map.of("onaylayicilar", List.of(yukleyen.getId()))));
        // Onaya gonder: 2 kademe
        Map<String, Object> gonder = service.onayaGonder(S, yukleyen.getId(), id,
                Map.of("onaylayicilar", List.of(onay1.getId(), onay2.getId())));
        assertEquals("BEKLIYOR", gonder.get("onayDurumu"));
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> adimlar = (List<Map<String, Object>>) gonder.get("onaylar");
        assertEquals(2, adimlar.size());
        Long adim1 = (Long) adimlar.get(0).get("id");
        Long adim2 = (Long) adimlar.get(1).get("id");

        // Ikinci kademe sira beklemeden onaylayamaz
        assertThrows(BusinessException.class, () -> service.onayla(S, onay2.getId(), adim2, "erken"));
        // onay1 onaylar
        assertEquals("BEKLIYOR", service.onayla(S, onay1.getId(), adim1, "uygun").get("onayDurumu"));
        Map<String, Object> son = service.onayla(S, onay2.getId(), adim2, "uygun2");
        assertEquals("ONAYLANDI", son.get("onayDurumu"));
        List<OnayKarar> kararlar = onayKararRepository.findBySirketIdOrderByOlusturmaTarihiDesc(S, org.springframework.data.domain.PageRequest.of(0, 50));
        assertEquals(2, kararlar.stream().filter(k -> "BELGE_ONAY".equals(k.getTur()) && "ONAY".equals(k.getKarar())).count());

        // Reddetme akisi
        Map<String, Object> b2 = service.belgeYukle(S, yukleyen.getId(),
                dosya("red.txt", "text/plain", "icerik".getBytes(StandardCharsets.UTF_8)),
                params("tur", "SOZLESME"), null);
        Long id2 = (Long) b2.get("id");
        Map<String, Object> g2 = service.onayaGonder(S, yukleyen.getId(), id2,
                Map.of("onaylayicilar", List.of(onay1.getId(), onay2.getId())));
        Long rAdim1 = (Long) ((List<Map<String, Object>>) g2.get("onaylar")).get(0).get("id");
        assertThrows(BusinessException.class, () -> service.reddet(S, onay1.getId(), rAdim1, ""));
        assertThrows(BusinessException.class, () -> service.onayla(S, onay2.getId(), rAdim1, "yanlis kisi"));
        Map<String, Object> red = service.reddet(S, onay1.getId(), rAdim1, "eksik imza");
        assertEquals("REDDEDILDI", red.get("onayDurumu"));
        assertTrue(service.onayBekleyenler(S, onay2.getId()).isEmpty());
    }

    @Test
    void otomatikIliskilendirmeOnerisiMusteri360VeArama() {
        Kullanici admin = kullanici("Admin4", "ADMIN", S);
        Kullanici personel = kullanici("Personel4", "USER", S);
        CariHesap cari = cariHesapRepository.save(CariHesap.builder()
                .ad("Akdeniz Yapı Market").tur("Musteri").bakiye(BigDecimal.ZERO).aktif(true)
                .vergiNumarasi("1234567890").sirketId(S).build());
        Fatura fatura = faturaRepository.save(Fatura.builder()
                .faturaNumarasi("FTR-2026-0099").tarih(LocalDate.now()).tur(Fatura.FaturaTur.SATIS)
                .durum(Fatura.FaturaDurum.KESILDI).cariHesap(cari).sirketId(S)
                .araToplam(BigDecimal.TEN).kdv(BigDecimal.ZERO).genelToplam(BigDecimal.TEN)
                .kalanTutar(BigDecimal.TEN).odemeDurumu("ODENMEDI").build());

        // Dosya adinda fatura no -> otomatik oneri
        Map<String, Object> b = service.belgeYukle(S, personel.getId(),
                dosya("FTR-2026-0099-sozlesme.txt", "text/plain", "icerik".getBytes(StandardCharsets.UTF_8)),
                params("tur", "SOZLESME", "aciklama", "yapı sözleşmesi"), null);
        Long id = (Long) b.get("id");
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> baglantilar = (List<Map<String, Object>>) b.get("baglantilar");
        Map<String, Object> faturaOneri = baglantilar.stream()
                .filter(x -> "FATURA".equals(x.get("varlikTuru")) && "ONERI".equals(x.get("durum"))).findFirst().orElse(null);
        assertNotNull(faturaOneri, "Fatura numarasından öneri üretilmeli");
        assertNotNull(baglantilar.stream().filter(x -> "CARI_HESAP".equals(x.get("varlikTuru")) && "ONERI".equals(x.get("durum"))).findFirst().orElse(null));

        // Onaydan once cari 360'ta gorunmez (ONERI durumu)
        assertTrue(service.cariBelgeler(S, admin.getId(), cari.getId()).isEmpty());
        // Oneriyi onayla
        Long baglantiId = (Long) faturaOneri.get("id");
        service.baglantiKarar(S, personel.getId(), id, baglantiId, true);
        // Cari baglantisini da onayla
        Long cariBaglantiId = baglantilar.stream().filter(x -> "CARI_HESAP".equals(x.get("varlikTuru")))
                .map(x -> (Long) x.get("id")).findFirst().orElseThrow();
        service.baglantiKarar(S, personel.getId(), id, cariBaglantiId, true);
        List<Map<String, Object>> cariDocs = service.cariBelgeler(S, admin.getId(), cari.getId());
        assertTrue(cariDocs.stream().anyMatch(x -> id.equals(x.get("id"))));

        // Manuel baglanti + silme
        Map<String, Object> b2 = service.belgeYukle(S, personel.getId(),
                dosya("manuel.txt", "text/plain", "x".getBytes(StandardCharsets.UTF_8)), params("tur", "DEKONT"), null);
        Long id2 = (Long) b2.get("id");
        Map<String, Object> eklendi = service.baglantiEkle(S, personel.getId(), id2, "CARI_HESAP", cari.getId());
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> bl2 = (List<Map<String, Object>>) eklendi.get("baglantilar");
        assertTrue(bl2.stream().anyMatch(x -> "CARI_HESAP".equals(x.get("varlikTuru")) && "ONAYLANDI".equals(x.get("durum"))));

        // Etiket + arama
        Map<String, Object> etiket = service.etiketKaydet(S, personel.getId(), Map.of("ad", "Kritik Sözleşme", "renk", "#f00"));
        Long etiketId = (Long) etiket.get("id");
        service.belgeGuncelle(S, personel.getId(), id, Map.of("etiketIdleri", List.of(etiketId), "dahiliNot", "iç not"));
        List<Map<String, Object>> arama = service.belgeler(S, personel.getId(), Map.of("q", "kritik", "etiketId", etiketId));
        assertTrue(arama.stream().anyMatch(x -> id.equals(x.get("id"))));
        // Eski listeye gore gizli dahili not diger kullaniciya donmez
        Map<String, Object> detayDiger = service.belgeDetay(S, admin.getId(), id);
        assertNotNull(detayDiger.get("dahiliNot"));
        Kullanici baska = kullanici("Baska4", "USER", S);
        // baska kullanici genel klasordeki normal belgeyi gorur ama dahili notu goremez
        // belge gizlilik NORMAL oldugu icin gorur; dahiliNot sadece olusturana/admin'e doner
        Map<String, Object> detayBaska = service.belgeDetay(S, baska.getId(), id);
        assertNull(detayBaska.get("dahiliNot"));

        // Arşivle / geri al / kalıcı sil (yalnız admin ve önce arşivli)
        assertThrows(BusinessException.class, () -> service.kaliciSil(S, admin.getId(), id2));
        service.arsivle(S, personel.getId(), id2, true);
        assertThrows(BusinessException.class, () -> service.kaliciSil(S, personel.getId(), id2));
        service.kaliciSil(S, admin.getId(), id2);
    }

    @Test
    void hatirlatmaSchedulerDedupVeButunlukPeriodik() throws Exception {
        Kullanici admin = kullanici("Admin5", "ADMIN", S);
        Kullanici personel = kullanici("Personel5", "USER", S);
        LocalDate hedef = LocalDate.now().plusDays(7);
        Map<String, Object> b = service.belgeYukle(S, personel.getId(),
                dosya("kira-sozlesmesi.pdf", "application/pdf", pdf("Kira Sozlesmesi")),
                params("tur", "SOZLESME", "sonKullanmaTarihi", hedef.toString(),
                        "hatirlatmaGunleri", "30,15,7,1", "sorumluKullaniciId", personel.getId()), null);
        Long id = (Long) b.get("id");
        service.gunlukBakim(S);
        long adet = hatirlatmaRepository.findAll().stream().filter(x -> id.equals(x.getBelgeId()) && x.getGunOnce() == 7).count();
        assertEquals(1, adet);
        service.gunlukBakim(S);
        long adet2 = hatirlatmaRepository.findAll().stream().filter(x -> id.equals(x.getBelgeId()) && x.getGunOnce() == 7).count();
        assertEquals(1, adet2, "Aynı hatırlatma mükerrer üretilmemeli");
        // Periyodik bütünlük kontrolü kaydı üretilmiş olmalı
        assertTrue(butunlukRepository.findAll().stream().anyMatch(x -> id.equals(x.getBelgeId())));

        // Yaklaşanlar ve özet
        List<Map<String, Object>> yaklasan = service.suresiYaklasanlar(S, admin.getId(), 30);
        assertTrue(yaklasan.stream().anyMatch(x -> id.equals(x.get("id"))));
        Map<String, Object> ozet = service.ozet(S, admin.getId());
        assertTrue(((Number) ozet.get("aktif")).longValue() >= 1);
        assertTrue(((Number) ozet.get("suresiYaklasan")).longValue() >= 1);
    }

    @Test
    void pdfMetniAramaVeGuvenlikDogrulamalari() throws Exception {
        Kullanici admin = kullanici("Admin6", "ADMIN", S);
        Kullanici personel = kullanici("Personel6", "USER", S);
        byte[] pdf = pdf("Sozlesme ozel anahtar kelime ZEBRA-991");
        Map<String, Object> b = service.belgeYukle(S, personel.getId(),
                dosya("belge.pdf", "application/pdf", pdf), params("tur", "SOZLESME"), null);
        Long id = (Long) b.get("id");
        assertEquals("application/pdf", b.get("mimeTipi"));
        // PDF metin katmanindan arama
        assertTrue(service.belgeler(S, admin.getId(), Map.of("q", "zebra-991")).stream().anyMatch(x -> id.equals(x.get("id"))));
        // Yanlis uzantili icerik reddedilir
        assertThrows(BusinessException.class, () -> service.belgeYukle(S, personel.getId(),
                dosya("virus.pdf", "application/pdf", "not a pdf".getBytes(StandardCharsets.UTF_8)), params(), null));
        // Tehlikeli uzanti reddedilir
        assertThrows(BusinessException.class, () -> service.belgeYukle(S, personel.getId(),
                dosya("virus.exe", "application/octet-stream", "x".getBytes(StandardCharsets.UTF_8)), params(), null));
        // Buyuk dosya reddedilir (51 MB)
        byte[] buyuk = new byte[51 * 1024 * 1024];
        assertThrows(BusinessException.class, () -> service.belgeYukle(S, personel.getId(),
                dosya("buyuk.txt", "text/plain", buyuk), params(), null));
    }
}
