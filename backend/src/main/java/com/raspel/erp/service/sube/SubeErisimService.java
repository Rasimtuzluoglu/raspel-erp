package com.raspel.erp.service.sube;

import com.raspel.erp.entity.sistem.KullaniciSube;
import com.raspel.erp.entity.sube.Sube;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.repository.sistem.KullaniciSubeRepository;
import com.raspel.erp.repository.sube.SubeRepository;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.List;

/**
 * Sube kapsami: kullanici-sube uyeligi, X-Sube-Id basligi ve erisilebilir sube listesi.
 *
 * <p>Uyelik kaydi olmayan kullanicilar geriye uyumluluk icin sirket geneli calisir.
 * ADMIN her zaman tum subeleri gorur ve "Tum Subeler" modu ADMIN veya uyeligi
 * olmayan kullanicilar icindir. Acik uyeligi olan kullanici yalniz atandigi
 * subelerle sinirlidir; farkli bir sube istenirse 403 reddedilir.
 */
@Service
@RequiredArgsConstructor
public class SubeErisimService {

    public static final String TUMU = "TUMU";

    private final KullaniciSubeRepository kullaniciSubeRepository;
    private final SubeRepository subeRepository;

    public record Erisim(boolean kisitli, List<Long> subeIds, Long varsayilanSubeId) {
        public boolean icerir(Long subeId) {
            return !kisitli || (subeId != null && subeIds.contains(subeId));
        }
    }

    /**
     * Istek kapsami. {@code izinliSubeIds} null ise kisit yok; {@code aktifSubeId}
     * null ise tum subeler (ADMIN "Tum Subeler" modu) gorunur. Tek sube seciliyse
     * (veya kisitli kullanici icin varsayilan/atanmis sube) o sube filtre olur.
     */
    public record Kapsam(boolean kisitli, List<Long> izinliSubeIds, Long aktifSubeId) {
        public static Kapsam tumu() {
            return new Kapsam(false, null, null);
        }

        public boolean tumSubeler() {
            return !kisitli && aktifSubeId == null;
        }

        /** Kayit bu istek kapsaminda gorulebilir/degistirilebilir mi? */
        public boolean icerir(Long kayitSubeId) {
            if (aktifSubeId != null) {
                return aktifSubeId.equals(kayitSubeId);
            }
            if (kisitli) {
                return kayitSubeId != null && izinliSubeIds != null && izinliSubeIds.contains(kayitSubeId);
            }
            return true;
        }

        /** Yeni kayit icin zorunlu sube (secili sube yoksa null). */
        public Long aktifSube() {
            return aktifSubeId;
        }
    }

    @Transactional(readOnly = true)
    public Erisim erisim(Long kullaniciId, Long sirketId, String rol) {
        if (kullaniciId == null || sirketId == null) {
            // HTTP testleri/dis dahili cagrilar: kimlik yoksa kisit uygulanmaz.
            // Gercek HTTP isteklerinde JwtAuthFilter kullaniciId'yi her zaman yazar.
            return new Erisim(false, Collections.emptyList(), null);
        }
        if ("ADMIN".equalsIgnoreCase(rol)) {
            return new Erisim(false, Collections.emptyList(), null);
        }
        List<KullaniciSube> uyelikler = kullaniciSubeRepository
                .findByKullaniciIdAndSirketIdOrderByVarsayilanDescIdAsc(kullaniciId, sirketId);
        if (uyelikler == null || uyelikler.isEmpty()) {
            // Kayit yoksa eski davranis: sirket geneli.
            return new Erisim(false, Collections.emptyList(), null);
        }
        List<Long> subeIds = uyelikler.stream().map(KullaniciSube::getSubeId)
                .filter(java.util.Objects::nonNull).distinct().toList();
        Long varsayilan = uyelikler.stream()
                .filter(u -> Boolean.TRUE.equals(u.getVarsayilan()))
                .map(KullaniciSube::getSubeId)
                .findFirst()
                .orElse(subeIds.isEmpty() ? null : subeIds.get(0));
        return new Erisim(true, subeIds, varsayilan);
    }

    @Transactional(readOnly = true)
    public Erisim erisim(HttpServletRequest request, Long sirketId) {
        Long kullaniciId = request != null ? (Long) request.getAttribute("kullaniciId") : null;
        return erisim(kullaniciId, sirketId, aktifRol());
    }

    /** Istek kapsami: uyelik + X-Sube-Id basligi dogrulanmis halde. */
    @Transactional(readOnly = true)
    public Kapsam kapsam(HttpServletRequest request, Long sirketId) {
        if (request == null) {
            return Kapsam.tumu();
        }
        Erisim e = erisim(request, sirketId);
        Long istenen = baslikSubeId(request);
        if (istenen != null) {
            dogrulaSubeSirketi(istenen, sirketId);
            if (!e.icerir(istenen)) {
                throw new AccessDeniedException("Bu subeye erisim yetkiniz yok");
            }
            return new Kapsam(e.kisitli(), e.kisitli() ? e.subeIds() : null, istenen);
        }
        if (e.kisitli()) {
            List<Long> izinli = e.subeIds();
            Long varsayilan = e.varsayilanSubeId();
            if (varsayilan == null && izinli != null && !izinli.isEmpty()) {
                varsayilan = izinli.get(0);
            }
            return new Kapsam(true, izinli, varsayilan);
        }
        return new Kapsam(false, null, null);
    }

    /** Istekte secili sube (X-Sube-Id); kisitli kullanici icin varsayilan subeye duser. */
    @Transactional(readOnly = true)
    public Long aktifSubeId(HttpServletRequest request, Long sirketId) {
        return kapsam(request, sirketId).aktifSubeId();
    }

    /** Kasa/POS gibi zorunlu sube baglantisi olan kayitlar icin aktif sube. */
    @Transactional(readOnly = true)
    public Long zorunluAktifSubeId(HttpServletRequest request, Long sirketId) {
        Long subeId = aktifSubeId(request, sirketId);
        if (subeId == null) {
            throw new BusinessException("SUBE_ZORUNLU", "Sube secilmelidir");
        }
        return subeId;
    }

    /** Kayit/entity subesi bu istek kapsaminda mi? Degilse 403. */
    @Transactional(readOnly = true)
    public void dogrulaKayit(HttpServletRequest request, Long sirketId, Long kayitSubeId) {
        Kapsam k = kapsam(request, sirketId);
        if (!k.icerir(kayitSubeId)) {
            throw new AccessDeniedException("Bu subeye erisim yetkiniz yok");
        }
    }

    /** Verilen sube sirketin aktif subesi mi? (baska sirketin sube ID'si reddedilir) */
    public Sube dogrulaSubeSirketi(Long subeId, Long sirketId) {
        Sube sube = subeRepository.findById(subeId)
                .orElseThrow(() -> new BusinessException("Sube bulunamadi: " + subeId));
        if (sirketId != null && !sirketId.equals(sube.getSirketId())) {
            throw new AccessDeniedException("Sube bu sirkete ait degil");
        }
        return sube;
    }

    public Long baslikSubeId(HttpServletRequest request) {
        return baslikSubeIdDegeri(request != null ? request.getHeader("X-Sube-Id") : null);
    }

    public Long baslikSubeIdDegeri(String ham) {
        if (ham == null || ham.isBlank() || TUMU.equalsIgnoreCase(ham.trim())) return null;
        try {
            return Long.parseLong(ham.trim());
        } catch (NumberFormatException e) {
            throw new BusinessException("Gecersiz X-Sube-Id basligi");
        }
    }

    public String aktifRol() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) return "USER";
        List<String> roller = auth.getAuthorities().stream().map(GrantedAuthority::getAuthority).toList();
        if (roller.contains("ROLE_ADMIN")) return "ADMIN";
        if (roller.contains("ROLE_MUHASEBE")) return "MUHASEBE";
        return "USER";
    }
}
