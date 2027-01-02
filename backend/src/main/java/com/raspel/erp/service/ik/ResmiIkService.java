package com.raspel.erp.service.ik;

import com.raspel.erp.dto.ik.*;
import com.raspel.erp.entity.ik.Personel;
import com.raspel.erp.entity.ik.ResmiIkAyar;
import com.raspel.erp.entity.ik.ResmiIkBildirim;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.exception.ResourceNotFoundException;
import com.raspel.erp.repository.ik.PersonelRepository;
import com.raspel.erp.repository.ik.ResmiIkAyarRepository;
import com.raspel.erp.repository.ik.ResmiIkBildirimRepository;
import com.raspel.erp.service.sistem.DosyaDepolamaService;
import com.raspel.erp.service.sistem.ExcelExportService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Resmî İK bildirim hazırlık ve takip merkezi.
 *
 * <p>SGK/İŞKUR sistemlerine doğrudan API gönderimi yapmaz; e-Devlet/e-Bildirge
 * üzerinden manuel gönderim için veri hazırlar, çıktı üretir, durum ve yükleme
 * dosyalarını takip eder.</p>
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ResmiIkService {

    public record DosyaIndirme(byte[] icerik, String contentType, String dosyaAdi) {}
    public record DosyaCikti(byte[] icerik, String contentType, String dosyaAdi) {}

    private static final Set<String> TURLER = Set.of("ISEGIRIS", "ISCIKIS", "AYLIK_EBILDIRGE", "ISKUR");
    private static final Set<String> DURUMLAR = Set.of(
            "TASLAK", "HAZIR", "E_DEVLETTE_GONDERILDI", "ONAYLANDI", "REDDEDILDI", "IPTAL");
    private static final Set<String> EBILDIRGE_ALT_TURLER = Set.of("ASIL", "EK");
    private static final Set<String> ISKUR_ALT_TURLER = Set.of("ISBAS_EGITIM", "KURSIYER", "TESVIK", "DIGER");
    private static final Set<String> DOSYA_UZANTILARI = Set.of(
            ".pdf", ".jpg", ".jpeg", ".png", ".xls", ".xlsx", ".doc", ".docx", ".zip");
    private static final long MAX_DOSYA_BOYUTU = 10L * 1024 * 1024;
    private static final DateTimeFormatter DONEM_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM");

    private final ResmiIkAyarRepository ayarRepository;
    private final ResmiIkBildirimRepository bildirimRepository;
    private final PersonelRepository personelRepository;
    private final DosyaDepolamaService dosyaDepolama;
    private final ExcelExportService excelExportService;

    // ------------------------------------------------------------- Ayarlar

    @Transactional(readOnly = true)
    public ResmiIkAyarDTO ayarGetir(Long sirketId) {
        return ayarRepository.findBySirketId(sirketId)
                .map(this::ayarDto)
                .orElse(ResmiIkAyarDTO.builder().build());
    }

    @Transactional
    public ResmiIkAyarDTO ayarKaydet(ResmiIkAyarDTO istek, Long sirketId) {
        if (istek == null) throw new BusinessException("Ayar bilgileri boş olamaz");
        ResmiIkAyar ayar = ayarRepository.findBySirketId(sirketId).orElseGet(() ->
                ResmiIkAyar.builder().sirketId(sirketId).build());
        ayar.setIsyeriSicilNo(trim(istek.getIsyeriSicilNo(), 50));
        ayar.setIsyeriAdi(trim(istek.getIsyeriAdi(), 200));
        ayar.setIsverenUnvan(trim(istek.getIsverenUnvan(), 255));
        return ayarDto(ayarRepository.save(ayar));
    }

    // ------------------------------------------------------------- Bildirimler

    @Transactional(readOnly = true)
    public List<ResmiIkBildirimDTO> bildirimleriGetir(Long sirketId, String tur, String durum,
                                                      String donem, String q) {
        List<ResmiIkBildirim> kayitlar = new ArrayList<>(
                bildirimRepository.findBySirketIdOrderByOlusturmaTarihiDescIdDesc(sirketId));

        if (tur != null && !tur.isBlank()) {
            String t = tur.trim().toUpperCase(Locale.ROOT);
            kayitlar.removeIf(b -> !t.equals(b.getTur()));
        }
        if (durum != null && !durum.isBlank()) {
            String d = durum.trim().toUpperCase(Locale.ROOT);
            kayitlar.removeIf(b -> !d.equals(b.getDurum()));
        }
        if (donem != null && !donem.isBlank()) {
            String d = donem.trim();
            kayitlar.removeIf(b -> !d.equals(b.getDonem()));
        }

        Set<Long> personelIdleri = kayitlar.stream().map(ResmiIkBildirim::getPersonelId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, Personel> personelMap = personelIdleri.isEmpty() ? Map.of()
                : personelRepository.findAllById(personelIdleri).stream()
                .collect(Collectors.toMap(Personel::getId, p -> p, (a, b) -> a));

        String ara = q == null ? "" : q.trim().toLowerCase(Locale.ROOT);
        if (!ara.isEmpty()) {
            kayitlar.removeIf(b -> {
                Personel p = b.getPersonelId() == null ? null : personelMap.get(b.getPersonelId());
                String ad = p == null ? "" : adSoyad(p).toLowerCase(Locale.ROOT);
                String tc = p != null && p.getTcKimlik() != null ? p.getTcKimlik().toLowerCase(Locale.ROOT) : "";
                String ref = b.getReferansNo() != null ? b.getReferansNo().toLowerCase(Locale.ROOT) : "";
                String not = b.getNotlar() != null ? b.getNotlar().toLowerCase(Locale.ROOT) : "";
                return !(ad.contains(ara) || tc.contains(ara) || ref.contains(ara) || not.contains(ara));
            });
        }
        return kayitlar.stream().map(b -> bildirimDto(b, personelMap.get(b.getPersonelId()))).toList();
    }

    @Transactional(readOnly = true)
    public ResmiIkOzetDTO ozet(Long sirketId) {
        long taslak = 0, hazir = 0, gonderilen = 0, onaylanan = 0, reddedilen = 0, iptal = 0;
        for (ResmiIkBildirim b : bildirimRepository.findBySirketIdOrderByOlusturmaTarihiDescIdDesc(sirketId)) {
            switch (b.getDurum() == null ? "TASLAK" : b.getDurum()) {
                case "TASLAK" -> taslak++;
                case "HAZIR" -> hazir++;
                case "E_DEVLETTE_GONDERILDI" -> gonderilen++;
                case "ONAYLANDI" -> onaylanan++;
                case "REDDEDILDI" -> reddedilen++;
                case "IPTAL" -> iptal++;
                default -> { }
            }
        }
        long toplam = taslak + hazir + gonderilen + onaylanan + reddedilen + iptal;
        return ResmiIkOzetDTO.builder().taslak(taslak).hazir(hazir).gonderilen(gonderilen)
                .onaylanan(onaylanan).reddedilen(reddedilen).iptal(iptal).toplam(toplam).build();
    }

    @Transactional
    public ResmiIkBildirimDTO bildirimOlustur(ResmiIkBildirimIstek istek, Long sirketId, Long kullaniciId) {
        if (istek == null) throw new BusinessException("Bildirim bilgileri boş olamaz");
        Personel personel = personelDogrula(istek.getPersonelId(), sirketId);
        String tur = turDogrula(istek.getTur());
        String altTur = altTurDogrula(tur, istek.getAltTur());
        String donem = donemDogrula(istek.getDonem(), tur, istek.getIslemTarihi());
        LocalDate islemTarihi = istek.getIslemTarihi() != null ? istek.getIslemTarihi() : LocalDate.now();
        Integer primGun = primGunDogrula(istek.getPrimGunSayisi());
        BigDecimal kazanc = kazancDogrula(istek.getKazanc());

        ResmiIkBildirim b = ResmiIkBildirim.builder()
                .sirketId(sirketId).personelId(personel.getId()).tur(tur).altTur(altTur)
                .donem(donem).islemTarihi(islemTarihi).durum("TASLAK")
                .primGunSayisi(primGun).kazanc(kazanc)
                .notlar(trim(istek.getNotlar(), 4000)).olusturanKullaniciId(kullaniciId).build();
        return bildirimDto(bildirimRepository.save(b), personel);
    }

    @Transactional
    public ResmiIkBildirimDTO bildirimGuncelle(Long id, ResmiIkBildirimIstek istek, Long sirketId) {
        ResmiIkBildirim b = getirVeYetkilendir(id, sirketId);
        if (!"TASLAK".equals(b.getDurum()) && !"HAZIR".equals(b.getDurum())) {
            throw new BusinessException("Yalnızca taslak veya hazır bildirimler düzenlenebilir");
        }
        if (istek == null) throw new BusinessException("Bildirim bilgileri boş olamaz");
        if (istek.getPersonelId() != null) {
            Personel p = personelDogrula(istek.getPersonelId(), sirketId);
            b.setPersonelId(p.getId());
        }
        if (istek.getTur() != null) b.setTur(turDogrula(istek.getTur()));
        if (istek.getAltTur() != null) b.setAltTur(altTurDogrula(b.getTur(), istek.getAltTur()));
        if (istek.getDonem() != null) b.setDonem(donemDogrula(istek.getDonem(), b.getTur(), b.getIslemTarihi()));
        if (istek.getIslemTarihi() != null) b.setIslemTarihi(istek.getIslemTarihi());
        if (istek.getPrimGunSayisi() != null) b.setPrimGunSayisi(primGunDogrula(istek.getPrimGunSayisi()));
        if (istek.getKazanc() != null) b.setKazanc(kazancDogrula(istek.getKazanc()));
        if (istek.getNotlar() != null) b.setNotlar(trim(istek.getNotlar(), 4000));
        if (istek.getCikisKodu() != null && !istek.getCikisKodu().isBlank() && "ISCIKIS".equals(b.getTur())) {
            String kod = "Çıkış kodu: " + istek.getCikisKodu().trim();
            String mevcut = b.getNotlar() == null ? "" : b.getNotlar();
            if (!mevcut.contains("Çıkış kodu:")) {
                b.setNotlar(trim(mevcut.isEmpty() ? kod : mevcut + "\n" + kod, 4000));
            }
        }
        return bildirimDto(bildirimRepository.save(b), personelRepository.findById(b.getPersonelId()).orElse(null));
    }

    @Transactional
    public void bildirimSil(Long id, Long sirketId) {
        ResmiIkBildirim b = getirVeYetkilendir(id, sirketId);
        if (!"TASLAK".equals(b.getDurum())) {
            throw new BusinessException("Yalnızca taslak bildirimler silinebilir");
        }
        if (b.getDosyaYolu() != null) {
            try { dosyaDepolama.sil("resmi-ik", b.getDosyaYolu()); } catch (Exception e) {
                log.warn("Resmi IK dosyasi silinemedi {}: {}", b.getDosyaYolu(), e.getMessage());
            }
        }
        bildirimRepository.delete(b);
    }

    @Transactional
    public ResmiIkBildirimDTO durumGuncelle(Long id, ResmiIkDurumIstek istek, Long sirketId) {
        ResmiIkBildirim b = getirVeYetkilendir(id, sirketId);
        if (istek == null || istek.getDurum() == null) throw new BusinessException("Yeni durum zorunludur");
        String yeni = istek.getDurum().trim().toUpperCase(Locale.ROOT);
        if (!DURUMLAR.contains(yeni)) throw new BusinessException("Geçersiz bildirim durumu");
        b.setDurum(yeni);
        if (istek.getReferansNo() != null) b.setReferansNo(trim(istek.getReferansNo(), 100));
        if (istek.getNotlar() != null) b.setNotlar(trim(istek.getNotlar(), 4000));
        if (istek.getGonderimTarihi() != null) b.setGonderimTarihi(istek.getGonderimTarihi());
        if (("E_DEVLETTE_GONDERILDI".equals(yeni) || "ONAYLANDI".equals(yeni) || "REDDEDILDI".equals(yeni))
                && b.getGonderimTarihi() == null) {
            b.setGonderimTarihi(LocalDateTime.now());
        }
        return bildirimDto(bildirimRepository.save(b), personelRepository.findById(b.getPersonelId()).orElse(null));
    }

    @Transactional
    public ResmiIkBildirimDTO dosyaYukle(Long id, MultipartFile file, Long sirketId) {
        ResmiIkBildirim b = getirVeYetkilendir(id, sirketId);
        if (file == null || file.isEmpty()) throw new BusinessException("Yüklenecek dosya boş olamaz");
        if (file.getSize() > MAX_DOSYA_BOYUTU) throw new BusinessException("Dosya boyutu 10 MB'i aşamaz");
        String orjinal = file.getOriginalFilename() == null ? "dosya" : file.getOriginalFilename();
        String uzanti = orjinal.contains(".") ? orjinal.substring(orjinal.lastIndexOf(".")).toLowerCase(Locale.ROOT) : "";
        if (!DOSYA_UZANTILARI.contains(uzanti)) {
            throw new BusinessException("İzin verilen dosya türleri: PDF, PNG/JPG, Excel/Word, ZIP");
        }
        try {
            if (b.getDosyaYolu() != null) {
                try { dosyaDepolama.sil("resmi-ik", b.getDosyaYolu()); } catch (Exception ignored) { }
            }
            String kayitli = dosyaDepolama.kaydet("resmi-ik", file);
            b.setDosyaAdi(trim(orjinal, 255));
            b.setDosyaYolu(kayitli);
            return bildirimDto(bildirimRepository.save(b), personelRepository.findById(b.getPersonelId()).orElse(null));
        } catch (IOException e) {
            throw new BusinessException("Dosya yüklenemedi: " + e.getMessage());
        }
    }

    @Transactional(readOnly = true)
    public DosyaIndirme dosyaGetir(Long id, Long sirketId) {
        ResmiIkBildirim b = getirVeYetkilendir(id, sirketId);
        if (b.getDosyaYolu() == null) throw new ResourceNotFoundException("Dosya", id);
        DosyaDepolamaService.DepolananDosya dosya = dosyaDepolama.getir("resmi-ik", b.getDosyaYolu());
        if (dosya == null) throw new ResourceNotFoundException("Dosya", id);
        return new DosyaIndirme(dosya.icerik(),
                dosya.contentType() != null ? dosya.contentType() : "application/octet-stream",
                b.getDosyaAdi() != null ? b.getDosyaAdi() : b.getDosyaYolu());
    }

    // ------------------------------------------------------------- e-Bildirge

    @Transactional
    public EbildirgeOlusturSonucDTO ebildirgeTaslakOlustur(String donem, String altTur,
                                                          Long sirketId, Long kullaniciId) {
        YearMonth ay = donemDogrula(donem);
        String alt = altTurDogrula("AYLIK_EBILDIRGE", altTur);
        LocalDate ayBas = ay.atDay(1);
        LocalDate aySon = ay.atEndOfMonth();

        List<Personel> uygun = uygunPersoneller(ayBas, aySon, sirketId);
        List<ResmiIkBildirim> mevcut = bildirimRepository
                .findBySirketIdAndTurAndDonemAndAltTur(sirketId, "AYLIK_EBILDIRGE", donem, alt);
        Map<Long, ResmiIkBildirim> mevcutMap = mevcut.stream()
                .filter(b -> b.getPersonelId() != null)
                .collect(Collectors.toMap(ResmiIkBildirim::getPersonelId, b -> b, (a, b) -> a));

        int olusturulan = 0, guncellenen = 0, atlanan = 0;
        for (Personel p : uygun) {
            int gun = primGunHesapla(p, ayBas, aySon);
            BigDecimal kazanc = p.getMaas() != null ? p.getMaas() : BigDecimal.ZERO;
            ResmiIkBildirim b = mevcutMap.get(p.getId());
            if (b == null) {
                bildirimRepository.save(ResmiIkBildirim.builder()
                        .sirketId(sirketId).personelId(p.getId()).tur("AYLIK_EBILDIRGE").altTur(alt)
                        .donem(donem).islemTarihi(aySon).durum("TASLAK")
                        .primGunSayisi(gun).kazanc(kazanc).olusturanKullaniciId(kullaniciId).build());
                olusturulan++;
            } else if ("TASLAK".equals(b.getDurum())) {
                b.setPrimGunSayisi(gun);
                b.setKazanc(kazanc);
                b.setIslemTarihi(aySon);
                bildirimRepository.save(b);
                guncellenen++;
            } else {
                atlanan++;
            }
        }
        return EbildirgeOlusturSonucDTO.builder().donem(donem).altTur(alt)
                .olusturulan(olusturulan).guncellenen(guncellenen).atlanan(atlanan).build();
    }

    @Transactional(readOnly = true)
    public EbildirgeMutabakatDTO ebildirgeMutabakat(String donem, String altTur, Long sirketId) {
        YearMonth ay = donemDogrula(donem);
        String alt = altTurDogrula("AYLIK_EBILDIRGE", altTur);
        LocalDate ayBas = ay.atDay(1);
        LocalDate aySon = ay.atEndOfMonth();
        List<Personel> uygun = uygunPersoneller(ayBas, aySon, sirketId);
        Map<Long, ResmiIkBildirim> bildirimMap = bildirimRepository
                .findBySirketIdAndTurAndDonemAndAltTur(sirketId, "AYLIK_EBILDIRGE", donem, alt).stream()
                .filter(b -> b.getPersonelId() != null)
                .collect(Collectors.toMap(ResmiIkBildirim::getPersonelId, b -> b, (a, b) -> a));

        int taslak = 0, gonderilen = 0, eksik = 0;
        List<EbildirgeMutabakatDTO.Satir> satirlar = new ArrayList<>();
        for (Personel p : uygun) {
            ResmiIkBildirim b = bildirimMap.get(p.getId());
            int gun = primGunHesapla(p, ayBas, aySon);
            BigDecimal kazanc = p.getMaas() != null ? p.getMaas() : BigDecimal.ZERO;
            if (b == null) {
                eksik++;
            } else {
                if ("TASLAK".equals(b.getDurum()) || "HAZIR".equals(b.getDurum())) taslak++;
                if ("E_DEVLETTE_GONDERILDI".equals(b.getDurum()) || "ONAYLANDI".equals(b.getDurum())) gonderilen++;
            }
            satirlar.add(EbildirgeMutabakatDTO.Satir.builder()
                    .personelId(p.getId()).adSoyad(adSoyad(p)).tcKimlik(p.getTcKimlik())
                    .meslekKodu(p.getMeslekKodu()).primGunSayisi(b != null && b.getPrimGunSayisi() != null ? b.getPrimGunSayisi() : gun)
                    .kazanc(b != null && b.getKazanc() != null ? b.getKazanc() : kazanc)
                    .bildirimId(b != null ? b.getId() : null).durum(b != null ? b.getDurum() : null)
                    .referansNo(b != null ? b.getReferansNo() : null)
                    .gonderimTarihi(b != null ? b.getGonderimTarihi() : null).build());
        }
        return EbildirgeMutabakatDTO.builder().donem(donem).altTur(alt)
                .personelSayisi(uygun.size()).taslakSayisi(taslak).gonderilenSayisi(gonderilen)
                .eksikSayisi(eksik).satirlar(satirlar).build();
    }

    @Transactional(readOnly = true)
    public DosyaCikti ebildirgeDisariAktar(String donem, String altTur, String format, Long sirketId) {
        EbildirgeMutabakatDTO mutabakat = ebildirgeMutabakat(donem, altTur, sirketId);
        String alt = altTur == null || altTur.isBlank() ? "ASIL" : altTur.trim().toUpperCase(Locale.ROOT);
        String dosyaTaban = "e-bildirge-" + donem + "-" + alt;
        if ("xlsx".equalsIgnoreCase(format) || "excel".equalsIgnoreCase(format)) {
            String[] kolonlar = {"Personel", "TC Kimlik", "Meslek Kodu", "Prim Gün", "Kazanç", "Durum", "Referans No", "Gönderim Tarihi"};
            List<Map<String, Object>> rows = new ArrayList<>();
            for (EbildirgeMutabakatDTO.Satir s : mutabakat.getSatirlar()) {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("Personel", s.getAdSoyad());
                row.put("TC Kimlik", s.getTcKimlik());
                row.put("Meslek Kodu", s.getMeslekKodu());
                row.put("Prim Gün", s.getPrimGunSayisi());
                row.put("Kazanç", s.getKazanc());
                row.put("Durum", s.getDurum() != null ? s.getDurum() : "EKSIK");
                row.put("Referans No", s.getReferansNo());
                row.put("Gönderim Tarihi", s.getGonderimTarihi() != null ? s.getGonderimTarihi().toString() : "");
                rows.add(row);
            }
            byte[] icerik = excelExportService.export("e-Bildirge", kolonlar, rows);
            return new DosyaCikti(icerik,
                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", dosyaTaban + ".xlsx");
        }

        StringBuilder csv = new StringBuilder("﻿");
        csv.append("Personel;TC Kimlik;Meslek Kodu;Prim Gun;Kazanc;Durum;Referans No;Gonderim Tarihi\n");
        for (EbildirgeMutabakatDTO.Satir s : mutabakat.getSatirlar()) {
            csv.append(csvHucre(s.getAdSoyad())).append(';')
                    .append(csvHucre(s.getTcKimlik())).append(';')
                    .append(csvHucre(s.getMeslekKodu())).append(';')
                    .append(s.getPrimGunSayisi() == null ? "" : s.getPrimGunSayisi()).append(';')
                    .append(s.getKazanc() == null ? "" : s.getKazanc().toPlainString().replace('.', ',')).append(';')
                    .append(s.getDurum() != null ? s.getDurum() : "EKSIK").append(';')
                    .append(csvHucre(s.getReferansNo())).append(';')
                    .append(s.getGonderimTarihi() == null ? "" : s.getGonderimTarihi().toString()).append('\n');
        }
        return new DosyaCikti(csv.toString().getBytes(StandardCharsets.UTF_8), "text/csv; charset=UTF-8",
                dosyaTaban + ".csv");
    }

    // ------------------------------------------------------------- Otomatik taslaklar

    /** Personel olusturma/guncelleme sonrasi cagrilir; mukerrer taslak uretmez. */
    @Transactional
    public void otomatikTaslakPersonel(Personel p) {
        if (p == null || p.getId() == null || p.getSirketId() == null) return;
        if (!bildirimRepository.existsBySirketIdAndPersonelIdAndTur(p.getSirketId(), p.getId(), "ISEGIRIS")) {
            LocalDate tarih = p.getIseGirisTarihi() != null ? p.getIseGirisTarihi() : LocalDate.now();
            bildirimRepository.save(ResmiIkBildirim.builder()
                    .sirketId(p.getSirketId()).personelId(p.getId()).tur("ISEGIRIS")
                    .donem(YearMonth.from(tarih).format(DONEM_FORMAT)).islemTarihi(tarih)
                    .durum("TASLAK").notlar("Personel kaydından otomatik oluşturuldu").build());
        }
        if (p.getCikisTarihi() != null
                && !bildirimRepository.existsBySirketIdAndPersonelIdAndTur(p.getSirketId(), p.getId(), "ISCIKIS")) {
            bildirimRepository.save(ResmiIkBildirim.builder()
                    .sirketId(p.getSirketId()).personelId(p.getId()).tur("ISCIKIS")
                    .donem(YearMonth.from(p.getCikisTarihi()).format(DONEM_FORMAT)).islemTarihi(p.getCikisTarihi())
                    .durum("TASLAK").notlar("Personel çıkış tarihinden otomatik oluşturuldu").build());
        }
    }

    @Transactional
    public TaslakTamamlamaSonucDTO taslaklariTamamla(Long sirketId, Long kullaniciId) {
        int once = (int) bildirimRepository.count();
        for (Personel p : personelRepository.findBySirketIdOrderByAdAscIdAsc(sirketId)) {
            otomatikTaslakPersonel(p);
        }
        int sonra = (int) bildirimRepository.count();
        return TaslakTamamlamaSonucDTO.builder().olusturulan(Math.max(0, sonra - once)).build();
    }

    // ------------------------------------------------------------- Yardimcilar

    private List<Personel> uygunPersoneller(LocalDate ayBas, LocalDate aySon, Long sirketId) {
        return personelRepository.findBySirketIdOrderByAdAscIdAsc(sirketId).stream()
                .filter(p -> p.getIseGirisTarihi() == null || !p.getIseGirisTarihi().isAfter(aySon))
                .filter(p -> p.getCikisTarihi() == null || !p.getCikisTarihi().isBefore(ayBas))
                .toList();
    }

    private int primGunHesapla(Personel p, LocalDate ayBas, LocalDate aySon) {
        LocalDate bas = p.getIseGirisTarihi() != null && p.getIseGirisTarihi().isAfter(ayBas)
                ? p.getIseGirisTarihi() : ayBas;
        LocalDate bit = p.getCikisTarihi() != null && p.getCikisTarihi().isBefore(aySon)
                ? p.getCikisTarihi() : aySon;
        if (bas.isAfter(bit)) return 0;
        long gun = ChronoUnit.DAYS.between(bas, bit) + 1;
        return (int) Math.max(0, Math.min(30, gun));
    }

    private Personel personelDogrula(Long personelId, Long sirketId) {
        if (personelId == null) throw new BusinessException("Personel seçimi zorunludur");
        Personel p = personelRepository.findById(personelId)
                .orElseThrow(() -> new ResourceNotFoundException("Personel", personelId));
        if (!sirketId.equals(p.getSirketId())) throw new BusinessException("Personel bu şirkete ait değil");
        return p;
    }

    private ResmiIkBildirim getirVeYetkilendir(Long id, Long sirketId) {
        return bildirimRepository.findByIdAndSirketId(id, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Resmî İK bildirimi", id));
    }

    private String turDogrula(String tur) {
        if (tur == null || tur.isBlank()) throw new BusinessException("Bildirim türü zorunludur");
        String t = tur.trim().toUpperCase(Locale.ROOT);
        if (!TURLER.contains(t)) throw new BusinessException("Geçersiz bildirim türü");
        return t;
    }

    private String altTurDogrula(String tur, String altTur) {
        if (altTur == null || altTur.isBlank()) {
            if ("AYLIK_EBILDIRGE".equals(tur)) return "ASIL";
            if ("ISKUR".equals(tur)) return "DIGER";
            return null;
        }
        String a = altTur.trim().toUpperCase(Locale.ROOT);
        if ("AYLIK_EBILDIRGE".equals(tur) && !EBILDIRGE_ALT_TURLER.contains(a)) {
            throw new BusinessException("e-Bildirge alt türü ASIL veya EK olmalıdır");
        }
        if ("ISKUR".equals(tur) && !ISKUR_ALT_TURLER.contains(a)) {
            throw new BusinessException("Geçersiz İŞKUR alt türü");
        }
        return a;
    }

    private String donemDogrula(String donem, String tur, LocalDate islemTarihi) {
        if (donem != null && !donem.isBlank()) return donemDogrula(donem.trim()).format(DONEM_FORMAT);
        if ("AYLIK_EBILDIRGE".equals(tur)) throw new BusinessException("e-Bildirge dönemi (YYYY-MM) zorunludur");
        LocalDate tarih = islemTarihi != null ? islemTarihi : LocalDate.now();
        return YearMonth.from(tarih).format(DONEM_FORMAT);
    }

    private YearMonth donemDogrula(String donem) {
        if (donem == null || !donem.matches("^\\d{4}-(0[1-9]|1[0-2])$")) {
            throw new BusinessException("Dönem YYYY-MM biçiminde olmalıdır");
        }
        return YearMonth.parse(donem, DONEM_FORMAT);
    }

    private Integer primGunDogrula(Integer gun) {
        if (gun == null) return null;
        if (gun < 0 || gun > 31) throw new BusinessException("Prim gün sayısı 0-31 arasında olmalıdır");
        return gun;
    }

    private BigDecimal kazancDogrula(BigDecimal kazanc) {
        if (kazanc == null) return null;
        if (kazanc.signum() < 0) throw new BusinessException("Kazanç negatif olamaz");
        return kazanc;
    }

    private String trim(String deger, int max) {
        if (deger == null) return null;
        String t = deger.trim();
        if (t.isEmpty()) return null;
        return t.length() > max ? t.substring(0, max) : t;
    }

    private String adSoyad(Personel p) {
        return ((p.getAd() == null ? "" : p.getAd().trim()) + " "
                + (p.getSoyad() == null ? "" : p.getSoyad().trim())).trim();
    }

    private String csvHucre(String deger) {
        if (deger == null) return "";
        String v = deger.replace("\"", "\"\"");
        if (v.contains(";") || v.contains("\n") || v.contains("\"")) return "\"" + v + "\"";
        return v;
    }

    private ResmiIkAyarDTO ayarDto(ResmiIkAyar a) {
        return ResmiIkAyarDTO.builder().id(a.getId()).isyeriSicilNo(a.getIsyeriSicilNo())
                .isyeriAdi(a.getIsyeriAdi()).isverenUnvan(a.getIsverenUnvan()).build();
    }

    private ResmiIkBildirimDTO bildirimDto(ResmiIkBildirim b, Personel p) {
        return ResmiIkBildirimDTO.builder()
                .id(b.getId()).personelId(b.getPersonelId())
                .personelAdSoyad(p != null ? adSoyad(p) : null)
                .personelTcKimlik(p != null ? p.getTcKimlik() : null)
                .meslekKodu(p != null ? p.getMeslekKodu() : null)
                .tur(b.getTur()).altTur(b.getAltTur()).donem(b.getDonem()).islemTarihi(b.getIslemTarihi())
                .durum(b.getDurum()).primGunSayisi(b.getPrimGunSayisi()).kazanc(b.getKazanc())
                .referansNo(b.getReferansNo()).gonderimTarihi(b.getGonderimTarihi()).notlar(b.getNotlar())
                .dosyaAdi(b.getDosyaAdi()).dosyaVar(b.getDosyaYolu() != null)
                .olusturmaTarihi(b.getOlusturmaTarihi()).build();
    }
}
