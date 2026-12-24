package com.raspel.erp.service.sistem;

import com.raspel.erp.entity.sistem.YedekKaydi;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.repository.sistem.YedekKaydiRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class SistemYedekService {

    private final BackupService backupService;
    private final KullaniciService kullaniciService;
    private final YedekKaydiRepository kayitRepository;
    private final IslemOnayService islemOnayService;
    private final AuditLogService auditLogService;

    @Transactional(readOnly = true)
    public List<Map<String, Object>> gecmis() {
        return kayitRepository.findTop100ByOrderByBaslangicTarihiDescIdDesc().stream().map(k -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", k.getId()); m.put("islem", k.getIslem()); m.put("dosyaAdi", k.getDosyaAdi());
            m.put("tur", k.getTur()); m.put("boyut", k.getBoyut()); m.put("sha256", k.getSha256());
            m.put("durum", k.getDurum()); m.put("baslaticiKullaniciId", k.getBaslaticiKullaniciId());
            m.put("baslangicTarihi", k.getBaslangicTarihi()); m.put("bitisTarihi", k.getBitisTarihi());
            m.put("aciklama", k.getAciklama()); m.put("hataMesaji", k.getHataMesaji());
            return m;
        }).toList();
    }

    @Transactional(readOnly = true)
    public Map<String, Object> ozet() {
        Map<String, Object> m = new LinkedHashMap<>();
        try { m.put("yedekler", backupService.listBackups()); } catch (Exception e) { m.put("yedekler", List.of()); }
        try { m.put("zamanlama", backupService.getSchedule()); } catch (Exception e) { m.put("zamanlama", Map.of()); }
        m.put("gecmis", gecmis());
        return m;
    }

    @Transactional
    public Map<String, Object> manuel(Long kullaniciId, String type) {
        kullaniciService.platformYoneticisiGerekir("manuel yedek alma");
        String tur = type == null || type.isBlank() ? "DAILY" : type.toUpperCase();
        LocalDateTime bas = LocalDateTime.now();
        YedekKaydi kayit = YedekKaydi.builder().islem("YEDEK").tur(tur).baslaticiKullaniciId(kullaniciId)
                .baslangicTarihi(bas).durum("BASARILI").build();
        try {
            String filename = backupService.manualBackup(tur);
            kayit.setDosyaAdi(filename);
            kayit.setDurum("BASARILI");
            kayit.setBitisTarihi(LocalDateTime.now());
            kayit = kayitRepository.save(kayit);
            return Map.of("filename", filename, "type", tur, "mesaj", "Yedekleme başarıyla tamamlandı", "kayitId", kayit.getId());
        } catch (Exception e) {
            kayit.setDurum("BASARISIZ");
            kayit.setHataMesaji(limit(e.getMessage(), 1000));
            kayit.setBitisTarihi(LocalDateTime.now());
            kayitRepository.save(kayit);
            throw e;
        }
    }

    @Transactional
    public Map<String, Object> dogrula(Long kullaniciId) {
        kullaniciService.platformYoneticisiGerekir("yedek doğrulama");
        Map<String, Object> sonuc = backupService.yedekDogrula();
        kayitRepository.save(YedekKaydi.builder().islem("DOGRULA").baslaticiKullaniciId(kullaniciId)
                .durum("BASARILI").baslangicTarihi(LocalDateTime.now()).bitisTarihi(LocalDateTime.now())
                .aciklama(limit(String.valueOf(sonuc), 500)).build());
        return sonuc;
    }

    @Transactional
    public Map<String, Object> tatbikat(Long kullaniciId, String filename) {
        kullaniciService.platformYoneticisiGerekir("yedek tatbikatı");
        Map<String, Object> sonuc = backupService.restoreTatbikati(filename);
        kayitRepository.save(YedekKaydi.builder().islem("TATBIKAT").dosyaAdi(filename).baslaticiKullaniciId(kullaniciId)
                .durum("BASARILI").baslangicTarihi(LocalDateTime.now()).bitisTarihi(LocalDateTime.now())
                .aciklama(limit(String.valueOf(sonuc), 500)).build());
        return sonuc;
    }

    @Transactional
    public Map<String, Object> restore(Long kullaniciId, String filename, String sifre, String gerekce, Long onayTalepId) {
        kullaniciService.platformYoneticisiGerekir("yedekten geri yükleme");
        kullaniciService.sifreDogrula(kullaniciId, sifre);
        if (gerekce == null || gerekce.isBlank()) throw new BusinessException("Geri yükleme gerekçesi zorunludur");
        if (islemOnayService.politikaAktifMi(0L, "YEDEK_GERI_YUKLE")) {
            // platform geneli politika ileride; şirket bazlı politika kullanılıyorsa kontrol edilir
        }
        LocalDateTime bas = LocalDateTime.now();
        YedekKaydi kayit = YedekKaydi.builder().islem("RESTORE").dosyaAdi(filename)
                .baslaticiKullaniciId(kullaniciId).baslangicTarihi(bas).aciklama(limit(gerekce, 500)).build();
        try {
            backupService.restoreBackup(filename);
            kayit.setDurum("BASARILI");
            kayit.setBitisTarihi(LocalDateTime.now());
            kayit = kayitRepository.save(kayit);
            auditLogService.logBasit(kullaniciId, null, "YEDEK_RESTORE", "Yedek", kayit.getId(),
                    "Yedekten geri yükleme: " + filename, gerekce, null, null, null, "Yedekleme", 90);
            return Map.of("mesaj", "Geri yükleme tamamlandı", "filename", filename, "kayitId", kayit.getId());
        } catch (Exception e) {
            kayit.setDurum("BASARISIZ");
            kayit.setHataMesaji(limit(e.getMessage(), 1000));
            kayit.setBitisTarihi(LocalDateTime.now());
            kayitRepository.save(kayit);
            throw e;
        }
    }

    @Transactional
    public void sil(Long kullaniciId, String filename) {
        kullaniciService.platformYoneticisiGerekir("yedek silme");
        backupService.deleteBackup(filename);
        kayitRepository.save(YedekKaydi.builder().islem("SIL").dosyaAdi(filename).baslaticiKullaniciId(kullaniciId)
                .durum("BASARILI").baslangicTarihi(LocalDateTime.now()).bitisTarihi(LocalDateTime.now()).build());
    }

    @Transactional
    public Map<String, Object> cloudSenkron(Long kullaniciId, String filename) {
        kullaniciService.platformYoneticisiGerekir("bulut yedekleme");
        Map<String, Object> sonuc = backupService.syncToCloud(filename);
        kayitRepository.save(YedekKaydi.builder().islem("CLOUD_SYNC").dosyaAdi(filename).baslaticiKullaniciId(kullaniciId)
                .durum("BASARILI").baslangicTarihi(LocalDateTime.now()).bitisTarihi(LocalDateTime.now()).build());
        return sonuc;
    }

    @Transactional(readOnly = true)
    public byte[] indir(Long kullaniciId, String filename) {
        kullaniciService.platformYoneticisiGerekir("yedek indirme");
        return backupService.downloadBackup(filename);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> bulutAyarlari(Long kullaniciId) {
        kullaniciService.platformYoneticisiGerekir("bulut yedekleme ayarları");
        return backupService.getCloudConfig();
    }

    @Transactional
    public Map<String, Object> bulutAyarKaydet(Long kullaniciId, Map<String, Object> config) {
        kullaniciService.platformYoneticisiGerekir("bulut yedekleme ayarları");
        return backupService.saveCloudConfig(config);
    }

    private static String limit(String s, int max) {
        if (s == null) return null;
        String t = s.trim();
        return t.length() <= max ? t : t.substring(0, max);
    }
}
