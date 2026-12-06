package com.raspel.erp.controller;

import com.raspel.erp.entity.sistem.AuditLog;
import com.raspel.erp.service.sistem.AuditLogService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;

import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.test.annotation.DirtiesContext;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import com.raspel.erp.controller.sistem.AuditLogController;
import com.raspel.erp.entity.sistem.Kullanici;

@WebMvcTest(AuditLogController.class)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@AutoConfigureMockMvc(addFilters = false)
@Import(TestSecurityMocks.class)
class AuditLogControllerTest {

    @Autowired
    private MockMvc mockMvc;

    
    @MockitoBean
    private AuditLogService auditLogService;

    @Test
    void shouldGetAll() throws Exception {
        var list = List.of(
                com.raspel.erp.dto.sistem.AuditLogDTO.builder()
                        .id(1L).islem("GIRIS").entityAdi("Kullanici").entityId(1L)
                        .kullaniciAdi("Admin").tarih(LocalDateTime.now()).build()
        );
        when(auditLogService.filtreliGetirDTO(isNull(), isNull(), isNull(), isNull(), isNull(), isNull(), isNull(), isNull(), isNull(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(list));

        mockMvc.perform(get("/api/audit-log"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].islem").value("GIRIS"))
                .andExpect(jsonPath("$.content[0].entityAdi").value("Kullanici"))
                .andExpect(jsonPath("$.content[0].kullaniciAdi").value("Admin"));
    }

    @Test
    void shouldFilterByIslem() throws Exception {
        var list = List.of(
                com.raspel.erp.dto.sistem.AuditLogDTO.builder()
                        .id(1L).islem("SIL").entityAdi("Cari").tarih(LocalDateTime.now()).build()
        );
        when(auditLogService.filtreliGetirDTO(isNull(), isNull(), eq("SIL"), isNull(), isNull(), isNull(), isNull(), isNull(), isNull(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(list));

        mockMvc.perform(get("/api/audit-log").param("islem", "SIL"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].islem").value("SIL"));
    }

    @Test
    void shouldGetOzet() throws Exception {
        when(auditLogService.ozet(isNull(), isNull(), isNull(), isNull(), isNull(), isNull(), isNull()))
                .thenReturn(com.raspel.erp.dto.sistem.AuditLogOzetDTO.builder()
                        .toplam(3).islemBazli(java.util.Map.of("SIL", 2L, "OLUSTUR", 1L)).build());

        mockMvc.perform(get("/api/audit-log/ozet"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.toplam").value(3))
                .andExpect(jsonPath("$.islemBazli.SIL").value(2));
    }

    @Test
    void shouldGetIslemTipleri() throws Exception {
        when(auditLogService.islemTipleri(any())).thenReturn(List.of("GIRIS", "SIL"));

        mockMvc.perform(get("/api/audit-log/islem-tipleri"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0]").value("GIRIS"));
    }
}




