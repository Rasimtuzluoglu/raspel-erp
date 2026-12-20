package com.raspel.erp.config.security;

import com.raspel.erp.entity.sistem.Kullanici;
import com.raspel.erp.repository.sistem.KullaniciRepository;
import com.raspel.erp.service.sistem.AktifOturumService;
import com.raspel.erp.service.sistem.ApiTokenService;
import com.raspel.erp.service.sube.SubeErisimService;
import com.raspel.erp.service.sube.SubeKapsamYardimcisi;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class JwtAuthFilterKapsamTest {

    @Mock private JwtUtil jwtUtil;
    @Mock private UserDetailsService userDetailsService;
    @Mock private KullaniciRepository kullaniciRepository;
    @Mock private AktifOturumService aktifOturumService;
    @Mock private ApiTokenService apiTokenService;
    @Mock private SubeErisimService subeErisimService;
    @Mock private FilterChain filterChain;

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
        SubeKapsamYardimcisi.temizle();
    }

    private JwtAuthFilter filter() {
        return new JwtAuthFilter(jwtUtil, userDetailsService, kullaniciRepository,
                aktifOturumService, apiTokenService, subeErisimService);
    }

    private MockHttpServletRequest jwtIstek() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/dashboard/ozet");
        request.addHeader("Authorization", "Bearer tok");
        when(jwtUtil.validateToken("tok")).thenReturn(true);
        when(jwtUtil.getJtiFromToken("tok")).thenReturn("jti1");
        when(aktifOturumService.iptalEdilmis("jti1")).thenReturn(false);
        when(aktifOturumService.aktifOturumMu(5L, "jti1")).thenReturn(true);
        when(jwtUtil.getUserIdFromToken("tok")).thenReturn(5L);
        when(jwtUtil.getSirketIdFromToken("tok")).thenReturn(7L);
        when(jwtUtil.getDisplayNameFromToken("tok")).thenReturn("Ali");
        when(jwtUtil.getUsernameFromToken("tok")).thenReturn("ali");
        when(jwtUtil.getTokenVersionFromToken("tok")).thenReturn(0L);
        when(kullaniciRepository.findByUsername("ali"))
                .thenReturn(Optional.of(Kullanici.builder().tokenVersion(0L).sirketId(7L).role("USER").build()));
        UserDetails details = org.springframework.security.core.userdetails.User
                .withUsername("ali").password("p").authorities("ROLE_USER").build();
        when(userDetailsService.loadUserByUsername("ali")).thenReturn(details);
        return request;
    }

    @Test
    void kisitliKullanici_dashboardIcin403AlmazVeKapsamAtanir() throws Exception {
        MockHttpServletRequest request = jwtIstek();
        when(subeErisimService.kapsam(eq(request), eq(7L)))
                .thenReturn(new SubeErisimService.Kapsam(true, List.of(2L), 2L));
        doAnswer(inv -> {
            assertTrue(SubeKapsamYardimcisi.kisitli());
            assertEquals(2L, SubeKapsamYardimcisi.aktifSubeId());
            return null;
        }).when(filterChain).doFilter(eq(request), any());

        filter().doFilterInternal(request, new MockHttpServletResponse(), filterChain);

        verify(filterChain).doFilter(eq(request), any());
        // Istek sonunda ThreadLocal temizlenir.
        assertFalse(SubeKapsamYardimcisi.kisitli());
    }

    @Test
    void yetkisizSubeBasligi_403DonerVeZincirDevamEtmez() throws Exception {
        MockHttpServletRequest request = jwtIstek();
        when(subeErisimService.kapsam(eq(request), eq(7L)))
                .thenThrow(new AccessDeniedException("Bu subeye erisim yetkiniz yok"));
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter().doFilterInternal(request, response, filterChain);

        assertEquals(403, response.getStatus());
        assertTrue(response.getContentAsString().contains("SUBE_ERISIM_YOK"));
        verify(filterChain, never()).doFilter(any(), any());
        assertFalse(SubeKapsamYardimcisi.kisitli());
    }

    @Test
    void kisitsizKullanici_istemciGeneliCalismayaDevamEder() throws Exception {
        MockHttpServletRequest request = jwtIstek();
        when(subeErisimService.kapsam(eq(request), eq(7L)))
                .thenReturn(new SubeErisimService.Kapsam(false, null, null));
        doAnswer(inv -> {
            assertFalse(SubeKapsamYardimcisi.kisitli());
            return null;
        }).when(filterChain).doFilter(eq(request), any());

        filter().doFilterInternal(request, new MockHttpServletResponse(), filterChain);

        verify(filterChain).doFilter(eq(request), any());
    }
}
