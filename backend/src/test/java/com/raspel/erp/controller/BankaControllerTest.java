package com.raspel.erp.controller;

import com.raspel.erp.config.security.YetkiKontrol;
import com.raspel.erp.dto.finans.BankaDTO;
import com.raspel.erp.dto.finans.BankaHareketiDTO;
import com.raspel.erp.dto.finans.BankaManuelHareketIstek;
import com.raspel.erp.exception.ResourceNotFoundException;
import com.raspel.erp.service.finans.BankaMutabakatService;
import com.raspel.erp.service.finans.BankaService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;

import java.math.BigDecimal;
import java.util.List;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.test.annotation.DirtiesContext;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import com.raspel.erp.entity.finans.Banka;
import com.raspel.erp.controller.finans.BankaController;

@WebMvcTest(BankaController.class)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@AutoConfigureMockMvc(addFilters = false)
@Import(TestSecurityMocks.class)
class BankaControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    
    @MockitoBean
    private BankaService bankaService;

    @MockitoBean
    private BankaMutabakatService bankaMutabakatService;

    @MockitoBean
    private YetkiKontrol yetkiKontrol;

    @Test
    void shouldGetAll() throws Exception {
        var list = List.of(BankaDTO.builder().id(1L).ad("Ziraat Bankası").bakiye(BigDecimal.valueOf(10000)).build());
        when(bankaService.tumBankalariGetir(anyLong(), any(Pageable.class))).thenReturn(new PageImpl<>(list));

        mockMvc.perform(get("/api/bankalar").requestAttr("sirketId", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].ad").value("Ziraat Bankası"));
    }

    @Test
    void shouldGetById() throws Exception {
        var dto = BankaDTO.builder().id(1L).ad("Ziraat Bankası").hesapNo("123456").iban("TR123456789").build();
        when(bankaService.bankaGetir(1L)).thenReturn(dto);

        mockMvc.perform(get("/api/bankalar/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hesapNo").value("123456"));
    }

    @Test
    void shouldReturnNotFoundWhenGetById() throws Exception {
        when(bankaService.bankaGetir(anyLong())).thenThrow(new ResourceNotFoundException("Banka", 999L));

        mockMvc.perform(get("/api/bankalar/999"))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldCreate() throws Exception {
        var dto = BankaDTO.builder().id(1L).ad("Yeni Banka").hesapNo("654321").build();
        when(bankaService.bankaOlustur(any(BankaDTO.class), anyLong())).thenReturn(dto);

        mockMvc.perform(post("/api/bankalar")
                        .requestAttr("sirketId", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.ad").value("Yeni Banka"));
    }

    @Test
    void shouldUpdate() throws Exception {
        var dto = BankaDTO.builder().id(1L).ad("Güncel Banka").hesapNo("111222").build();
        when(bankaService.bankaGuncelle(eq(1L), any(BankaDTO.class))).thenReturn(dto);

        mockMvc.perform(put("/api/bankalar/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ad").value("Güncel Banka"));
    }

    @Test
    void shouldDelete() throws Exception {
        doNothing().when(bankaService).bankaSil(1L);

        mockMvc.perform(delete("/api/bankalar/1"))
                .andExpect(status().isNoContent());
    }

    @Test
    void shouldReturnErrorWhenDeleteNonExistent() throws Exception {
        doThrow(new ResourceNotFoundException("Banka", 999L)).when(bankaService).bankaSil(999L);

        mockMvc.perform(delete("/api/bankalar/999"))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldGetOzet() throws Exception {
        when(bankaService.ozet(1L)).thenReturn(com.raspel.erp.dto.finans.BankaOzetDTO.builder()
                .toplamBanka(3).toplamBakiye(BigDecimal.valueOf(1500))
                .pozitifBakiye(BigDecimal.valueOf(2000)).eslesmemisHareket(2).build());

        mockMvc.perform(get("/api/bankalar/ozet").requestAttr("sirketId", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.toplamBanka").value(3))
                .andExpect(jsonPath("$.eslesmemisHareket").value(2));
    }

    @Test
    void shouldGetHareketler() throws Exception {
        when(bankaMutabakatService.listele(eq(1L), eq(7L))).thenReturn(List.of(
                BankaHareketiDTO.builder().id(11L).aciklama("Hareket")
                        .kaynak("DEFTER").kaynakTip("MANUEL").paraBirimi("TRY").build()));

        mockMvc.perform(get("/api/bankalar/1/hareketler").requestAttr("sirketId", 7L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].aciklama").value("Hareket"))
                .andExpect(jsonPath("$[0].kaynakTip").value("MANUEL"));
    }

    @Test
    void shouldCreateManuelHareket() throws Exception {
        when(bankaService.hareketEkle(eq(1L), any(BankaManuelHareketIstek.class), eq(7L), eq(3L)))
                .thenReturn(BankaHareketiDTO.builder().id(5L).bankaId(1L)
                        .kaynak("DEFTER").kaynakTip("MANUEL").paraBirimi("TRY")
                        .alacak(BigDecimal.valueOf(50)).build());

        mockMvc.perform(post("/api/bankalar/1/hareketler")
                        .requestAttr("sirketId", 7L)
                        .requestAttr("kullaniciId", 3L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"alacak\":50.00,\"aciklama\":\"Manuel\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.kaynak").value("DEFTER"))
                .andExpect(jsonPath("$.kaynakTip").value("MANUEL"))
                .andExpect(jsonPath("$.paraBirimi").value("TRY"))
                .andExpect(jsonPath("$.alacak").value(50));
    }

    @Test
    void shouldRejectInvalidManuelHareket() throws Exception {
        mockMvc.perform(post("/api/bankalar/1/hareketler")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"borc\":-5}"))
                .andExpect(status().isBadRequest());

        verify(bankaService, never()).hareketEkle(any(), any(), any(), any());
    }

    @Test
    void shouldDeleteManuelHareket() throws Exception {
        doNothing().when(bankaService).hareketSilManuel(1L, 5L, 7L, 3L);

        mockMvc.perform(delete("/api/bankalar/1/hareketler/5")
                        .requestAttr("sirketId", 7L)
                        .requestAttr("kullaniciId", 3L))
                .andExpect(status().isNoContent());

        verify(bankaService).hareketSilManuel(1L, 5L, 7L, 3L);
    }

    @Test
    void shouldReturnNotFoundWhenDeleteNonExistentHareket() throws Exception {
        doThrow(new ResourceNotFoundException("Banka hareketi", 999L))
                .when(bankaService).hareketSilManuel(1L, 999L, 7L, 3L);

        mockMvc.perform(delete("/api/bankalar/1/hareketler/999")
                        .requestAttr("sirketId", 7L)
                        .requestAttr("kullaniciId", 3L))
                .andExpect(status().isNotFound());
    }
}




