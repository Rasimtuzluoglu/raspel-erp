package com.raspel.erp.service.ik;

import com.raspel.erp.entity.ik.Personel;
import com.raspel.erp.entity.sistem.Kullanici;
import com.raspel.erp.repository.ik.PersonelRepository;
import com.raspel.erp.repository.sistem.KullaniciRepository;
import com.raspel.erp.repository.sistem.SirketRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * SOFOR rolu ile kaydedilen personelin surucu listesinde gorunmesi icin
 * bagli bir DRIVER kullanici hesabi oldugundan emin olur.
 *
 * <p>Teslimat/siparis/irsaliye akislari soforu kullanici id'siyle saklar;
 * kullanici hesabi olmayan sofor personeli bu nedenle secim listelerinde
 * gorunmuyordu. Hesap yoksa rastgele sifreli, pasif olmayan bir DRIVER
 * hesabi olusturulur ve personele baglanir. Sifre bilinmedigi icin giris
 * yapilamaz; yonetici Kullanicilar ekranindan sifre atayabilir.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class SoforHesapService {

    private final KullaniciRepository kullaniciRepository;
    private final SirketRepository sirketRepository;
    private final PersonelRepository personelRepository;
    private final PasswordEncoder passwordEncoder;

    /**
     * Personel SOFOR ise ve bagli kullanici hesabi yoksa hesap olusturur ve
     * {@code personel.kullaniciId} alanini doldurur. Diger roller icin dokunmaz.
     */
    @Transactional
    public Long soforHesabiGarantiEt(Personel personel) {
        if (personel == null) {
            return null;
        }
        if (!"SOFOR".equalsIgnoreCase(personel.getRol() == null ? "" : personel.getRol().trim())) {
            return personel.getKullaniciId();
        }
        if (personel.getKullaniciId() != null) {
            return personel.getKullaniciId();
        }

        Kullanici kullanici = Kullanici.builder()
                .username(tekilKullaniciAdi(personel))
                .password(passwordEncoder.encode(UUID.randomUUID() + "Aa1!"))
                .displayName(gosterimAdi(personel))
                .email(bosIsimMi(personel.getEmail()) ? null : personel.getEmail().trim())
                .sirketId(personel.getSirketId())
                .role("DRIVER")
                .active(true)
                .sahaKullanici(false)
                .build();
        if (personel.getSirketId() != null) {
            sirketRepository.findById(personel.getSirketId()).ifPresent(
                    sirket -> kullanici.setSirketler(new HashSet<>(Set.of(sirket))));
        }
        Kullanici kaydedilen = kullaniciRepository.save(kullanici);
        personel.setKullaniciId(kaydedilen.getId());
        return kaydedilen.getId();
    }

    /**
     * Bagli kullanici hesabi olmayan tum SOFOR personelleri icin hesap
     * olusturur (mevcut verinin tek seferlik/tekrar guvenli tamamlama adimi).
     */
    @Transactional
    public int eksikSoforHesaplariniTamamla() {
        List<Personel> eksikler = personelRepository.findByRolIgnoreCaseAndKullaniciIdIsNull("SOFOR");
        int tamamlanan = 0;
        for (Personel personel : eksikler) {
            try {
                soforHesabiGarantiEt(personel);
                personelRepository.save(personel);
                tamamlanan++;
            } catch (Exception e) {
                log.warn("Sofor personeli icin kullanici hesabi olusturulamadi (personelId={}): {}",
                        personel.getId(), e.getMessage());
            }
        }
        return tamamlanan;
    }

    private String tekilKullaniciAdi(Personel personel) {
        String ad = asciiKucuk(personel.getAd());
        String soyad = asciiKucuk(personel.getSoyad());
        String govde = ("sofor_" + ad + (soyad.isEmpty() ? "" : "_" + soyad)).replaceAll("[^a-z0-9_]", "_");
        if (govde.length() > 40) {
            govde = govde.substring(0, 40);
        }
        if ("sofor_".equals(govde)) {
            govde = "sofor";
        }
        String aday = govde;
        int sira = 2;
        while (kullaniciRepository.findByUsername(aday).isPresent()) {
            String ek = "_" + sira++;
            aday = govde.substring(0, Math.min(govde.length(), 50 - ek.length())) + ek;
        }
        return aday;
    }

    private String gosterimAdi(Personel personel) {
        String ad = personel.getAd() == null ? "" : personel.getAd().trim();
        String soyad = personel.getSoyad() == null ? "" : personel.getSoyad().trim();
        String adSoyad = (ad + " " + soyad).trim();
        if (adSoyad.isEmpty()) {
            return "Sofor";
        }
        return adSoyad.length() > 100 ? adSoyad.substring(0, 100) : adSoyad;
    }

    private boolean bosIsimMi(String deger) {
        return deger == null || deger.trim().isEmpty();
    }

    private String asciiKucuk(String deger) {
        if (deger == null) {
            return "";
        }
        String kucuk = deger.trim().toLowerCase(Locale.ROOT)
                .replace('ç', 'c').replace('ğ', 'g').replace('ı', 'i')
                .replace('ö', 'o').replace('ş', 's').replace('ü', 'u')
                .replace('â', 'a').replace('î', 'i').replace('û', 'u');
        return kucuk.replaceAll("[^a-z0-9]", "");
    }
}
