package com.raspel.erp.controller.destek;

import com.raspel.erp.service.destek.DestekTalepService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/** Tokenli public destek talebi portali (oturum gerektirmez). */
@Tag(name = "Yardim Masasi Public Portal", description = "Tokenli destek talebi goruntuleme ve musteri mesaji")
@RestController
@RequestMapping("/api/destek/public")
@RequiredArgsConstructor
public class DestekPublicController {

    private final DestekTalepService talepService;

    @GetMapping("/talep/{token}")
    @Operation(summary = "Talep durumu ve mesajlari")
    public ResponseEntity<Map<String, Object>> talep(@PathVariable String token) {
        return ResponseEntity.ok(talepService.publicTalep(token));
    }

    @PostMapping("/talep/{token}/mesaj")
    @Operation(summary = "Talebe musteri mesaji ekle")
    public ResponseEntity<Map<String, Object>> mesaj(@PathVariable String token,
                                                     @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(talepService.publicMesaj(token, body));
    }
}
