package com.raspel.erp.controller.pazarlama;

import com.raspel.erp.exception.ResourceNotFoundException;
import com.raspel.erp.service.pazarlama.PazarlamaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.nio.charset.StandardCharsets;

/** Tokenli public kampanya takip uclari (acilma, tiklama, abonelikten cikma). */
@Tag(name = "Pazarlama Takip", description = "E-posta acilma, tikla ve abonelikten cikma takibi")
@RestController
@RequestMapping("/api/pazarlama/takip")
@RequiredArgsConstructor
public class PazarlamaTakipController {

    private final PazarlamaService service;

    private static final MediaType HTML_UTF8 = new MediaType("text", "html", StandardCharsets.UTF_8);

    @GetMapping("/acilma/{token}")
    @Operation(summary = "1x1 seffaf acilma pikseli")
    public ResponseEntity<byte[]> acilma(@PathVariable String token) {
        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_GIF)
                .header("Cache-Control", "no-store, no-cache, must-revalidate")
                .body(service.takipAcilma(token));
    }

    @GetMapping("/tiklama/{token}")
    @Operation(summary = "Tiklama kaydi ve yonlendirme")
    public ResponseEntity<Void> tiklama(@PathVariable String token,
                                       @RequestParam(required = false) String url) {
        String hedef = service.takipTiklama(token, url);
        return ResponseEntity.status(HttpStatus.FOUND).location(URI.create(hedef)).build();
    }

    @GetMapping("/abonelikten-cik/{token}")
    @Operation(summary = "Abonelikten cikma onay sayfasi")
    public ResponseEntity<String> aboneliktenCik(@PathVariable String token) {
        try {
            service.takipAboneliktenCik(token);
            return ResponseEntity.ok()
                    .contentType(HTML_UTF8)
                    .body("<!DOCTYPE html><html><head><meta charset=\"UTF-8\"><title>Abonelikten cikti</title></head>"
                            + "<body><h1>Abonelikten çıktınız.</h1>"
                            + "<p>Bundan sonra tarafiniza kampanya gonderimi yapilmayacaktir.</p></body></html>");
        } catch (ResourceNotFoundException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .contentType(HTML_UTF8)
                    .body("<!DOCTYPE html><html><head><meta charset=\"UTF-8\"><title>Bulunamadi</title></head>"
                            + "<body><h1>Abonelik kaydi bulunamadi.</h1></body></html>");
        }
    }
}
