package com.raspel.erp.controller.tedarik;

import com.raspel.erp.service.tedarik.TedarikService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/** Tokenli public tedarikci teklif toplama uclari (oturum gerektirmez). */
@Tag(name = "Tedarik Public", description = "Tedarikci teklif formu: token ile goruntuleme ve teklif verme")
@RestController
@RequestMapping("/api/tedarik/public")
@RequiredArgsConstructor
public class TedarikPublicController {

    private final TedarikService tedarikService;

    @GetMapping("/teklif/{token}")
    @Operation(summary = "Teklif daveti ve mevcut teklif bilgisi")
    public ResponseEntity<Map<String, Object>> teklif(@PathVariable String token) {
        return ResponseEntity.ok(tedarikService.publicTeklif(token));
    }

    @PostMapping("/teklif/{token}")
    @Operation(summary = "Teklif gonder (upsert)")
    public ResponseEntity<Map<String, Object>> teklifVer(@PathVariable String token,
                                                         @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(tedarikService.publicTeklifVer(token, body));
    }
}
