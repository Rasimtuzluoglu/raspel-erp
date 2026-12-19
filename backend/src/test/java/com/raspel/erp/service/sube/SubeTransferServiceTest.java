package com.raspel.erp.service.sube;

import com.raspel.erp.config.TenantChecker;
import com.raspel.erp.dto.sube.SubeTransferDTO;
import com.raspel.erp.entity.envanter.Stok;
import com.raspel.erp.entity.sube.Depo;
import com.raspel.erp.entity.sube.DepoStok;
import com.raspel.erp.entity.sube.SubeTransfer;
import com.raspel.erp.entity.sube.SubeTransferKalem;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.repository.envanter.StokRepository;
import com.raspel.erp.repository.sistem.KullaniciRepository;
import com.raspel.erp.repository.sube.DepoRepository;
import com.raspel.erp.repository.sube.DepoStokRepository;
import com.raspel.erp.repository.sube.SubeRepository;
import com.raspel.erp.repository.sube.SubeTransferKalemRepository;
import com.raspel.erp.repository.sube.SubeTransferRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SubeTransferServiceTest {

    @Mock private SubeTransferRepository transferRepository;
    @Mock private SubeTransferKalemRepository kalemRepository;
    @Mock private DepoRepository depoRepository;
    @Mock private DepoStokRepository depoStokRepository;
    @Mock private SubeRepository subeRepository;
    @Mock private StokRepository stokRepository;
    @Mock private KullaniciRepository kullaniciRepository;
    @Mock private DepoService depoService;
    @Mock private TenantChecker tenantChecker;
    @InjectMocks private SubeTransferService service;

    private Depo depo(long id, long sirket, Long sube) {
        Depo d = new Depo();
        d.setId(id); d.setSirketId(sirket); d.setSubeId(sube); d.setAd("Depo" + id); d.setAktif(true);
        return d;
    }

    private SubeTransfer transfer(long id, String durum) {
        return SubeTransfer.builder()
                .id(id).sirketId(1L).transferNo("TRF-1-2026-000001")
                .kaynakSubeId(10L).hedefSubeId(20L).kaynakDepoId(100L).hedefDepoId(200L)
                .durum(durum).olusturmaTarihi(LocalDateTime.now()).build();
    }

    private SubeTransferKalem kalem(long id, long transferId, String istenen, String sevk, String teslim, String fire) {
        return SubeTransferKalem.builder().id(id).transferId(transferId).stokId(55L)
                .istenenMiktar(new BigDecimal(istenen)).sevkMiktar(new BigDecimal(sevk))
                .teslimMiktar(new BigDecimal(teslim)).fireMiktar(new BigDecimal(fire)).build();
    }

    @Test
    void olustur_kaynakDepodaYetersizStoktaHata() {
        when(depoRepository.findById(100L)).thenReturn(Optional.of(depo(100, 1, 10L)));
        when(depoRepository.findById(200L)).thenReturn(Optional.of(depo(200, 1, 20L)));
        Stok stok = Stok.builder().id(55L).ad("Urun").sirketId(1L).build();
        when(stokRepository.findById(55L)).thenReturn(Optional.of(stok));
        when(depoStokRepository.findByDepoIdAndStokIdForUpdate(100L, 55L))
                .thenReturn(Optional.of(DepoStok.builder().depoId(100L).stokId(55L).miktar(BigDecimal.valueOf(2)).build()));
        SubeTransferDTO istek = SubeTransferDTO.builder().kaynakDepoId(100L).hedefDepoId(200L)
                .kalemler(List.of(SubeTransferDTO.SubeTransferKalemDTO.builder().stokId(55L).istenenMiktar(BigDecimal.TEN).build()))
                .build();

        assertThrows(BusinessException.class,
                () -> service.olustur(istek, 1L, 7L, SubeErisimService.Kapsam.tumu()));
    }

    @Test
    void olustur_taslakTransferUretir() {
        when(depoRepository.findById(100L)).thenReturn(Optional.of(depo(100, 1, 10L)));
        when(depoRepository.findById(200L)).thenReturn(Optional.of(depo(200, 1, 20L)));
        Stok stok = Stok.builder().id(55L).ad("Urun").stokKodu("U1").birim("Adet").sirketId(1L).build();
        when(stokRepository.findById(55L)).thenReturn(Optional.of(stok));
        when(depoStokRepository.findByDepoIdAndStokIdForUpdate(100L, 55L))
                .thenReturn(Optional.of(DepoStok.builder().depoId(100L).stokId(55L).miktar(BigDecimal.TEN).build()));
        when(transferRepository.countBySirketId(1L)).thenReturn(0L);
        when(transferRepository.existsBySirketIdAndTransferNo(eq(1L), anyString())).thenReturn(false);
        when(transferRepository.save(any(SubeTransfer.class))).thenAnswer(inv -> {
            SubeTransfer t = inv.getArgument(0); t.setId(9L); return t;
        });
        when(kalemRepository.saveAll(any())).thenAnswer(inv -> inv.getArgument(0));
        SubeTransferDTO istek = SubeTransferDTO.builder().kaynakDepoId(100L).hedefDepoId(200L).aciklama("test")
                .kalemler(List.of(SubeTransferDTO.SubeTransferKalemDTO.builder().stokId(55L).istenenMiktar(BigDecimal.valueOf(4)).build()))
                .build();

        SubeTransferDTO sonuc = service.olustur(istek, 1L, 7L, SubeErisimService.Kapsam.tumu());

        assertEquals(9L, sonuc.getId());
        assertEquals("TASLAK", sonuc.getDurum());
        assertTrue(sonuc.getTransferNo().startsWith("TRF-1-"));
        @SuppressWarnings("unchecked")
        org.mockito.ArgumentCaptor<List<SubeTransferKalem>> captor = org.mockito.ArgumentCaptor.forClass(List.class);
        verify(kalemRepository).saveAll(captor.capture());
        assertEquals(9L, captor.getValue().get(0).getTransferId());
    }

    @Test
    void onayla_taslakDegilseReddeder() {
        when(transferRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(transfer(1, "SEVK_EDILDI")));
        assertThrows(BusinessException.class, () -> service.onayla(1L, 1L, 7L, SubeErisimService.Kapsam.tumu()));
    }

    @Test
    void sevkEt_kaynaktanDuserVeSevkEdildiYapar() {
        SubeTransfer t = transfer(1, "ONAYLANDI");
        when(transferRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(t));
        when(kalemRepository.findByTransferIdOrderByIdAsc(1L))
                .thenReturn(List.of(kalem(1, 1, "5", "0", "0", "0")));
        when(transferRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        SubeTransferDTO sonuc = service.sevkEt(1L, null, 1L, 7L, SubeErisimService.Kapsam.tumu());

        assertEquals("SEVK_EDILDI", sonuc.getDurum());
        verify(depoService).stokCikar(eq(100L), eq(55L), eq(new BigDecimal("5")), eq(7L), eq("TRANSFER"), eq(1L));
        verify(depoService, never()).stokEkle(anyLong(), anyLong(), any(), anyLong(), anyString(), anyLong());
    }

    @Test
    void kabulEt_hedefeEklerFireKaydederVeTamamlanir() {
        SubeTransfer t = transfer(1, "SEVK_EDILDI");
        when(transferRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(t));
        when(kalemRepository.findByTransferIdOrderByIdAsc(1L))
                .thenReturn(List.of(kalem(1, 1, "5", "5", "0", "0")));
        when(transferRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        SubeTransferDTO istek = SubeTransferDTO.builder().kalemler(List.of(
                SubeTransferDTO.SubeTransferKalemDTO.builder().id(1L)
                        .teslimMiktar(BigDecimal.valueOf(4)).fireMiktar(BigDecimal.ONE).build())).build();

        SubeTransferDTO sonuc = service.kabulEt(1L, istek, 1L, 7L, SubeErisimService.Kapsam.tumu());

        assertEquals("TESLIM_ALINDI", sonuc.getDurum());
        verify(depoService).stokEkle(eq(200L), eq(55L), eq(new BigDecimal("4")), eq(7L), eq("TRANSFER"), eq(1L));
    }

    @Test
    void kabulEt_kisMiTeslimdeKismiTeslimDurumuDoner() {
        SubeTransfer t = transfer(1, "SEVK_EDILDI");
        when(transferRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(t));
        when(kalemRepository.findByTransferIdOrderByIdAsc(1L))
                .thenReturn(List.of(kalem(1, 1, "5", "5", "0", "0")));
        when(transferRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        SubeTransferDTO istek = SubeTransferDTO.builder().kalemler(List.of(
                SubeTransferDTO.SubeTransferKalemDTO.builder().id(1L).teslimMiktar(BigDecimal.valueOf(2)).build())).build();

        SubeTransferDTO sonuc = service.kabulEt(1L, istek, 1L, 7L, SubeErisimService.Kapsam.tumu());

        assertEquals("KISMI_TESLIM", sonuc.getDurum());
        verify(depoService).stokEkle(eq(200L), eq(55L), eq(new BigDecimal("2")), eq(7L), eq("TRANSFER"), eq(1L));
    }

    @Test
    void transitListesi_yoldaKalanMiktariDondururVeSubeKapsaminaUyar() {
        SubeTransfer t = transfer(1, "KISMI_TESLIM");
        when(transferRepository.findBySirketIdAndDurumInOrderByIdDesc(eq(1L), anyCollection())).thenReturn(List.of(t));
        when(kalemRepository.findByTransferIdInOrderByTransferIdAscIdAsc(anyCollection()))
                .thenReturn(List.of(kalem(1, 1, "5", "5", "2", "0")));
        when(depoRepository.findAllById(anyCollection())).thenReturn(List.of(depo(100, 1, 10L), depo(200, 1, 20L)));
        when(subeRepository.findAllById(anyCollection())).thenReturn(List.of());
        Stok stok = Stok.builder().id(55L).ad("Urun").stokKodu("U1").birim("Adet").build();
        when(stokRepository.findAllById(anyCollection())).thenReturn(List.of(stok));

        var transit = service.transitListesi(1L, SubeErisimService.Kapsam.tumu());
        assertEquals(1, transit.size());
        assertEquals(new BigDecimal("3"), transit.get(0).getTransitMiktar());
    }

    @Test
    void yetkisizSubeKapsamindaListeGorunmez() {
        SubeTransfer t = transfer(1, "TASLAK");
        when(transferRepository.findBySirketIdOrderByIdDesc(1L)).thenReturn(List.of(t));
        when(transferRepository.findById(1L)).thenReturn(Optional.of(t));
        SubeErisimService.Kapsam kapsam = new SubeErisimService.Kapsam(true, List.of(99L), 99L);
        assertTrue(service.listele(1L, null, kapsam).isEmpty());
        assertThrows(AccessDeniedException.class, () -> service.detay(1L, 1L, kapsam));
    }

    @Test
    void reddet_sebepKisaIseHata() {
        when(transferRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(transfer(1, "TASLAK")));
        assertThrows(BusinessException.class, () -> service.reddet(1L, "x", 1L, 7L, SubeErisimService.Kapsam.tumu()));
    }
}
