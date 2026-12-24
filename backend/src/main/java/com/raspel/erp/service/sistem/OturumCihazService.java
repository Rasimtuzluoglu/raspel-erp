package com.raspel.erp.service.sistem;

import com.raspel.erp.entity.sistem.Cihaz;
import com.raspel.erp.entity.sistem.KullaniciOturumu;
import com.raspel.erp.repository.sistem.CihazRepository;
import com.raspel.erp.repository.sistem.KullaniciOturumuRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Locale;

/** Oturum gecmisi ve cihaz envanteri kaydi. */
@Service
@RequiredArgsConstructor
@Slf4j
public class OturumCihazService {

    private final KullaniciOturumuRepository oturumRepository;
    private final CihazRepository cihazRepository;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void oturumBaslat(String jti, Long kullaniciId, String kullaniciAdi, Long sirketId,
                             String ip, Duration ttl) {
        try {
            if (jti == null || kullaniciId == null) return;
            String userAgent = null, cihazKimlik = null, cihazAd = null;
            try {
                ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
                if (attrs != null) {
                    var req = attrs.getRequest();
                    userAgent = limit(req.getHeader("User-Agent"), 500);
                    cihazKimlik = limit(req.getHeader("X-Device-Id"), 120);
                    cihazAd = limit(req.getHeader("X-Device-Name"), 200);
                }
            } catch (Exception ignored) {}
            Long cihazId = null;
            if (cihazKimlik != null && !cihazKimlik.isBlank()) {
                final String ck = cihazKimlik;
                LocalDateTime now = LocalDateTime.now();
                Cihaz cihaz = cihazRepository
                        .findFirstBySirketIdAndKullaniciIdAndCihazKimlik(sirketId, kullaniciId, ck)
                        .orElseGet(() -> Cihaz.builder()
                                .sirketId(sirketId).kullaniciId(kullaniciId).cihazKimlik(ck)
                                .ilkGorulme(now).build());
                cihaz.setSonGorulme(now);
                cihaz.setSonIp(ip);
                if (userAgent != null) {
                    cihaz.setUserAgent(userAgent);
                    if (cihaz.getTarayici() == null) cihaz.setTarayici(tarayiciCoz(userAgent));
                    if (cihaz.getIsletimSistemi() == null) cihaz.setIsletimSistemi(osCoz(userAgent));
                    if (cihaz.getPlatform() == null) cihaz.setPlatform("WEB");
                }
                if (cihazAd != null && !cihazAd.isBlank()) cihaz.setAd(cihazAd);
                if (cihaz.getAd() == null) cihaz.setAd((cihaz.getTarayici() != null ? cihaz.getTarayici() : "Cihaz")
                        + (cihaz.getIsletimSistemi() != null ? " / " + cihaz.getIsletimSistemi() : ""));
                cihaz = cihazRepository.save(cihaz);
                cihazId = cihaz.getId();
            }
            LocalDateTime now = LocalDateTime.now();
            KullaniciOturumu oturum = oturumRepository.findByJti(jti).orElseGet(() -> KullaniciOturumu.builder()
                    .jti(jti).kullaniciId(kullaniciId).sirketId(sirketId).build());
            oturum.setKullaniciId(kullaniciId);
            oturum.setSirketId(sirketId);
            oturum.setCihazId(cihazId);
            oturum.setIp(limit(ip, 64));
            oturum.setUserAgent(userAgent);
            oturum.setGirisTarihi(now);
            oturum.setSonAktivite(now);
            oturum.setBitisTarihi(now.plus(ttl != null ? ttl : Duration.ofHours(1)));
            oturum.setAktif(true);
            oturum.setCikisTarihi(null);
            oturum.setSonlanmaNedeni(null);
            oturumRepository.save(oturum);
        } catch (Exception e) {
            log.warn("Oturum kaydı oluşturulamadı ({}): {}", jti, e.getMessage());
        }
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void oturumSonlandir(String jti, String neden) {
        try {
            if (jti == null) return;
            KullaniciOturumu oturum = oturumRepository.findByJti(jti).orElse(null);
            if (oturum == null) return;
            String gercekNeden = neden;
            try {
                ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
                if (attrs != null && attrs.getRequest().getRequestURI() != null
                        && attrs.getRequest().getRequestURI().contains("/cikis")) {
                    gercekNeden = "LOGOUT";
                }
            } catch (Exception ignored) {}
            oturum.setAktif(false);
            oturum.setCikisTarihi(LocalDateTime.now());
            oturum.setSonlanmaNedeni(gercekNeden != null ? gercekNeden : "IPTAL");
            oturumRepository.save(oturum);
        } catch (Exception e) {
            log.warn("Oturum kapatılamadı ({}): {}", jti, e.getMessage());
        }
    }

    @Transactional
    public void suresiDolanlariKapat() {
        for (KullaniciOturumu o : oturumRepository.findByAktifTrueAndBitisTarihiBefore(LocalDateTime.now())) {
            o.setAktif(false);
            o.setSonlanmaNedeni("EXPIRED");
            if (o.getCikisTarihi() == null) o.setCikisTarihi(o.getBitisTarihi());
            oturumRepository.save(o);
        }
    }

    @Transactional
    public long eskiKayitlariTemizle(int gun) {
        return oturumRepository.deleteByGirisTarihiBefore(LocalDateTime.now().minusDays(gun));
    }

    private static String tarayiciCoz(String ua) {
        String u = ua.toLowerCase(Locale.ROOT);
        if (u.contains("edg/")) return "Edge";
        if (u.contains("chrome/")) return "Chrome";
        if (u.contains("firefox/")) return "Firefox";
        if (u.contains("safari/")) return "Safari";
        return "Diğer";
    }

    private static String osCoz(String ua) {
        String u = ua.toLowerCase(Locale.ROOT);
        if (u.contains("windows")) return "Windows";
        if (u.contains("android")) return "Android";
        if (u.contains("iphone") || u.contains("ipad") || u.contains("ios")) return "iOS";
        if (u.contains("mac os")) return "macOS";
        if (u.contains("linux")) return "Linux";
        return "Diğer";
    }

    private static String limit(String s, int max) {
        if (s == null) return null;
        return s.length() <= max ? s : s.substring(0, max);
    }
}
