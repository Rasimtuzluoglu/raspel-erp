package com.raspel.erp.service.sistem;

import com.raspel.erp.entity.sistem.Kullanici;
import com.raspel.erp.entity.sistem.SohbetOda;
import com.raspel.erp.entity.sistem.SohbetOdaUye;
import com.raspel.erp.repository.sistem.KullaniciRepository;
import com.raspel.erp.repository.sistem.SohbetOdaRepository;
import com.raspel.erp.repository.sistem.SohbetOdaUyeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Departman kanallari: sirket basina SATIS/MUHASEBE/DEPO/YONETIM odalari
 * olusturur ve kullanicinin departman alanina gore uyeligini senkronlar.
 */
@Service
@RequiredArgsConstructor
public class SohbetDepartmanService {

    public record DepartmanTanimi(String kod, String ad, String aciklama) {}

    public static final Map<String, DepartmanTanimi> DEPARTMANLAR = new LinkedHashMap<>();
    static {
        DEPARTMANLAR.put("SATIS", new DepartmanTanimi("SATIS", "Satış", "Satış departmanı iç yazışmaları"));
        DEPARTMANLAR.put("MUHASEBE", new DepartmanTanimi("MUHASEBE", "Muhasebe", "Muhasebe departmanı iç yazışmaları"));
        DEPARTMANLAR.put("DEPO", new DepartmanTanimi("DEPO", "Depo", "Depo ve lojistik iç yazışmaları"));
        DEPARTMANLAR.put("YONETIM", new DepartmanTanimi("YONETIM", "Yönetim", "Yönetim ekibi iç yazışmaları"));
    }

    private final SohbetOdaRepository odaRepository;
    private final SohbetOdaUyeRepository uyeRepository;
    private final KullaniciRepository kullaniciRepository;
    private final SohbetErisimService erisimService;

    public static String normalizeDepartman(String deger) {
        if (deger == null || deger.isBlank()) return null;
        String d = deger.trim().toUpperCase();
        return DEPARTMANLAR.containsKey(d) ? d : null;
    }

    @Transactional
    public void hazirla(Long sirketId, Long kullaniciId) {
        if (sirketId == null) return;
        List<SohbetOda> mevcutlar = odaRepository.findBySirketIdOrderByAd(sirketId);
        Map<String, SohbetOda> mevcutMap = new LinkedHashMap<>();
        for (SohbetOda oda : mevcutlar) {
            if ("DEPARTMAN".equalsIgnoreCase(oda.getTur()) && oda.getDepartmanKodu() != null) {
                mevcutMap.put(oda.getDepartmanKodu().toUpperCase(), oda);
            }
        }
        boolean yeniOlustu = false;
        for (DepartmanTanimi tanim : DEPARTMANLAR.values()) {
            if (mevcutMap.containsKey(tanim.kod())) continue;
            SohbetOda kayit = SohbetOda.builder()
                    .sirketId(sirketId)
                    .ad(tanim.ad())
                    .aciklama(tanim.aciklama())
                    .ozel(true)
                    .tur("DEPARTMAN")
                    .departmanKodu(tanim.kod())
                    .build();
            kayit = odaRepository.save(kayit);
            mevcutMap.put(tanim.kod(), kayit);
            yeniOlustu = true;
        }
        List<Kullanici> sirketKullanicilari = kullaniciRepository.findBySirketId(sirketId);

        if (yeniOlustu) {
            for (Kullanici k : sirketKullanicilari) {
                boolean admin = "ADMIN".equalsIgnoreCase(k.getRole());
                String dep = normalizeDepartman(k.getDepartman());
                for (SohbetOda oda : mevcutMap.values()) {
                    boolean uyeOlmali = admin || (dep != null && dep.equals(oda.getDepartmanKodu()));
                    if (uyeOlmali && !uyeRepository.existsByOdaIdAndKullaniciId(oda.getId(), k.getId())) {
                        uyeRepository.save(SohbetOdaUye.builder()
                                .odaId(oda.getId()).kullaniciId(k.getId()).rol("MEMBER").build());
                    }
                }
            }
        }

        if (kullaniciId == null) return;
        Kullanici kullanici = kullaniciRepository.findById(kullaniciId).orElse(null);
        if (kullanici == null) return;
        boolean admin = "ADMIN".equalsIgnoreCase(kullanici.getRole());
        String dep = normalizeDepartman(kullanici.getDepartman());
        List<SohbetOdaUye> uyelikler = uyeRepository.findByKullaniciId(kullaniciId);
        Map<Long, SohbetOdaUye> uyelikMap = new LinkedHashMap<>();
        for (SohbetOdaUye u : uyelikler) uyelikMap.put(u.getOdaId(), u);
        for (SohbetOda oda : mevcutMap.values()) {
            boolean uyeOlmali = admin || (dep != null && dep.equals(oda.getDepartmanKodu()));
            if (uyeOlmali) {
                if (!uyelikMap.containsKey(oda.getId())
                        && !uyeRepository.existsByOdaIdAndKullaniciId(oda.getId(), kullaniciId)) {
                    uyeRepository.save(SohbetOdaUye.builder()
                            .odaId(oda.getId()).kullaniciId(kullaniciId).rol("MEMBER").build());
                }
            } else if (uyelikMap.containsKey(oda.getId())) {
                uyeRepository.deleteByOdaIdAndKullaniciId(oda.getId(), kullaniciId);
            }
        }
    }
}
