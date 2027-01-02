package com.raspel.erp.controller;

import com.raspel.erp.controller.ik.ResmiIkController;
import com.raspel.erp.dto.ik.*;
import com.raspel.erp.service.ik.ResmiIkService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ResmiIkController.class)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@AutoConfigureMockMvc(addFilters = false)
@Import(TestSecurityMocks.class)
class ResmiIkControllerTest {

    @Autowired private MockMvc mockMvc;
    @MockitoBean private ResmiIkService resmiIkService;

    @Test
    void ayarGetir_donar() throws Exception {
        when(resmiIkService.ayarGetir(1L)).thenReturn(ResmiIkAyarDTO.builder()
                .id(1L).isyeriSicilNo("1234567").isyeriAdi("RasPel").build());

        mockMvc.perform(get("/api/resmi-ik/ayar")
                        .requestAttr("sirketId", 1L)
                        .requestAttr("kullaniciId", 9L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.isyeriSicilNo").value("1234567"));
    }

    @Test
    void ayarKaydet_donar() throws Exception {
        when(resmiIkService.ayarKaydet(any(), eq(1L))).thenReturn(ResmiIkAyarDTO.builder()
                .isyeriSicilNo("7654321").build());

        mockMvc.perform(put("/api/resmi-ik/ayar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"isyeriSicilNo\":\"7654321\"}")
                        .requestAttr("sirketId", 1L)
                        .requestAttr("kullaniciId", 9L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.isyeriSicilNo").value("7654321"));
    }

    @Test
    void ozet_donar() throws Exception {
        when(resmiIkService.ozet(1L)).thenReturn(ResmiIkOzetDTO.builder()
                .taslak(3).hazir(1).gonderilen(2).onaylanan(4).reddedilen(1).iptal(0).toplam(11).build());

        mockMvc.perform(get("/api/resmi-ik/ozet")
                        .requestAttr("sirketId", 1L)
                        .requestAttr("kullaniciId", 9L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.taslak").value(3))
                .andExpect(jsonPath("$.toplam").value(11));
    }

    @Test
    void bildirimler_filtreleriGecirir() throws Exception {
        when(resmiIkService.bildirimleriGetir(1L, "ISEGIRIS", "TASLAK", "2026-03", "ali"))
                .thenReturn(List.of(ResmiIkBildirimDTO.builder().id(5L).tur("ISEGIRIS").durum("TASLAK").build()));

        mockMvc.perform(get("/api/resmi-ik/bildirimler")
                        .param("tur", "ISEGIRIS")
                        .param("durum", "TASLAK")
                        .param("donem", "2026-03")
                        .param("q", "ali")
                        .requestAttr("sirketId", 1L)
                        .requestAttr("kullaniciId", 9L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(5));
    }

    @Test
    void bildirimOlustur_donar() throws Exception {
        when(resmiIkService.bildirimOlustur(any(), eq(1L), eq(9L)))
                .thenReturn(ResmiIkBildirimDTO.builder().id(12L).tur("ISEGIRIS").durum("TASLAK").build());

        mockMvc.perform(post("/api/resmi-ik/bildirimler")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"personelId\":5,\"tur\":\"ISEGIRIS\",\"islemTarihi\":\"2026-03-05\"}")
                        .requestAttr("sirketId", 1L)
                        .requestAttr("kullaniciId", 9L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(12));

        verify(resmiIkService).bildirimOlustur(any(ResmiIkBildirimIstek.class), eq(1L), eq(9L));
    }

    @Test
    void durumGuncelle_donar() throws Exception {
        when(resmiIkService.durumGuncelle(eq(12L), any(), eq(1L)))
                .thenReturn(ResmiIkBildirimDTO.builder().id(12L).durum("E_DEVLETTE_GONDERILDI").build());

        mockMvc.perform(post("/api/resmi-ik/bildirimler/12/durum")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"durum\":\"E_DEVLETTE_GONDERILDI\",\"referansNo\":\"SGK-1\"}")
                        .requestAttr("sirketId", 1L)
                        .requestAttr("kullaniciId", 9L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.durum").value("E_DEVLETTE_GONDERILDI"));
    }

    @Test
    void bildirimSil_noContent() throws Exception {
        mockMvc.perform(delete("/api/resmi-ik/bildirimler/12")
                        .requestAttr("sirketId", 1L)
                        .requestAttr("kullaniciId", 9L))
                .andExpect(status().isNoContent());

        verify(resmiIkService).bildirimSil(12L, 1L);
    }

    @Test
    void taslaklariTamamla_donar() throws Exception {
        when(resmiIkService.taslaklariTamamla(1L, 9L))
                .thenReturn(TaslakTamamlamaSonucDTO.builder().olusturulan(2).build());

        mockMvc.perform(post("/api/resmi-ik/taslaklari-tamamla")
                        .requestAttr("sirketId", 1L)
                        .requestAttr("kullaniciId", 9L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.olusturulan").value(2));
    }

    @Test
    void ebildirgeMutabakat_donar() throws Exception {
        when(resmiIkService.ebildirgeMutabakat("2026-03", "ASIL", 1L))
                .thenReturn(EbildirgeMutabakatDTO.builder()
                        .donem("2026-03").altTur("ASIL").personelSayisi(2).taslakSayisi(1).eksikSayisi(1)
                        .satirlar(List.of(EbildirgeMutabakatDTO.Satir.builder()
                                .personelId(5L).adSoyad("Ali Veli").primGunSayisi(30).build()))
                        .build());

        mockMvc.perform(get("/api/resmi-ik/ebildirge/2026-03/mutabakat")
                        .param("altTur", "ASIL")
                        .requestAttr("sirketId", 1L)
                        .requestAttr("kullaniciId", 9L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.personelSayisi").value(2))
                .andExpect(jsonPath("$.satirlar[0].adSoyad").value("Ali Veli"));
    }

    @Test
    void ebildirgeOlustur_donar() throws Exception {
        when(resmiIkService.ebildirgeTaslakOlustur("2026-03", "ASIL", 1L, 9L))
                .thenReturn(EbildirgeOlusturSonucDTO.builder()
                        .donem("2026-03").altTur("ASIL").olusturulan(2).guncellenen(1).atlanan(0).build());

        mockMvc.perform(post("/api/resmi-ik/ebildirge/2026-03/olustur")
                        .param("altTur", "ASIL")
                        .requestAttr("sirketId", 1L)
                        .requestAttr("kullaniciId", 9L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.olusturulan").value(2));
    }

    @Test
    void ebildirgeDisaAktar_csvIndirilir() throws Exception {
        when(resmiIkService.ebildirgeDisariAktar("2026-03", "ASIL", "csv", 1L))
                .thenReturn(new ResmiIkService.DosyaCikti("a;b\n1;2".getBytes(), "text/csv; charset=UTF-8",
                        "e-bildirge-2026-03-ASIL.csv"));

        mockMvc.perform(get("/api/resmi-ik/ebildirge/2026-03/disa-aktar")
                        .param("altTur", "ASIL")
                        .param("format", "csv")
                        .requestAttr("sirketId", 1L)
                        .requestAttr("kullaniciId", 9L))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition",
                        org.hamcrest.Matchers.containsString("e-bildirge-2026-03-ASIL.csv")));
    }
}
