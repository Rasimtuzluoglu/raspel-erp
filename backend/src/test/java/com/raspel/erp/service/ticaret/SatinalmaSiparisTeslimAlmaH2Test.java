package com.raspel.erp.service.ticaret;

import com.raspel.erp.dto.ticaret.SatinalmaSiparisDTO;
import com.raspel.erp.dto.ticaret.TeslimAlinanKalemDTO;
import com.raspel.erp.entity.envanter.Stok;
import com.raspel.erp.entity.envanter.StokHareket;
import com.raspel.erp.entity.sistem.Donem;
import com.raspel.erp.entity.sube.Depo;
import com.raspel.erp.entity.sube.DepoStok;
import com.raspel.erp.entity.ticaret.SatinalmaSiparis;
import com.raspel.erp.entity.ticaret.SatinalmaSiparisKalem;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.repository.envanter.StokHareketRepository;
import com.raspel.erp.repository.envanter.StokRepository;
import com.raspel.erp.repository.sistem.DonemRepository;
import com.raspel.erp.repository.sube.DepoRepository;
import com.raspel.erp.repository.sube.DepoStokRepository;
import com.raspel.erp.repository.ticaret.SatinalmaSiparisKalemRepository;
import com.raspel.erp.repository.ticaret.SatinalmaSiparisRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Y5/Y6/O10 regresyonu: satınalma teslim almasında maliyet, durum matrisi,
 * kısmi kabul ve depo takibi H2 üzerinde gerçek kayıtlarla doğrulanır.
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class SatinalmaSiparisTeslimAlmaH2Test {

    private static final Long SIRKET = 9501L;

    @Autowired private SatinalmaSiparisService satinalmaSiparisService;
    @Autowired private SatinalmaSiparisRepository siparisRepository;
    @Autowired private SatinalmaSiparisKalemRepository kalemRepository;
    @Autowired private StokRepository stokRepository;
    @Autowired private StokHareketRepository stokHareketRepository;
    @Autowired private DepoRepository depoRepository;
    @Autowired private DepoStokRepository depoStokRepository;
    @Autowired private DonemRepository donemRepository;

    @BeforeEach
    void tenantBaglami() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setAttribute("sirketId", SIRKET);
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
    }

    @AfterEach
    void tenantBaglaminiTemizle() {
        RequestContextHolder.resetRequestAttributes();
    }

    private Stok stok(String kod, String miktar, String fiyat, String ortalama) {
        return stokRepository.save(Stok.builder()
                .stokKodu(kod)
                .ad("H2 Stok " + kod)
                .birim("ADET")
                .miktar(new BigDecimal(miktar))
                .fiyat(new BigDecimal(fiyat))
                .ortalamaMaliyet(ortalama != null ? new BigDecimal(ortalama) : null)
                .sirketId(SIRKET)
                .build());
    }

    private Depo depo(String ad) {
        return depoRepository.save(Depo.builder()
                .ad(ad)
                .subeId(1L)
                .sirketId(SIRKET)
                .aktif(true)
                .build());
    }

    private SatinalmaSiparis siparis(String durum, Long depoId, String... kalemler) {
        SatinalmaSiparis s = siparisRepository.save(SatinalmaSiparis.builder()
                .siparisNo("H2-SSP-" + System.nanoTime())
                .tarih(LocalDate.now())
                .cariHesapId(1L)
                .durum(durum)
                .sirketId(SIRKET)
                .depoId(depoId)
                .paraBirimi("TRY")
                .araToplam(BigDecimal.ZERO)
                .kdv(BigDecimal.ZERO)
                .genelToplam(BigDecimal.ZERO)
                .stokIslendi(false)
                .build());
        // kalemler: stokId, miktar, birimFiyat
        for (int i = 0; i < kalemler.length; i += 3) {
            kalemRepository.save(SatinalmaSiparisKalem.builder()
                    .siparisId(s.getId())
                    .stokId(Long.valueOf(kalemler[i]))
                    .aciklama("Kalem")
                    .miktar(new BigDecimal(kalemler[i + 1]))
                    .birim("ADET")
                    .birimFiyat(new BigDecimal(kalemler[i + 2]))
                    .kdvOrani(BigDecimal.valueOf(20))
                    .tutar(BigDecimal.ZERO)
                    .teslimAlinanMiktar(BigDecimal.ZERO)
                    .build());
        }
        return s;
    }

    private SatinalmaSiparisKalem tekKalem(Long siparisId) {
        return kalemRepository.findBySiparisId(siparisId).get(0);
    }

    private BigDecimal depoMiktar(Long depoId, Long stokId) {
        return depoStokRepository.findByDepoId(depoId).stream()
                .filter(ds -> ds.getStokId().equals(stokId))
                .map(DepoStok::getMiktar)
                .findFirst()
                .orElse(BigDecimal.ZERO);
    }

    @Test
    void tamTeslimAlmaMaliyetiSiparisFiyatinaCeker() {
        Stok stok = stok("H2-Y5-1", "0", "50", null);
        Depo depo = depo("Kabul Deposu 1");
        SatinalmaSiparis siparis = siparis("SIPARIS_VERILDI", depo.getId(),
                String.valueOf(stok.getId()), "10", "100");

        satinalmaSiparisService.durumGuncelle(siparis.getId(), "TESLIM_ALINDI");

        Stok guncel = stokRepository.findById(stok.getId()).orElseThrow();
        assertEquals(0, guncel.getMiktar().compareTo(BigDecimal.TEN));
        assertEquals(0, guncel.getOrtalamaMaliyet().compareTo(new BigDecimal("100")));
        SatinalmaSiparisKalem kalem = tekKalem(siparis.getId());
        assertEquals(0, kalem.getTeslimAlinanMiktar().compareTo(BigDecimal.TEN));

        List<StokHareket> hareketler = stokHareketRepository.findByStokIdOrderByHareketTarihiDesc(stok.getId());
        assertEquals(1, hareketler.size());
        assertEquals("GIRIS", hareketler.get(0).getTur());
        assertEquals(depo.getId(), hareketler.get(0).getDepoId(), "O10: giriş kabul deposuna yazılmalı");
        assertEquals(0, depoMiktar(depo.getId(), stok.getId()).compareTo(BigDecimal.TEN));
    }

    @Test
    void kismiKabulYalnizcaKabulEdilenMiktariStogaAlir() {
        Stok stok = stok("H2-Y6-1", "0", "50", null);
        Depo depo = depo("Kabul Deposu 2");
        SatinalmaSiparis siparis = siparis("SIPARIS_VERILDI", depo.getId(),
                String.valueOf(stok.getId()), "10", "100");
        Long kalemId = tekKalem(siparis.getId()).getId();

        SatinalmaSiparisDTO kismi = satinalmaSiparisService.teslimAl(siparis.getId(),
                List.of(TeslimAlinanKalemDTO.builder().kalemId(kalemId).miktar(new BigDecimal("6")).build()));

        assertEquals("KISMI_TESLIM_ALINDI", kismi.getDurum());
        assertEquals(0, stokRepository.findById(stok.getId()).orElseThrow().getMiktar()
                .compareTo(new BigDecimal("6")));
        assertEquals(0, tekKalem(siparis.getId()).getTeslimAlinanMiktar()
                .compareTo(new BigDecimal("6")), "kabul edilen miktar kalemde takip edilmeli");
        assertEquals(0, kismi.getKalemler().get(0).getMiktar()
                .subtract(kismi.getKalemler().get(0).getTeslimAlinanMiktar())
                .compareTo(new BigDecimal("4")), "kalan 4 takip edilmeli");

        SatinalmaSiparisDTO tamam = satinalmaSiparisService.teslimAl(siparis.getId(),
                List.of(TeslimAlinanKalemDTO.builder().kalemId(kalemId).miktar(new BigDecimal("4")).build()));

        assertEquals("TESLIM_ALINDI", tamam.getDurum());
        assertEquals(0, stokRepository.findById(stok.getId()).orElseThrow().getMiktar()
                .compareTo(BigDecimal.TEN));
        assertEquals(0, tekKalem(siparis.getId()).getTeslimAlinanMiktar()
                .compareTo(BigDecimal.TEN));
    }

    @Test
    void kismiKabulAgirlikliOrtalamaMaliyetHesaplar() {
        Stok stok = stok("H2-Y5-2", "10", "100", "100");
        Depo depo = depo("Kabul Deposu 3");
        SatinalmaSiparis siparis = siparis("SIPARIS_VERILDI", depo.getId(),
                String.valueOf(stok.getId()), "10", "200");
        Long kalemId = tekKalem(siparis.getId()).getId();

        satinalmaSiparisService.teslimAl(siparis.getId(),
                List.of(TeslimAlinanKalemDTO.builder().kalemId(kalemId).miktar(new BigDecimal("5")).build()));

        Stok guncel = stokRepository.findById(stok.getId()).orElseThrow();
        assertEquals(0, guncel.getMiktar().compareTo(new BigDecimal("15")));
        // (10*100 + 5*200) / 15 = 133,3333
        assertEquals(0, guncel.getOrtalamaMaliyet().compareTo(new BigDecimal("133.3333")));
    }

    @Test
    void kismiKabulGeriAlinirsaYalnizcaKabulEdilenMiktarDuser() {
        Stok stok = stok("H2-Y6-2", "0", "50", null);
        Depo depo = depo("Kabul Deposu 4");
        SatinalmaSiparis siparis = siparis("SIPARIS_VERILDI", depo.getId(),
                String.valueOf(stok.getId()), "10", "100");
        Long kalemId = tekKalem(siparis.getId()).getId();
        satinalmaSiparisService.teslimAl(siparis.getId(),
                List.of(TeslimAlinanKalemDTO.builder().kalemId(kalemId).miktar(new BigDecimal("6")).build()));

        satinalmaSiparisService.durumGuncelle(siparis.getId(), "SIPARIS_VERILDI");

        assertEquals(0, stokRepository.findById(stok.getId()).orElseThrow().getMiktar()
                .compareTo(BigDecimal.ZERO));
        assertEquals(0, tekKalem(siparis.getId()).getTeslimAlinanMiktar().compareTo(BigDecimal.ZERO));
        List<StokHareket> hareketler = stokHareketRepository.findByStokIdOrderByHareketTarihiDesc(stok.getId());
        assertEquals(2, hareketler.size());
        StokHareket cikis = hareketler.stream().filter(h -> "CIKIS".equals(h.getTur())).findFirst().orElseThrow();
        assertEquals(0, cikis.getMiktar().compareTo(new BigDecimal("6")));
        assertEquals(depo.getId(), cikis.getDepoId(), "O10: ters kayıt da kabul deposundan düşmeli");
        assertEquals(0, depoMiktar(depo.getId(), stok.getId()).compareTo(BigDecimal.ZERO));
    }

    @Test
    void matrisDisiGecisReddedilir() {
        Stok stok = stok("H2-Y6-3", "0", "50", null);
        SatinalmaSiparis siparis = siparis("TASLAK", null, String.valueOf(stok.getId()), "10", "100");

        assertThrows(BusinessException.class,
                () -> satinalmaSiparisService.durumGuncelle(siparis.getId(), "TESLIM_ALINDI"));
        assertThrows(BusinessException.class,
                () -> satinalmaSiparisService.durumGuncelle(siparis.getId(), "FATURALANDI"));
        assertEquals(0, stokRepository.findById(stok.getId()).orElseThrow().getMiktar()
                .compareTo(BigDecimal.ZERO));
    }

    @Test
    void kilitliDonemdeTeslimAlmaReddedilir() {
        Stok stok = stok("H2-Y6-4", "0", "50", null);
        SatinalmaSiparis siparis = siparis("SIPARIS_VERILDI", null,
                String.valueOf(stok.getId()), "10", "100");
        donemRepository.save(Donem.builder()
                .sirketId(SIRKET)
                .ad("Kilitli Dönem")
                .baslangic(LocalDate.now().minusDays(1))
                .bitis(LocalDate.now().plusDays(1))
                .aktif(true)
                .kilitli(true)
                .build());

        assertThrows(BusinessException.class,
                () -> satinalmaSiparisService.durumGuncelle(siparis.getId(), "TESLIM_ALINDI"));
        assertThrows(BusinessException.class,
                () -> satinalmaSiparisService.teslimAl(siparis.getId(), List.of()));
        assertEquals(0, stokRepository.findById(stok.getId()).orElseThrow().getMiktar()
                .compareTo(BigDecimal.ZERO));
    }
}
