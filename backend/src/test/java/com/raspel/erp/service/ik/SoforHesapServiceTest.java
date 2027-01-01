package com.raspel.erp.service.ik;

import com.raspel.erp.entity.ik.Personel;
import com.raspel.erp.entity.sistem.Kullanici;
import com.raspel.erp.entity.sistem.Sirket;
import com.raspel.erp.repository.ik.PersonelRepository;
import com.raspel.erp.repository.sistem.KullaniciRepository;
import com.raspel.erp.repository.sistem.SirketRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SoforHesapServiceTest {

    @Mock private KullaniciRepository kullaniciRepository;
    @Mock private SirketRepository sirketRepository;
    @Mock private PersonelRepository personelRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @InjectMocks private SoforHesapService soforHesapService;

    private Personel personel(String ad, String soyad, String rol, Long kullaniciId) {
        return Personel.builder().id(12L).ad(ad).soyad(soyad).rol(rol)
                .kullaniciId(kullaniciId).sirketId(4L).email(ad.toLowerCase() + "@ornek.com").build();
    }

    @Test
    void soforHesabiGarantiEt_kullaniciYoksaDriverHesabiOlustururVeBaglar() {
        Personel p = personel("Bilal", "Durmaz", "SOFOR", null);
        when(kullaniciRepository.findByUsername(anyString())).thenReturn(Optional.empty());
        when(passwordEncoder.encode(anyString())).thenReturn("hash");
        when(sirketRepository.findById(4L)).thenReturn(Optional.of(Sirket.builder().id(4L).build()));
        when(kullaniciRepository.save(any(Kullanici.class))).thenAnswer(inv -> {
            Kullanici k = inv.getArgument(0);
            k.setId(55L);
            return k;
        });

        Long sonuc = soforHesapService.soforHesabiGarantiEt(p);

        assertEquals(55L, sonuc);
        assertEquals(55L, p.getKullaniciId());
        ArgumentCaptor<Kullanici> captor = ArgumentCaptor.forClass(Kullanici.class);
        verify(kullaniciRepository).save(captor.capture());
        Kullanici k = captor.getValue();
        assertEquals("sofor_bilal_durmaz", k.getUsername());
        assertEquals("Bilal Durmaz", k.getDisplayName());
        assertEquals("DRIVER", k.getRole());
        assertEquals(4L, k.getSirketId());
        assertEquals(4L, k.getSirketler().iterator().next().getId());
        assertTrue(k.getActive());
        assertEquals("hash", k.getPassword());
    }

    @Test
    void soforHesabiGarantiEt_kullaniciAdiAlinmisIseSonEkEkler() {
        Personel p = personel("Hasan", "Kartal", "SOFOR", null);
        when(kullaniciRepository.findByUsername("sofor_hasan_kartal"))
                .thenReturn(Optional.of(Kullanici.builder().id(1L).username("sofor_hasan_kartal").build()));
        when(kullaniciRepository.findByUsername("sofor_hasan_kartal_2")).thenReturn(Optional.empty());
        when(passwordEncoder.encode(anyString())).thenReturn("hash");
        when(sirketRepository.findById(4L)).thenReturn(Optional.empty());
        when(kullaniciRepository.save(any(Kullanici.class))).thenAnswer(inv -> {
            Kullanici k = inv.getArgument(0);
            k.setId(56L);
            return k;
        });

        soforHesapService.soforHesabiGarantiEt(p);

        verify(kullaniciRepository).findByUsername("sofor_hasan_kartal_2");
        assertEquals(56L, p.getKullaniciId());
    }

    @Test
    void soforHesabiGarantiEt_bagliKullaniciVarsaYenidenOlusturmaz() {
        Personel p = personel("Sofor", "Bir", "SOFOR", 3L);

        Long sonuc = soforHesapService.soforHesabiGarantiEt(p);

        assertEquals(3L, sonuc);
        verifyNoInteractions(kullaniciRepository, sirketRepository, passwordEncoder);
    }

    @Test
    void soforHesabiGarantiEt_soforOlmayanPersoneleDokunmaz() {
        Personel p = personel("Ali", "Veli", "DEPOCU", null);

        Long sonuc = soforHesapService.soforHesabiGarantiEt(p);

        assertNull(sonuc);
        assertNull(p.getKullaniciId());
        verifyNoInteractions(kullaniciRepository, sirketRepository, passwordEncoder);
    }

    @Test
    void eksikSoforHesaplariniTamamla_bosHesaplariGezipKaydeder() {
        Personel p1 = personel("Bilal", "Durmaz", "SOFOR", null);
        Personel p2 = personel("Hasan", "Kartal", "SOFOR", null);
        when(personelRepository.findByRolIgnoreCaseAndKullaniciIdIsNull("SOFOR"))
                .thenReturn(List.of(p1, p2));
        when(kullaniciRepository.findByUsername(anyString())).thenReturn(Optional.empty());
        when(passwordEncoder.encode(anyString())).thenReturn("hash");
        when(sirketRepository.findById(4L)).thenReturn(Optional.empty());
        when(kullaniciRepository.save(any(Kullanici.class))).thenAnswer(inv -> {
            Kullanici k = inv.getArgument(0);
            k.setId(60L + Math.abs(k.getUsername().hashCode() % 10));
            return k;
        });

        int sonuc = soforHesapService.eksikSoforHesaplariniTamamla();

        assertEquals(2, sonuc);
        assertNotNull(p1.getKullaniciId());
        assertNotNull(p2.getKullaniciId());
        verify(personelRepository).save(p1);
        verify(personelRepository).save(p2);
    }
}
