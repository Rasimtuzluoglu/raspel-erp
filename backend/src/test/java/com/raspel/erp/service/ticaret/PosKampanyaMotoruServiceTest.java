package com.raspel.erp.service.ticaret;

import com.raspel.erp.config.security.JwtUtil;
import com.raspel.erp.dto.ticaret.PosAyarDTO;
import com.raspel.erp.dto.ticaret.PosKampanyaDTO;
import com.raspel.erp.dto.ticaret.PosKampanyaHesaplamaDTO;
import com.raspel.erp.dto.ticaret.PosKampanyaHesaplamaIstek;
import com.raspel.erp.dto.ticaret.YoneticiOnayDTO;
import com.raspel.erp.dto.ticaret.YoneticiOnayIstek;
import com.raspel.erp.entity.envanter.Stok;
import com.raspel.erp.entity.sistem.Kullanici;
import com.raspel.erp.entity.ticaret.HediyeCeki;
import com.raspel.erp.entity.ticaret.PosAyar;
import com.raspel.erp.entity.ticaret.PosKampanya;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.repository.envanter.StokRepository;
import com.raspel.erp.repository.sistem.KullaniciRepository;
import com.raspel.erp.repository.sistem.SirketRepository;
import com.raspel.erp.repository.ticaret.PosAyarRepository;
import com.raspel.erp.repository.ticaret.PosKampanyaRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PosKampanyaMotoruServiceTest {

    @Mock private PosKampanyaRepository posKampanyaRepository;
    @Mock private PosAyarRepository posAyarRepository;
    @Mock private StokRepository stokRepository;
    @Mock private HediyeCekiService hediyeCekiService;
    @Mock private KullaniciRepository kullaniciRepository;
    @Mock private SirketRepository sirketRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private JwtUtil jwtUtil;
    @Mock private MusteriSegmentService musteriSegmentService;
    @InjectMocks private PosKampanyaMotoruService service;

    private Stok stok(Long id, String ad, String kategori, String marka) {
        return Stok.builder().id(id).ad(ad).kategori(kategori).marka(marka).sirketId(1L).build();
    }

    private PosKampanyaHesaplamaIstek.Kalem kalem(Long stokId, String adet, String fiyat) {
        return PosKampanyaHesaplamaIstek.Kalem.builder()
                .stokId(stokId).adet(new BigDecimal(adet)).birimFiyat(new BigDecimal(fiyat)).build();
    }

    private PosKampanya kampanya(Long id, String tur, String kapsam, String hedef, String deger) {
        return PosKampanya.builder().id(id).sirketId(1L).ad("Kampanya " + id)
                .tur(tur).kapsamTuru(kapsam).hedefDeger(hedef)
                .deger(deger != null ? new BigDecimal(deger) : null)
                .oncelik(100).birlesebilir(true).aktif(true).build();
    }

    @Test
    void segmentHedefliKampanyaUygunOlmayanMusteriyeUygulanmaz() {
        when(stokRepository.findAllById(any())).thenReturn(List.of(stok(1L, "Kalem", "Gida", "M")));
        PosKampanya k = kampanya(10L, "YUZDE", "TUM_SEPET", null, "10");
        k.setHedefSegment("SADIK_MUSTERI");
        when(posKampanyaRepository.findBySirketIdAndAktifTrueOrderByOncelikDescIdAsc(1L)).thenReturn(List.of(k));
        when(musteriSegmentService.uygunMu(1L, 7L, "SADIK_MUSTERI")).thenReturn(false);

        PosKampanyaHesaplamaDTO sonuc = service.hesapla(1L, PosKampanyaHesaplamaIstek.builder()
                .cariHesapId(7L).kalemler(List.of(kalem(1L, "2", "100"))).build());

        assertEquals(0, sonuc.getKampanyaIndirimi().compareTo(BigDecimal.ZERO));
        assertEquals(0, sonuc.getGenelToplam().compareTo(new BigDecimal("200.00")));
    }

    @Test
    void segmentHedefliKampanyaUygunMusteriyeUygulanir() {
        when(stokRepository.findAllById(any())).thenReturn(List.of(stok(1L, "Kalem", "Gida", "M")));
        PosKampanya k = kampanya(10L, "YUZDE", "TUM_SEPET", null, "10");
        k.setHedefSegment("SADIK_MUSTERI");
        when(posKampanyaRepository.findBySirketIdAndAktifTrueOrderByOncelikDescIdAsc(1L)).thenReturn(List.of(k));
        when(musteriSegmentService.uygunMu(1L, 7L, "SADIK_MUSTERI")).thenReturn(true);

        PosKampanyaHesaplamaDTO sonuc = service.hesapla(1L, PosKampanyaHesaplamaIstek.builder()
                .cariHesapId(7L).kalemler(List.of(kalem(1L, "2", "100"))).build());

        assertEquals(0, sonuc.getKampanyaIndirimi().compareTo(new BigDecimal("20.00")));
        assertEquals(0, sonuc.getGenelToplam().compareTo(new BigDecimal("180.00")));
    }

    @Test
    void yuzdeTumSepet_indirimiHesaplar() {
        when(stokRepository.findAllById(any())).thenReturn(List.of(stok(1L, "Kalem", "Gida", "M")));
        when(posKampanyaRepository.findBySirketIdAndAktifTrueOrderByOncelikDescIdAsc(1L))
                .thenReturn(List.of(kampanya(10L, "YUZDE", "TUM_SEPET", null, "10")));

        PosKampanyaHesaplamaDTO sonuc = service.hesapla(1L, PosKampanyaHesaplamaIstek.builder()
                .kalemler(List.of(kalem(1L, "2", "100"))).build());

        assertEquals(0, sonuc.getAraToplam().compareTo(new BigDecimal("200.00")));
        assertEquals(0, sonuc.getKampanyaIndirimi().compareTo(new BigDecimal("20.00")));
        assertEquals(0, sonuc.getGenelToplam().compareTo(new BigDecimal("180.00")));
        assertEquals(1, sonuc.getKampanyalar().size());
        assertEquals(10L, sonuc.getKampanyalar().get(0).getId());
    }

    @Test
    void urunKapsami_sadeceEslesenSatiraUygulanir() {
        when(stokRepository.findAllById(any())).thenReturn(List.of(
                stok(1L, "Kalem A", "Gida", "M"), stok(2L, "Kalem B", "Gida", "M")));
        when(posKampanyaRepository.findBySirketIdAndAktifTrueOrderByOncelikDescIdAsc(1L))
                .thenReturn(List.of(kampanya(10L, "YUZDE", "URUN", "1", "10")));

        PosKampanyaHesaplamaDTO sonuc = service.hesapla(1L, PosKampanyaHesaplamaIstek.builder()
                .kalemler(List.of(kalem(1L, "1", "100"), kalem(2L, "1", "100"))).build());

        assertEquals(0, sonuc.getKampanyaIndirimi().compareTo(new BigDecimal("10.00")));
        assertEquals(0, sonuc.getSatirIndirimleri().get(0).getKampanyaIndirimi().compareTo(new BigDecimal("10.00")));
        assertEquals(0, sonuc.getSatirIndirimleri().get(1).getKampanyaIndirimi().compareTo(BigDecimal.ZERO));
    }

    @Test
    void kategoriKapsami_yalnizEslesenKategoriyeUygulanir() {
        when(stokRepository.findAllById(any())).thenReturn(List.of(
                stok(1L, "Ekmek", "Gida", "M"), stok(2L, "Vida", "Yapi", "M")));
        when(posKampanyaRepository.findBySirketIdAndAktifTrueOrderByOncelikDescIdAsc(1L))
                .thenReturn(List.of(kampanya(10L, "TUTAR", "KATEGORI", "Gida", "15")));

        PosKampanyaHesaplamaDTO sonuc = service.hesapla(1L, PosKampanyaHesaplamaIstek.builder()
                .kalemler(List.of(kalem(1L, "1", "100"), kalem(2L, "1", "100"))).build());

        assertEquals(0, sonuc.getKampanyaIndirimi().compareTo(new BigDecimal("15.00")));
        assertEquals(0, sonuc.getGenelToplam().compareTo(new BigDecimal("185.00")));
    }

    @Test
    void markaKapsami_eslesenMarkayaUygulanir() {
        when(stokRepository.findAllById(any())).thenReturn(List.of(stok(1L, "Kalem", "Gida", "MarkaX")));
        when(posKampanyaRepository.findBySirketIdAndAktifTrueOrderByOncelikDescIdAsc(1L))
                .thenReturn(List.of(kampanya(10L, "YUZDE", "MARKA", "MarkaX", "25")));

        PosKampanyaHesaplamaDTO sonuc = service.hesapla(1L, PosKampanyaHesaplamaIstek.builder()
                .kalemler(List.of(kalem(1L, "2", "50"))).build());

        assertEquals(0, sonuc.getKampanyaIndirimi().compareTo(new BigDecimal("25.00")));
    }

    @Test
    void alXodeY_enUcuzBirimleriBedavaYapar() {
        when(stokRepository.findAllById(any())).thenReturn(List.of(
                stok(1L, "A", "Gida", "M"), stok(2L, "B", "Gida", "M"), stok(3L, "C", "Gida", "M")));
        PosKampanya k = PosKampanya.builder().id(10L).sirketId(1L).ad("3 Al 2 Öde")
                .tur("AL_X_ODE_Y").kapsamTuru("TUM_SEPET").alAdet(3).odeAdet(2)
                .oncelik(100).birlesebilir(true).aktif(true).build();
        when(posKampanyaRepository.findBySirketIdAndAktifTrueOrderByOncelikDescIdAsc(1L)).thenReturn(List.of(k));

        PosKampanyaHesaplamaDTO sonuc = service.hesapla(1L, PosKampanyaHesaplamaIstek.builder()
                .kalemler(List.of(kalem(1L, "1", "100"), kalem(2L, "1", "60"), kalem(3L, "1", "80"))).build());

        // 3 urunden 1 en ucuz (60) bedava.
        assertEquals(0, sonuc.getKampanyaIndirimi().compareTo(new BigDecimal("60.00")));
        assertEquals(0, sonuc.getGenelToplam().compareTo(new BigDecimal("180.00")));
    }

    @Test
    void oncelik_veBirlesebilirlik_kurallariUygulanir() {
        when(stokRepository.findAllById(any())).thenReturn(List.of(stok(1L, "Kalem", "Gida", "M")));
        PosKampanya ust = PosKampanya.builder().id(1L).sirketId(1L).ad("Öncelikli")
                .tur("YUZDE").kapsamTuru("TUM_SEPET").deger(new BigDecimal("10"))
                .oncelik(200).birlesebilir(false).aktif(true).build();
        PosKampanya alt = PosKampanya.builder().id(2L).sirketId(1L).ad("Birleşmez")
                .tur("YUZDE").kapsamTuru("TUM_SEPET").deger(new BigDecimal("20"))
                .oncelik(100).birlesebilir(true).aktif(true).build();
        when(posKampanyaRepository.findBySirketIdAndAktifTrueOrderByOncelikDescIdAsc(1L))
                .thenReturn(List.of(ust, alt));

        PosKampanyaHesaplamaDTO sonuc = service.hesapla(1L, PosKampanyaHesaplamaIstek.builder()
                .kalemler(List.of(kalem(1L, "1", "100"))).build());

        assertEquals(1, sonuc.getKampanyalar().size());
        assertEquals(1L, sonuc.getKampanyalar().get(0).getId());
        assertEquals(0, sonuc.getKampanyaIndirimi().compareTo(new BigDecimal("10.00")));
    }

    @Test
    void birlesebilirKampanyalarArdisikKalanTutaraUygulanir() {
        when(stokRepository.findAllById(any())).thenReturn(List.of(stok(1L, "Kalem", "Gida", "M")));
        PosKampanya ust = PosKampanya.builder().id(1L).sirketId(1L).ad("A")
                .tur("YUZDE").kapsamTuru("TUM_SEPET").deger(new BigDecimal("10"))
                .oncelik(200).birlesebilir(true).aktif(true).build();
        PosKampanya alt = PosKampanya.builder().id(2L).sirketId(1L).ad("B")
                .tur("YUZDE").kapsamTuru("TUM_SEPET").deger(new BigDecimal("20"))
                .oncelik(100).birlesebilir(true).aktif(true).build();
        when(posKampanyaRepository.findBySirketIdAndAktifTrueOrderByOncelikDescIdAsc(1L))
                .thenReturn(List.of(ust, alt));

        PosKampanyaHesaplamaDTO sonuc = service.hesapla(1L, PosKampanyaHesaplamaIstek.builder()
                .kalemler(List.of(kalem(1L, "1", "100"))).build());

        // 100 -> %10 = 10; kalan 90 -> %20 = 18; toplam 28.
        assertEquals(2, sonuc.getKampanyalar().size());
        assertEquals(0, sonuc.getKampanyaIndirimi().compareTo(new BigDecimal("28.00")));
        assertEquals(0, sonuc.getGenelToplam().compareTo(new BigDecimal("72.00")));
    }

    @Test
    void kupon_koduEslesinceKampanyaUygulanir() {
        when(stokRepository.findAllById(any())).thenReturn(List.of(stok(1L, "Kalem", "Gida", "M")));
        PosKampanya kuponlu = PosKampanya.builder().id(5L).sirketId(1L).ad("Kupon 10")
                .tur("YUZDE").kapsamTuru("TUM_SEPET").deger(new BigDecimal("10"))
                .kuponKodu("INDIRIM10").oncelik(100).birlesebilir(true).aktif(true).build();
        when(posKampanyaRepository.findBySirketIdAndAktifTrueOrderByOncelikDescIdAsc(1L))
                .thenReturn(List.of(kuponlu));

        PosKampanyaHesaplamaDTO eslesen = service.hesapla(1L, PosKampanyaHesaplamaIstek.builder()
                .kalemler(List.of(kalem(1L, "1", "100"))).kuponKodu("indirim10").build());
        assertEquals(0, eslesen.getKampanyaIndirimi().compareTo(new BigDecimal("10.00")));
        assertTrue(eslesen.getKupon().isGecerli());
        assertTrue(eslesen.getKupon().isUygulandi());

        PosKampanyaHesaplamaDTO yanlis = service.hesapla(1L, PosKampanyaHesaplamaIstek.builder()
                .kalemler(List.of(kalem(1L, "1", "100"))).kuponKodu("YANLIS").build());
        assertEquals(0, yanlis.getKampanyaIndirimi().compareTo(BigDecimal.ZERO));
        assertFalse(yanlis.getKupon().isGecerli());
        assertFalse(yanlis.getKupon().isUygulandi());

        PosKampanyaHesaplamaDTO kupsuz = service.hesapla(1L, PosKampanyaHesaplamaIstek.builder()
                .kalemler(List.of(kalem(1L, "1", "100"))).build());
        assertEquals(0, kupsuz.getKampanyaIndirimi().compareTo(BigDecimal.ZERO));
        assertNull(kupsuz.getKupon());
    }

    @Test
    void hediyeCeki_kalanBakiyeVeOdenecekTutarlaSinirlanir() {
        when(stokRepository.findAllById(any())).thenReturn(List.of(stok(1L, "Kalem", "Gida", "M")));
        when(posKampanyaRepository.findBySirketIdAndAktifTrueOrderByOncelikDescIdAsc(1L)).thenReturn(List.of());
        HediyeCeki cek = HediyeCeki.builder().id(3L).sirketId(1L).kod("GC1")
                .tutar(new BigDecimal("100")).kalanTutar(new BigDecimal("30")).aktif(true).build();
        when(hediyeCekiService.dogrulaDetay("GC1", 1L))
                .thenReturn(new HediyeCekiService.Dogrulama(cek, null));

        PosKampanyaHesaplamaDTO sonuc = service.hesapla(1L, PosKampanyaHesaplamaIstek.builder()
                .kalemler(List.of(kalem(1L, "1", "100")))
                .manuelIndirim(new BigDecimal("20")).hediyeCekiKodu("gc1").build());

        assertEquals(0, sonuc.getManuelIndirim().compareTo(new BigDecimal("20.00")));
        assertEquals(0, sonuc.getHediyeCekiTutari().compareTo(new BigDecimal("30.00")));
        assertEquals(0, sonuc.getGenelToplam().compareTo(new BigDecimal("50.00")));
        assertTrue(sonuc.getHediyeCeki().isGecerli());
    }

    @Test
    void hediyeCeki_gecersizseUygulanmazVeMesajDoner() {
        when(stokRepository.findAllById(any())).thenReturn(List.of(stok(1L, "Kalem", "Gida", "M")));
        when(posKampanyaRepository.findBySirketIdAndAktifTrueOrderByOncelikDescIdAsc(1L)).thenReturn(List.of());
        when(hediyeCekiService.dogrulaDetay("YOK", 1L))
                .thenReturn(new HediyeCekiService.Dogrulama(null, "Hediye çeki bulunamadı: YOK"));

        PosKampanyaHesaplamaDTO sonuc = service.hesapla(1L, PosKampanyaHesaplamaIstek.builder()
                .kalemler(List.of(kalem(1L, "1", "100"))).hediyeCekiKodu("YOK").build());

        assertEquals(0, sonuc.getHediyeCekiTutari().compareTo(BigDecimal.ZERO));
        assertFalse(sonuc.getHediyeCeki().isGecerli());
        assertEquals(0, sonuc.getGenelToplam().compareTo(new BigDecimal("100.00")));
    }

    @Test
    void yoneticiOnayEsigi_varsayilanTutarVeYuzdeyeGoreHesaplanir() {
        when(stokRepository.findAllById(any())).thenReturn(List.of(stok(1L, "Kalem", "Gida", "M")));
        when(posKampanyaRepository.findBySirketIdAndAktifTrueOrderByOncelikDescIdAsc(1L)).thenReturn(List.of());

        PosKampanyaHesaplamaDTO dusuk = service.hesapla(1L, PosKampanyaHesaplamaIstek.builder()
                .kalemler(List.of(kalem(1L, "1", "100"))).manuelIndirim(new BigDecimal("15")).build());
        assertFalse(dusuk.isYoneticiOnayiGerekli());
        assertEquals(0, dusuk.getManuelIndirimOrani().compareTo(new BigDecimal("15.00")));

        PosKampanyaHesaplamaDTO yuksek = service.hesapla(1L, PosKampanyaHesaplamaIstek.builder()
                .kalemler(List.of(kalem(1L, "1", "100"))).manuelIndirim(new BigDecimal("25")).build());
        assertTrue(yuksek.isYoneticiOnayiGerekli());
        assertEquals(0, yuksek.getYoneticiOnayEsigiTutar().compareTo(new BigDecimal("100.00")));
        assertEquals(0, yuksek.getYoneticiOnayEsigiYuzde().compareTo(new BigDecimal("20.00")));
    }

    @Test
    void yoneticiOnayEsigi_ozelTutarAyariylaCalisir() {
        when(stokRepository.findAllById(any())).thenReturn(List.of(stok(1L, "Kalem", "Gida", "M")));
        when(posKampanyaRepository.findBySirketIdAndAktifTrueOrderByOncelikDescIdAsc(1L)).thenReturn(List.of());
        when(posAyarRepository.findById(1L)).thenReturn(Optional.of(PosAyar.builder()
                .sirketId(1L).yoneticiOnayEsigiTutar(new BigDecimal("10.00"))
                .yoneticiOnayEsigiYuzde(BigDecimal.ZERO).build()));

        PosKampanyaHesaplamaDTO sonuc = service.hesapla(1L, PosKampanyaHesaplamaIstek.builder()
                .kalemler(List.of(kalem(1L, "1", "1000"))).manuelIndirim(new BigDecimal("12")).build());

        assertTrue(sonuc.isYoneticiOnayiGerekli());
    }

    @Test
    void yoneticiOnayla_adminSifresiyleTokenUretir() {
        Kullanici admin = Kullanici.builder().id(5L).username("mudur").password("hash")
                .displayName("Müdür").role("ADMIN").active(true).sirketId(1L).build();
        when(kullaniciRepository.findByUsername("mudur")).thenReturn(Optional.of(admin));
        when(passwordEncoder.matches("Sifre123!", "hash")).thenReturn(true);
        when(jwtUtil.generateToken(eq(admin), eq(1L), any(), anyLong())).thenReturn("ONAY-TOKEN");

        YoneticiOnayDTO sonuc = service.yoneticiOnayla(1L, YoneticiOnayIstek.builder()
                .kullaniciAdi("mudur").sifre("Sifre123!").build());

        assertEquals("ONAY-TOKEN", sonuc.getOnayToken());
        assertEquals(5L, sonuc.getKullaniciId());
        assertEquals("Müdür", sonuc.getKullaniciAd());
        assertEquals(300, sonuc.getGecerlilikSaniye());
    }

    @Test
    void yoneticiOnayla_yanlisSifreVeyaAdminOlmayanReddedilir() {
        Kullanici kasiyer = Kullanici.builder().id(6L).username("kasiyer").password("hash")
                .role("USER").active(true).sirketId(1L).build();
        when(kullaniciRepository.findByUsername("kasiyer")).thenReturn(Optional.of(kasiyer));

        assertThrows(BusinessException.class, () -> service.yoneticiOnayla(1L,
                YoneticiOnayIstek.builder().kullaniciAdi("kasiyer").sifre("x").build()));
        verify(jwtUtil, never()).generateToken(any(), anyLong(), any(), anyLong());
    }

    @Test
    void yoneticiOnayiDogrula_tokenSirketVeAdminKontroluYapar() {
        Kullanici admin = Kullanici.builder().id(5L).username("mudur").role("ADMIN")
                .active(true).sirketId(1L).build();
        when(jwtUtil.validateToken("GECERLI")).thenReturn(true);
        when(jwtUtil.getSirketIdFromToken("GECERLI")).thenReturn(1L);
        when(jwtUtil.getUserIdFromToken("GECERLI")).thenReturn(5L);
        when(kullaniciRepository.findById(5L)).thenReturn(Optional.of(admin));

        assertTrue(service.yoneticiOnayiDogrula(1L, "GECERLI"));
        assertFalse(service.yoneticiOnayiDogrula(2L, "GECERLI"));
        assertFalse(service.yoneticiOnayiDogrula(1L, " "));
        when(jwtUtil.validateToken("BOZUK")).thenReturn(false);
        assertFalse(service.yoneticiOnayiDogrula(1L, "BOZUK"));
    }
}
