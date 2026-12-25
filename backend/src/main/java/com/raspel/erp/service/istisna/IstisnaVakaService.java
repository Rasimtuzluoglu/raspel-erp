package com.raspel.erp.service.istisna;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.raspel.erp.entity.istisna.*;
import com.raspel.erp.entity.sistem.Kullanici;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.exception.ResourceNotFoundException;
import com.raspel.erp.repository.istisna.*;
import com.raspel.erp.repository.sistem.KullaniciRepository;
import com.raspel.erp.repository.sistem.RolRepository;
import com.raspel.erp.service.sistem.AuditLogService;
import com.raspel.erp.service.sistem.BildirimService;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/** Istisna vakasi (case) yasam dongusu, listeleme, ozet ve zaman cizelgesi. */
@Service
@RequiredArgsConstructor
@Slf4j
public class IstisnaVakaService {

    private final IstisnaKaydiRepository vakaRepo;
    private final IstisnaAdimiRepository adimRepo;
    private final IstisnaGecmisiRepository gecmisRepo;
    private final IstisnaKuralAdimiRepository kuralAdimiRepo;
    private final IstisnaKuralService kuralService;
    private final KullaniciRepository kullaniciRepo;
    private final RolRepository rolRepo;
    private final AuditLogService auditLogService;
    private final BildirimService bildirimService;
    private final ObjectMapper objectMapper;

    // ---------------------------------------------------------------- vaka acma

    /**
     * Otomatik tespit adayini vaka olarak kaydeder; ayni anahtar icin acik vaka
     * varsa tekrar sayisini artirip gunceller. Rollback'li bir islem (ornek:
     * limit asimi nedeniyle reddedilen fatura) icin REQUIRES_NEW ile cagrilir.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public IstisnaKaydi ac(Long sirketId, IstisnaAdayi aday, Long kullaniciId, String kaynak) {
        if (sirketId == null || aday == null) return null;
        String kod = IstisnaSabitleri.normalize(aday.getKuralKodu());
        if (kod.isBlank()) return null;
        String anahtar = aday.getOlayAnahtari();
        if (anahtar == null || anahtar.isBlank()) return null;
        anahtar = IstisnaSabitleri.limit(anahtar, 220);

        IstisnaKurali kural = kuralService.kuralBul(sirketId, kod);
        if (kural == null) {
            kuralService.kurallariHazirla(sirketId);
            kural = kuralService.kuralBul(sirketId, kod);
        }
        if (kural == null || !Boolean.TRUE.equals(kural.getAktif())) return null;

        LocalDateTime now = LocalDateTime.now();
        IstisnaKaydi mevcut = vakaRepo.findBySirketIdAndAcikAnahtar(sirketId, anahtar).orElse(null);
        if (mevcut != null && !Boolean.TRUE.equals(kural.getTekrarBirlestir())) {
            // Birlestirme kapali: ayni olay icin yeni vaka acilir, anahtar benzersizlestirilir.
            anahtar = IstisnaSabitleri.limit(anahtar + ":" + UUID.randomUUID().toString().substring(0, 8), 220);
            mevcut = null;
        }
        if (mevcut != null) {
            return birlestir(mevcut, kural, aday, now);
        }

        String onem = IstisnaSabitleri.normalize(aday.getOnem());
        if (!IstisnaSabitleri.ONEMLER.contains(onem)) onem = IstisnaSabitleri.normalize(kural.getVarsayilanOnem());
        if (!IstisnaSabitleri.ONEMLER.contains(onem)) onem = "ORTA";
        int slaDakika = kural.getSlaDakika() != null && kural.getSlaDakika() > 0
                ? kural.getSlaDakika() : IstisnaSabitleri.varsayilanSla(onem);
        LocalDateTime sonTarih = now.plusMinutes(slaDakika);
        String sorumluRol = IstisnaSabitleri.normalize(aday.getSorumluRol());
        if (sorumluRol.isBlank()) sorumluRol = IstisnaSabitleri.normalize(kural.getIlkSorumluRol());
        if (sorumluRol.isBlank()) sorumluRol = null;
        Long sorumluKullaniciId = gecerliKullanici(aday.getSorumluKullaniciId(), sirketId);
        String correlationId = aday.getCorrelationId() != null && !aday.getCorrelationId().isBlank()
                ? aday.getCorrelationId() : mdcCorrelation();
        String kategori = IstisnaSabitleri.normalize(aday.getKategori());
        if (!IstisnaSabitleri.KATEGORILER.contains(kategori)) kategori = kural.getKategori();

        IstisnaKaydi vaka = IstisnaKaydi.builder()
                .sirketId(sirketId).kuralId(kural.getId()).kuralKodu(kod)
                .kategori(kategori)
                .baslik(IstisnaSabitleri.limit(aday.getBaslik() != null && !aday.getBaslik().isBlank()
                        ? aday.getBaslik() : kural.getAd(), 300))
                .aciklama(aday.getAciklama())
                .onem(onem).durum(sorumluKullaniciId != null ? "ATANDI" : "ACIK")
                .kaynak(kaynak != null ? kaynak : "OTOMATIK")
                .kaynakTuru(IstisnaSabitleri.limit(aday.getKaynakTuru(), 50))
                .kaynakId(aday.getKaynakId())
                .kaynakNo(IstisnaSabitleri.limit(aday.getKaynakNo(), 120))
                .olayAnahtari(anahtar).acikAnahtar(anahtar)
                .correlationId(IstisnaSabitleri.limit(correlationId, 80))
                .sorumluKullaniciId(sorumluKullaniciId).sorumluRol(sorumluRol)
                .atayanKullaniciId(sorumluKullaniciId != null ? kullaniciId : null)
                .atanmaTarihi(sorumluKullaniciId != null ? now : null)
                .slaDakika(slaDakika).sonTarih(sonTarih)
                .slaUyariTarihi(IstisnaSabitleri.slaUyariTarihi(sonTarih, slaDakika))
                .ilkTespit(now).sonTespit(now).tekrarSayisi(1)
                .sonEskalasyonSeviyesi(0).kaynakDuzeldi(false)
                .kanitJson(IstisnaSabitleri.jsonString(objectMapper, aday.getKanit()))
                .olusturanKullaniciId(kullaniciId)
                .olusturmaTarihi(now).guncellemeTarihi(now)
                .build();
        vaka = vakaRepo.saveAndFlush(vaka);
        vaka.setVakaNo("IST-" + now.getYear() + "-" + String.format("%06d", vaka.getId()));
        vakaRepo.save(vaka);

        List<IstisnaKuralAdimi> sablon = kuralAdimiRepo.findByKuralIdOrderBySiraAscIdAsc(kural.getId());
        if (!sablon.isEmpty()) {
            List<IstisnaAdimi> adimlar = new ArrayList<>();
            int sira = 1;
            for (IstisnaKuralAdimi a : sablon) {
                adimlar.add(IstisnaAdimi.builder()
                        .istisnaId(vaka.getId()).sira(sira++)
                        .baslik(a.getBaslik()).aciklama(a.getAciklama())
                        .zorunlu(Boolean.TRUE.equals(a.getZorunlu())).tamamlandi(false)
                        .build());
            }
            adimRepo.saveAll(adimlar);
        }

        Map<String, Object> yeni = new LinkedHashMap<>();
        yeni.put("vakaNo", vaka.getVakaNo());
        yeni.put("durum", vaka.getDurum());
        yeni.put("onem", vaka.getOnem());
        yeni.put("sonTarih", String.valueOf(vaka.getSonTarih()));
        yeni.put("sorumluRol", vaka.getSorumluRol());
        gecmisEkle(vaka.getId(), sirketId, kullaniciId, "OLUSTURULDU",
                "Otomatik tespit: " + kural.getAd()
                        + (vaka.getSorumluRol() != null ? " (sorumlu rol: " + vaka.getSorumluRol() + ")" : ""),
                null, yeni, now);
        audit(kullaniciId, sirketId, "ISTISNA_AC", vaka.getId(),
                "Istisna acildi: " + vaka.getVakaNo() + " - " + vaka.getBaslik(), null, 45);
        return vaka;
    }

    private IstisnaKaydi birlestir(IstisnaKaydi vaka, IstisnaKurali kural, IstisnaAdayi aday, LocalDateTime now) {
        boolean recoveredBefore = Boolean.TRUE.equals(vaka.getKaynakDuzeldi());
        vaka.setTekrarSayisi((vaka.getTekrarSayisi() != null ? vaka.getTekrarSayisi() : 1) + 1);
        vaka.setSonTespit(now);
        if (aday.getBaslik() != null && !aday.getBaslik().isBlank()) {
            vaka.setBaslik(IstisnaSabitleri.limit(aday.getBaslik(), 300));
        }
        if (aday.getAciklama() != null && !aday.getAciklama().isBlank()) vaka.setAciklama(aday.getAciklama());
        if (aday.getKaynakTuru() != null) vaka.setKaynakTuru(IstisnaSabitleri.limit(aday.getKaynakTuru(), 50));
        if (aday.getKaynakId() != null) vaka.setKaynakId(aday.getKaynakId());
        if (aday.getKaynakNo() != null) vaka.setKaynakNo(IstisnaSabitleri.limit(aday.getKaynakNo(), 120));
        if (aday.getCorrelationId() != null && !aday.getCorrelationId().isBlank()) {
            vaka.setCorrelationId(IstisnaSabitleri.limit(aday.getCorrelationId(), 80));
        }
        if (aday.getKanit() != null) vaka.setKanitJson(IstisnaSabitleri.jsonString(objectMapper, aday.getKanit()));
        vaka.setKaynakDuzeldi(false);

        String eskiDurum = vaka.getDurum();
        if ("COZULDU".equals(eskiDurum)) {
            // Cozum sonrasi ayni sorun tekrar tespit edildi: vaka yeniden incelemeye alinir.
            vaka.setDurum(vaka.getSorumluKullaniciId() != null ? "ATANDI" : "ACIK");
            vaka.setCozumTarihi(null);
            vaka.setCozumleyenKullaniciId(null);
            vaka.setCozumAciklamasi(null);
        }
        vaka.setGuncellemeTarihi(now);
        vakaRepo.save(vaka);

        Map<String, Object> eski = new LinkedHashMap<>();
        eski.put("tekrarSayisi", vaka.getTekrarSayisi() - 1);
        eski.put("durum", eskiDurum);
        Map<String, Object> yeni = new LinkedHashMap<>();
        yeni.put("tekrarSayisi", vaka.getTekrarSayisi());
        yeni.put("durum", vaka.getDurum());
        yeni.put("onem", vaka.getOnem());
        gecmisEkle(vaka.getId(), vaka.getSirketId(), null, "TEKRAR_TESPIT",
                recoveredBefore ? "Kaynak yeniden sorunlu hale geldi; tekrar tespit edildi"
                        : "Ayni sorun tekrar tespit edildi (birlesik vaka)",
                eski, yeni, now);
        if (recoveredBefore) {
            gecmisEkle(vaka.getId(), vaka.getSirketId(), null, "KAYNAK_YENIDEN_SORUNLU",
                    "Daha once duzeldigi isaretlenen kaynak yeniden sorunlu hale geldi", null, null, now);
        }
        return vaka;
    }

    // ---------------------------------------------------------------- elle vaka

    @Transactional
    public Map<String, Object> manuelOlustur(Long sirketId, Long kullaniciId, Map<String, Object> body) {
        if (body == null) throw new BusinessException("Istisna bilgileri zorunludur");
        String baslik = metin(body.get("baslik"));
        if (baslik == null || baslik.isBlank()) throw new BusinessException("Istisna basligi zorunludur");
        String aciklama = metin(body.get("aciklama"));
        String kategori = IstisnaSabitleri.normalize(metin(body.get("kategori")));
        if (kategori.isBlank()) kategori = "DIGER";
        if (!IstisnaSabitleri.KATEGORILER.contains(kategori)) throw new BusinessException("Gecersiz kategori: " + kategori);
        String onem = IstisnaSabitleri.normalize(metin(body.get("onem")));
        if (onem.isBlank()) onem = "ORTA";
        if (!IstisnaSabitleri.ONEMLER.contains(onem)) throw new BusinessException("Gecersiz onem: " + onem);
        Long sorumluKullaniciId = gecerliKullanici(sayi(body.get("sorumluKullaniciId")), sirketId);
        String sorumluRol = IstisnaSabitleri.normalize(metin(body.get("sorumluRol")));
        if (sorumluRol.isBlank()) sorumluRol = null;

        LocalDateTime now = LocalDateTime.now();
        Integer slaDakika = null;
        LocalDateTime sonTarih = null;
        if (body.get("sonTarih") != null && !String.valueOf(body.get("sonTarih")).isBlank()) {
            sonTarih = tarihSaat(body.get("sonTarih"), true);
            if (!sonTarih.isAfter(now)) throw new BusinessException("Son tarih gelecekte olmalidir");
            slaDakika = (int) Math.max(1, Duration.between(now, sonTarih).toMinutes());
        }
        if (slaDakika == null) {
            slaDakika = IstisnaSabitleri.varsayilanSla(onem);
            sonTarih = now.plusMinutes(slaDakika);
        }

        IstisnaKaydi vaka = IstisnaKaydi.builder()
                .sirketId(sirketId).kategori(kategori)
                .baslik(IstisnaSabitleri.limit(baslik, 300)).aciklama(aciklama)
                .onem(onem).durum(sorumluKullaniciId != null ? "ATANDI" : "ACIK").kaynak("MANUEL")
                .kaynakTuru(IstisnaSabitleri.limit(tekUst(metin(body.get("kaynakTuru"))), 50))
                .kaynakId(sayi(body.get("kaynakId")))
                .kaynakNo(IstisnaSabitleri.limit(metin(body.get("kaynakNo")), 120))
                .correlationId(IstisnaSabitleri.limit(mdcCorrelation(), 80))
                .sorumluKullaniciId(sorumluKullaniciId).sorumluRol(sorumluRol)
                .atayanKullaniciId(sorumluKullaniciId != null ? kullaniciId : null)
                .atanmaTarihi(sorumluKullaniciId != null ? now : null)
                .slaDakika(slaDakika).sonTarih(sonTarih)
                .slaUyariTarihi(IstisnaSabitleri.slaUyariTarihi(sonTarih, slaDakika))
                .ilkTespit(now).sonTespit(now).tekrarSayisi(1)
                .sonEskalasyonSeviyesi(0).kaynakDuzeldi(false)
                .olusturanKullaniciId(kullaniciId)
                .olusturmaTarihi(now).guncellemeTarihi(now)
                .build();
        vaka = vakaRepo.saveAndFlush(vaka);
        vaka.setVakaNo("IST-" + now.getYear() + "-" + String.format("%06d", vaka.getId()));
        vakaRepo.save(vaka);

        List<IstisnaAdimi> adimlar = adimlariCoz(vaka.getId(), body.get("adimlar"));
        if (!adimlar.isEmpty()) {
            adimRepo.saveAll(adimlar);
        } else if (adimRepo.findByIstisnaIdOrderBySiraAscIdAsc(vaka.getId()).isEmpty()) {
            // Elle acilan vakada adim verilmediyse tek zorunlu adim eklenir.
            adimRepo.save(IstisnaAdimi.builder().istisnaId(vaka.getId()).sira(1)
                    .baslik("Gerekli duzeltmeyi yap ve dogrula").zorunlu(true).tamamlandi(false).build());
        }

        Map<String, Object> yeni = new LinkedHashMap<>();
        yeni.put("vakaNo", vaka.getVakaNo());
        yeni.put("durum", vaka.getDurum());
        yeni.put("onem", vaka.getOnem());
        yeni.put("sonTarih", String.valueOf(vaka.getSonTarih()));
        yeni.put("sorumluKullaniciId", vaka.getSorumluKullaniciId());
        yeni.put("sorumluRol", vaka.getSorumluRol());
        gecmisEkle(vaka.getId(), sirketId, kullaniciId, "OLUSTURULDU", "Manuel istisna olusturuldu",
                null, yeni, now);
        audit(kullaniciId, sirketId, "ISTISNA_AC", vaka.getId(),
                "Manuel istisna acildi: " + vaka.getVakaNo() + " - " + vaka.getBaslik(), null, 35);
        if (sorumluKullaniciId != null) {
            bildirimGonder(sirketId, sorumluKullaniciId, "Size yeni bir istisna atandi: " + vaka.getVakaNo(),
                    vaka.getBaslik() + " | Son tarih: " + vaka.getSonTarih());
        }
        return detay(sirketId, vaka.getId());
    }

    @Transactional
    public Map<String, Object> guncelle(Long sirketId, Long kullaniciId, Long id, Map<String, Object> body) {
        if (body == null) throw new BusinessException("Istisna bilgileri zorunludur");
        IstisnaKaydi vaka = vakaBul(sirketId, id);
        if (IstisnaSabitleri.KAPALI_DURUMLAR.contains(vaka.getDurum())) {
            throw new BusinessException("Kapanmis vaka duzenlenemez");
        }
        Map<String, Object> eski = new LinkedHashMap<>();
        eski.put("baslik", vaka.getBaslik());
        eski.put("aciklama", vaka.getAciklama());
        eski.put("kategori", vaka.getKategori());
        if (body.containsKey("baslik")) {
            String b = metin(body.get("baslik"));
            if (b == null || b.isBlank()) throw new BusinessException("Istisna basligi bos olamaz");
            vaka.setBaslik(IstisnaSabitleri.limit(b, 300));
        }
        if (body.containsKey("aciklama")) vaka.setAciklama(metin(body.get("aciklama")));
        if (body.containsKey("kategori")) {
            String kategori = IstisnaSabitleri.normalize(metin(body.get("kategori")));
            if (!IstisnaSabitleri.KATEGORILER.contains(kategori)) throw new BusinessException("Gecersiz kategori: " + kategori);
            vaka.setKategori(kategori);
        }
        vaka.setGuncellemeTarihi(LocalDateTime.now());
        vakaRepo.save(vaka);
        Map<String, Object> yeni = new LinkedHashMap<>();
        yeni.put("baslik", vaka.getBaslik());
        yeni.put("aciklama", vaka.getAciklama());
        yeni.put("kategori", vaka.getKategori());
        gecmisEkle(vaka.getId(), sirketId, kullaniciId, "GUNCELLENDI", "Vaka bilgileri guncellendi",
                eski, yeni, vaka.getGuncellemeTarihi());
        audit(kullaniciId, sirketId, "ISTISNA_GUNCELLE", vaka.getId(),
                "Istisna guncellendi: " + vaka.getVakaNo(), null, 25);
        return vakaMap(vaka, adHaritasi(List.of(vaka)), false);
    }

    // ---------------------------------------------------------------- atama

    @Transactional
    public Map<String, Object> ata(Long sirketId, Long kullaniciId, Long id, Map<String, Object> body) {
        if (body == null) throw new BusinessException("Atama bilgileri zorunludur");
        IstisnaKaydi vaka = vakaBul(sirketId, id);
        if (IstisnaSabitleri.KAPALI_DURUMLAR.contains(vaka.getDurum())) {
            throw new BusinessException("Kapanmis vaka atanamaz");
        }
        Long eskiKullanici = vaka.getSorumluKullaniciId();
        String eskiRol = vaka.getSorumluRol();
        Long yeniKullanici = eskiKullanici;
        String yeniRol = eskiRol;
        if (body.containsKey("sorumluKullaniciId")) {
            yeniKullanici = gecerliKullanici(sayi(body.get("sorumluKullaniciId")), sirketId);
        }
        if (body.containsKey("sorumluRol")) {
            String r = IstisnaSabitleri.normalize(metin(body.get("sorumluRol")));
            yeniRol = r.isBlank() ? null : IstisnaSabitleri.limit(r, 40);
        } else if (yeniKullanici != null && body.containsKey("sorumluKullaniciId")) {
            // Sadece kullanici atandiysa rol kuyrugu korunur.
        }
        if (yeniKullanici == null && yeniRol == null) {
            throw new BusinessException("Sorumlu kullanici veya sorumlu rol zorunludur");
        }
        LocalDateTime now = LocalDateTime.now();
        vaka.setSorumluKullaniciId(yeniKullanici);
        vaka.setSorumluRol(yeniRol);
        vaka.setAtayanKullaniciId(kullaniciId);
        vaka.setAtanmaTarihi(now);
        if (yeniKullanici != null && "ACIK".equals(vaka.getDurum())) vaka.setDurum("ATANDI");
        if (yeniKullanici == null && "ATANDI".equals(vaka.getDurum())) vaka.setDurum("ACIK");
        vaka.setGuncellemeTarihi(now);
        vakaRepo.save(vaka);

        Map<String, Object> eski = new LinkedHashMap<>();
        eski.put("sorumluKullaniciId", eskiKullanici);
        eski.put("sorumluRol", eskiRol);
        Map<String, Object> yeni = new LinkedHashMap<>();
        yeni.put("sorumluKullaniciId", yeniKullanici);
        yeni.put("sorumluRol", yeniRol);
        String kullaniciAd = yeniKullanici != null ? kullaniciAdi(yeniKullanici) : null;
        gecmisEkle(vaka.getId(), sirketId, kullaniciId, "ATANDI",
                "Sorumlu guncellendi: " + (kullaniciAd != null ? kullaniciAd : "rol kuyrugu"
                        + (yeniRol != null ? " (" + yeniRol + ")" : "")),
                eski, yeni, now);
        audit(kullaniciId, sirketId, "ISTISNA_ATA", vaka.getId(),
                "Istisna atandi: " + vaka.getVakaNo() + " -> " + (kullaniciAd != null ? kullaniciAd : yeniRol),
                null, 35);
        if (yeniKullanici != null && !yeniKullanici.equals(eskiKullanici)) {
            bildirimGonder(sirketId, yeniKullanici, "Size bir istisna atandi: " + vaka.getVakaNo(),
                    vaka.getBaslik() + " | Son tarih: " + vaka.getSonTarih());
        }
        return vakaMap(vaka, adHaritasi(List.of(vaka)), false);
    }

    @Transactional
    public Map<String, Object> ustlen(Long sirketId, Long kullaniciId, Long id) {
        if (kullaniciId == null) throw new BusinessException("Kullanici bilgisi bulunamadi");
        IstisnaKaydi vaka = vakaBul(sirketId, id);
        if (IstisnaSabitleri.KAPALI_DURUMLAR.contains(vaka.getDurum())) {
            throw new BusinessException("Kapanmis vaka ustlenilemez");
        }
        Kullanici kullanici = kullaniciRepo.findById(kullaniciId)
                .orElseThrow(() -> new BusinessException("Kullanici bulunamadi"));
        if (!Boolean.TRUE.equals(kullanici.getActive())) throw new BusinessException("Pasif kullanici vaka ustlenemez");
        boolean admin = "ADMIN".equalsIgnoreCase(kullanici.getRole());
        if (vaka.getSorumluKullaniciId() != null && !vaka.getSorumluKullaniciId().equals(kullaniciId)) {
            throw new BusinessException("Vaka baska bir kullaniciya atanmis: " + kullaniciAdi(vaka.getSorumluKullaniciId()));
        }
        if (vaka.getSorumluRol() != null && !vaka.getSorumluRol().isBlank() && !admin
                && !vaka.getSorumluRol().equalsIgnoreCase(kullanici.getRole())) {
            throw new BusinessException("Vaka farkli bir rol kuyruguna atanmis: " + vaka.getSorumluRol());
        }
        if (kullaniciId.equals(vaka.getSorumluKullaniciId())) {
            return vakaMap(vaka, adHaritasi(List.of(vaka)), false);
        }
        LocalDateTime now = LocalDateTime.now();
        Long eski = vaka.getSorumluKullaniciId();
        vaka.setSorumluKullaniciId(kullaniciId);
        vaka.setAtayanKullaniciId(kullaniciId);
        vaka.setAtanmaTarihi(now);
        if ("ACIK".equals(vaka.getDurum())) vaka.setDurum("ATANDI");
        vaka.setGuncellemeTarihi(now);
        vakaRepo.save(vaka);
        Map<String, Object> eskiM = new LinkedHashMap<>();
        eskiM.put("sorumluKullaniciId", eski);
        eskiM.put("durum", vaka.getDurum());
        gecmisEkle(vaka.getId(), sirketId, kullaniciId, "USTLENILDI",
                "Vaka ustlenildi: " + kullanici.getDisplayName(), eskiM,
                Map.of("sorumluKullaniciId", kullaniciId), now);
        audit(kullaniciId, sirketId, "ISTISNA_USTLEN", vaka.getId(),
                "Istisna ustlenildi: " + vaka.getVakaNo(), null, 25);
        return vakaMap(vaka, adHaritasi(List.of(vaka)), false);
    }

    // ---------------------------------------------------------------- durum gecisleri

    @Transactional
    public Map<String, Object> durumGuncelle(Long sirketId, Long kullaniciId, Long id,
                                             Map<String, Object> body, boolean admin) {
        if (body == null) throw new BusinessException("Durum bilgileri zorunludur");
        String hedef = IstisnaSabitleri.normalize(metin(body.get("durum")));
        if (hedef.isBlank()) throw new BusinessException("Hedef durum zorunludur");
        if (!IstisnaSabitleri.DURUMLAR.contains(hedef)) throw new BusinessException("Gecersiz durum: " + hedef);
        if ("ACIK".equals(hedef) || "ATANDI".equals(hedef)) {
            throw new BusinessException("Bu duruma gecis atama veya yeniden acma islemiyle yapilir");
        }
        IstisnaKaydi vaka = vakaBul(sirketId, id);
        String mevcut = vaka.getDurum();
        if (hedef.equals(mevcut)) return vakaMap(vaka, adHaritasi(List.of(vaka)), true);
        if (IstisnaSabitleri.KAPALI_DURUMLAR.contains(mevcut)) {
            throw new BusinessException("Kapanmis vaka yalnizca yeniden acilabilir");
        }
        LocalDateTime now = LocalDateTime.now();
        String gerekce = ilkDolu(metin(body.get("gerekce")), metin(body.get("aciklama")), metin(body.get("kapanisNedeni")));
        String cozumAciklamasi = ilkDolu(metin(body.get("cozumAciklamasi")), metin(body.get("cozumNotu")));
        String beklemeNedeni = ilkDolu(metin(body.get("beklemeNedeni")), gerekce);

        String yeniDurum;
        switch (hedef) {
            case "INCELENIYOR" -> {
                if (!Set.of("ACIK", "ATANDI", "BEKLEMEDE", "COZULDU").contains(mevcut)) {
                    throw new BusinessException("Bu durumdan incelemeye alinamaz: " + mevcut);
                }
                if ("COZULDU".equals(mevcut)) {
                    vaka.setCozumTarihi(null);
                    vaka.setCozumleyenKullaniciId(null);
                    vaka.setCozumAciklamasi(null);
                }
                vaka.setBeklemeNedeni(null);
                if (vaka.getIlkYanitTarihi() == null) vaka.setIlkYanitTarihi(now);
                yeniDurum = "INCELENIYOR";
            }
            case "BEKLEMEDE" -> {
                if (!Set.of("ACIK", "ATANDI", "INCELENIYOR").contains(mevcut)) {
                    throw new BusinessException("Bu durumdan beklemeye alinamaz: " + mevcut);
                }
                if (beklemeNedeni == null || beklemeNedeni.isBlank()) {
                    throw new BusinessException("Beklemeye alma nedeni zorunludur");
                }
                vaka.setBeklemeNedeni(IstisnaSabitleri.limit(beklemeNedeni, 500));
                if (vaka.getIlkYanitTarihi() == null) vaka.setIlkYanitTarihi(now);
                yeniDurum = "BEKLEMEDE";
            }
            case "COZULDU" -> {
                if (!Set.of("ACIK", "ATANDI", "INCELENIYOR", "BEKLEMEDE").contains(mevcut)) {
                    throw new BusinessException("Bu durumdan cozuldu yapilamaz: " + mevcut);
                }
                if (cozumAciklamasi == null || cozumAciklamasi.isBlank()) {
                    throw new BusinessException("Cozum aciklamasi zorunludur");
                }
                long eksikZorunlu = adimRepo.findByIstisnaIdOrderBySiraAscIdAsc(vaka.getId()).stream()
                        .filter(a -> Boolean.TRUE.equals(a.getZorunlu()) && !Boolean.TRUE.equals(a.getTamamlandi()))
                        .count();
                if (eksikZorunlu > 0) {
                    throw new BusinessException("Zorunlu cozum adimlari tamamlanmadan vaka cozuldu yapilamaz (eksik: "
                            + eksikZorunlu + ")");
                }
                if (vaka.getIlkYanitTarihi() == null) vaka.setIlkYanitTarihi(now);
                vaka.setBeklemeNedeni(null);
                vaka.setCozumAciklamasi(IstisnaSabitleri.limit(cozumAciklamasi, 6000));
                vaka.setCozumTarihi(now);
                vaka.setCozumleyenKullaniciId(kullaniciId);
                yeniDurum = "COZULDU";
            }
            case "KAPATILDI" -> {
                if (!"COZULDU".equals(mevcut)) {
                    throw new BusinessException("Vaka kapatilmadan once cozuldu durumuna alinmalidir");
                }
                vaka.setKapanisTarihi(now);
                vaka.setKapanisNedeni(IstisnaSabitleri.limit(
                        gerekce != null && !gerekce.isBlank() ? gerekce : "Dogrulandi ve kapatildi", 1000));
                vaka.setAcikAnahtar(null);
                yeniDurum = "KAPATILDI";
            }
            case "YOK_SAYILDI", "IPTAL" -> {
                if (gerekce == null || gerekce.isBlank()) {
                    throw new BusinessException(hedef + " icin gerekce zorunludur");
                }
                vaka.setKapanisTarihi(now);
                vaka.setKapanisNedeni(IstisnaSabitleri.limit(gerekce, 1000));
                vaka.setAcikAnahtar(null);
                vaka.setBeklemeNedeni(null);
                yeniDurum = hedef;
            }
            default -> throw new BusinessException("Desteklenmeyen durum gecisi: " + hedef);
        }
        if (vaka.getSorumluKullaniciId() == null && kullaniciId != null
                && !"KAPATILDI".equals(yeniDurum)) {
            vaka.setSorumluKullaniciId(kullaniciId);
            vaka.setAtayanKullaniciId(kullaniciId);
            vaka.setAtanmaTarihi(now);
        }
        vaka.setDurum(yeniDurum);
        vaka.setGuncellemeTarihi(now);
        vakaRepo.save(vaka);

        Map<String, Object> eski = new LinkedHashMap<>();
        eski.put("durum", mevcut);
        Map<String, Object> yeni = new LinkedHashMap<>();
        yeni.put("durum", yeniDurum);
        String not = switch (yeniDurum) {
            case "COZULDU" -> "Cozum: " + vaka.getCozumAciklamasi();
            case "BEKLEMEDE" -> "Bekleme nedeni: " + vaka.getBeklemeNedeni();
            case "KAPATILDI", "YOK_SAYILDI", "IPTAL" -> "Gerekce: " + vaka.getKapanisNedeni();
            default -> gerekce != null ? gerekce : "";
        };
        gecmisEkle(vaka.getId(), sirketId, kullaniciId, "DURUM_DEGISTI",
                "Durum " + mevcut + " -> " + yeniDurum + (not.isBlank() ? "" : " | " + IstisnaSabitleri.limit(not, 500)),
                eski, yeni, now);
        audit(kullaniciId, sirketId, "ISTISNA_DURUM", vaka.getId(),
                "Istisna durumu " + mevcut + " -> " + yeniDurum + ": " + vaka.getVakaNo(), null,
                "KAPATILDI".equals(yeniDurum) || "IPTAL".equals(yeniDurum) ? 40 : 25);
        return vakaMap(vaka, adHaritasi(List.of(vaka)), true);
    }

    @Transactional
    public Map<String, Object> yenidenAc(Long sirketId, Long kullaniciId, Long id, Map<String, Object> body) {
        IstisnaKaydi vaka = vakaBul(sirketId, id);
        if (!IstisnaSabitleri.KAPALI_DURUMLAR.contains(vaka.getDurum())) {
            throw new BusinessException("Yalnizca kapanmis vaka yeniden acilabilir");
        }
        String gerekce = body != null ? ilkDolu(metin(body.get("gerekce")), metin(body.get("aciklama"))) : null;
        if (gerekce == null || gerekce.isBlank()) throw new BusinessException("Yeniden acma gerekcesi zorunludur");
        if (vaka.getOlayAnahtari() != null) {
            vakaRepo.findBySirketIdAndAcikAnahtar(sirketId, vaka.getOlayAnahtari()).ifPresent(x -> {
                if (!x.getId().equals(vaka.getId())) {
                    throw new BusinessException("Ayni sorun icin zaten acik bir vaka var: " + x.getVakaNo());
                }
            });
        }
        LocalDateTime now = LocalDateTime.now();
        int slaDakika = vaka.getSlaDakika() != null && vaka.getSlaDakika() > 0
                ? vaka.getSlaDakika() : IstisnaSabitleri.varsayilanSla(vaka.getOnem());
        String eskiDurum = vaka.getDurum();
        vaka.setDurum(vaka.getSorumluKullaniciId() != null ? "ATANDI" : "ACIK");
        vaka.setAcikAnahtar(vaka.getOlayAnahtari());
        vaka.setKapanisTarihi(null);
        vaka.setKapanisNedeni(null);
        vaka.setCozumTarihi(null);
        vaka.setCozumleyenKullaniciId(null);
        vaka.setCozumAciklamasi(null);
        vaka.setBeklemeNedeni(null);
        vaka.setKaynakDuzeldi(false);
        vaka.setSonTarih(now.plusMinutes(slaDakika));
        vaka.setSlaDakika(slaDakika);
        vaka.setSlaUyariTarihi(IstisnaSabitleri.slaUyariTarihi(vaka.getSonTarih(), slaDakika));
        vaka.setSonTespit(now);
        vaka.setIlkTespit(now);
        vaka.setTekrarSayisi((vaka.getTekrarSayisi() != null ? vaka.getTekrarSayisi() : 1) + 1);
        vaka.setSonEskalasyonSeviyesi(0);
        vaka.setSonEskalasyonTarihi(null);
        vaka.setGuncellemeTarihi(now);
        vakaRepo.save(vaka);
        Map<String, Object> eski = new LinkedHashMap<>();
        eski.put("durum", eskiDurum);
        Map<String, Object> yeni = new LinkedHashMap<>();
        yeni.put("durum", vaka.getDurum());
        yeni.put("sonTarih", String.valueOf(vaka.getSonTarih()));
        gecmisEkle(vaka.getId(), sirketId, kullaniciId, "YENIDEN_ACILDI", "Vaka yeniden acildi: " + gerekce,
                eski, yeni, now);
        audit(kullaniciId, sirketId, "ISTISNA_YENIDEN_AC", vaka.getId(),
                "Istisna yeniden acildi: " + vaka.getVakaNo() + " | " + gerekce, null, 35);
        return vakaMap(vaka, adHaritasi(List.of(vaka)), true);
    }

    // ---------------------------------------------------------------- SLA / adim / yorum

    @Transactional
    public Map<String, Object> sonTarihUzat(Long sirketId, Long kullaniciId, Long id, Map<String, Object> body) {
        if (body == null) throw new BusinessException("SLA bilgileri zorunludur");
        String gerekce = metin(body.get("gerekce"));
        if (gerekce == null || gerekce.isBlank()) throw new BusinessException("SLA uzatma gerekcesi zorunludur");
        IstisnaKaydi vaka = vakaBul(sirketId, id);
        if (!IstisnaSabitleri.AKTIF_DURUMLAR.contains(vaka.getDurum())) {
            throw new BusinessException("Yalnizca aktif vakalarda son tarih uzatilabilir");
        }
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime eskiSonTarih = vaka.getSonTarih();
        LocalDateTime yeniSonTarih;
        if (body.get("sonTarih") != null && !String.valueOf(body.get("sonTarih")).isBlank()) {
            yeniSonTarih = tarihSaat(body.get("sonTarih"), false);
        } else if (body.get("ekDakika") != null) {
            int ek = tamsayi(body.get("ekDakika"));
            if (ek <= 0 || ek > 43200) throw new BusinessException("Eklenecek dakika 1 ile 43200 arasinda olmalidir");
            LocalDateTime baz = eskiSonTarih != null && eskiSonTarih.isAfter(now) ? eskiSonTarih : now;
            yeniSonTarih = baz.plusMinutes(ek);
        } else {
            throw new BusinessException("Yeni son tarih veya eklenecek dakika zorunludur");
        }
        if (!yeniSonTarih.isAfter(now)) throw new BusinessException("Yeni son tarih gelecekte olmalidir");
        if (eskiSonTarih != null && !yeniSonTarih.isAfter(eskiSonTarih)) {
            throw new BusinessException("Yeni son tarih mevcut son tarihten sonra olmalidir");
        }
        LocalDateTime baslangic = vaka.getIlkTespit() != null ? vaka.getIlkTespit() : now;
        int slaDakika = (int) Math.max(1, Duration.between(baslangic, yeniSonTarih).toMinutes());
        vaka.setSonTarih(yeniSonTarih);
        vaka.setSlaDakika(slaDakika);
        vaka.setSlaUyariTarihi(IstisnaSabitleri.slaUyariTarihi(yeniSonTarih, slaDakika));
        vaka.setGuncellemeTarihi(now);
        vakaRepo.save(vaka);
        Map<String, Object> eski = new LinkedHashMap<>();
        eski.put("sonTarih", String.valueOf(eskiSonTarih));
        Map<String, Object> yeni = new LinkedHashMap<>();
        yeni.put("sonTarih", String.valueOf(yeniSonTarih));
        yeni.put("slaDakika", slaDakika);
        gecmisEkle(vaka.getId(), sirketId, kullaniciId, "SLA_UZATILDI",
                "Son tarih " + eskiSonTarih + " -> " + yeniSonTarih + " | Gerekce: " + gerekce, eski, yeni, now);
        audit(kullaniciId, sirketId, "ISTISNA_SLA_UZAT", vaka.getId(),
                "Istisna son tarihi uzatildi: " + vaka.getVakaNo() + " -> " + yeniSonTarih, null, 30);
        return vakaMap(vaka, adHaritasi(List.of(vaka)), true);
    }

    @Transactional
    public Map<String, Object> adimEkle(Long sirketId, Long kullaniciId, Long id, Map<String, Object> body) {
        if (body == null) throw new BusinessException("Adim bilgileri zorunludur");
        String baslik = metin(body.get("baslik"));
        if (baslik == null || baslik.isBlank()) throw new BusinessException("Adim basligi zorunludur");
        IstisnaKaydi vaka = vakaBul(sirketId, id);
        if (IstisnaSabitleri.KAPALI_DURUMLAR.contains(vaka.getDurum())) {
            throw new BusinessException("Kapanmis vakaya adim eklenemez");
        }
        List<IstisnaAdimi> mevcut = adimRepo.findByIstisnaIdOrderBySiraAscIdAsc(vaka.getId());
        if (mevcut.size() >= 30) throw new BusinessException("En fazla 30 cozum adimi eklenebilir");
        int sira = mevcut.stream().map(IstisnaAdimi::getSira).filter(Objects::nonNull)
                .max(Integer::compareTo).orElse(0) + 1;
        LocalDateTime now = LocalDateTime.now();
        IstisnaAdimi adim = adimRepo.save(IstisnaAdimi.builder()
                .istisnaId(vaka.getId()).sira(sira)
                .baslik(IstisnaSabitleri.limit(baslik, 300))
                .aciklama(IstisnaSabitleri.limit(metin(body.get("aciklama")), 1000))
                .zorunlu(bool(body.get("zorunlu"))).tamamlandi(false).build());
        vaka.setGuncellemeTarihi(now);
        vakaRepo.save(vaka);
        gecmisEkle(vaka.getId(), sirketId, kullaniciId, "ADIM_EKLENDI", "Cozum adimi eklendi: " + adim.getBaslik(),
                null, Map.of("adimId", adim.getId(), "sira", sira), now);
        return adimMap(adim);
    }

    @Transactional
    public Map<String, Object> adimTamamla(Long sirketId, Long kullaniciId, Long id, Long adimId,
                                           Map<String, Object> body) {
        IstisnaKaydi vaka = vakaBul(sirketId, id);
        if (IstisnaSabitleri.KAPALI_DURUMLAR.contains(vaka.getDurum())) {
            throw new BusinessException("Kapanmis vakanin adimlari degistirilemez");
        }
        IstisnaAdimi adim = adimRepo.findByIdAndIstisnaId(adimId, vaka.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Istisna adimi", adimId));
        boolean eski = Boolean.TRUE.equals(adim.getTamamlandi());
        boolean yeni = body != null && body.containsKey("tamamlandi") ? bool(body.get("tamamlandi")) : !eski;
        LocalDateTime now = LocalDateTime.now();
        adim.setTamamlandi(yeni);
        if (body != null && body.containsKey("not")) {
            adim.setNotAlani(IstisnaSabitleri.limit(metin(body.get("not")), 1000));
        }
        adim.setTamamlayanKullaniciId(yeni ? kullaniciId : null);
        adim.setTamamlanmaTarihi(yeni ? now : null);
        adimRepo.save(adim);
        vaka.setGuncellemeTarihi(now);
        vakaRepo.save(vaka);
        gecmisEkle(vaka.getId(), sirketId, kullaniciId,
                yeni ? "ADIM_TAMAMLANDI" : "ADIM_GERI_ALINDI",
                "Cozum adimi " + (yeni ? "tamamlandi" : "geri alindi") + ": " + adim.getBaslik(),
                Map.of("tamamlandi", eski), Map.of("tamamlandi", yeni), now);
        audit(kullaniciId, sirketId, "ISTISNA_ADIM", vaka.getId(),
                "Adim " + (yeni ? "tamamlandi" : "geri alindi") + ": " + vaka.getVakaNo() + " / " + adim.getBaslik(),
                null, 20);
        return adimMap(adim);
    }

    @Transactional
    public Map<String, Object> yorumEkle(Long sirketId, Long kullaniciId, Long id, Map<String, Object> body) {
        if (body == null) throw new BusinessException("Yorum bilgileri zorunludur");
        String not = ilkDolu(metin(body.get("not")), metin(body.get("aciklama")), metin(body.get("yorum")));
        if (not == null || not.isBlank()) throw new BusinessException("Yorum bos olamaz");
        IstisnaKaydi vaka = vakaBul(sirketId, id);
        LocalDateTime now = LocalDateTime.now();
        IstisnaGecmisi g = gecmisEkle(vaka.getId(), sirketId, kullaniciId, "YORUM",
                IstisnaSabitleri.limit(not, 2000), null, null, now);
        vaka.setGuncellemeTarihi(now);
        vakaRepo.save(vaka);
        return gecmisMap(g, adHaritasi(List.of(vaka)));
    }

    // ---------------------------------------------------------------- kaynak duzeldi

    @Transactional
    public boolean kaynakDuzeldiByKey(Long sirketId, String anahtar, Long kullaniciId) {
        if (sirketId == null || anahtar == null || anahtar.isBlank()) return false;
        IstisnaKaydi vaka = vakaRepo.findBySirketIdAndAcikAnahtar(sirketId, IstisnaSabitleri.limit(anahtar, 220))
                .orElse(null);
        if (vaka == null || IstisnaSabitleri.KAPALI_DURUMLAR.contains(vaka.getDurum())) return false;
        kaynakDuzeldiUygula(vaka, kullaniciId);
        return true;
    }

    @Transactional
    public boolean kaynakDuzeldi(Long sirketId, Long vakaId, Long kullaniciId) {
        IstisnaKaydi vaka = vakaRepo.findByIdAndSirketId(vakaId, sirketId).orElse(null);
        if (vaka == null || IstisnaSabitleri.KAPALI_DURUMLAR.contains(vaka.getDurum())) return false;
        kaynakDuzeldiUygula(vaka, kullaniciId);
        return true;
    }

    @Transactional
    public void kaynakDuzeldiUygula(IstisnaKaydi vaka, Long kullaniciId) {
        LocalDateTime now = LocalDateTime.now();
        if (!Boolean.TRUE.equals(vaka.getKaynakDuzeldi())) {
            vaka.setKaynakDuzeldi(true);
            gecmisEkle(vaka.getId(), vaka.getSirketId(), kullaniciId, "KAYNAK_DUZELDI",
                    "Kaynak durumun duzeldigi tespit edildi", null,
                    Map.of("kaynakDuzeldi", true), now);
        }
        IstisnaKurali kural = vaka.getKuralKodu() != null
                ? kuralService.kuralBul(vaka.getSirketId(), vaka.getKuralKodu()) : null;
        if (kural != null && Boolean.TRUE.equals(kural.getOtomatikKapat()) && !"COZULDU".equals(vaka.getDurum())) {
            String eskiDurum = vaka.getDurum();
            vaka.setDurum("KAPATILDI");
            if (vaka.getCozumTarihi() == null) vaka.setCozumTarihi(now);
            if (vaka.getCozumAciklamasi() == null) {
                vaka.setCozumAciklamasi("Kaynak durumu duzeldigi icin otomatik kapatildi");
            }
            vaka.setCozumleyenKullaniciId(kullaniciId);
            vaka.setKapanisTarihi(now);
            vaka.setKapanisNedeni("Kaynak durumu duzeldi (otomatik kapatma)");
            vaka.setAcikAnahtar(null);
            vaka.setBeklemeNedeni(null);
            Map<String, Object> eski = new LinkedHashMap<>();
            eski.put("durum", eskiDurum);
            gecmisEkle(vaka.getId(), vaka.getSirketId(), kullaniciId, "OTOMATIK_KAPATILDI",
                    "Kaynak durumu duzeldigi icin vaka otomatik kapatildi", eski,
                    Map.of("durum", "KAPATILDI"), now);
            audit(kullaniciId, vaka.getSirketId(), "ISTISNA_OTOMATIK_KAPAT", vaka.getId(),
                    "Istisna otomatik kapatildi: " + vaka.getVakaNo(), null, 20);
        } else if ("COZULDU".equals(vaka.getDurum()) && kural != null
                && Boolean.TRUE.equals(kural.getOtomatikKapat())) {
            // Cozuldu ama henuz kapatilmamis vakada otomatik kapatma uygulanir.
            vaka.setDurum("KAPATILDI");
            vaka.setKapanisTarihi(now);
            vaka.setKapanisNedeni("Kaynak durumu duzeldi (otomatik kapatma)");
            vaka.setAcikAnahtar(null);
            gecmisEkle(vaka.getId(), vaka.getSirketId(), kullaniciId, "OTOMATIK_KAPATILDI",
                    "Kaynak durumu duzeldigi icin vaka otomatik kapatildi", null,
                    Map.of("durum", "KAPATILDI"), now);
        }
        vaka.setGuncellemeTarihi(now);
        vakaRepo.save(vaka);
    }

    // ---------------------------------------------------------------- sorgular

    @Transactional
    public Page<Map<String, Object>> liste(Long sirketId, IstisnaFiltre f, int page, int size) {
        IstisnaFiltre filtre = f != null ? f : new IstisnaFiltre();
        Pageable pageable = sayfa(page, size, filtre.getSiralama());
        Specification<IstisnaKaydi> spec = specOlustur(sirketId, filtre);
        Page<IstisnaKaydi> sonuc = vakaRepo.findAll(spec, pageable);
        Map<Long, String> adlar = adHaritasi(sonuc.getContent());
        List<Map<String, Object>> icerik = new ArrayList<>();
        for (IstisnaKaydi v : sonuc.getContent()) icerik.add(vakaMap(v, adlar, false));
        return new PageImpl<>(icerik, pageable, sonuc.getTotalElements());
    }

    @Transactional(readOnly = true)
    public Page<Map<String, Object>> benim(Long sirketId, Long kullaniciId, int page, int size) {
        if (kullaniciId == null) return Page.empty(sayfa(page, size, null));
        Kullanici k = kullaniciRepo.findById(kullaniciId).orElse(null);
        String rol = k != null ? k.getRole() : null;
        Specification<IstisnaKaydi> spec = (root, query, cb) -> {
            Predicate s = cb.equal(root.get("sirketId"), sirketId);
            Predicate acik = root.get("durum").in(IstisnaSabitleri.AKTIF_DURUMLAR);
            Predicate benim = cb.equal(root.get("sorumluKullaniciId"), kullaniciId);
            Predicate kuyruk = cb.and(cb.isNull(root.get("sorumluKullaniciId")),
                    rol != null ? cb.equal(root.get("sorumluRol"), rol) : cb.disjunction());
            return cb.and(s, acik, cb.or(benim, kuyruk));
        };
        Pageable pageable = sayfa(page, size, "sonTarih");
        Page<IstisnaKaydi> sonuc = vakaRepo.findAll(spec, pageable);
        Map<Long, String> adlar = adHaritasi(sonuc.getContent());
        List<Map<String, Object>> icerik = new ArrayList<>();
        for (IstisnaKaydi v : sonuc.getContent()) icerik.add(vakaMap(v, adlar, false));
        return new PageImpl<>(icerik, pageable, sonuc.getTotalElements());
    }

    @Transactional
    public Map<String, Object> ozet(Long sirketId, Long kullaniciId) {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime gunBas = LocalDate.now().atStartOfDay();
        String kullaniciRol = null;
        if (kullaniciId != null) {
            kullaniciRol = kullaniciRepo.findById(kullaniciId).map(Kullanici::getRole).orElse(null);
        }
        final String rol = kullaniciRol;
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("acik", say(sirketId, (r, q, cb) -> r.get("durum").in(IstisnaSabitleri.ACIK_DURUMLAR)));
        m.put("aktif", say(sirketId, (r, q, cb) -> r.get("durum").in(IstisnaSabitleri.AKTIF_DURUMLAR)));
        m.put("dogrulamaBekleyen", say(sirketId, (r, q, cb) -> cb.equal(r.get("durum"), "COZULDU")));
        m.put("geciken", say(sirketId, (r, q, cb) -> cb.and(
                r.get("durum").in(IstisnaSabitleri.AKTIF_DURUMLAR),
                cb.lessThan(r.get("sonTarih"), now))));
        m.put("yaklasan", say(sirketId, (r, q, cb) -> cb.and(
                r.get("durum").in(IstisnaSabitleri.AKTIF_DURUMLAR),
                cb.lessThanOrEqualTo(r.get("slaUyariTarihi"), now),
                cb.greaterThanOrEqualTo(r.get("sonTarih"), now))));
        m.put("kritik", say(sirketId, (r, q, cb) -> cb.and(
                r.get("durum").in(IstisnaSabitleri.AKTIF_DURUMLAR),
                cb.equal(r.get("onem"), "KRITIK"))));
        m.put("eskalasyonda", say(sirketId, (r, q, cb) -> cb.and(
                r.get("durum").in(IstisnaSabitleri.AKTIF_DURUMLAR),
                cb.greaterThan(r.get("sonEskalasyonSeviyesi"), 0))));
        m.put("banaAtanan", kullaniciId == null ? 0L : say(sirketId, (r, q, cb) -> cb.and(
                r.get("durum").in(IstisnaSabitleri.AKTIF_DURUMLAR),
                cb.equal(r.get("sorumluKullaniciId"), kullaniciId))));
        m.put("rolumde", rol == null ? 0L : say(sirketId, (r, q, cb) -> cb.and(
                r.get("durum").in(IstisnaSabitleri.AKTIF_DURUMLAR),
                cb.isNull(r.get("sorumluKullaniciId")),
                cb.equal(r.get("sorumluRol"), rol))));
        m.put("bugunKapanan", say(sirketId, (r, q, cb) -> cb.and(
                r.get("durum").in(IstisnaSabitleri.KAPALI_DURUMLAR),
                cb.greaterThanOrEqualTo(r.get("kapanisTarihi"), gunBas))));
        m.put("toplam", say(sirketId, (r, q, cb) -> cb.conjunction()));
        m.put("kullaniciRol", rol);
        return m;
    }

    private interface Kosul {
        Predicate uygula(jakarta.persistence.criteria.Root<IstisnaKaydi> r,
                         jakarta.persistence.criteria.CriteriaQuery<?> q,
                         jakarta.persistence.criteria.CriteriaBuilder cb);
    }

    private long say(Long sirketId, Kosul kosul) {
        Specification<IstisnaKaydi> spec = (root, query, cb) -> cb.and(
                cb.equal(root.get("sirketId"), sirketId),
                kosul.uygula(root, query, cb));
        return vakaRepo.count(spec);
    }

    @Transactional
    public Map<String, Object> detay(Long sirketId, Long id) {
        IstisnaKaydi vaka = vakaBul(sirketId, id);
        return detayMap(vaka);
    }

    private Map<String, Object> detayMap(IstisnaKaydi vaka) {
        List<IstisnaKaydi> tek = List.of(vaka);
        Map<String, Object> m = vakaMap(vaka, adHaritasi(tek), true);
        List<Map<String, Object>> adimlar = new ArrayList<>();
        for (IstisnaAdimi a : adimRepo.findByIstisnaIdOrderBySiraAscIdAsc(vaka.getId())) adimlar.add(adimMap(a));
        m.put("adimlar", adimlar);
        Map<Long, String> adlar = adHaritasi(tek);
        Map<Long, String> gecmisAdlar = gecmisKullaniciAdlari(vaka.getId(), adlar);
        List<Map<String, Object>> gecmis = new ArrayList<>();
        for (IstisnaGecmisi g : gecmisRepo.findByIstisnaIdOrderByOlusturmaTarihiDescIdDesc(vaka.getId())) {
            gecmis.add(gecmisMap(g, gecmisAdlar));
        }
        m.put("gecmis", gecmis);
        return m;
    }

    @Transactional
    public List<Map<String, Object>> kaynakIstisnalari(Long sirketId, String kaynakTuru, Long kaynakId) {
        Specification<IstisnaKaydi> spec = (root, query, cb) -> cb.and(
                cb.equal(root.get("sirketId"), sirketId),
                cb.equal(root.get("kaynakTuru"), IstisnaSabitleri.normalize(kaynakTuru)),
                cb.equal(root.get("kaynakId"), kaynakId),
                root.get("durum").in(IstisnaSabitleri.ACIK_DURUMLAR));
        List<IstisnaKaydi> liste = vakaRepo.findAll(spec);
        Map<Long, String> adlar = adHaritasi(liste);
        List<Map<String, Object>> sonuc = new ArrayList<>();
        for (IstisnaKaydi v : liste) sonuc.add(vakaMap(v, adlar, false));
        return sonuc;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> kullanicilar(Long sirketId) {
        List<Kullanici> kullanicilar = new ArrayList<>();
        for (Kullanici k : kullaniciRepo.findBySirketId(sirketId)) {
            if (Boolean.TRUE.equals(k.getActive())) kullanicilar.add(k);
        }
        kullanicilar.sort(Comparator.comparing(k -> k.getDisplayName() != null ? k.getDisplayName() : k.getUsername()));
        List<Map<String, Object>> sonuc = new ArrayList<>();
        for (Kullanici k : kullanicilar) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", k.getId());
            m.put("username", k.getUsername());
            m.put("displayName", k.getDisplayName());
            m.put("role", k.getRole());
            m.put("departman", k.getDepartman());
            sonuc.add(m);
        }
        return sonuc;
    }

    @Transactional(readOnly = true)
    public List<String> roller(Long sirketId) {
        TreeSet<String> roller = new TreeSet<>();
        for (var r : rolRepo.findBySirketId(sirketId)) {
            if (r.getAd() != null && !r.getAd().isBlank()) roller.add(r.getAd());
        }
        for (Kullanici k : kullaniciRepo.findBySirketId(sirketId)) {
            if (k.getRole() != null && !k.getRole().isBlank()) roller.add(k.getRole());
        }
        if (roller.isEmpty()) roller.addAll(List.of("ADMIN", "USER", "MUHASEBE"));
        return new ArrayList<>(roller);
    }

    // ---------------------------------------------------------------- spesifikasyon / mapleme

    private Specification<IstisnaKaydi> specOlustur(Long sirketId, IstisnaFiltre f) {
        return (root, query, cb) -> {
            LocalDateTime now = LocalDateTime.now();
            List<Predicate> kosullar = new ArrayList<>();
            kosullar.add(cb.equal(root.get("sirketId"), sirketId));

            String kapsam = IstisnaSabitleri.normalize(f.getKapsam());
            Long kullaniciId = f.getKullaniciId();
            String kullaniciRol = null;
            if ("BENIM".equals(kapsam) || "ROLUM".equals(kapsam)) {
                if (kullaniciId != null) {
                    kullaniciRol = kullaniciRepo.findById(kullaniciId).map(Kullanici::getRole).orElse(null);
                }
            }
            if (!kapsam.isBlank()) {
                switch (kapsam) {
                    case "ACIK" -> kosullar.add(root.get("durum").in(IstisnaSabitleri.ACIK_DURUMLAR));
                    case "AKTIF" -> kosullar.add(root.get("durum").in(IstisnaSabitleri.AKTIF_DURUMLAR));
                    case "DOGRULAMA" -> kosullar.add(cb.equal(root.get("durum"), "COZULDU"));
                    case "KAPALI" -> kosullar.add(root.get("durum").in(IstisnaSabitleri.KAPALI_DURUMLAR));
                    case "BENIM" -> {
                        kosullar.add(root.get("durum").in(IstisnaSabitleri.AKTIF_DURUMLAR));
                        if (kullaniciId != null) {
                            Predicate benim = cb.equal(root.get("sorumluKullaniciId"), kullaniciId);
                            Predicate kuyruk = cb.and(cb.isNull(root.get("sorumluKullaniciId")),
                                    kullaniciRol != null ? cb.equal(root.get("sorumluRol"), kullaniciRol) : cb.disjunction());
                            kosullar.add(cb.or(benim, kuyruk));
                        }
                    }
                    case "ROLUM" -> {
                        kosullar.add(root.get("durum").in(IstisnaSabitleri.AKTIF_DURUMLAR));
                        kosullar.add(cb.isNull(root.get("sorumluKullaniciId")));
                        if (kullaniciRol != null) kosullar.add(cb.equal(root.get("sorumluRol"), kullaniciRol));
                    }
                    case "ESKALASYONDA" -> {
                        kosullar.add(root.get("durum").in(IstisnaSabitleri.AKTIF_DURUMLAR));
                        kosullar.add(cb.greaterThan(root.get("sonEskalasyonSeviyesi"), 0));
                    }
                    case "GECIKEN" -> {
                        kosullar.add(root.get("durum").in(IstisnaSabitleri.AKTIF_DURUMLAR));
                        kosullar.add(cb.lessThan(root.get("sonTarih"), now));
                    }
                    case "YAKLASAN" -> {
                        kosullar.add(root.get("durum").in(IstisnaSabitleri.AKTIF_DURUMLAR));
                        kosullar.add(cb.lessThanOrEqualTo(root.get("slaUyariTarihi"), now));
                        kosullar.add(cb.greaterThanOrEqualTo(root.get("sonTarih"), now));
                    }
                    case "HEPSI", "TUMU" -> { }
                    default -> { }
                }
            }
            String durum = IstisnaSabitleri.normalize(f.getDurum());
            if (!durum.isBlank()) {
                if ("AKTIF".equals(durum)) kosullar.add(root.get("durum").in(IstisnaSabitleri.AKTIF_DURUMLAR));
                else if ("KAPALI".equals(durum)) kosullar.add(root.get("durum").in(IstisnaSabitleri.KAPALI_DURUMLAR));
                else if ("ACIK".equals(durum)) kosullar.add(root.get("durum").in(IstisnaSabitleri.ACIK_DURUMLAR));
                else kosullar.add(cb.equal(root.get("durum"), durum));
            }
            if (f.getOnem() != null && !f.getOnem().isBlank()) {
                kosullar.add(cb.equal(root.get("onem"), IstisnaSabitleri.normalize(f.getOnem())));
            }
            if (f.getKategori() != null && !f.getKategori().isBlank()) {
                kosullar.add(cb.equal(root.get("kategori"), IstisnaSabitleri.normalize(f.getKategori())));
            }
            if (f.getKuralKodu() != null && !f.getKuralKodu().isBlank()) {
                kosullar.add(cb.equal(root.get("kuralKodu"), IstisnaSabitleri.normalize(f.getKuralKodu())));
            }
            if (f.getKaynak() != null && !f.getKaynak().isBlank()) {
                kosullar.add(cb.equal(root.get("kaynak"), IstisnaSabitleri.normalize(f.getKaynak())));
            }
            if (f.getSorumluKullaniciId() != null) {
                kosullar.add(cb.equal(root.get("sorumluKullaniciId"), f.getSorumluKullaniciId()));
            }
            if (f.getSorumluRol() != null && !f.getSorumluRol().isBlank()) {
                kosullar.add(cb.equal(root.get("sorumluRol"), IstisnaSabitleri.normalize(f.getSorumluRol())));
            }
            if (f.getQ() != null && !f.getQ().isBlank()) {
                String desen = "%" + f.getQ().trim().toLowerCase(Locale.ROOT) + "%";
                kosullar.add(cb.or(
                        cb.like(cb.lower(root.get("baslik")), desen),
                        cb.like(cb.lower(root.get("vakaNo")), desen),
                        cb.like(cb.lower(root.get("aciklama")), desen),
                        cb.like(cb.lower(root.get("kaynakNo")), desen),
                        cb.like(cb.lower(root.get("kuralKodu")), desen)));
            }
            if (f.getBaslangic() != null) {
                kosullar.add(cb.greaterThanOrEqualTo(root.get("olusturmaTarihi"), f.getBaslangic().atStartOfDay()));
            }
            if (f.getBitis() != null) {
                kosullar.add(cb.lessThanOrEqualTo(root.get("olusturmaTarihi"), f.getBitis().atTime(LocalTime.MAX)));
            }
            if (Boolean.TRUE.equals(f.getGecikmis())) {
                kosullar.add(root.get("durum").in(IstisnaSabitleri.AKTIF_DURUMLAR));
                kosullar.add(cb.lessThan(root.get("sonTarih"), now));
            }
            if (Boolean.TRUE.equals(f.getYaklasan())) {
                kosullar.add(root.get("durum").in(IstisnaSabitleri.AKTIF_DURUMLAR));
                kosullar.add(cb.lessThanOrEqualTo(root.get("slaUyariTarihi"), now));
                kosullar.add(cb.greaterThanOrEqualTo(root.get("sonTarih"), now));
            }
            if (Boolean.TRUE.equals(f.getEskalasyonda())) {
                kosullar.add(root.get("durum").in(IstisnaSabitleri.AKTIF_DURUMLAR));
                kosullar.add(cb.greaterThan(root.get("sonEskalasyonSeviyesi"), 0));
            }
            return cb.and(kosullar.toArray(new Predicate[0]));
        };
    }

    private Pageable sayfa(int page, int size, String siralama) {
        int p = Math.max(0, page);
        int s = Math.min(200, Math.max(1, size <= 0 ? 20 : size));
        String sir = IstisnaSabitleri.normalize(siralama);
        Sort sort = switch (sir) {
            case "OLUSTURMA" -> Sort.by(Sort.Order.desc("olusturmaTarihi"), Sort.Order.desc("id"));
            case "TEKRAR" -> Sort.by(Sort.Order.desc("tekrarSayisi"), Sort.Order.asc("sonTarih"));
            default -> Sort.by(Sort.Order.asc("sonTarih"), Sort.Order.desc("id"));
        };
        return PageRequest.of(p, s, sort);
    }

    private Map<String, Object> vakaMap(IstisnaKaydi v, Map<Long, String> adlar, boolean detay) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", v.getId());
        m.put("vakaNo", v.getVakaNo());
        m.put("kuralId", v.getKuralId());
        m.put("kuralKodu", v.getKuralKodu());
        m.put("kategori", v.getKategori());
        m.put("baslik", v.getBaslik());
        m.put("aciklama", v.getAciklama());
        m.put("onem", v.getOnem());
        m.put("durum", v.getDurum());
        m.put("kaynak", v.getKaynak());
        m.put("kaynakTuru", v.getKaynakTuru());
        m.put("kaynakId", v.getKaynakId());
        m.put("kaynakNo", v.getKaynakNo());
        m.put("correlationId", v.getCorrelationId());
        m.put("sorumluKullaniciId", v.getSorumluKullaniciId());
        m.put("sorumluKullaniciAd", v.getSorumluKullaniciId() != null ? adlar.get(v.getSorumluKullaniciId()) : null);
        m.put("sorumluRol", v.getSorumluRol());
        m.put("atayanKullaniciId", v.getAtayanKullaniciId());
        m.put("atanmaTarihi", v.getAtanmaTarihi());
        m.put("slaDakika", v.getSlaDakika());
        m.put("sonTarih", v.getSonTarih());
        m.put("slaUyariTarihi", v.getSlaUyariTarihi());
        m.put("slaDurumu", slaDurumu(v));
        m.put("ilkYanitTarihi", v.getIlkYanitTarihi());
        m.put("cozumTarihi", v.getCozumTarihi());
        m.put("cozumleyenKullaniciId", v.getCozumleyenKullaniciId());
        m.put("cozumleyenKullaniciAd", v.getCozumleyenKullaniciId() != null ? adlar.get(v.getCozumleyenKullaniciId()) : null);
        m.put("cozumAciklamasi", v.getCozumAciklamasi());
        m.put("kapanisTarihi", v.getKapanisTarihi());
        m.put("kapanisNedeni", v.getKapanisNedeni());
        m.put("beklemeNedeni", v.getBeklemeNedeni());
        m.put("ilkTespit", v.getIlkTespit());
        m.put("sonTespit", v.getSonTespit());
        m.put("tekrarSayisi", v.getTekrarSayisi());
        m.put("sonEskalasyonSeviyesi", v.getSonEskalasyonSeviyesi());
        m.put("sonEskalasyonTarihi", v.getSonEskalasyonTarihi());
        m.put("kaynakDuzeldi", Boolean.TRUE.equals(v.getKaynakDuzeldi()));
        m.put("olusturanKullaniciId", v.getOlusturanKullaniciId());
        m.put("olusturmaTarihi", v.getOlusturmaTarihi());
        m.put("guncellemeTarihi", v.getGuncellemeTarihi());
        if (detay) {
            m.put("kanit", IstisnaSabitleri.jsonMap(objectMapper, v.getKanitJson()));
        }
        return m;
    }

    private String slaDurumu(IstisnaKaydi v) {
        if (IstisnaSabitleri.KAPALI_DURUMLAR.contains(v.getDurum())) return "KAPALI";
        if ("COZULDU".equals(v.getDurum())) return "COZULDU";
        if (!IstisnaSabitleri.AKTIF_DURUMLAR.contains(v.getDurum())) return "NORMAL";
        LocalDateTime now = LocalDateTime.now();
        if (v.getSonTarih() != null && now.isAfter(v.getSonTarih())) return "GECIKTI";
        if (v.getSlaUyariTarihi() != null && !now.isBefore(v.getSlaUyariTarihi())) return "YAKLASIYOR";
        return "NORMAL";
    }

    private Map<String, Object> adimMap(IstisnaAdimi a) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", a.getId());
        m.put("sira", a.getSira());
        m.put("baslik", a.getBaslik());
        m.put("aciklama", a.getAciklama());
        m.put("zorunlu", Boolean.TRUE.equals(a.getZorunlu()));
        m.put("tamamlandi", Boolean.TRUE.equals(a.getTamamlandi()));
        m.put("tamamlayanKullaniciId", a.getTamamlayanKullaniciId());
        m.put("tamamlanmaTarihi", a.getTamamlanmaTarihi());
        m.put("not", a.getNotAlani());
        return m;
    }

    private Map<String, Object> gecmisMap(IstisnaGecmisi g, Map<Long, String> adlar) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", g.getId());
        m.put("islem", g.getIslem());
        m.put("aciklama", g.getAciklama());
        m.put("kullaniciId", g.getKullaniciId());
        m.put("kullaniciAd", g.getKullaniciId() != null ? adlar.get(g.getKullaniciId()) : null);
        m.put("eskiDeger", cozJson(g.getEskiDeger()));
        m.put("yeniDeger", cozJson(g.getYeniDeger()));
        m.put("olusturmaTarihi", g.getOlusturmaTarihi());
        return m;
    }

    private Object cozJson(String s) {
        if (s == null || s.isBlank()) return null;
        try {
            return objectMapper.readValue(s, Object.class);
        } catch (Exception e) {
            return s;
        }
    }

    private Map<Long, String> adHaritasi(List<IstisnaKaydi> vakalar) {
        Set<Long> idler = new HashSet<>();
        for (IstisnaKaydi v : vakalar) {
            if (v.getSorumluKullaniciId() != null) idler.add(v.getSorumluKullaniciId());
            if (v.getCozumleyenKullaniciId() != null) idler.add(v.getCozumleyenKullaniciId());
            if (v.getAtayanKullaniciId() != null) idler.add(v.getAtayanKullaniciId());
            if (v.getOlusturanKullaniciId() != null) idler.add(v.getOlusturanKullaniciId());
        }
        // Gecmis kullanicilari da gerekirse cagiran ekler; detayda gecmis icin ayrica cozulur.
        Map<Long, String> m = new HashMap<>();
        if (!idler.isEmpty()) {
            for (Kullanici k : kullaniciRepo.findAllById(idler)) {
                m.put(k.getId(), k.getDisplayName() != null && !k.getDisplayName().isBlank()
                        ? k.getDisplayName() : k.getUsername());
            }
        }
        return m;
    }

    private Map<Long, String> gecmisKullaniciAdlari(Long istisnaId, Map<Long, String> mevcut) {
        Set<Long> idler = new HashSet<>();
        List<IstisnaGecmisi> liste = gecmisRepo.findByIstisnaIdOrderByOlusturmaTarihiDescIdDesc(istisnaId);
        for (IstisnaGecmisi g : liste) if (g.getKullaniciId() != null) idler.add(g.getKullaniciId());
        Map<Long, String> m = new HashMap<>(mevcut != null ? mevcut : Map.of());
        for (Kullanici k : kullaniciRepo.findAllById(idler)) {
            m.put(k.getId(), k.getDisplayName() != null && !k.getDisplayName().isBlank()
                    ? k.getDisplayName() : k.getUsername());
        }
        return m;
    }

    // ---------------------------------------------------------------- yardimcilar

    private IstisnaKaydi vakaBul(Long sirketId, Long id) {
        return vakaRepo.findByIdAndSirketId(id, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Istisna", id));
    }

    private Long gecerliKullanici(Long kullaniciId, Long sirketId) {
        if (kullaniciId == null) return null;
        Kullanici k = kullaniciRepo.findById(kullaniciId)
                .orElseThrow(() -> new BusinessException("Kullanici bulunamadi: " + kullaniciId));
        if (!Boolean.TRUE.equals(k.getActive())) throw new BusinessException("Pasif kullanici atanamaz");
        if (k.getSirketId() != null && !sirketId.equals(k.getSirketId())) {
            throw new BusinessException("Kullanici bu sirkete ait degil");
        }
        return kullaniciId;
    }

    private String kullaniciAdi(Long kullaniciId) {
        return kullaniciRepo.findById(kullaniciId)
                .map(k -> k.getDisplayName() != null && !k.getDisplayName().isBlank()
                        ? k.getDisplayName() : k.getUsername())
                .orElse("Kullanici #" + kullaniciId);
    }

    private void bildirimGonder(Long sirketId, Long kullaniciId, String baslik, String mesaj) {
        try {
            Kullanici k = kullaniciRepo.findById(kullaniciId).orElse(null);
            if (k == null) return;
            bildirimService.bildirimGonder(sirketId, "ISTISNA", baslik, mesaj, k.getUsername(), k.getId());
        } catch (Exception e) {
            log.warn("Istisna bildirimi gonderilemedi: {}", e.getMessage());
        }
    }

    private IstisnaGecmisi gecmisEkle(Long vakaId, Long sirketId, Long kullaniciId, String islem,
                                      String aciklama, Object eski, Object yeni, LocalDateTime now) {
        return gecmisRepo.save(IstisnaGecmisi.builder()
                .istisnaId(vakaId).sirketId(sirketId).kullaniciId(kullaniciId).islem(islem)
                .aciklama(IstisnaSabitleri.limit(aciklama, 2000))
                .eskiDeger(degerJson(eski)).yeniDeger(degerJson(yeni))
                .olusturmaTarihi(now != null ? now : LocalDateTime.now()).build());
    }

    private String degerJson(Object deger) {
        if (deger == null) return null;
        if (deger instanceof String s) return s;
        return IstisnaSabitleri.jsonString(objectMapper, deger);
    }

    private void audit(Long kullaniciId, Long sirketId, String islem, Long entityId,
                       String aciklama, String detay, int risk) {
        try {
            auditLogService.logBasit(kullaniciId, sirketId, islem, "IstisnaKaydi", entityId,
                    IstisnaSabitleri.limit(aciklama, 500), detay, null, null, null, "Istisna", risk);
        } catch (Exception e) {
            log.warn("Istisna audit kaydi yazilamadi: {}", e.getMessage());
        }
    }

    private List<IstisnaAdimi> adimlariCoz(Long vakaId, Object raw) {
        List<IstisnaAdimi> sonuc = new ArrayList<>();
        if (!(raw instanceof Collection<?> liste)) return sonuc;
        if (liste.size() > 20) throw new BusinessException("En fazla 20 cozum adimi eklenebilir");
        int sira = 1;
        for (Object item : liste) {
            if (!(item instanceof Map<?, ?> m)) throw new BusinessException("Cozum adimi formati gecersiz");
            String baslik = metin(m.get("baslik"));
            if (baslik == null || baslik.isBlank()) throw new BusinessException("Cozum adimi basligi bos olamaz");
            sonuc.add(IstisnaAdimi.builder()
                    .istisnaId(vakaId).sira(sira++)
                    .baslik(IstisnaSabitleri.limit(baslik, 300))
                    .aciklama(IstisnaSabitleri.limit(metin(m.get("aciklama")), 1000))
                    .zorunlu(bool(m.get("zorunlu"))).tamamlandi(false).build());
        }
        return sonuc;
    }

    private LocalDateTime tarihSaat(Object v, boolean gunSonu) {
        if (v == null) throw new BusinessException("Tarih zorunludur");
        String s = String.valueOf(v).trim();
        if (s.isEmpty()) throw new BusinessException("Tarih zorunludur");
        try {
            return LocalDateTime.parse(s);
        } catch (Exception ignored) {
        }
        try {
            return LocalDateTime.parse(s.replace(' ', 'T'), DateTimeFormatter.ISO_LOCAL_DATE_TIME);
        } catch (Exception ignored) {
        }
        try {
            LocalDate d = LocalDate.parse(s.length() >= 10 ? s.substring(0, 10) : s);
            return gunSonu ? d.atTime(23, 59, 59) : d.atStartOfDay();
        } catch (Exception ignored) {
        }
        try {
            return LocalDateTime.parse(s, DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm"));
        } catch (Exception ignored) {
        }
        try {
            LocalDate d = LocalDate.parse(s, DateTimeFormatter.ofPattern("dd.MM.yyyy"));
            return gunSonu ? d.atTime(23, 59, 59) : d.atStartOfDay();
        } catch (Exception ignored) {
        }
        throw new BusinessException("Gecersiz tarih formati: " + s);
    }

    private static String mdcCorrelation() {
        String c = MDC.get("correlationId");
        if (c == null) c = MDC.get("traceId");
        return c;
    }

    private static String ilkDolu(String... degerler) {
        if (degerler == null) return null;
        for (String d : degerler) if (d != null && !d.isBlank()) return d.trim();
        return null;
    }

    private static String metin(Object v) {
        return v == null ? null : String.valueOf(v).trim();
    }

    private static Long sayi(Object v) {
        if (v == null) return null;
        if (v instanceof Number n) return n.longValue();
        String s = String.valueOf(v).trim();
        if (s.isEmpty()) return null;
        try {
            return Long.valueOf(s);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static int tamsayi(Object v) {
        Long l = sayi(v);
        if (l == null) throw new BusinessException("Sayisal deger gecersiz");
        return l.intValue();
    }

    private static boolean bool(Object v) {
        if (v == null) return false;
        if (v instanceof Boolean b) return b;
        return "true".equalsIgnoreCase(String.valueOf(v).trim());
    }

    private static String tekUst(String s) {
        return s == null ? null : s.trim().toUpperCase(Locale.ROOT);
    }
}
