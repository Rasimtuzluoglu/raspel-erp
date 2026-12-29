package com.raspel.erp.config;

import com.raspel.erp.entity.sistem.HataLog;
import com.raspel.erp.repository.sistem.HataLogRepository;
import com.raspel.erp.service.sistem.HataBildirimService;
import com.raspel.erp.service.sistem.HataMerkeziService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.exception.DuplicateResourceException;
import com.raspel.erp.exception.ResourceNotFoundException;
import jakarta.validation.ConstraintViolationException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MissingPathVariableException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@ControllerAdvice
@Slf4j
@RequiredArgsConstructor
public class GlobalExceptionHandler {

    private static final String MB = "MB";

    private final ObjectProvider<HataLogRepository> hataLogRepositoryProvider;
    private final ObjectProvider<HataBildirimService> hataBildirimServiceProvider;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private HataMerkeziService hataMerkeziService;

    /**
     * Yukleme limitleri yapilandirmadan okunur; boylece mesaj yapilandirmayla
     * eszamanli kalir (sabit yazilmis bir MB degeri limit degistiginde yaniltir).
     */
    @Value("${spring.servlet.multipart.max-file-size:10MB}")
    private String maksDosyaBoyutu;

    @Value("${spring.servlet.multipart.max-request-size:20MB}")
    private String maksIstekBoyutu;

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<Map<String, Object>> handleResourceNotFound(ResourceNotFoundException e) {
        log.warn("Resource not found: {}", e.getMessage());
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(buildBody(e.getMessage(), HttpStatus.NOT_FOUND));
    }

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<Map<String, Object>> handleBusinessException(BusinessException e) {
        log.warn("Business exception: {}", e.getMessage());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(buildBody(e.getMessage(), HttpStatus.BAD_REQUEST, e.getKod()));
    }

    @ExceptionHandler(DuplicateResourceException.class)
    public ResponseEntity<Map<String, Object>> handleDuplicateResource(DuplicateResourceException e) {
        log.warn("Duplicate resource: {}", e.getMessage());
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(buildBody(e.getMessage(), HttpStatus.CONFLICT));
    }

    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<Map<String, Object>> handleRuntimeException(RuntimeException e, HttpServletRequest request) {
        log.error("RuntimeException: {}", e.getMessage(), e);
        hataKaydet(request, "RuntimeException", e.getMessage(), e);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(buildBody("Beklenmeyen bir sunucu hatası oluştu. Lütfen daha sonra tekrar deneyin.", HttpStatus.INTERNAL_SERVER_ERROR));
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, Object>> handleDataIntegrityViolation(DataIntegrityViolationException e) {
        log.error("DataIntegrityViolation: {}", e.getMessage());
        String msg = e.getMessage() != null ? e.getMessage().toLowerCase() : "";
        String userMsg;
        if (msg.contains("delete") || msg.contains("silinemez") || (msg.contains("foreign key") && msg.contains("update"))) {
            userMsg = "Bu kayıt silinemez. İlgili hareket kayıtları bulunmaktadır.";
        } else if (msg.contains("unique") || msg.contains("duplicate")) {
            userMsg = "Bu kayıt zaten mevcut. Benzersiz bir değer giriniz.";
        } else {
            userMsg = "Veritabanı hatası. İşlem gerçekleştirilemedi.";
        }
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(buildBody(userMsg, HttpStatus.CONFLICT));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> handleValidation(MethodArgumentNotValidException e) {
        log.warn("Validation error: {}", e.getMessage());
        Map<String, Object> body = buildBody("Doğrulama hatası", HttpStatus.BAD_REQUEST);

        Map<String, String> errors = new HashMap<>();
        e.getBindingResult().getFieldErrors().forEach(err ->
                errors.put(err.getField(), err.getDefaultMessage()));
        body.put("errors", errors);

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<Map<String, Object>> handleAccessDenied(AccessDeniedException e) {
        log.warn("Access denied: {}", e.getMessage());
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(buildBody("Bu işlem için yetkiniz bulunmamaktadır", HttpStatus.FORBIDDEN));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, Object>> handleMessageNotReadable(HttpMessageNotReadableException e) {
        log.error("Message not readable: {}", e.getMessage());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(buildBody("Geçersiz istek formatı", HttpStatus.BAD_REQUEST));
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<Map<String, Object>> handleMissingParam(MissingServletRequestParameterException e) {
        log.warn("Missing parameter: {}", e.getMessage());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(buildBody("Gerekli parametre eksik: " + e.getParameterName(), HttpStatus.BAD_REQUEST));
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Map<String, Object>> handleTypeMismatch(MethodArgumentTypeMismatchException e) {
        log.warn("Type mismatch: {}", e.getMessage());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(buildBody("Geçersiz parametre tipi: " + e.getName(), HttpStatus.BAD_REQUEST));
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<Map<String, Object>> handleNoResource(NoResourceFoundException e) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(buildBody("İstenen kaynak bulunamadı", HttpStatus.NOT_FOUND));
    }

    @ExceptionHandler(MultipartException.class)
    public ResponseEntity<Map<String, Object>> handleMultipart(MultipartException e) {
        log.warn("Gecersiz multipart istegi: {}", e.getMessage());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(buildBody("Dosya yükleme isteği multipart/form-data olmalıdır.", HttpStatus.BAD_REQUEST));
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<Map<String, Object>> handleMaxUpload(MaxUploadSizeExceededException e) {
        log.warn("Upload limit aşıldı: {}", e.getMessage());
        // Istek seviyesi limit (dosya + alanlar) asildiginda Spring dosya sinirindan
        // daha kucuk bir dosyayi da reddedebilir; bu yuzden tek bir MB yazmak yaniltir.
        String mesaj = "Yüklenen dosya çok büyük. Dosya başına en fazla " + mb(maksDosyaBoyutu)
                + " olabilir (toplam istek limiti: " + mb(maksIstekBoyutu) + ").";
        return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE)
                .body(buildBody(mesaj, HttpStatus.PAYLOAD_TOO_LARGE));
    }

    /** "10MB" -> "10 MB"; ayristirilamazsa deger oldugu gibi kullanilir. */
    private String mb(String deger) {
        if (deger == null || deger.isBlank()) return "10 " + MB;
        String temiz = deger.trim().toUpperCase();
        if (temiz.endsWith(MB)) {
            return temiz.substring(0, temiz.length() - MB.length()).trim() + " " + MB;
        }
        return temiz;
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<Map<String, Object>> handleMethodNotSupported(HttpRequestMethodNotSupportedException e) {
        return ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED)
                .body(buildBody("Bu istek yöntemi desteklenmiyor: " + e.getMethod(), HttpStatus.METHOD_NOT_ALLOWED));
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<Map<String, Object>> handleMediaTypeNotSupported(HttpMediaTypeNotSupportedException e) {
        return ResponseEntity.status(HttpStatus.UNSUPPORTED_MEDIA_TYPE)
                .body(buildBody("Desteklenmeyen içerik türü: " + e.getContentType(), HttpStatus.UNSUPPORTED_MEDIA_TYPE));
    }

    @ExceptionHandler(MissingPathVariableException.class)
    public ResponseEntity<Map<String, Object>> handleMissingPathVar(MissingPathVariableException e) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(buildBody("Yol değişkeni eksik: " + e.getVariableName(), HttpStatus.BAD_REQUEST));
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<Map<String, Object>> handleConstraintViolation(ConstraintViolationException e) {
        // Ham mesaj metod adi/arguman degeri icerebilir; yalnizca alan adi + dogrulama mesaji dondurulur.
        String detay = e.getConstraintViolations().stream()
                .findFirst()
                .map(v -> {
                    String alan = v.getPropertyPath().toString();
                    int nokta = alan.lastIndexOf('.');
                    return (nokta >= 0 ? alan.substring(nokta + 1) : alan) + ": " + v.getMessage();
                })
                .orElse("Geçersiz parametre");
        log.warn("Constraint violation: {}", detay);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(buildBody("Doğrulama hatası: " + detay, HttpStatus.BAD_REQUEST));
    }

    @ExceptionHandler(org.springframework.dao.OptimisticLockingFailureException.class)
    public ResponseEntity<Map<String, Object>> handleOptimisticLock(org.springframework.dao.OptimisticLockingFailureException e) {
        log.warn("Optimistic lock conflict: {}", e.getMessage());
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(buildBody("Kayıt başka bir kullanıcı tarafından değiştirilmiş. Lütfen sayfayı yenileyip tekrar deneyin.", HttpStatus.CONFLICT));
    }

    @ExceptionHandler(org.springframework.validation.BindException.class)
    public ResponseEntity<Map<String, Object>> handleBind(org.springframework.validation.BindException e) {
        String ilkHata = e.getBindingResult().getFieldErrors().stream()
                .findFirst()
                .map(fe -> fe.getField() + ": " + fe.getDefaultMessage())
                .orElse("Geçersiz istek");
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(buildBody(ilkHata, HttpStatus.BAD_REQUEST));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleGeneric(Exception e, HttpServletRequest request) {
        log.error("Beklenmeyen hata", e);
        hataKaydet(request, e.getClass().getSimpleName(), e.getMessage(), e);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(buildBody("Beklenmeyen bir hata olustu", HttpStatus.INTERNAL_SERVER_ERROR));
    }

    private void hataKaydet(HttpServletRequest request, String tur, String mesaj) {
        hataKaydet(request, tur, mesaj, null);
    }

    private void hataKaydet(HttpServletRequest request, String tur, String mesaj, Throwable ex) {
        Long sirketId = null;
        try {
            Object s = request.getAttribute("sirketId");
            if (s != null) sirketId = Long.valueOf(s.toString());
        } catch (Exception ignored) {}

        String endpoint = request.getMethod() + " " + request.getRequestURI();
        // Ham SQL/istisna ayrıntısı sunucu logunda kalır; kalıcı kayıt dostu özet tutar.
        String guvenliMesaj = com.raspel.erp.util.HataMesajiMaskeleyici.maskele(tur, mesaj);

        if (hataMerkeziService != null) {
            try {
                Long kullaniciId = null;
                Object ku = request.getAttribute("kullaniciId");
                if (ku instanceof Number n) kullaniciId = n.longValue();
                String correlationId = org.slf4j.MDC.get("correlationId");
                if (correlationId == null) correlationId = org.slf4j.MDC.get("traceId");
                String stack = null;
                if (ex != null) {
                    java.io.StringWriter sw = new java.io.StringWriter();
                    ex.printStackTrace(new java.io.PrintWriter(sw));
                    stack = sw.toString();
                }
                hataMerkeziService.kaydet("BACKEND", sirketId, kullaniciId, "ERROR", tur, guvenliMesaj, endpoint,
                        stack, correlationId, null, request.getHeader("User-Agent"), request.getMethod(),
                        request.getRequestURI(), 500);
            } catch (Exception e) {
                log.warn("Hata merkezi kaydı yazılamadı: {}", e.getMessage());
            }
        } else {
            try {
                HataLogRepository repo = hataLogRepositoryProvider.getIfAvailable();
                if (repo != null) {
                    repo.save(HataLog.builder()
                            .sirketId(sirketId).tur(tur).mesaj(guvenliMesaj).endpoint(endpoint).build());
                }
            } catch (Exception e) {
                log.warn("Hata kaydı yazılamadı: {}", e.getMessage());
            }
        }

        try {
            HataBildirimService bildirim = hataBildirimServiceProvider.getIfAvailable();
            if (bildirim != null) {
                bildirim.hataBildir(sirketId, tur, guvenliMesaj, endpoint);
            }
        } catch (Exception e) {
            log.warn("Hata uyarısı gönderilemedi: {}", e.getMessage());
        }
    }

    private Map<String, Object> buildBody(String message, HttpStatus status) {
        return buildBody(message, status, null);
    }

    /**
     * Standart hata gövdesi. {@code path} ve {@code correlationId} destek
     * ekiplerinin ekran görüntüsünden isteği bulmasını kolaylaştırır;
     * {@code kod} varsa istemci metne bağımlı kalmadan hatayı ayırt eder.
     */
    private Map<String, Object> buildBody(String message, HttpStatus status, String kod) {
        Map<String, Object> body = new HashMap<>();
        body.put("timestamp", LocalDateTime.now().toString());
        body.put("message", message);
        body.put("status", status.value());
        if (kod != null && !kod.isBlank()) {
            body.put("kod", kod);
        }
        String correlationId = org.slf4j.MDC.get("correlationId");
        if (correlationId != null && !correlationId.isBlank()) {
            body.put("correlationId", correlationId);
        }
        try {
            org.springframework.web.context.request.ServletRequestAttributes attrs =
                    (org.springframework.web.context.request.ServletRequestAttributes)
                            org.springframework.web.context.request.RequestContextHolder.currentRequestAttributes();
            body.put("path", attrs.getRequest().getRequestURI());
        } catch (Exception ignored) {
            // İstek bağlamı yoksa (iç çağrı/test) path eklenmez.
        }
        return body;
    }
}
