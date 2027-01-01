package com.raspel.erp.controller.sistem;

import com.raspel.erp.service.sistem.DosyaSaklamaService;
import com.raspel.erp.service.sistem.KullaniciService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** Saklama suresi dolacak kayitlarin salt okunur onizlemesi (yalnizca ADMIN). */
@Tag(name = "Dosya Saklama", description = "Saklama suresi onizleme (yalnizca ADMIN)")
@RestController
@RequestMapping("/api/saklama")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class DosyaSaklamaController {

    private final DosyaSaklamaService dosyaSaklamaService;
    private final KullaniciService kullaniciService;

    @GetMapping("/onizleme")
    @Operation(summary = "Suresi dolan sohbet ve gorev kayitlarini silmeden raporla")
    public ResponseEntity<Map<String, Object>> onizleme() {
        kullaniciService.platformYoneticisiGerekir("saklama onizlemesi");
        return ResponseEntity.ok(dosyaSaklamaService.onizleme());
    }
}
