package com.raspel.erp.controller.finans;

import com.raspel.erp.config.security.YetkiKontrol;
import com.raspel.erp.controller.TestSecurityMocks;
import com.raspel.erp.dto.finans.VirmanDTO;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.service.finans.VirmanService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(VirmanController.class)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@AutoConfigureMockMvc(addFilters = false)
@Import(TestSecurityMocks.class)
class VirmanControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private VirmanService virmanService;

    @MockitoBean
    private YetkiKontrol yetkiKontrol;

    private static final String OLUSTUR_JSON = """
            {"kaynakTur":"CARI","kaynakId":1,"hedefTur":"CARI","hedefId":2,"tutar":400.00,"aciklama":"mahsup"}
            """;

    private VirmanDTO ornekDto() {
        return VirmanDTO.builder()
                .id(7L)
                .virmanNo("VRM-2026-000007")
                .tur("CARI_CARI")
                .kaynakTur("CARI").kaynakId(1L).kaynakAd("Cari A")
                .hedefTur("CARI").hedefId(2L).hedefAd("Cari B")
                .tutar(new BigDecimal("400.00"))
                .paraBirimi("TRY")
                .tarih(LocalDate.of(2026, 1, 15))
                .aciklama("mahsup")
                .durum("TAMAMLANDI")
                .olusturanId(9L)
                .build();
    }

    @Test
    void olustur_201Doner() throws Exception {
        when(virmanService.olustur(any(), eq(5L), eq(9L))).thenReturn(ornekDto());

        mockMvc.perform(post("/api/virman")
                        .requestAttr("sirketId", 5L)
                        .requestAttr("kullaniciId", 9L)
                        .contentType("application/json")
                        .content(OLUSTUR_JSON))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.virmanNo").value("VRM-2026-000007"))
                .andExpect(jsonPath("$.tur").value("CARI_CARI"))
                .andExpect(jsonPath("$.durum").value("TAMAMLANDI"));

        verify(virmanService).olustur(any(), eq(5L), eq(9L));
    }

    @Test
    void olustur_eksikAlan400Doner() throws Exception {
        mockMvc.perform(post("/api/virman")
                        .requestAttr("sirketId", 5L)
                        .requestAttr("kullaniciId", 9L)
                        .contentType("application/json")
                        .content("{\"kaynakTur\":\"CARI\",\"kaynakId\":1,\"hedefTur\":\"CARI\",\"hedefId\":2}"))
                .andExpect(status().isBadRequest());

        verify(virmanService, never()).olustur(any(), any(), any());
    }

    @Test
    void olustur_negatifTutar400Doner() throws Exception {
        mockMvc.perform(post("/api/virman")
                        .requestAttr("sirketId", 5L)
                        .requestAttr("kullaniciId", 9L)
                        .contentType("application/json")
                        .content("{\"kaynakTur\":\"CARI\",\"kaynakId\":1,\"hedefTur\":\"CARI\",\"hedefId\":2,\"tutar\":-10}"))
                .andExpect(status().isBadRequest());

        verify(virmanService, never()).olustur(any(), any(), any());
    }

    @Test
    void listele_filtrelerleDoner() throws Exception {
        Page<VirmanDTO> sayfa = new PageImpl<>(List.of(ornekDto()));
        when(virmanService.listele(eq(5L), eq("abc"), eq("CARI_CARI"), eq("TAMAMLANDI"),
                eq(LocalDate.of(2026, 1, 1)), eq(LocalDate.of(2026, 1, 31)), any(Pageable.class)))
                .thenReturn(sayfa);

        mockMvc.perform(get("/api/virman")
                        .requestAttr("sirketId", 5L)
                        .param("q", "abc")
                        .param("tur", "CARI_CARI")
                        .param("durum", "TAMAMLANDI")
                        .param("baslangic", "2026-01-01")
                        .param("bitis", "2026-01-31"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(7))
                .andExpect(jsonPath("$.content[0].virmanNo").value("VRM-2026-000007"))
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void ozet_doner() throws Exception {
        when(virmanService.ozet(5L)).thenReturn(Map.of(
                "toplamAdet", 2,
                "toplamTutar", new BigDecimal("600.00"),
                "bugunAdet", 1,
                "bugunTutar", new BigDecimal("100.00"),
                "onayBekleyenAdet", 0,
                "iptalAdet", 1));

        mockMvc.perform(get("/api/virman/ozet")
                        .requestAttr("sirketId", 5L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.toplamAdet").value(2))
                .andExpect(jsonPath("$.toplamTutar").value(600.00))
                .andExpect(jsonPath("$.iptalAdet").value(1));
    }

    @Test
    void iptal_basariliDoner() throws Exception {
        VirmanDTO iptal = ornekDto();
        iptal.setDurum("IPTAL");
        iptal.setIptalEdenId(9L);
        iptal.setIptalNedeni("hatalı kayıt");
        when(virmanService.iptal(eq(7L), eq("hatalı kayıt"), eq(9L), eq(5L))).thenReturn(iptal);

        mockMvc.perform(post("/api/virman/7/iptal")
                        .requestAttr("sirketId", 5L)
                        .requestAttr("kullaniciId", 9L)
                        .contentType("application/json")
                        .content("{\"gerekce\":\"hatalı kayıt\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.durum").value("IPTAL"))
                .andExpect(jsonPath("$.iptalNedeni").value("hatalı kayıt"));
    }

    @Test
    void iptal_kisaGerekce400Doner() throws Exception {
        mockMvc.perform(post("/api/virman/7/iptal")
                        .requestAttr("sirketId", 5L)
                        .requestAttr("kullaniciId", 9L)
                        .contentType("application/json")
                        .content("{\"gerekce\":\"ab\"}"))
                .andExpect(status().isBadRequest());

        verify(virmanService, never()).iptal(any(), any(), any(), any());
    }

    @Test
    void iptal_isKuraliHatasi4xxDoner() throws Exception {
        when(virmanService.iptal(eq(7L), eq("gecersiz iptal"), eq(9L), eq(5L)))
                .thenThrow(new BusinessException("Bu virman zaten iptal edilmiş"));

        mockMvc.perform(post("/api/virman/7/iptal")
                        .requestAttr("sirketId", 5L)
                        .requestAttr("kullaniciId", 9L)
                        .contentType("application/json")
                        .content("{\"gerekce\":\"gecersiz iptal\"}"))
                .andExpect(status().is4xxClientError());
    }
}
