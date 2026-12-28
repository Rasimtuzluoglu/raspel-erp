package com.raspel.erp.service.sistem;

import com.raspel.erp.repository.ticaret.FaturaRepository;
import com.raspel.erp.repository.ticaret.SiparisRepository;
import com.raspel.erp.repository.ticaret.TeklifRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.function.Supplier;

/**
 * Belge numarasi uretimi. Numara, `sistem.seri_sayac` tablosunda tutulan bir sayac
 * uzerinden ATOMIK olarak uretilir (INSERT ... ON CONFLICT DO UPDATE ... RETURNING).
 * Boylece es zamanli istekler (coklu kasa/instance) ayni numarayi uretemez.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class SeriNoServisi {

    private final FaturaRepository faturaRepository;
    private final SiparisRepository siparisRepository;
    private final TeklifRepository teklifRepository;
    private final com.raspel.erp.repository.muhasebe.IrsaliyeRepository irsaliyeRepository;
    private final com.raspel.erp.repository.ticaret.SatinalmaSiparisRepository satinalmaSiparisRepository;
    private final com.raspel.erp.repository.ticaret.SatinalmaTalepRepository satinalmaTalepRepository;
    private final JdbcTemplate jdbcTemplate;
    private final com.raspel.erp.repository.destek.TalepRepository destekTalepRepository;
    private final com.raspel.erp.repository.abonelik.AbonelikRepository abonelikRepository;
    private final com.raspel.erp.repository.servis.IsEmriRepository isEmriRepository;
    private final com.raspel.erp.repository.tedarik.RfqRepository rfqRepository;
    private final com.raspel.erp.repository.tedarik.CerceveAnlasmaRepository cerceveAnlasmaRepository;
    private final com.raspel.erp.repository.kalite.KontrolPlaniRepository kontrolPlaniRepository;
    private final com.raspel.erp.repository.kalite.NcrRepository ncrRepository;
    private final com.raspel.erp.repository.bakim.EkipmanRepository ekipmanRepository;
    private final com.raspel.erp.repository.bakim.BakimEmriRepository bakimEmriRepository;
    private final com.raspel.erp.repository.plm.DegisiklikTalebiRepository degisiklikTalebiRepository;
    private final com.raspel.erp.repository.isealim.IlanRepository ilanRepository;
    private final com.raspel.erp.repository.performans.PerformansDonemRepository performansDonemRepository;
    private final com.raspel.erp.repository.ozluk.OzlukDosyaRepository ozlukDosyaRepository;
    private final com.raspel.erp.repository.otomasyon.OtomasyonKuralRepository otomasyonKuralRepository;
    private final com.raspel.erp.repository.ebelge.EDefterRepository eDefterRepository;
    private final com.raspel.erp.repository.ebelge.ESmmRepository eSmmRepository;
    private final com.raspel.erp.repository.voip.VoipCagriRepository voipCagriRepository;

    public String faturaNoUret(Long sirketId) {
        String prefix = "FTR-" + (sirketId != null ? sirketId + "-" : "") + LocalDate.now().getYear() + "-";
        return sonraki(sirketId, "FATURA", prefix, () -> faturaRepository.findFaturaNumarasiByPrefix(prefix, sirketId));
    }

    public String satinalmaSiparisNoUret(Long sirketId) {
        String prefix = "SAS-" + (sirketId != null ? sirketId + "-" : "") + LocalDate.now().getYear() + "-";
        return sonraki(sirketId, "SATINALMA_SIPARIS", prefix,
                () -> satinalmaSiparisRepository.findSiparisNoByPrefix(prefix, sirketId));
    }

    public String satinalmaTalepNoUret(Long sirketId) {
        String prefix = "SAT-" + (sirketId != null ? sirketId + "-" : "") + LocalDate.now().getYear() + "-";
        return sonraki(sirketId, "SATINALMA_TALEP", prefix,
                () -> satinalmaTalepRepository.findTalepNoByPrefix(prefix, sirketId));
    }

    public String irsaliyeNoUret(Long sirketId) {        String prefix = "IRS-" + (sirketId != null ? sirketId + "-" : "") + LocalDate.now().getYear() + "-";
        return sonraki(sirketId, "IRSALIYE", prefix, () -> irsaliyeRepository.findIrsaliyeNoByPrefix(prefix, sirketId));
    }

    public String siparisNoUret(Long sirketId) {
        String prefix = "SIP-" + (sirketId != null ? sirketId + "-" : "") + LocalDate.now().getYear() + "-";
        return sonraki(sirketId, "SIPARIS", prefix, () -> siparisRepository.findSiparisNoByPrefix(prefix, sirketId));
    }

    public String teklifNoUret(Long sirketId) {
        String prefix = "TKL-" + (sirketId != null ? sirketId + "-" : "") + LocalDate.now().getYear() + "-";
        return sonraki(sirketId, "TEKLIF", prefix, () -> teklifRepository.findTeklifNoByPrefix(prefix, sirketId));
    }

    /** Destek talebi numarasi: DST-<yil>-<6 hane> (sirket bazli atomik sayac). */
    public String destekTalepNoUret(Long sirketId) {
        String prefix = "DST-" + LocalDate.now().getYear() + "-";
        return sonraki(sirketId, "DESTEK_TALEP", prefix,
                () -> destekTalepRepository.findTalepNoByPrefix(prefix, sirketId));
    }

    /** Abonelik numarasi: ABN-<yil>-<6 hane> (sirket bazli atomik sayac). */
    public String abonelikNoUret(Long sirketId) {
        String prefix = "ABN-" + LocalDate.now().getYear() + "-";
        return sonraki(sirketId, "ABONELIK", prefix,
                () -> abonelikRepository.findAboneNoByPrefix(prefix, sirketId));
    }

    /** Teknik servis is emri numarasi: SRV-<yil>-<6 hane> (sirket bazli atomik sayac). */
    public String servisNoUret(Long sirketId) {
        String prefix = "SRV-" + LocalDate.now().getYear() + "-";
        return sonraki(sirketId, "SERVIS_IS_EMRI", prefix,
                () -> isEmriRepository.findIsEmriNoByPrefix(prefix, sirketId));
    }

    /** Tedarik RFQ numarasi: RFQ-<yil>-<6 hane> (sirket bazli atomik sayac). */
    public String rfqNoUret(Long sirketId) {
        String prefix = "RFQ-" + LocalDate.now().getYear() + "-";
        return sonraki(sirketId, "TEDARIK_RFQ", prefix,
                () -> rfqRepository.findRfqNoByPrefix(prefix, sirketId));
    }

    /** Cerceve anlasma numarasi: CSA-<yil>-<6 hane> (sirket bazli atomik sayac). */
    public String cerceveAnlasmaNoUret(Long sirketId) {
        String prefix = "CSA-" + LocalDate.now().getYear() + "-";
        return sonraki(sirketId, "CERCEVE_ANLASMA", prefix,
                () -> cerceveAnlasmaRepository.findAnlasmaNoByPrefix(prefix, sirketId));
    }

    /** Kalite kontrol plani numarasi: KP-<yil>-<6 hane> (sirket bazli atomik sayac). */
    public String kalitePlanNoUret(Long sirketId) {
        String prefix = "KP-" + LocalDate.now().getYear() + "-";
        return sonraki(sirketId, "KALITE_PLAN", prefix,
                () -> kontrolPlaniRepository.findPlanNoByPrefix(prefix, sirketId));
    }

    /** Kalite NCR numarasi: NCR-<yil>-<6 hane> (sirket bazli atomik sayac). */
    public String ncrNoUret(Long sirketId) {
        String prefix = "NCR-" + LocalDate.now().getYear() + "-";
        return sonraki(sirketId, "KALITE_NCR", prefix,
                () -> ncrRepository.findNcrNoByPrefix(prefix, sirketId));
    }

    /** Bakim ekipman kodu: EKP-<yil>-<6 hane> (sirket bazli atomik sayac). */
    public String ekipmanNoUret(Long sirketId) {
        String prefix = "EKP-" + LocalDate.now().getYear() + "-";
        return sonraki(sirketId, "BAKIM_EKIPMAN", prefix,
                () -> ekipmanRepository.findEkipmanKoduByPrefix(prefix, sirketId));
    }

    /** Bakim emri numarasi: BKM-<yil>-<6 hane> (sirket bazli atomik sayac). */
    public String bakimEmriNoUret(Long sirketId) {
        String prefix = "BKM-" + LocalDate.now().getYear() + "-";
        return sonraki(sirketId, "BAKIM_EMRI", prefix,
                () -> bakimEmriRepository.findEmirNoByPrefix(prefix, sirketId));
    }

    /** PLM degisiklik talebi numarasi: ECR-<yil>-<6 hane> (sirket bazli atomik sayac). */
    public String degisiklikTalepNoUret(Long sirketId) {
        String prefix = "ECR-" + LocalDate.now().getYear() + "-";
        return sonraki(sirketId, "PLM_DEGISIKLIK", prefix,
                () -> degisiklikTalebiRepository.findTalepNoByPrefix(prefix, sirketId));
    }

    /** Is ilani numarasi: ILN-<yil>-<6 hane> (sirket bazli atomik sayac). */
    public String ilanNoUret(Long sirketId) {
        String prefix = "ILN-" + LocalDate.now().getYear() + "-";
        return sonraki(sirketId, "ISEALIM_ILAN", prefix,
                () -> ilanRepository.findIlanNoByPrefix(prefix, sirketId));
    }

    /** Performans degerlendirme donem numarasi: PRF-<yil>-<6 hane> (sirket bazli atomik sayac). */
    public String performansDonemNoUret(Long sirketId) {
        String prefix = "PRF-" + LocalDate.now().getYear() + "-";
        return sonraki(sirketId, "PERFORMANS_DONEM", prefix,
                () -> performansDonemRepository.findDonemNoByPrefix(prefix, sirketId));
    }

    /** Ozluk dosya numarasi: OZL-<yil>-<6 hane> (sirket bazli atomik sayac). */
    public String ozlukDosyaNoUret(Long sirketId) {
        String prefix = "OZL-" + LocalDate.now().getYear() + "-";
        return sonraki(sirketId, "OZLUK_DOSYA", prefix,
                () -> ozlukDosyaRepository.findDosyaNoByPrefix(prefix, sirketId));
    }

    /** Otomasyon kural numarasi: KRL-<yil>-<6 hane> (sirket bazli atomik sayac). */
    public String otomasyonKuralNoUret(Long sirketId) {
        String prefix = "KRL-" + LocalDate.now().getYear() + "-";
        return sonraki(sirketId, "OTOMASYON_KURAL", prefix,
                () -> otomasyonKuralRepository.findKuralNoByPrefix(prefix, sirketId));
    }

    /** e-Defter numarasi: EDF-<yil>-<6 hane> (sirket bazli atomik sayac). */
    public String edefterNoUret(Long sirketId) {
        String prefix = "EDF-" + LocalDate.now().getYear() + "-";
        return sonraki(sirketId, "E_DEFTER", prefix,
                () -> eDefterRepository.findDefterNoByPrefix(prefix, sirketId));
    }

    /** e-SMM numarasi: ESM-<yil>-<6 hane> (sirket bazli atomik sayac). */
    public String esmmNoUret(Long sirketId) {
        String prefix = "ESM-" + LocalDate.now().getYear() + "-";
        return sonraki(sirketId, "E_SMM", prefix,
                () -> eSmmRepository.findSmmNoByPrefix(prefix, sirketId));
    }

    /** VoIP cagri numarasi: CGR-<yil>-<6 hane> (sirket bazli atomik sayac). */
    public String cagriNoUret(Long sirketId) {
        String prefix = "CGR-" + LocalDate.now().getYear() + "-";
        return sonraki(sirketId, "VOIP_CAGRI", prefix,
                () -> voipCagriRepository.findCagriNoByPrefix(prefix, sirketId));
    }

    private String sonraki(Long sirketId, String tur, String prefix, Supplier<List<String>> mevcutGetter) {
        // sirketId null ise (teorik) sayac tutulamaz; eski davranisa dus.
        if (sirketId == null) {
            return prefix + String.format("%06d", maxSeri(mevcutGetter.get(), prefix) + 1);
        }
        // Sayac ilk kez olusturulurken mevcut belgelerden tohum degeri hesaplanir;
        // satir zaten varsa agir tarama yapilmaz.
        Integer mevcutDeger = jdbcTemplate.query(
                "SELECT deger FROM sistem.seri_sayac WHERE sirket_id = ? AND tur = ?",
                rs -> rs.next() ? rs.getInt(1) : null, sirketId, tur);
        int tohum = mevcutDeger != null ? 0 : maxSeri(mevcutGetter.get(), prefix) + 1;

        Integer deger = jdbcTemplate.queryForObject(
                "INSERT INTO sistem.seri_sayac (sirket_id, tur, deger) VALUES (?, ?, ?) "
                        + "ON CONFLICT (sirket_id, tur) DO UPDATE SET deger = sistem.seri_sayac.deger + 1 "
                        + "RETURNING deger",
                Integer.class, sirketId, tur, tohum);
        return prefix + String.format("%06d", deger != null ? deger : tohum);
    }

    private int maxSeri(List<String> mevcutlar, String prefix) {
        if (mevcutlar == null) return 0;
        return mevcutlar.stream()
                .mapToInt(no -> {
                    try {
                        return Integer.parseInt(no.substring(prefix.length()));
                    } catch (Exception e) {
                        return 0;
                    }
                })
                .max()
                .orElse(0);
    }
}
