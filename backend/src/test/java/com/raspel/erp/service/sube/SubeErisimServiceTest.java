package com.raspel.erp.service.sube;

import com.raspel.erp.entity.sistem.KullaniciSube;
import com.raspel.erp.entity.sube.Sube;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.repository.sistem.KullaniciSubeRepository;
import com.raspel.erp.repository.sube.SubeRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SubeErisimServiceTest {

    @Mock private KullaniciSubeRepository kullaniciSubeRepository;
    @Mock private SubeRepository subeRepository;

    private SubeErisimService service;

    @BeforeEach
    void setUp() {
        service = new SubeErisimService(kullaniciSubeRepository, subeRepository);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    private void rol(String role) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("u", "p",
                        List.of(new SimpleGrantedAuthority("ROLE_" + role))));
    }

    private KullaniciSube uyelik(Long subeId, boolean varsayilan) {
        return KullaniciSube.builder().kullaniciId(10L).sirketId(1L).subeId(subeId).varsayilan(varsayilan).build();
    }

    private MockHttpServletRequest istek(Long kullaniciId, Long sirketId, String subeBaslik) {
        MockHttpServletRequest req = new MockHttpServletRequest();
        req.setAttribute("kullaniciId", kullaniciId);
        req.setAttribute("sirketId", sirketId);
        if (subeBaslik != null) req.addHeader("X-Sube-Id", subeBaslik);
        return req;
    }

    @Test
    void adminTumSubeleriGorur() {
        rol("ADMIN");
        SubeErisimService.Kapsam k = service.kapsam(istek(10L, 1L, null), 1L);
        assertFalse(k.kisitli());
        assertNull(k.aktifSubeId());
        assertTrue(k.tumSubeler());
        assertTrue(k.icerir(null));
    }

    @Test
    void uyeligiOlmayanKullaniciSirketGeneliCalisir() {
        rol("USER");
        when(kullaniciSubeRepository.findByKullaniciIdAndSirketIdOrderByVarsayilanDescIdAsc(10L, 1L))
                .thenReturn(List.of());
        SubeErisimService.Kapsam k = service.kapsam(istek(10L, 1L, null), 1L);
        assertFalse(k.kisitli());
        assertNull(k.aktifSubeId());
        assertTrue(k.icerir(99L));
    }

    @Test
    void kisitliKullaniciVarsayilanSubeyeDuser() {
        rol("USER");
        when(kullaniciSubeRepository.findByKullaniciIdAndSirketIdOrderByVarsayilanDescIdAsc(10L, 1L))
                .thenReturn(List.of(uyelik(2L, false), uyelik(3L, true)));
        SubeErisimService.Kapsam k = service.kapsam(istek(10L, 1L, null), 1L);
        assertTrue(k.kisitli());
        assertEquals(3L, k.aktifSubeId());
        assertTrue(k.icerir(3L));
        assertFalse(k.icerir(2L));
        assertFalse(k.icerir(null));
    }

    @Test
    void kisitliKullaniciAtanmisSubeyeBaslikIleGecebilir() {
        rol("USER");
        when(kullaniciSubeRepository.findByKullaniciIdAndSirketIdOrderByVarsayilanDescIdAsc(10L, 1L))
                .thenReturn(List.of(uyelik(2L, false), uyelik(3L, true)));
        when(subeRepository.findById(2L)).thenReturn(Optional.of(Sube.builder().id(2L).sirketId(1L).build()));
        SubeErisimService.Kapsam k = service.kapsam(istek(10L, 1L, "2"), 1L);
        assertEquals(2L, k.aktifSubeId());
        assertTrue(k.kisitli());
        assertTrue(k.icerir(2L));
    }

    @Test
    void kisitliKullaniciAtanmadigiSubeyiIsteyemez() {
        rol("USER");
        when(kullaniciSubeRepository.findByKullaniciIdAndSirketIdOrderByVarsayilanDescIdAsc(10L, 1L))
                .thenReturn(List.of(uyelik(2L, true)));
        when(subeRepository.findById(99L)).thenReturn(Optional.of(Sube.builder().id(99L).sirketId(1L).build()));
        assertThrows(org.springframework.security.access.AccessDeniedException.class,
                () -> service.kapsam(istek(10L, 1L, "99"), 1L));
    }

    @Test
    void baskaSirketinSubesiBasliktaReddedilir() {
        rol("ADMIN");
        when(subeRepository.findById(99L)).thenReturn(Optional.of(Sube.builder().id(99L).sirketId(2L).build()));
        assertThrows(org.springframework.security.access.AccessDeniedException.class,
                () -> service.kapsam(istek(10L, 1L, "99"), 1L));
    }

    @Test
    void adminBasliklaTekSubeFiltresiAlir() {
        rol("ADMIN");
        when(subeRepository.findById(2L)).thenReturn(Optional.of(Sube.builder().id(2L).sirketId(1L).build()));
        SubeErisimService.Kapsam k = service.kapsam(istek(10L, 1L, "2"), 1L);
        assertFalse(k.kisitli());
        assertEquals(2L, k.aktifSubeId());
        assertFalse(k.tumSubeler());
        assertTrue(k.icerir(2L));
        assertFalse(k.icerir(3L));
        assertFalse(k.icerir(null));
    }

    @Test
    void tumuBasligiAdminIcinTumSubelerModudur() {
        rol("ADMIN");
        SubeErisimService.Kapsam k = service.kapsam(istek(10L, 1L, "TUMU"), 1L);
        assertTrue(k.tumSubeler());
        assertNull(k.aktifSubeId());
    }

    @Test
    void gecersizBaslikBusinessExceptionFirlatir() {
        assertThrows(BusinessException.class,
                () -> service.baslikSubeIdDegeri("abc"));
    }

    @Test
    void zorunluAktifSubeYoksaHataFirlatir() {
        rol("ADMIN");
        assertThrows(BusinessException.class, () -> service.zorunluAktifSubeId(istek(10L, 1L, null), 1L));
        when(subeRepository.findById(5L)).thenReturn(Optional.of(Sube.builder().id(5L).sirketId(1L).build()));
        assertEquals(5L, service.zorunluAktifSubeId(istek(10L, 1L, "5"), 1L));
    }

    @Test
    void dogrulaKayitKapsamDisiniReddeder() {
        rol("USER");
        when(kullaniciSubeRepository.findByKullaniciIdAndSirketIdOrderByVarsayilanDescIdAsc(10L, 1L))
                .thenReturn(List.of(uyelik(2L, true)));
        MockHttpServletRequest req = istek(10L, 1L, null);
        assertDoesNotThrow(() -> service.dogrulaKayit(req, 1L, 2L));
        assertThrows(org.springframework.security.access.AccessDeniedException.class,
                () -> service.dogrulaKayit(req, 1L, 3L));
        assertThrows(org.springframework.security.access.AccessDeniedException.class,
                () -> service.dogrulaKayit(req, 1L, null));
    }
}
