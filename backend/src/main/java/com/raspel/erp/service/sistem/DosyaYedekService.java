package com.raspel.erp.service.sistem;

import com.raspel.erp.entity.sistem.DosyaYedekAyar;
import com.raspel.erp.entity.sistem.Kullanici;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.repository.sistem.DosyaYedekAyarRepository;
import com.raspel.erp.repository.sistem.KullaniciRepository;
import com.raspel.erp.service.sistem.yedek.RcloneClient;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.task.TaskExecutor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.regex.Pattern;

/**
 * Admin tarafindan elle yapilandirilan, gunluk otomatik calisan bulut dosya
 * yedegi.
 *
 * <p>Kimlik bilgileri saklanmaz; rclone remote tanimi sunucuda yasar. Bu
 * servis remote adini, hedef klasoru, saati ve son calisma durumunu yonetir.
 * Kopyalama isi HTTP istegini bloklamamak icin ayri executor'da calisir.
 */
@Service
@Slf4j
public class DosyaYedekService {

    private static final Pattern SAAT_DESENI = Pattern.compile("^([01]\\d|2[0-3]):[0-5]\\d$");
    private static final DateTimeFormatter TARIH_SAAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final String VARSAYILAN_KLASOR = "RasPel/Yedek";
    private static final String VARSAYILAN_SAAT = "03:10";

    private final DosyaYedekAyarRepository ayarRepository;
    private final RcloneClient rcloneClient;
    private final TaskExecutor executor;
    private final AuditLogService auditLogService;
    private final KullaniciRepository kullaniciRepository;
    private final BildirimService bildirimService;
    private final AtomicBoolean calisiyor = new AtomicBoolean(false);
    private volatile long surumCacheZamani = 0L;
    private volatile String surumCache = null;

    @Value("${app.platform.admin-users:admin}")
    private String platformAdminlar = "admin";

    public DosyaYedekService(
            DosyaYedekAyarRepository ayarRepository,
            RcloneClient rcloneClient,
            @Qualifier("dosyaYedekExecutor") TaskExecutor executor,
            AuditLogService auditLogService,
            KullaniciRepository kullaniciRepository,
            BildirimService bildirimService) {
        this.ayarRepository = ayarRepository;
        this.rcloneClient = rcloneClient;
        this.executor = executor;
        this.auditLogService = auditLogService;
        this.kullaniciRepository = kullaniciRepository;
        this.bildirimService = bildirimService;
    }

    // ------------------------------------------------------------------
    // Ayarlar
    // ------------------------------------------------------------------

    public Map<String, Object> getConfig() {
        DosyaYedekAyar a = ayarGetir();
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("aktif", Boolean.TRUE.equals(a.getAktif()));
        m.put("remote", a.getRcloneRemote());
        m.put("hedefKlasor", a.getHedefKlasor());
        m.put("gunlukSaat", a.getGunlukSaat());
        m.put("sonDurum", a.getSonDurum());
        m.put("calisiyor", calisiyor.get());
        m.put("sonBaslama", formatla(a.getSonBaslama()));
        m.put("sonBitis", formatla(a.getSonBitis()));
        m.put("sonBasari", formatla(a.getSonBasari()));
        m.put("sonHata", a.getSonHata());
        m.put("sonNesneSayisi", a.getSonNesneSayisi());
        m.put("sonBoyut", a.getSonBoyut());
        m.put("sonOtomatikTarih", a.getSonOtomatikTarih() == null ? null : a.getSonOtomatikTarih().toString());
        m.put("surumSaklamaGun", 30);

        try {
            m.put("remotes", rcloneClient.remoteListesi());
            m.put("rcloneHata", null);
        } catch (Exception e) {
            m.put("remotes", List.of());
            m.put("rcloneHata", e.getMessage());
        }
        m.put("rcloneSurum", surumOku());
        return m;
    }

    public Map<String, Object> saveConfig(Long kullaniciId, Map<String, Object> body) {
        DosyaYedekAyar a = ayarGetir();
        if (body == null) body = Map.of();
        boolean aktif = body.containsKey("aktif")
                ? Boolean.TRUE.equals(body.get("aktif")) || "true".equalsIgnoreCase(String.valueOf(body.get("aktif")))
                : Boolean.TRUE.equals(a.getAktif());
        String remoteHam = body.containsKey("remote")
                ? String.valueOf(body.getOrDefault("remote", "")).trim()
                : (a.getRcloneRemote() == null ? "" : a.getRcloneRemote().trim());
        String remote = remoteHam.isBlank() ? "" : RcloneClient.normalizeRemote(remoteHam);
        String klasorHam = body.containsKey("hedefKlasor")
                ? String.valueOf(body.getOrDefault("hedefKlasor", "")).trim()
                : (a.getHedefKlasor() == null ? "" : a.getHedefKlasor().trim());
        String klasor = klasorHam.isBlank() ? VARSAYILAN_KLASOR : RcloneClient.normalizeKlasor(klasorHam);
        String saat = body.containsKey("gunlukSaat")
                ? String.valueOf(body.getOrDefault("gunlukSaat", "")).trim()
                : a.getGunlukSaat();
        if (saat == null || !SAAT_DESENI.matcher(saat).matches()) {
            throw new BusinessException("Gunluk saat HH:mm biciminde olmalidir (ornek: 03:10).");
        }
        if (aktif && (remote.isBlank() || klasor.isBlank())) {
            throw new BusinessException("Otomatik yedegi acmak icin rclone remote ve hedef klasor zorunludur.");
        }

        a.setAktif(aktif);
        a.setRcloneRemote(remote);
        a.setHedefKlasor(klasor);
        a.setGunlukSaat(saat);
        a = ayarRepository.save(a);
        auditLogService.logBasit(kullaniciId, null, "DOSYA_YEDEK_AYAR", "DosyaYedekAyar", 1L,
                "Bulut dosya yedek ayarlari guncellendi", "aktif=" + aktif + ", remote=" + remote
                        + ", klasor=" + klasor + ", saat=" + saat, null, null, null, "Yedekleme", 60);
        return getConfig();
    }

    /** Kaydetmeden once girilen degerlerle baglanti/yazma testi yapar. */
    public Map<String, Object> testConnection(Long kullaniciId, Map<String, Object> body) {
        DosyaYedekAyar a = ayarGetir();
        String remote = body != null && body.get("remote") != null
                ? String.valueOf(body.get("remote")) : a.getRcloneRemote();
        String klasor = body != null && body.get("hedefKlasor") != null
                ? String.valueOf(body.get("hedefKlasor")) : a.getHedefKlasor();
        String r = RcloneClient.normalizeRemote(remote);
        String k = RcloneClient.normalizeKlasor(klasor);
        try {
            rcloneClient.baglantiTest(r, k);
            auditLogService.logBasit(kullaniciId, null, "DOSYA_YEDEK_TEST", "DosyaYedekAyar", 1L,
                    "Bulut dosya yedek baglantisi test edildi", "remote=" + r + ", klasor=" + k,
                    null, null, null, "Yedekleme", 20);
            Map<String, Object> sonuc = new LinkedHashMap<>();
            sonuc.put("basarili", true);
            sonuc.put("mesaj", "Baglanti basarili; hedef klasore yazma izni dogrulandi.");
            return sonuc;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            throw new BusinessException("Baglanti testi basarisiz: " + e.getMessage());
        }
    }

    // ------------------------------------------------------------------
    // Calistirma
    // ------------------------------------------------------------------

    public Map<String, Object> manualRun(Long kullaniciId) {
        DosyaYedekAyar a = ayarGetir();
        String remote = RcloneClient.normalizeRemote(a.getRcloneRemote());
        String klasor = RcloneClient.normalizeKlasor(a.getHedefKlasor());
        if (!baslat(remote, klasor, kullaniciId)) {
            throw new BusinessException("Dosya yedegi zaten calisiyor. Tamamlanmasini bekleyin.");
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("baslatildi", true);
        m.put("mesaj", "Bulut dosya yedegi arka planda baslatildi.");
        return m;
    }

    /**
     * Zamanlanmis tetikleyici: ayarlanan saat geldiyse gunde bir kez calisir.
     * Uygulama saatinde kapaliysa acildiktan sonraki ilk uygun kontrolculukte
     * telafi eder.
     */
    public boolean zamanliCalistir() {
        DosyaYedekAyar a = ayarGetir();
        if (!Boolean.TRUE.equals(a.getAktif())) return false;
        if (a.getRcloneRemote() == null || a.getRcloneRemote().isBlank()) return false;
        if (a.getHedefKlasor() == null || a.getHedefKlasor().isBlank()) return false;
        LocalDate bugun = LocalDate.now();
        if (bugun.equals(a.getSonOtomatikTarih())) return false;
        LocalTime planlanan;
        try {
            planlanan = LocalTime.parse(a.getGunlukSaat());
        } catch (Exception e) {
            planlanan = LocalTime.parse(VARSAYILAN_SAAT);
        }
        if (LocalTime.now().isBefore(planlanan)) return false;
        String remote = RcloneClient.normalizeRemote(a.getRcloneRemote());
        String klasor = RcloneClient.normalizeKlasor(a.getHedefKlasor());
        if (!baslat(remote, klasor, null)) return false;
        // Ayni gun ikinci kez otomatik tetiklenmesin. Durum kaydi async is
        // tarafindan guncellenir; burada sadece tarih isaretlenir.
        DosyaYedekAyar guncel = ayarGetir();
        guncel.setSonOtomatikTarih(bugun);
        ayarRepository.save(guncel);
        return true;
    }

    /** Testlerde async beklemeden calistirmak icin ayri paket erisimi. */
    boolean baslat(String remote, String klasor, Long kullaniciId) {
        if (!calisiyor.compareAndSet(false, true)) return false;
        try {
            DosyaYedekAyar a = ayarGetir();
            a.setSonDurum("CALISIYOR");
            a.setSonBaslama(LocalDateTime.now());
            a.setSonBitis(null);
            a.setSonHata(null);
            ayarRepository.save(a);
        } catch (RuntimeException e) {
            calisiyor.set(false);
            throw e;
        }
        try {
            executor.execute(() -> calistirIsi(remote, klasor, kullaniciId));
        } catch (RuntimeException e) {
            calisiyor.set(false);
            hataKaydet("Yedekleme gorevi kuyruga alinamadi: " + e.getMessage(), kullaniciId);
            throw new BusinessException("Yedekleme baslatilamadi: " + e.getMessage());
        }
        return true;
    }

    private void calistirIsi(String remote, String klasor, Long kullaniciId) {
        try {
            RcloneClient.YedekSonucu sonuc = rcloneClient.senkronize(remote, klasor);
            basariKaydet(sonuc, kullaniciId);
        } catch (Exception e) {
            log.error("Bulut dosya yedegi basarisiz (remote={}): {}", remote, e.getMessage());
            hataKaydet(e.getMessage(), kullaniciId);
        } finally {
            calisiyor.set(false);
        }
    }

    private void basariKaydet(RcloneClient.YedekSonucu sonuc, Long kullaniciId) {
        try {
            DosyaYedekAyar a = ayarGetir();
            LocalDateTime simdi = LocalDateTime.now();
            a.setSonDurum("BASARILI");
            a.setSonBitis(simdi);
            a.setSonBasari(simdi);
            a.setSonHata(null);
            a.setSonNesneSayisi(sonuc.nesneSayisi());
            a.setSonBoyut(sonuc.boyut());
            ayarRepository.save(a);
            auditLogService.logBasit(kullaniciId, null, "DOSYA_YEDEK", "DosyaYedekAyar", 1L,
                    "Bulut dosya yedegi tamamlandi", sonuc.mesaj(), null, null, null, "Yedekleme", 30);
        } catch (Exception e) {
            log.warn("Dosya yedek basari durumu kaydedilemedi: {}", e.getMessage());
        }
    }

    private void hataKaydet(String mesaj, Long kullaniciId) {
        String kirpik = mesaj == null ? "Bilinmeyen hata" : mesaj;
        if (kirpik.length() > 2000) kirpik = kirpik.substring(0, 2000);
        try {
            DosyaYedekAyar a = ayarGetir();
            a.setSonDurum("BASARISIZ");
            a.setSonBitis(LocalDateTime.now());
            a.setSonHata(kirpik);
            ayarRepository.save(a);
            auditLogService.logBasit(kullaniciId, null, "DOSYA_YEDEK_HATA", "DosyaYedekAyar", 1L,
                    "Bulut dosya yedegi basarisiz", kirpik, null, null, null, "Yedekleme", 70);
        } catch (Exception e) {
            log.warn("Dosya yedek hata durumu kaydedilemedi: {}", e.getMessage());
        }
        platformYoneticilerineHataBildir(kirpik);
    }

    /** Yedek hatasini platform yoneticilerine uygulama ici bildirim olarak iletir. */
    private void platformYoneticilerineHataBildir(String mesaj) {
        try {
            if (platformAdminlar == null || platformAdminlar.isBlank()) return;
            for (String ham : platformAdminlar.split(",")) {
                String kullaniciAdi = ham.trim().toLowerCase(Locale.ROOT);
                if (kullaniciAdi.isEmpty()) continue;
                Kullanici k = kullaniciRepository.findByUsername(kullaniciAdi).orElse(null);
                if (k == null || k.getSirketId() == null) continue;
                bildirimService.bildirimGonder(k.getSirketId(), "DOSYA_YEDEK_HATA",
                        "Bulut dosya yedegi basarisiz",
                        "Bulut dosya yedegi tamamlanamadi. Sistem Merkezi > Yedekleme ekranindan ayrintiyi kontrol edin.",
                        k.getUsername(), k.getId());
            }
        } catch (Exception e) {
            log.warn("Yedek hatasi bildirimi gonderilemedi: {}", e.getMessage());
        }
    }

    private DosyaYedekAyar ayarGetir() {
        return ayarRepository.findById(DosyaYedekAyar.TEK_KAYIT_ID).orElseGet(() -> {
            DosyaYedekAyar yeni = DosyaYedekAyar.builder()
                    .id(DosyaYedekAyar.TEK_KAYIT_ID)
                    .aktif(false)
                    .rcloneRemote("")
                    .hedefKlasor(VARSAYILAN_KLASOR)
                    .gunlukSaat(VARSAYILAN_SAAT)
                    .sonDurum("HIC")
                    .build();
            return ayarRepository.save(yeni);
        });
    }

    private String surumOku() {
        long simdi = System.currentTimeMillis();
        if (surumCache != null && simdi - surumCacheZamani < 60_000L) return surumCache;
        try {
            String s = rcloneClient.surum();
            if (s != null && !s.isBlank()) {
                surumCache = s;
                surumCacheZamani = simdi;
            }
            return s;
        } catch (Exception e) {
            return null;
        }
    }

    private static String formatla(LocalDateTime t) {
        return t == null ? null : t.format(TARIH_SAAT);
    }
}
