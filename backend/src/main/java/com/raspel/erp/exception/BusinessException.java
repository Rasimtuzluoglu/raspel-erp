package com.raspel.erp.exception;

/**
 * İş kuralı ihlali. HTTP 400 olarak döner.
 *
 * <p>{@code kod} alanı, istemcinin metin mesajına bağımlı kalmadan hatayı
 * ayırt edebilmesi içindir (ör. {@code KREDI_LIMITI}). Mesaj yerelleştirilebilir
 * veya değişebilir; kod sabittir. Geriye uyumluluk için kod opsiyoneldir.</p>
 */
public class BusinessException extends RuntimeException {

    private final String kod;

    public BusinessException(String message) {
        super(message);
        this.kod = null;
    }

    /**
     * Makine tarafından okunabilir kodla fırlatır.
     *
     * @param kod     sabit hata kodu (ör. {@code KREDI_LIMITI})
     * @param message kullanıcıya gösterilecek mesaj
     */
    public BusinessException(String kod, String message) {
        super(message);
        this.kod = kod;
    }

    /**
     * Neden içeren kurucu. Teknik detayı log'a yazarken kullanıcıya anlamlı
     * mesaj döndürmek için gerekir (ör. otomatik muhasebe fişi oluşturulurken
     * DB kısıt ihlali). `GlobalExceptionHandler` yalnızca mesajı kullanıcıya
     * döner; stack trace log'a yazılır.
     */
    public BusinessException(String message, Throwable cause) {
        super(message, cause);
        this.kod = null;
    }

    public String getKod() {
        return kod;
    }
}
