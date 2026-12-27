package com.raspel.erp.repository;

import com.raspel.erp.entity.arsiv.ArsivBelgeBaglanti;
import com.raspel.erp.entity.imza.ImzaKatilimci;
import com.raspel.erp.entity.sistem.Belge;
import com.raspel.erp.entity.sistem.Kullanici;
import com.raspel.erp.entity.finans.CariHesap;
import com.raspel.erp.entity.finans.Masraf;
import com.raspel.erp.entity.ticaret.Fatura;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.exception.ResourceNotFoundException;
import com.raspel.erp.repository.arsiv.ArsivBelgeBaglantiRepository;
import com.raspel.erp.repository.arsiv.ArsivBelgeOcrRepository;
import com.raspel.erp.repository.finans.CariHesapRepository;
import com.raspel.erp.repository.finans.MasrafRepository;
import com.raspel.erp.repository.imza.ImzaKatilimciRepository;
import com.raspel.erp.repository.imza.ImzaOlayRepository;
import com.raspel.erp.repository.imza.ImzaZarfRepository;
import com.raspel.erp.repository.sistem.BelgeRepository;
import com.raspel.erp.repository.sistem.KullaniciRepository;
import com.raspel.erp.repository.ticaret.FaturaRepository;
import com.raspel.erp.service.arsiv.ArsivOcrService;
import com.raspel.erp.service.arsiv.ArsivService;
import com.raspel.erp.service.imza.ImzaService;
import com.raspel.erp.service.sistem.EmailService;
import com.raspel.erp.service.sistem.SeriNoServisi;
import com.raspel.erp.service.sistem.SohbetService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@SpringBootTest
@Transactional
class ArsivOcrImzaH2EntegrasyonTest {

    private static final Long S = 78123L;
    private static final Long BASKA_S = 78124L;

    @Autowired private ArsivService arsivService;
    @Autowired private ArsivOcrService ocrService;
    @Autowired private ImzaService imzaService;
    @Autowired private KullaniciRepository kullaniciRepository;
    @Autowired private BelgeRepository belgeRepository;
    @Autowired private ArsivBelgeOcrRepository ocrRepository;
    @Autowired private ArsivBelgeBaglantiRepository baglantiRepository;
    @Autowired private MasrafRepository masrafRepository;
    @Autowired private CariHesapRepository cariHesapRepository;
    @Autowired private FaturaRepository faturaRepository;
    @Autowired private ImzaZarfRepository zarfRepository;
    @Autowired private ImzaKatilimciRepository katilimciRepository;
    @Autowired private ImzaOlayRepository olayRepository;

    @MockitoBean private SohbetService sohbetService;
    @MockitoBean private EmailService emailService;
    @MockitoBean private SeriNoServisi seriNoServisi;

    private final java.util.concurrent.atomic.AtomicInteger faturaSayac = new java.util.concurrent.atomic.AtomicInteger();

    @BeforeEach
    void istekBaglami() {
        faturaSayac.set(0);
        when(seriNoServisi.faturaNoUret(anyLong()))
                .thenAnswer(inv -> "FAT-TEST-" + faturaSayac.incrementAndGet());
        MockHttpServletRequest istek = new MockHttpServletRequest();
        istek.setAttribute("sirketId", S);
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(istek));
    }

    @AfterEach
    void istekBaglamiTemizle() {
        RequestContextHolder.resetRequestAttributes();
    }

    private Kullanici kullanici(String ad, String role, Long sirketId) {
        return kullaniciRepository.save(Kullanici.builder()
                .username(ad.toLowerCase().replace(' ', '_') + "_" + System.nanoTime())
                .displayName(ad).password("{noop}x").role(role).sirketId(sirketId).active(true).build());
    }

    private byte[] pngBytes() {
        byte[] b = new byte[512];
        b[0] = (byte) 0x89; b[1] = 0x50; b[2] = 0x4E; b[3] = 0x47;
        b[4] = 0x0D; b[5] = 0x0A; b[6] = 0x1A; b[7] = 0x0A;
        return b;
    }

    private byte[] imzaPng() {
        byte[] b = new byte[6000];
        b[0] = (byte) 0x89; b[1] = 0x50; b[2] = 0x4E; b[3] = 0x47;
        return b;
    }

    private String imzaDataUrl() {
        return "data:image/png;base64," + Base64.getEncoder().encodeToString(imzaPng());
    }

    private Long belgeYukle(Long kullaniciId, String ad, byte[] icerik, String mime, Map<String, Object> body) {
        MockMultipartFile dosya = new MockMultipartFile("dosya", ad, mime, icerik);
        Map<String, Object> detay = arsivService.belgeYukle(S, kullaniciId, dosya, new LinkedHashMap<>(), body);
        return ((Number) detay.get("id")).longValue();
    }

    private Map<String, Object> zarfBody(Long belgeId, String sonTarih) {
        Map<String, Object> b = new LinkedHashMap<>();
        b.put("baslik", "Sözleşme İmzası");
        b.put("aciklama", "Hizmet sözleşmesi imza süreci");
        b.put("belgeId", belgeId);
        if (sonTarih != null) b.put("sonTarih", sonTarih);
        List<Map<String, Object>> katilimcilar = new ArrayList<>();
        katilimcilar.add(Map.of("ad", "Ali Veli", "eposta", "ali@example.com", "telefon", "05551112233"));
        katilimcilar.add(Map.of("ad", "Ayşe Yılmaz", "eposta", "ayse@example.com"));
        b.put("katilimcilar", katilimcilar);
        return b;
    }

    private long zarfIdOf(Map<String, Object> detay) {
        @SuppressWarnings("unchecked")
        Map<String, Object> zarf = (Map<String, Object>) detay.get("zarf");
        return ((Number) zarf.get("id")).longValue();
    }

    // ==================================================================
    // E-posta eki / kaynak
    // ==================================================================

    @Test
    @SuppressWarnings("unchecked")
    void epostaEkiKaynagiylaKaydedilirNormalYuklemeManuelKalir() {
        Kullanici admin = kullanici("Arsiv Admin", "ADMIN", S);
        MockMultipartFile ek = new MockMultipartFile("dosya", "ek.txt", "text/plain",
                "eposta eki icerik".getBytes(StandardCharsets.UTF_8));
        Map<String, Object> eki = arsivService.epostaEkiYukle(S, admin.getId(), ek,
                "gonderen@example.com", "Fatura hakkinda", null);
        Long ekiId = ((Number) eki.get("id")).longValue();
        assertEquals("EPOSTA", eki.get("kaynak"));
        assertEquals("gonderen@example.com", eki.get("epostaGonderen"));
        assertEquals("Fatura hakkinda", eki.get("epostaKonu"));
        assertEquals("DIGER", eki.get("tur"));
        assertEquals("Fatura hakkinda", eki.get("aciklama"));

        // Normal yuklemede govdede kaynak gonderilse bile MANUEL kalir
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("kaynak", "EPOSTA");
        body.put("epostaGonderen", "sahte@example.com");
        Long normalId = belgeYukle(admin.getId(), "normal.txt",
                "normal".getBytes(StandardCharsets.UTF_8), "text/plain", body);
        Belge normal = belgeRepository.findById(normalId).orElseThrow();
        assertEquals("MANUEL", normal.getKaynak());
        assertNull(normal.getEpostaGonderen());
        assertNull(normal.getEpostaKonu());

        // Liste ozetinde de alanlar doner
        List<Map<String, Object>> liste = arsivService.belgeler(S, admin.getId(), Map.of());
        Map<String, Object> ozet = liste.stream().filter(x -> ekiId.equals(((Number) x.get("id")).longValue()))
                .findFirst().orElseThrow();
        assertEquals("EPOSTA", ozet.get("kaynak"));
        assertEquals("gonderen@example.com", ozet.get("epostaGonderen"));
        assertEquals("Fatura hakkinda", ozet.get("epostaKonu"));
    }

    // ==================================================================
    // OCR
    // ==================================================================

    @Test
    @SuppressWarnings("unchecked")
    void ocrBasariliSonucuKaydederVeBelgeDetayindaDoner() {
        Kullanici admin = kullanici("Ocr Admin", "ADMIN", S);
        Long belgeId = belgeYukle(admin.getId(), "fis.png", pngBytes(), "image/png", null);
        String json = "```json\n{\"faturaNo\":\"F-2026-001\",\"tarih\":\"2026-12-20\",\"cari\":\"ABC Ltd\","
                + "\"genelToplam\":1200.00,\"kalemler\":[{\"ad\":\"Kira\",\"adet\":1,\"birimFiyat\":1000,\"kdv\":20}]}\n```";
        when(sohbetService.aiOcrOku(anyString(), anyString(), anyLong(), anyLong())).thenReturn(json);

        Map<String, Object> sonuc = ocrService.ocr(S, admin.getId(), belgeId);
        assertEquals("OK", sonuc.get("durum"));
        assertEquals("F-2026-001", sonuc.get("faturaNo"));
        assertEquals(LocalDate.of(2026, 12, 20), sonuc.get("tarih"));
        assertEquals("ABC Ltd", sonuc.get("cari"));
        assertEquals(0, new BigDecimal("1200.00").compareTo((BigDecimal) sonuc.get("genelToplam")));
        List<Map<String, Object>> kalemler = (List<Map<String, Object>>) sonuc.get("kalemler");
        assertEquals(1, kalemler.size());
        assertEquals("Kira", kalemler.get(0).get("ad"));
        assertNull(sonuc.get("hataMesaji"));

        var kayit = ocrRepository.findBySirketIdAndBelgeId(S, belgeId).orElseThrow();
        assertEquals("OK", kayit.getDurum());
        assertEquals("F-2026-001", kayit.getFaturaNo());
        assertNotNull(kayit.getHamMetin());
        assertNotNull(kayit.getKalemlerJson());

        Map<String, Object> detay = arsivService.belgeDetay(S, admin.getId(), belgeId);
        Map<String, Object> ocr = (Map<String, Object>) detay.get("ocr");
        assertNotNull(ocr);
        assertEquals("OK", ocr.get("durum"));
        assertEquals("ABC Ltd", ocr.get("cari"));
    }

    @Test
    void ocrJsonBozuksaHataDurumuKaydedilir() {
        Kullanici admin = kullanici("Ocr Hata", "ADMIN", S);
        Long belgeId = belgeYukle(admin.getId(), "bozuk.png", pngBytes(), "image/png", null);
        when(sohbetService.aiOcrOku(anyString(), anyString(), anyLong(), anyLong()))
                .thenReturn("Bu bir JSON degil, sadece metin.");

        Map<String, Object> sonuc = ocrService.ocr(S, admin.getId(), belgeId);
        assertEquals("HATA", sonuc.get("durum"));
        assertNotNull(sonuc.get("hataMesaji"));
        var kayit = ocrRepository.findBySirketIdAndBelgeId(S, belgeId).orElseThrow();
        assertEquals("HATA", kayit.getDurum());
        assertNotNull(kayit.getHamMetin());
        assertNotNull(kayit.getHataMesaji());

        // HATA durumundaki OCR'dan taslak olusturulamaz
        BusinessException ex = assertThrows(BusinessException.class, () ->
                ocrService.taslak(S, admin.getId(), belgeId, Map.of("tur", "MASRAF")));
        assertEquals("Önce OCR ile okuyun", ex.getMessage());
    }

    @Test
    void ocrGorselOlmayanBelgedeVeAiHatasindaAnlamliHataDoner() {
        Kullanici admin = kullanici("Ocr Valid", "ADMIN", S);
        Long txtId = belgeYukle(admin.getId(), "dokuman.txt", "metin".getBytes(StandardCharsets.UTF_8),
                "text/plain", null);
        BusinessException ex = assertThrows(BusinessException.class, () ->
                ocrService.ocr(S, admin.getId(), txtId));
        assertEquals("OCR yalnızca görsel belgelerde (PNG/JPG/WEBP) kullanılabilir", ex.getMessage());

        Long pngId = belgeYukle(admin.getId(), "ai.png", pngBytes(), "image/png", null);
        when(sohbetService.aiOcrOku(anyString(), anyString(), anyLong(), anyLong()))
                .thenThrow(new BusinessException("OCR için önce Yapay Zeka (AI) yapılandırmasını tamamlayın"));
        BusinessException aiEx = assertThrows(BusinessException.class, () ->
                ocrService.ocr(S, admin.getId(), pngId));
        assertEquals("OCR için önce Yapay Zeka (AI) yapılandırmasını tamamlayın", aiEx.getMessage());
    }

    @Test
    @SuppressWarnings("unchecked")
    void ocrTaslagiMasrafOlustururVeBelgeyeBaglar() {
        Kullanici admin = kullanici("Ocr Masraf", "ADMIN", S);
        Long belgeId = belgeYukle(admin.getId(), "masraf.png", pngBytes(), "image/png", null);
        String json = "{\"faturaNo\":\"M-100\",\"tarih\":\"2026-11-15\",\"cari\":\"Elektrik AŞ\","
                + "\"genelToplam\":2400.50,\"kalemler\":[{\"ad\":\"Elektrik\",\"adet\":1,\"birimFiyat\":2000.42,\"kdv\":20}]}";
        when(sohbetService.aiOcrOku(anyString(), anyString(), anyLong(), anyLong())).thenReturn(json);
        ocrService.ocr(S, admin.getId(), belgeId);

        Map<String, Object> sonuc = ocrService.taslak(S, admin.getId(), belgeId,
                Map.of("tur", "MASRAF", "kategori", "kira"));
        assertEquals("MASRAF", sonuc.get("tur"));
        assertEquals("/masraflar", sonuc.get("url"));
        assertEquals("Masraf taslağı oluşturuldu", sonuc.get("mesaj"));
        Long masrafId = ((Number) sonuc.get("id")).longValue();

        Masraf masraf = masrafRepository.findById(masrafId).orElseThrow();
        assertEquals(0, new BigDecimal("2400.50").compareTo(masraf.getTutar()));
        assertEquals(LocalDate.of(2026, 11, 15), masraf.getTarih());
        assertEquals("KIRA", masraf.getKategori());
        assertEquals("M-100", masraf.getBelgeNo());
        assertEquals("OCR: Elektrik AŞ M-100", masraf.getAciklama());
        assertEquals(S, masraf.getSirketId());

        List<ArsivBelgeBaglanti> baglar = baglantiRepository.findBySirketIdAndBelgeIdOrderByIdAsc(S, belgeId);
        assertTrue(baglar.stream().anyMatch(x -> "MASRAF".equals(x.getVarlikTuru())
                && masrafId.equals(x.getVarlikId())));
    }

    @Test
    @SuppressWarnings("unchecked")
    void ocrTaslagiFaturaTaslagiOlustururVeBelgeyeBaglar() {
        Kullanici admin = kullanici("Ocr Fatura", "ADMIN", S);
        CariHesap cari = cariHesapRepository.save(CariHesap.builder()
                .ad("Tedarikçi Ltd").aktif(true).bakiye(BigDecimal.ZERO).sirketId(S).build());
        Long belgeId = belgeYukle(admin.getId(), "fatura.png", pngBytes(), "image/png", null);
        String json = "{\"faturaNo\":\"F-200\",\"tarih\":\"2026-10-05\",\"cari\":\"Tedarikçi Ltd\","
                + "\"genelToplam\":1200.00,\"kalemler\":[{\"ad\":\"Danışmanlık\",\"adet\":2,\"birimFiyat\":500,\"kdv\":20}]}";
        when(sohbetService.aiOcrOku(anyString(), anyString(), anyLong(), anyLong())).thenReturn(json);
        ocrService.ocr(S, admin.getId(), belgeId);

        // cari zorunlu
        BusinessException cariEx = assertThrows(BusinessException.class, () ->
                ocrService.taslak(S, admin.getId(), belgeId, Map.of("tur", "FATURA")));
        assertEquals("Fatura taslağı için cari seçin", cariEx.getMessage());

        Map<String, Object> sonuc = ocrService.taslak(S, admin.getId(), belgeId,
                Map.of("tur", "FATURA", "cariId", cari.getId()));
        assertEquals("FATURA", sonuc.get("tur"));
        assertEquals("Fatura taslağı oluşturuldu", sonuc.get("mesaj"));
        Long faturaId = ((Number) sonuc.get("id")).longValue();
        assertEquals("/faturalar/" + faturaId, sonuc.get("url"));

        Fatura fatura = faturaRepository.findById(faturaId).orElseThrow();
        assertEquals(Fatura.FaturaTur.ALIS, fatura.getTur());
        assertEquals(Fatura.FaturaDurum.TASLAK, fatura.getDurum());
        assertEquals(cari.getId(), fatura.getCariHesap().getId());
        assertEquals(LocalDate.of(2026, 10, 5), fatura.getTarih());
        assertEquals("OCR: F-200", fatura.getAciklama());
        assertEquals("TRY", fatura.getParaBirimi());
        assertEquals(1, fatura.getKalemler().size());
        assertEquals("Danışmanlık", fatura.getKalemler().get(0).getAciklama());
        assertEquals(0, new BigDecimal("2").compareTo(fatura.getKalemler().get(0).getAdet()));
        assertEquals(0, new BigDecimal("500").compareTo(fatura.getKalemler().get(0).getBirimFiyat()));
        assertEquals(0, new BigDecimal("20").compareTo(fatura.getKalemler().get(0).getKdvOrani()));

        List<ArsivBelgeBaglanti> baglar = baglantiRepository.findBySirketIdAndBelgeIdOrderByIdAsc(S, belgeId);
        assertTrue(baglar.stream().anyMatch(x -> "FATURA".equals(x.getVarlikTuru())
                && faturaId.equals(x.getVarlikId())));
    }

    // ==================================================================
    // Dijital imza
    // ==================================================================

    @Test
    @SuppressWarnings("unchecked")
    void imzaZarfYasamDongusuIkiKatilimciylaTamamlanir() {
        Kullanici admin = kullanici("Imza Admin", "ADMIN", S);
        byte[] belgeIcerik = "Sozlesme metni".getBytes(StandardCharsets.UTF_8);
        Long belgeId = belgeYukle(admin.getId(), "sozlesme.txt", belgeIcerik, "text/plain", null);

        Map<String, Object> detay = imzaService.zarfOlustur(S, admin.getId(), zarfBody(belgeId, null));
        Long zarfId = zarfIdOf(detay);
        Map<String, Object> zarf = (Map<String, Object>) detay.get("zarf");
        assertEquals("TASLAK", zarf.get("durum"));
        assertEquals("sozlesme.txt", zarf.get("belgeAd"));
        List<Map<String, Object>> katilimcilar = (List<Map<String, Object>>) detay.get("katilimcilar");
        assertEquals(2, katilimcilar.size());
        assertEquals(1, ((Number) katilimcilar.get(0).get("sira")).intValue());
        assertEquals(2, ((Number) katilimcilar.get(1).get("sira")).intValue());
        assertEquals("IMZACI", katilimcilar.get(0).get("rol"));
        assertEquals("BEKLIYOR", katilimcilar.get(0).get("durum"));
        assertNull(katilimcilar.get(0).get("imzaLinki"));
        assertNotNull(zarf.get("sonTarih"));
        List<Map<String, Object>> olaylar = (List<Map<String, Object>>) detay.get("olaylar");
        assertEquals("OLUSTURULDU", olaylar.get(0).get("tur"));

        // Taslakken guncelle: katilimci listesi yenilenir
        Map<String, Object> guncelle = new LinkedHashMap<>();
        guncelle.put("baslik", "Yeni Başlık");
        guncelle.put("katilimcilar", List.of(
                Map.of("ad", "Ali Veli", "eposta", "ali@example.com"),
                Map.of("ad", "Ayşe Yılmaz", "eposta", "ayse@example.com")));
        Map<String, Object> guncel = imzaService.zarfGuncelle(S, admin.getId(), zarfId, guncelle);
        assertEquals("Yeni Başlık", ((Map<String, Object>) guncel.get("zarf")).get("baslik"));
        assertEquals(2, katilimciRepository.countByZarfId(zarfId));

        // Gonder
        Map<String, Object> gonder = imzaService.zarfGonder(S, admin.getId(), zarfId);
        assertEquals("GONDERILDI", ((Map<String, Object>) gonder.get("zarf")).get("durum"));
        List<Map<String, Object>> gonderilenKat = (List<Map<String, Object>>) gonder.get("katilimcilar");
        assertTrue(String.valueOf(gonderilenKat.get(0).get("imzaLinki")).startsWith("/imza/"));
        assertEquals("GONDERILDI", gonderilenKat.get(0).get("durum"));
        assertTrue(((List<Map<String, Object>>) gonder.get("olaylar")).stream()
                .anyMatch(o -> "GONDERILDI".equals(o.get("tur"))));

        // Gonderilmis zarf ikinci kez gonderilemez / guncellenemez
        assertThrows(BusinessException.class, () -> imzaService.zarfGonder(S, admin.getId(), zarfId));
        assertThrows(BusinessException.class, () -> imzaService.zarfGuncelle(S, admin.getId(), zarfId, guncelle));

        ImzaKatilimci k1 = katilimciRepository.findByZarfIdOrderBySiraAscIdAsc(zarfId).get(0);
        ImzaKatilimci k2 = katilimciRepository.findByZarfIdOrderBySiraAscIdAsc(zarfId).get(1);
        String token1 = k1.getToken();
        String token2 = k2.getToken();
        assertNotNull(token1);
        assertNotNull(token2);
        assertNotEquals(token1, token2);
        assertNotNull(k1.getTokenGecerlilik());

        // Public GET: sadece kendi verisi
        Map<String, Object> pub = imzaService.publicDetay(token1);
        assertEquals(Boolean.TRUE, pub.get("imzalanabilir"));
        assertNull(pub.get("durumMesaji"));
        Map<String, Object> pubKat = (Map<String, Object>) pub.get("katilimci");
        assertEquals("Ali Veli", pubKat.get("ad"));
        assertEquals("ali@example.com", pubKat.get("eposta"));
        String pubJson = pub.toString();
        assertFalse(pubJson.contains("ayse@example.com"), "Diğer katılımcının e-postası sızmamalı");

        // Public belge içeriği
        ImzaService.BelgeDosyasi dosya = imzaService.publicBelge(token1);
        assertArrayEquals(belgeIcerik, dosya.icerik());
        assertEquals("text/plain", dosya.contentType());
        assertEquals("sozlesme.txt", dosya.dosyaAdi());

        // KVKK onayı zorunlu
        Map<String, Object> imzaBody = new LinkedHashMap<>();
        imzaBody.put("imzaGorseli", imzaDataUrl());
        imzaBody.put("kvkkOnay", false);
        BusinessException kvkkEx = assertThrows(BusinessException.class, () ->
                imzaService.publicImzala(token1, imzaBody, "10.0.0.1"));
        assertEquals("KVKK onayı zorunludur", kvkkEx.getMessage());

        // İlk katılımcı imzalar
        imzaBody.put("kvkkOnay", true);
        Map<String, Object> imzala1 = imzaService.publicImzala(token1, imzaBody, "10.0.0.1");
        assertEquals(Boolean.FALSE, imzala1.get("tamamlandi"));
        assertEquals("IMZALADI", ((Map<String, Object>) imzala1.get("katilimci")).get("durum"));
        assertNotNull(((Map<String, Object>) imzala1.get("katilimci")).get("imzaHash"));
        ImzaKatilimci k1Sonra = katilimciRepository.findById(k1.getId()).orElseThrow();
        assertEquals("IMZALADI", k1Sonra.getDurum());
        assertEquals("10.0.0.1", k1Sonra.getImzaIp());
        assertEquals(64, k1Sonra.getImzaHash().length());
        assertNotNull(k1Sonra.getImzaDosya());
        assertNotNull(k1Sonra.getImzaZamani());
        assertEquals("GONDERILDI", zarfRepository.findById(zarfId).orElseThrow().getDurum());

        // Aynı token ikinci kez imzalayamaz
        BusinessException tekrar = assertThrows(BusinessException.class, () ->
                imzaService.publicImzala(token1, imzaBody, "10.0.0.1"));
        assertEquals("Bu belge daha önce imzalandı", tekrar.getMessage());

        // GET artık imzalanabilir false
        Map<String, Object> pubSonra = imzaService.publicDetay(token1);
        assertEquals(Boolean.FALSE, pubSonra.get("imzalanabilir"));
        assertEquals("Bu belge daha önce imzalandı", pubSonra.get("durumMesaji"));

        // İkinci katılımcı imzalayınca zarf tamamlanır
        Map<String, Object> imzala2 = imzaService.publicImzala(token2, imzaBody, "10.0.0.2");
        assertEquals(Boolean.TRUE, imzala2.get("tamamlandi"));
        var zarfSon = zarfRepository.findById(zarfId).orElseThrow();
        assertEquals("TAMAMLANDI", zarfSon.getDurum());
        assertNotNull(zarfSon.getTamamlanmaTarihi());
        assertTrue(olayRepository.findByZarfIdAndSirketIdOrderByOlusturmaTarihiAscIdAsc(zarfId, S).stream()
                .anyMatch(o -> "TAMAMLANDI".equals(o.getTur())));
        assertTrue(olayRepository.findByZarfIdAndSirketIdOrderByOlusturmaTarihiAscIdAsc(zarfId, S).stream()
                .anyMatch(o -> "IMZALANDI".equals(o.getTur())));

        // Tamamlanan zarf iptal edilemez / silinemez
        assertThrows(BusinessException.class, () -> imzaService.zarfIptal(S, admin.getId(), zarfId));
        assertThrows(BusinessException.class, () -> imzaService.zarfSil(S, admin.getId(), zarfId));

        // Ozet sayimlari
        Map<String, Object> ozet = imzaService.ozet(S);
        assertTrue(((Number) ozet.get("tamamlanan")).longValue() >= 1);
        assertTrue(((Number) ozet.get("toplam")).longValue() >= 1);
    }

    @Test
    @SuppressWarnings("unchecked")
    void imzaReddetmeIptalVeTaslakSilmeAkilari() {
        Kullanici admin = kullanici("Imza Red", "ADMIN", S);
        Long belgeId = belgeYukle(admin.getId(), "red.txt", "İçerik".getBytes(StandardCharsets.UTF_8),
                "text/plain", null);

        // Taslak silme
        Map<String, Object> taslakDetay = imzaService.zarfOlustur(S, admin.getId(), zarfBody(belgeId, null));
        Long silinecekId = zarfIdOf(taslakDetay);
        Map<String, Object> sil = imzaService.zarfSil(S, admin.getId(), silinecekId);
        assertEquals("SILINDI", sil.get("durum"));
        assertTrue(zarfRepository.findById(silinecekId).isEmpty());
        assertEquals(0, katilimciRepository.countByZarfId(silinecekId));
        assertTrue(olayRepository.findByZarfIdAndSirketIdOrderByOlusturmaTarihiAscIdAsc(silinecekId, S).isEmpty());

        // Reddetme akışı
        Map<String, Object> detay = imzaService.zarfOlustur(S, admin.getId(), zarfBody(belgeId, null));
        Long zarfId = zarfIdOf(detay);
        imzaService.zarfGonder(S, admin.getId(), zarfId);
        ImzaKatilimci k1 = katilimciRepository.findByZarfIdOrderBySiraAscIdAsc(zarfId).get(0);
        Map<String, Object> red = imzaService.publicReddet(k1.getToken(), Map.of("neden", "Şartlar uygun değil"), "10.0.0.3");
        assertEquals(Boolean.TRUE, red.get("reddedildi"));
        assertEquals("REDDETTI", ((Map<String, Object>) red.get("katilimci")).get("durum"));
        var zarf = zarfRepository.findById(zarfId).orElseThrow();
        assertEquals("REDDEDILDI", zarf.getDurum());
        assertNotNull(zarf.getTamamlanmaTarihi());
        assertEquals("Şartlar uygun değil", katilimciRepository.findById(k1.getId()).orElseThrow().getRedNedeni());
        assertTrue(olayRepository.findByZarfIdAndSirketIdOrderByOlusturmaTarihiAscIdAsc(zarfId, S).stream()
                .anyMatch(o -> "REDDEDILDI".equals(o.getTur())));

        Map<String, Object> pub = imzaService.publicDetay(k1.getToken());
        assertEquals(Boolean.FALSE, pub.get("imzalanabilir"));
        assertEquals("Belge reddedildi", pub.get("durumMesaji"));
        assertThrows(BusinessException.class, () ->
                imzaService.publicImzala(k1.getToken(), Map.of("kvkkOnay", true, "imzaGorseli", imzaDataUrl()), "ip"));
        assertThrows(BusinessException.class, () ->
                imzaService.publicReddet(k1.getToken(), Map.of("neden", "x"), "ip"));

        // İptal akışı (GONDERILDI -> IPTAL), katılımcı durumu korunur
        Map<String, Object> d2 = imzaService.zarfOlustur(S, admin.getId(), zarfBody(belgeId, null));
        Long zarfId2 = zarfIdOf(d2);
        // Taslakken de iptal edilebilir
        Map<String, Object> iptalTaslak = imzaService.zarfIptal(S, admin.getId(), zarfId2);
        assertEquals("IPTAL", ((Map<String, Object>) iptalTaslak.get("zarf")).get("durum"));
        assertThrows(BusinessException.class, () -> imzaService.zarfIptal(S, admin.getId(), zarfId2));

        Map<String, Object> d3 = imzaService.zarfOlustur(S, admin.getId(), zarfBody(belgeId, null));
        Long zarfId3 = zarfIdOf(d3);
        imzaService.zarfGonder(S, admin.getId(), zarfId3);
        Map<String, Object> iptal = imzaService.zarfIptal(S, admin.getId(), zarfId3);
        assertEquals("IPTAL", ((Map<String, Object>) iptal.get("zarf")).get("durum"));
        assertEquals("GONDERILDI", katilimciRepository.findByZarfIdOrderBySiraAscIdAsc(zarfId3).get(0).getDurum());
        ImzaKatilimci k3 = katilimciRepository.findByZarfIdOrderBySiraAscIdAsc(zarfId3).get(0);
        Map<String, Object> pubIptal = imzaService.publicDetay(k3.getToken());
        assertEquals(Boolean.FALSE, pubIptal.get("imzalanabilir"));
        assertEquals("Zarf iptal edildi", pubIptal.get("durumMesaji"));
        assertThrows(BusinessException.class, () ->
                imzaService.publicImzala(k3.getToken(), Map.of("kvkkOnay", true, "imzaGorseli", imzaDataUrl()), "ip"));
        assertThrows(BusinessException.class, () -> imzaService.zarfGonder(S, admin.getId(), zarfId3));
    }

    @Test
    void imzaSureDolumuGorselDogrulamasiVeTokenGuvenligi() {
        Kullanici admin = kullanici("Imza Sure", "ADMIN", S);
        Long belgeId = belgeYukle(admin.getId(), "sure.txt", "içerik".getBytes(StandardCharsets.UTF_8),
                "text/plain", null);

        // Süresi geçmiş zarf
        Map<String, Object> detay = imzaService.zarfOlustur(S, admin.getId(),
                zarfBody(belgeId, LocalDateTime.now().minusDays(1).withNano(0).toString()));
        Long zarfId = zarfIdOf(detay);
        imzaService.zarfGonder(S, admin.getId(), zarfId);
        ImzaKatilimci k1 = katilimciRepository.findByZarfIdOrderBySiraAscIdAsc(zarfId).get(0);
        Map<String, Object> pub = imzaService.publicDetay(k1.getToken());
        assertEquals(Boolean.FALSE, pub.get("imzalanabilir"));
        assertEquals("İmza süresi doldu", pub.get("durumMesaji"));
        BusinessException sureEx = assertThrows(BusinessException.class, () ->
                imzaService.publicImzala(k1.getToken(),
                        Map.of("kvkkOnay", true, "imzaGorseli", imzaDataUrl()), "ip"));
        assertEquals("İmza süresi doldu", sureEx.getMessage());
        assertThrows(BusinessException.class, () ->
                imzaService.publicReddet(k1.getToken(), Map.of("neden", "x"), "ip"));

        // Geçersiz token
        assertThrows(ResourceNotFoundException.class, () -> imzaService.publicDetay("bilinmeyen-token"));
        assertThrows(ResourceNotFoundException.class, () -> imzaService.publicBelge("bilinmeyen-token"));

        // Taslak zarf public belge göstermez
        Map<String, Object> taslak = imzaService.zarfOlustur(S, admin.getId(), zarfBody(belgeId, null));
        Long taslakId = zarfIdOf(taslak);
        // Token atanana kadar public erişim yok; token enjekte edip taslak zarfın belgesi kapalı mı test et
        ImzaKatilimci taslakKat = katilimciRepository.findByZarfIdOrderBySiraAscIdAsc(taslakId).get(0);
        taslakKat.setToken("taslak-token-" + System.nanoTime());
        katilimciRepository.save(taslakKat);
        assertThrows(ResourceNotFoundException.class, () -> imzaService.publicBelge(taslakKat.getToken()));

        // Görsel doğrulama: geçersiz format / küçük boyut / sihirli bayt
        Map<String, Object> d2 = imzaService.zarfOlustur(S, admin.getId(), zarfBody(belgeId, null));
        Long zarfId2 = zarfIdOf(d2);
        imzaService.zarfGonder(S, admin.getId(), zarfId2);
        ImzaKatilimci k2 = katilimciRepository.findByZarfIdOrderBySiraAscIdAsc(zarfId2).get(0);
        assertThrows(BusinessException.class, () -> imzaService.publicImzala(k2.getToken(),
                Map.of("kvkkOnay", true, "imzaGorseli", "data:text/plain;base64,SGVsbG8="), "ip"));
        assertThrows(BusinessException.class, () -> imzaService.publicImzala(k2.getToken(),
                Map.of("kvkkOnay", true, "imzaGorseli", "data:image/png;base64,"
                        + Base64.getEncoder().encodeToString(new byte[]{1, 2, 3})), "ip"));
        byte[] buyuk = new byte[6000];
        buyuk[0] = 0x01;
        String yanlisMagic = "data:image/png;base64," + Base64.getEncoder().encodeToString(buyuk);
        assertThrows(BusinessException.class, () -> imzaService.publicImzala(k2.getToken(),
                Map.of("kvkkOnay", true, "imzaGorseli", yanlisMagic), "ip"));
    }

    @Test
    @SuppressWarnings("unchecked")
    void imzaTenantIzolasyonuVeListeFiltreleri() {
        Kullanici admin = kullanici("Imza Tenant Admin", "ADMIN", S);
        Kullanici yabanci = kullanici("Yabanci Admin", "ADMIN", BASKA_S);
        Long belgeId = belgeYukle(admin.getId(), "tenant.txt", "içerik".getBytes(StandardCharsets.UTF_8),
                "text/plain", null);

        Map<String, Object> detay = imzaService.zarfOlustur(S, admin.getId(), zarfBody(belgeId, null));
        Long zarfId = zarfIdOf(detay);

        // Başka şirket kullanıcısı zarfı göremez
        assertThrows(ResourceNotFoundException.class, () -> imzaService.zarfDetay(BASKA_S, yabanci.getId(), zarfId));
        assertThrows(ResourceNotFoundException.class, () -> imzaService.zarfSil(BASKA_S, yabanci.getId(), zarfId));
        assertThrows(ResourceNotFoundException.class, () -> imzaService.zarfGonder(BASKA_S, yabanci.getId(), zarfId));

        // Başka şirketin belgesiyle zarf oluşturulamaz
        BusinessException belgeEx = assertThrows(BusinessException.class, () ->
                imzaService.zarfOlustur(BASKA_S, yabanci.getId(), zarfBody(belgeId, null)));
        assertEquals("Belge bulunamadı veya bu şirkete ait değil", belgeEx.getMessage());

        // Başka şirket özeti etkilenmez
        assertEquals(0, ((Number) imzaService.ozet(BASKA_S).get("toplam")).longValue());
        assertEquals(1, ((Number) imzaService.ozet(S).get("toplam")).longValue());

        // Liste + filtre + arama
        Map<String, Object> liste = imzaService.zarflar(S, "TASLAK", "Sözleşme", 0, 20);
        assertEquals(1L, ((Number) liste.get("totalElements")).longValue());
        List<Map<String, Object>> content = (List<Map<String, Object>>) liste.get("content");
        assertEquals("Sözleşme İmzası", content.get(0).get("baslik"));
        assertEquals("tenant.txt", content.get(0).get("belgeAd"));
        assertEquals(2, ((Number) content.get(0).get("katilimciSayisi")).intValue());
        assertEquals(0, ((Number) content.get(0).get("imzalananSayisi")).intValue());

        // Belge adına göre arama
        Map<String, Object> belgeArama = imzaService.zarflar(S, null, "tenant.txt", 0, 20);
        assertEquals(1L, ((Number) belgeArama.get("totalElements")).longValue());
        Map<String, Object> bosArama = imzaService.zarflar(S, null, "olmayan-belge", 0, 20);
        assertEquals(0L, ((Number) bosArama.get("totalElements")).longValue());

        // Eksik/hatalı doğrulamalar
        assertThrows(BusinessException.class, () -> imzaService.zarfOlustur(S, admin.getId(),
                Map.of("belgeId", belgeId)));
        assertThrows(BusinessException.class, () -> imzaService.zarfOlustur(S, admin.getId(),
                Map.of("baslik", "X", "belgeId", belgeId, "katilimcilar", List.of())));
        assertThrows(BusinessException.class, () -> imzaService.zarfOlustur(S, admin.getId(),
                Map.of("baslik", "X", "belgeId", belgeId,
                        "katilimcilar", List.of(Map.of("ad", "Sadece Ad")))));
    }
}
