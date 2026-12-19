package com.raspel.erp.controller.envanter;

import com.raspel.erp.dto.envanter.StokDTO;
import com.raspel.erp.dto.envanter.StokHareketDTO;
import com.raspel.erp.dto.envanter.KritikStokDTO;
import com.raspel.erp.dto.envanter.StokOzetDTO;
import com.raspel.erp.dto.envanter.StokBarkodDTO;
import com.raspel.erp.dto.envanter.BarkodCozumDTO;
import com.raspel.erp.dto.envanter.StokVaryantIstek;
import com.raspel.erp.service.envanter.StokService;
import com.raspel.erp.service.envanter.StokAnalizService;
import com.raspel.erp.service.sistem.QRService;
import com.raspel.erp.service.sistem.BarkodService;
import com.raspel.erp.service.sistem.PdfRaporService;
import com.raspel.erp.service.sistem.PdfMetin;
import com.raspel.erp.util.EtiketIcerikUtil;
import com.raspel.erp.util.SayfalamaUtil;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.exception.ResourceNotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import com.raspel.erp.entity.envanter.Stok;

@Tag(name = "Stoklar", description = "Stok yönetimi API")
@RestController
@RequestMapping("/api/stoklar")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN', 'USER', 'MUHASEBE')")
public class StokController {

    private final StokService stokService;
    private final StokAnalizService stokAnalizService;
    private final QRService qrService;
    private final BarkodService barkodService;
    private final PdfRaporService pdfRaporService;
    private final com.raspel.erp.service.sube.SubeErisimService subeErisimService;

    private Long aktifSube(HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        if (subeErisimService == null) return null;
        com.raspel.erp.service.sube.SubeErisimService.Kapsam k = subeErisimService.kapsam(request, sirketId);
        return k != null ? k.aktifSubeId() : null;
    }

    @GetMapping
    @Operation(summary = "Tüm stokları getir (sayfalı)", description = "Tüm stokları sayfalı olarak listeler")
    @PreAuthorize("hasAnyRole('ADMIN', 'USER', 'MUHASEBE', 'DRIVER')")
    public ResponseEntity<Page<StokDTO>> tumu(
            HttpServletRequest request,
            @PageableDefault(size = 50) Pageable pageable) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.ok(stokService.tumunuGetir(sirketId, pageable));
    }

    @GetMapping("/ozet")
    @Operation(summary = "Stok ozeti", description = "Toplam urun, kritik stok, toplam stok degeri ve kategori sayisi")
    public ResponseEntity<StokOzetDTO> ozet(HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.ok(stokService.ozet(sirketId));
    }

    @GetMapping("/barkod/{kod}")
    @Operation(summary = "Barkod ile stok bul", description = "Ana barkod, ek barkod veya stok koduna göre eşleşen ilk stoğu döndürür (tarama akışları için)")
    public ResponseEntity<StokDTO> barkodIleBul(@PathVariable String kod, HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        StokDTO dto = stokService.barkodIleBul(kod, sirketId);
        if (dto == null) {
            throw new ResourceNotFoundException("Barkod eşleşen stok bulunamadı: " + kod);
        }
        return ResponseEntity.ok(dto);
    }

    @GetMapping("/barkod-cozumle/{kod}")
    @Operation(summary = "Barkod çözümle (POS)", description = "Normal/ek barkod veya 13 haneli terazi barkodunu çözer; terazi barkodunda miktar ve birim fiyat döner")
    public ResponseEntity<BarkodCozumDTO> barkodCozumle(@PathVariable String kod, HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.ok(stokService.barkodCozumle(kod, sirketId));
    }

    @GetMapping("/{id}/barkodlar")
    @Operation(summary = "Ek barkodları listele", description = "Stok kartına bağlı ek barkodları döndürür")
    public ResponseEntity<List<StokBarkodDTO>> barkodlariGetir(@PathVariable Long id, HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.ok(stokService.barkodlariGetir(id, sirketId));
    }

    @PostMapping("/{id}/barkodlar")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'STOK_WRITE')")
    @Operation(summary = "Ek barkod ekle", description = "Stoğa alternatif/tedarikçi barkodu ekler")
    public ResponseEntity<StokBarkodDTO> barkodEkle(
            @PathVariable Long id,
            @RequestBody BarkodIstek istek,
            HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        if (istek == null) throw new BusinessException("Barkod bilgisi zorunludur");
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(stokService.barkodEkle(id, sirketId, istek.barkod(), istek.tip(), istek.aciklama()));
    }

    @DeleteMapping("/barkodlar/{barkodId}")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'STOK_WRITE')")
    @Operation(summary = "Ek barkod sil", description = "Stoğa bağlı ek barkodu siler")
    public ResponseEntity<Void> barkodSil(@PathVariable Long barkodId, HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        stokService.barkodSil(barkodId, sirketId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/varyantlar")
    @Operation(summary = "Varyantları listele", description = "Üst ürüne bağlı varyantları döndürür")
    public ResponseEntity<List<StokDTO>> varyantlariGetir(@PathVariable Long id, HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.ok(stokService.varyantlariGetir(id, sirketId));
    }

    @PostMapping("/{id}/varyantlar")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'STOK_WRITE')")
    @Operation(summary = "Varyant oluştur", description = "Üst ürün altında yeni satılabilir varyant stok kartları oluşturur")
    public ResponseEntity<List<StokDTO>> varyantOlustur(
            @PathVariable Long id,
            @jakarta.validation.Valid @RequestBody StokVaryantIstek istek,
            HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(stokService.varyantOlustur(id, sirketId, istek != null ? istek.getVaryantlar() : null));
    }

    @GetMapping("/{id}/etiket-qr")
    @Operation(summary = "Stok QR kodu (PNG)", description = "Stoğun barkod/kod bilgisini içeren QR kodu görüntüsü üretir; opsiyonel ek barkod seçilebilir")
    public ResponseEntity<byte[]> etiketQr(@PathVariable Long id,
                                           @RequestParam(required = false) String barkod) {
        Stok stok = stokService.entityGetir(id);
        String secilen = barkod == null ? null : barkod.trim();
        if (secilen != null && !secilen.isEmpty() && !stokService.stokBarkoduMu(stok.getId(), secilen)) {
            throw new BusinessException("Seçilen barkod bu stoğa ait değil: " + secilen);
        }
        String[] icerik = etiketIcerikleri(stok, secilen);
        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_PNG)
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .body(qrService.qrPng(icerik[0], 300));
    }

    @GetMapping("/{id}/etiket")
    @Operation(summary = "Raf etiketi (PDF)", description = "Ürün adı, kod, barkod, QR, raf no ve fiyat içeren etiket PDF'i üretir. Opsiyonel barkod ile ek barkod seçilebilir.")
    public ResponseEntity<byte[]> etiketPdf(
            @PathVariable Long id,
            @RequestParam(defaultValue = "IKISI") String tip,
            @RequestParam(required = false) String barkod,
            HttpServletRequest request) {
        Stok stok = stokService.entityGetir(id);
        String secilen = barkod == null ? null : barkod.trim();
        if (secilen != null && !secilen.isEmpty() && !stokService.stokBarkoduMu(stok.getId(), secilen)) {
            throw new BusinessException("Seçilen barkod bu stoğa ait değil: " + secilen);
        }
        String[] icerik = etiketIcerikleri(stok, secilen);
        byte[] qr = qrService.qrPng(icerik[0], 600);
        byte[] barkodPng = barkodService.barkodPng(icerik[1], 1200, 300);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=etiket-" + stok.getId() + ".pdf")
                .body(pdfRaporService.stokEtiketi(stok, qr, barkodPng, tip, PdfMetin.of(request.getHeader("Accept-Language"))));
    }

    /** Etiket QR ve CODE128 icerigi: secilen ek barkod varsa onu, yoksa stokun birincil etiket kodunu kullanir. */
    private String[] etiketIcerikleri(Stok stok, String secilenBarkod) {
        if (secilenBarkod != null && !secilenBarkod.isBlank()) {
            String kod = secilenBarkod.trim();
            String sadelesmis = EtiketIcerikUtil.asciiSadelestir(kod);
            if (sadelesmis.isBlank()) sadelesmis = "STK" + stok.getId();
            return new String[]{kod, sadelesmis};
        }
        return new String[]{EtiketIcerikUtil.qrIcerik(stok), EtiketIcerikUtil.barkodIcerik(stok)};
    }

    @PostMapping("/etiketler")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'STOK_WRITE')")
    @Operation(summary = "Toplu raf etiketi (PDF)", description = "Seçilen stoklar için adetli çok sayfalı etiket PDF'i üretir. tip: BARKOD | QR | IKISI")
    public ResponseEntity<byte[]> etiketler(@RequestBody EtiketIstek istek, HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        int limit = 500;
        List<PdfRaporService.EtiketVeri> veriler = new java.util.ArrayList<>();
        String tip = istek != null && istek.tip() != null ? istek.tip() : "IKISI";
        if (istek != null && istek.kalemler() != null) {
            for (EtiketKalem k : istek.kalemler()) {
                if (k == null || k.stokId() == null || veriler.size() >= limit) continue;
                Stok stok = stokService.entityGetir(k.stokId());
                if (sirketId != null && !sirketId.equals(stok.getSirketId())) continue;
                String secilen = k.barkod() == null ? null : k.barkod().trim();
                if (secilen != null && !secilen.isEmpty() && !stokService.stokBarkoduMu(stok.getId(), secilen)) {
                    throw new BusinessException("Seçilen barkod bu stoğa ait değil: " + secilen);
                }
                int adet = k.adet() != null ? Math.max(1, Math.min(k.adet(), 100)) : 1;
                String[] icerik = etiketIcerikleri(stok, secilen);
                byte[] qr = qrService.qrPng(icerik[0], 600);
                byte[] barkod = barkodService.barkodPng(icerik[1], 1200, 300);
                for (int i = 0; i < adet && veriler.size() < limit; i++) {
                    veriler.add(new PdfRaporService.EtiketVeri(stok, qr, barkod, tip));
                }
            }
        }
        if (veriler.isEmpty()) {
            throw new BusinessException("Etiket üretilecek stok seçilmedi");
        }
        byte[] pdf = pdfRaporService.stokEtiketleri(veriler, PdfMetin.of(request.getHeader("Accept-Language")));
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=etiketler.pdf")
                .body(pdf);
    }

    @GetMapping("/barkod-onerisi")
    @Operation(summary = "Yeni barkod önerisi", description = "Yeni ürün formu için sıradaki EAN-13 barkodu önerir (kayıtta boş bırakılırsa otomatik üretilir)")
    public ResponseEntity<Map<String, String>> barkodOnerisi(HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.ok(Map.of("barkod", stokService.barkodOnerisi(sirketId)));
    }

    @PostMapping("/barkod-uret")
    @Operation(summary = "Otomatik barkod üret", description = "Barkodu boş olan seçili stoklara EAN-13 barkod üretir ve kaydeder")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'STOK_WRITE')")
    public ResponseEntity<Map<String, Object>> barkodUret(@RequestBody BarkodUretIstek istek, HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        int uretildi = stokService.barkodUret(istek != null ? istek.idler() : null, sirketId);
        return ResponseEntity.ok(Map.of("uretildi", uretildi));
    }

    record EtiketKalem(Long stokId, Integer adet, String barkod) {}
    record EtiketIstek(String tip, List<EtiketKalem> kalemler) {}
    record BarkodUretIstek(List<Long> idler) {}
    record BarkodIstek(String barkod, String tip, String aciklama) {}

    @GetMapping("/filtreli")
    @Operation(summary = "Stokları filtrele (sayfalı)", description = "Arama, kategori, marka, stok grubu, fiyat aralığı ve stokta olma durumuna göre sunucu tarafında filtreler")
    public ResponseEntity<Page<StokDTO>> filtreli(
            HttpServletRequest request,
            @PageableDefault(size = 25) Pageable pageable,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String kategori,
            @RequestParam(required = false) String marka,
            @RequestParam(required = false) String stokGrubu,
            @RequestParam(required = false) java.math.BigDecimal minFiyat,
            @RequestParam(required = false) java.math.BigDecimal maxFiyat,
            @RequestParam(required = false) Long depoId,
            // POS katalogu: "sadece stokta" filtresi sunucuda cozulur, yoksa
            // yalniz yuklenen sayfalar taranir ve sonuc yaniltici olur.
            @RequestParam(required = false) Boolean sadeceStokta) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.ok(stokService.filtreli(sirketId, q, kategori, marka, stokGrubu,
                minFiyat, maxFiyat, depoId, sadeceStokta, pageable));
    }

    @GetMapping("/gruplama-dagilimi")
    @Operation(summary = "Kategori / üretim tipi dağılımı",
            description = "Tüm katalogdan kategori ve üretim tipi değerlerini ürün sayılarıyla döner (liste çipleri ve toplu fiyat hedefleri için).")
    public ResponseEntity<java.util.Map<String, Object>> gruplamaDagilimi(HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.ok(stokService.gruplamaDagilimi(sirketId));
    }

    @GetMapping("/ara")
    @Operation(summary = "Stok ara", description = "Stokları ada/barkoda göre arar")
    public ResponseEntity<List<StokDTO>> ara(@RequestParam String q, HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.ok(stokService.ara(q, sirketId));
    }

    @GetMapping("/satis-onerileri")
    @Operation(summary = "Satış ekranı ürün önerisi",
            description = "Yazarken arama (typeahead) için sınırlı ürün önerisi. Tam barkod/stok kodu eşleşmesinde tek kayıt döner.")
    public ResponseEntity<List<StokDTO>> satisOnerileri(
            @RequestParam String q,
            @RequestParam(required = false) Integer limit,
            HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.ok(stokService.satisOnerileri(q, sirketId, limit));
    }

    @GetMapping("/en-cok-satanlar")
    @Operation(summary = "En çok satanlar", description = "Satış miktarına göre en çok satan ürünleri tam detaylarıyla getirir (POS hızlı erişim)")
    public ResponseEntity<List<StokDTO>> enCokSatanlar(
            HttpServletRequest request,
            @RequestParam(defaultValue = "12") int limit) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.ok(stokService.enCokSatanlar(sirketId, limit));
    }

    @GetMapping("/kritik")
    @Operation(summary = "Kritik stoklar", description = "Kritik seviyeye düşen stokları ve önerilen sipariş miktarlarını listeler")
    public ResponseEntity<List<KritikStokDTO>> kritikStoklar(HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.ok(stokService.kritikStoklar(sirketId));
    }

    @GetMapping("/talep-tahmini")
    @Operation(summary = "Akıllı talep tahmini", description = "Tüketim trendlerine göre tahmini tükenme günü ve proaktif sipariş önerilerini getirir")
    public ResponseEntity<List<com.raspel.erp.dto.envanter.TalepTahminiDTO>> talepTahmini(HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.ok(stokService.talepTahmini(sirketId));
    }

    @GetMapping("/{id}")
    @Operation(summary = "ID'ye göre stok getir", description = "Stok ID'sine göre detayları getirir")
    public ResponseEntity<StokDTO> getir(@PathVariable Long id) { return ResponseEntity.ok(stokService.getir(id)); }

    // ÇOKLU FİYAT

    @GetMapping("/{id}/fiyatlar")
    @Operation(summary = "Stok fiyatlarını getir", description = "Bir stoğa ait tüm fiyat tanımlarını listeler")
    public ResponseEntity<List<com.raspel.erp.dto.envanter.StokFiyatDTO>> fiyatlar(@PathVariable Long id) {
        return ResponseEntity.ok(stokService.fiyatlariGetir(id));
    }

    @GetMapping("/fiyatlar")
    @Operation(summary = "Birden fazla stok fiyatını getir", description = "Verilen stok ID'leri için fiyat tanımlarını tek istekte döner")
    public ResponseEntity<Map<Long, List<com.raspel.erp.dto.envanter.StokFiyatDTO>>> topluFiyatlar(
            @RequestParam("ids") List<Long> ids,
            HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.ok(stokService.fiyatlariTopluGetir(ids, sirketId));
    }

    @PostMapping("/{id}/fiyatlar")
    @Operation(summary = "Stok fiyatı ekle", description = "Stoğa yeni bir fiyat tanımı ekler")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'STOK_WRITE')")
    public ResponseEntity<com.raspel.erp.dto.envanter.StokFiyatDTO> fiyatEkle(
            @PathVariable Long id,
            @jakarta.validation.Valid @RequestBody com.raspel.erp.dto.envanter.StokFiyatDTO dto,
            HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.status(HttpStatus.CREATED).body(stokService.fiyatEkle(id, dto, sirketId));
    }

    @PutMapping("/fiyatlar/{fiyatId}")
    @Operation(summary = "Stok fiyatı güncelle", description = "Fiyat tanımını günceller")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'STOK_WRITE')")
    public ResponseEntity<com.raspel.erp.dto.envanter.StokFiyatDTO> fiyatGuncelle(
            @PathVariable Long fiyatId,
            @jakarta.validation.Valid @RequestBody com.raspel.erp.dto.envanter.StokFiyatDTO dto) {
        return ResponseEntity.ok(stokService.fiyatGuncelle(fiyatId, dto));
    }

    @DeleteMapping("/fiyatlar/{fiyatId}")
    @Operation(summary = "Stok fiyatı sil", description = "Fiyat tanımını siler")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> fiyatSil(@PathVariable Long fiyatId) {
        stokService.fiyatSil(fiyatId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping
    @Operation(summary = "Yeni stok oluştur", description = "Yeni bir stok/ürün oluşturur")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'STOK_WRITE')")
    public ResponseEntity<StokDTO> olustur(@RequestBody @jakarta.validation.Valid StokDTO dto, HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.status(HttpStatus.CREATED).body(stokService.olustur(dto, sirketId));
    }

    @PostMapping("/toplu")
    @Operation(summary = "Toplu stok oluştur", description = "Birden fazla stok kaydını tek istekte oluşturur (CSV içe aktarma)")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'STOK_WRITE')")
    public ResponseEntity<Map<String, Object>> topluOlustur(
            @RequestBody List<StokDTO> dtolar,
            HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        int adet = stokService.topluOlustur(dtolar, sirketId);
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("eklenen", adet));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Stok güncelle", description = "Stok bilgilerini günceller")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'STOK_WRITE')")
    public ResponseEntity<StokDTO> guncelle(@PathVariable Long id, @RequestBody @jakarta.validation.Valid StokDTO dto) {
        return ResponseEntity.ok(stokService.guncelle(id, dto));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Stok sil", description = "Stoku siler (ADMIN veya STOK_DELETE yetkisi)")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'STOK_DELETE')")
    public ResponseEntity<Void> sil(@PathVariable Long id) { stokService.sil(id); return ResponseEntity.noContent().build(); }

    @GetMapping("/{id}/hareketler")
    @Operation(summary = "Stok hareketlerini getir", description = "Belirli bir stoğa ait hareketleri listeler")
    public ResponseEntity<List<StokHareketDTO>> hareketler(@PathVariable Long id, HttpServletRequest request) {
        Long subeId = aktifSube(request);
        return ResponseEntity.ok(subeId == null
                ? stokService.hareketler(id)
                : stokService.hareketlerKapsamli(id, subeId));
    }

    @GetMapping("/hareketler/tum")
    @Operation(summary = "Tüm stok hareketlerini getir",
            description = "Sayfalama için page/size gönderilebilir; gönderilmezse tam liste döner")
    public ResponseEntity<?> tumHareketler(
            HttpServletRequest request,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        Long subeId = aktifSube(request);
        if (SayfalamaUtil.sayfaliMi(page, size)) {
            Pageable pageable = SayfalamaUtil.coz(page, size, Sort.by(Sort.Direction.DESC, "hareketTarihi"));
            return ResponseEntity.ok(subeId == null
                    ? stokService.tumHareketler(sirketId, pageable)
                    : stokService.tumHareketlerKapsamli(sirketId, subeId, pageable));
        }
        return ResponseEntity.ok(subeId == null
                ? stokService.tumHareketler(sirketId)
                : stokService.tumHareketlerKapsamli(sirketId, subeId));
    }

    @PostMapping("/{id}/hareketler")
    @Operation(summary = "Stok hareketi ekle", description = "Stoka yeni bir giriş/çıkış hareketi ekler")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'STOK_WRITE')")
    public ResponseEntity<StokHareketDTO> hareketEkle(@PathVariable Long id, @RequestBody @jakarta.validation.Valid StokHareketDTO dto) {
        dto.setStokId(id);
        return ResponseEntity.status(HttpStatus.CREATED).body(stokService.hareketEkle(dto));
    }

    @PostMapping("/toplu-fiyat-guncelle")
    @Operation(summary = "Toplu stok fiyatı güncelle", description = "Seçilen kategori/gruba göre stok fiyatlarını yüzde ile artırır/azaltır")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'STOK_WRITE')")
    public ResponseEntity<Map<String, Object>> topluFiyatGuncelle(
            @RequestBody @jakarta.validation.Valid com.raspel.erp.dto.envanter.TopluFiyatDTO dto,
            HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        int etkilenen = stokService.topluFiyatGuncelle(dto, sirketId);
        return ResponseEntity.ok(Map.of(
                "success", true,
                "etkilenenStokSayisi", etkilenen,
                "mesaj", etkilenen + " adet stok fiyatı başarıyla güncellendi."
        ));
    }

    @DeleteMapping("/hareketler/{hareketId}")
    @Operation(summary = "Stok hareketi sil", description = "Stok hareketini siler (yalnızca ADMIN)")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> hareketSil(@PathVariable Long hareketId) {
        stokService.hareketSil(hareketId);
        return ResponseEntity.noContent().build();
    }

    // ---------- ÜRÜN ANALİZİ (maliyet / alış-satış / kârlılık) ----------

    @GetMapping("/{id}/analiz")
    @Operation(summary = "Stok analiz özeti", description = "Alış-satış özeti ve kârlılık bilgisini tek yanıtta döndürür (tarih aralıklı)")
    public ResponseEntity<com.raspel.erp.dto.envanter.StokAnalizDTO> analiz(
            @PathVariable Long id, HttpServletRequest request,
            @RequestParam(required = false) LocalDate baslangic,
            @RequestParam(required = false) LocalDate bitis) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.ok(stokAnalizService.analiz(sirketId, id, veyaVarsayilanBaslangic(baslangic), veyaVarsayilanBitis(bitis)));
    }

    @GetMapping("/{id}/alis-ozet")
    @Operation(summary = "Alış özeti", description = "Tartılır ortalama, son, min/max alış fiyatları ve toplam alış miktarı/tutarı")
    public ResponseEntity<com.raspel.erp.dto.envanter.AlisOzetDTO> alisOzet(
            @PathVariable Long id, HttpServletRequest request,
            @RequestParam(required = false) LocalDate baslangic,
            @RequestParam(required = false) LocalDate bitis) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.ok(stokAnalizService.alisOzet(sirketId, id, veyaVarsayilanBaslangic(baslangic), veyaVarsayilanBitis(bitis)));
    }

    @GetMapping("/{id}/satis-ozet")
    @Operation(summary = "Satış özeti", description = "Tartılır ortalama, son, min/max satış fiyatları ve toplam satış miktarı/tutarı")
    public ResponseEntity<com.raspel.erp.dto.envanter.SatisOzetDTO> satisOzet(
            @PathVariable Long id, HttpServletRequest request,
            @RequestParam(required = false) LocalDate baslangic,
            @RequestParam(required = false) LocalDate bitis) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.ok(stokAnalizService.satisOzet(sirketId, id, veyaVarsayilanBaslangic(baslangic), veyaVarsayilanBitis(bitis)));
    }

    @GetMapping("/{id}/karlilik")
    @Operation(summary = "Kârlılık", description = "Brüt kâr, kâr marjı ve stok maliyeti (gerçek hareketlerden)")
    public ResponseEntity<com.raspel.erp.dto.envanter.KarlilikDTO> karlilik(
            @PathVariable Long id, HttpServletRequest request,
            @RequestParam(required = false) LocalDate baslangic,
            @RequestParam(required = false) LocalDate bitis) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.ok(stokAnalizService.karlilik(sirketId, id, veyaVarsayilanBaslangic(baslangic), veyaVarsayilanBitis(bitis)));
    }

    @GetMapping("/{id}/tedarikci-analiz")
    @Operation(summary = "Tedarikçi analizi", description = "Ürünün tedarikçi bazlı alış özeti")
    public ResponseEntity<List<com.raspel.erp.dto.envanter.TedarikciAnalizDTO>> tedarikciAnaliz(
            @PathVariable Long id, HttpServletRequest request,
            @RequestParam(required = false) LocalDate baslangic,
            @RequestParam(required = false) LocalDate bitis) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.ok(stokAnalizService.tedarikciAnaliz(sirketId, id, veyaVarsayilanBaslangic(baslangic), veyaVarsayilanBitis(bitis)));
    }

    @GetMapping("/{id}/musteri-analiz")
    @Operation(summary = "Müşteri analizi", description = "Ürünün müşteri bazlı satış özeti")
    public ResponseEntity<List<com.raspel.erp.dto.envanter.MusteriAnalizDTO>> musteriAnaliz(
            @PathVariable Long id, HttpServletRequest request,
            @RequestParam(required = false) LocalDate baslangic,
            @RequestParam(required = false) LocalDate bitis) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.ok(stokAnalizService.musteriAnaliz(sirketId, id, veyaVarsayilanBaslangic(baslangic), veyaVarsayilanBitis(bitis)));
    }

    @GetMapping("/{id}/islem-gecmisi")
    @Operation(summary = "İşlem geçmişi", description = "Ürünün fatura ve iadelerden oluşan tüm hareket geçmişi (tarih sıralı)")
    public ResponseEntity<List<com.raspel.erp.dto.envanter.IslemSatirDTO>> islemGecmisi(
            @PathVariable Long id, HttpServletRequest request,
            @RequestParam(required = false) LocalDate baslangic,
            @RequestParam(required = false) LocalDate bitis,
            @RequestParam(defaultValue = "false") boolean artan,
            @RequestParam(required = false) Integer limit) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.ok(stokAnalizService.islemGecmisi(sirketId, id, veyaVarsayilanBaslangic(baslangic), veyaVarsayilanBitis(bitis), artan, limit));
    }

    @GetMapping("/{id}/islem-gecmisi-sayfali")
    @Operation(summary = "İşlem geçmişi (sayfalı)", description = "Toplam kayıt sayısıyla birlikte sayfalı işlem geçmişi döndürür (tarih sıralı)")
    public ResponseEntity<com.raspel.erp.dto.envanter.IslemGecmisiSayfaliDTO> islemGecmisiSayfali(
            @PathVariable Long id, HttpServletRequest request,
            @RequestParam(required = false) LocalDate baslangic,
            @RequestParam(required = false) LocalDate bitis,
            @RequestParam(defaultValue = "false") boolean artan,
            @RequestParam(required = false) Integer sayfa,
            @RequestParam(required = false) Integer boyut) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.ok(stokAnalizService.islemGecmisiSayfali(sirketId, id, veyaVarsayilanBaslangic(baslangic), veyaVarsayilanBitis(bitis), artan, sayfa, boyut));
    }

    @GetMapping("/{id}/aylik-fiyat")
    @Operation(summary = "Aylık fiyat geçmişi", description = "Ay bazında tartılır ortalama alış/satış fiyatları (grafik için)")
    public ResponseEntity<List<com.raspel.erp.dto.envanter.AylikFiyatDTO>> aylikFiyat(
            @PathVariable Long id, HttpServletRequest request,
            @RequestParam(required = false) LocalDate baslangic,
            @RequestParam(required = false) LocalDate bitis) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.ok(stokAnalizService.aylikFiyatGecmisi(sirketId, id, veyaVarsayilanBaslangic(baslangic), veyaVarsayilanBitis(bitis)));
    }

    private LocalDate veyaVarsayilanBaslangic(LocalDate baslangic) {
        return baslangic != null ? baslangic : LocalDate.of(2000, 1, 1);
    }

    private LocalDate veyaVarsayilanBitis(LocalDate bitis) {
        return bitis != null ? bitis : LocalDate.now();
    }
}