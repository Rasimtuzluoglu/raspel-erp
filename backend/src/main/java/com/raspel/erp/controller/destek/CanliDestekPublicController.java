package com.raspel.erp.controller.destek;

import com.raspel.erp.service.destek.CanliDestekService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/** Public canli destek widget uclari (oturum gerektirmez; widget anahtari / token ile calisir). */
@Tag(name = "Canli Destek Public", description = "Ziyaretci oturumu baslatma, mesajlasma ve durum sorgulama")
@RestController
@RequestMapping("/api/canli-destek/public")
@RequiredArgsConstructor
public class CanliDestekPublicController {

    private final CanliDestekService service;

    @PostMapping("/oturum")
    @Operation(summary = "Ziyaretci oturumu baslat")
    public ResponseEntity<Map<String, Object>> oturum(@RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(service.publicOturumOlustur(body));
    }

    @GetMapping("/oturum/{token}")
    @Operation(summary = "Ziyaretci oturum durumu ve mesajlari")
    public ResponseEntity<Map<String, Object>> oturumDurum(@PathVariable String token) {
        return ResponseEntity.ok(service.publicOturum(token));
    }

    @PostMapping("/oturum/{token}/mesaj")
    @Operation(summary = "Ziyaretci mesaji gonder")
    public ResponseEntity<Map<String, Object>> mesaj(@PathVariable String token,
                                                     @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(service.publicMesaj(token, body));
    }
}
