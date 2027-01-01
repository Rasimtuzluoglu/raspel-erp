package com.raspel.erp.service.sistem;

import com.raspel.erp.entity.calisma.CalismaGorev;
import com.raspel.erp.entity.calisma.GorevEk;
import com.raspel.erp.entity.sistem.SohbetDosya;
import com.raspel.erp.entity.sistem.SohbetMesaj;
import com.raspel.erp.repository.calisma.CalismaGorevRepository;
import com.raspel.erp.repository.calisma.GorevAtananRepository;
import com.raspel.erp.repository.calisma.GorevBagimliligiRepository;
import com.raspel.erp.repository.calisma.GorevEkRepository;
import com.raspel.erp.repository.calisma.GorevGecmisRepository;
import com.raspel.erp.repository.calisma.GorevKontrolMaddesiRepository;
import com.raspel.erp.repository.calisma.GorevYorumRepository;
import com.raspel.erp.repository.sistem.SohbetDosyaRepository;
import com.raspel.erp.repository.sistem.SohbetMesajBaglantiRepository;
import com.raspel.erp.repository.sistem.SohbetMesajRepository;
import com.raspel.erp.repository.sistem.SohbetSabitlemeRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Uzun sureli dosya saklama politikasi.
 *
 * <p>Yalnizca operasyonel veriler otomatik temizlenir: sohbet mesajlari/ekleri
 * ve kapanmis eski gorevler. Arşiv, mali belgeler ve IK belgelerine
 * DOKUNULMAZ; onlarin kalici silmesi yonetici tarafindan elle yapilir.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class DosyaSaklamaService {

    private static final List<String> KAPANMIS_GOREV_DURUMLARI = List.of("TAMAMLANDI", "IPTAL");

    private final SohbetMesajRepository sohbetMesajRepository;
    private final SohbetDosyaRepository sohbetDosyaRepository;
    private final SohbetMesajBaglantiRepository sohbetMesajBaglantiRepository;
    private final SohbetSabitlemeRepository sohbetSabitlemeRepository;
    private final SohbetDosyaService sohbetDosyaService;
    private final CalismaGorevRepository calismaGorevRepository;
    private final GorevEkRepository gorevEkRepository;
    private final GorevYorumRepository gorevYorumRepository;
    private final GorevKontrolMaddesiRepository gorevKontrolMaddesiRepository;
    private final GorevAtananRepository gorevAtananRepository;
    private final GorevBagimliligiRepository gorevBagimliligiRepository;
    private final GorevGecmisRepository gorevGecmisRepository;
    private final DosyaDepolamaService dosyaDepolama;

    @Value("${app.saklama.sohbet-ay:24}")
    private int sohbetAy;

    @Value("${app.saklama.gorev-ay:36}")
    private int gorevAy;

    /** Silme yapmadan once kac kaydin etkilenecegini dondurur (dry-run). */
    @Transactional(readOnly = true)
    public Map<String, Object> onizleme() {
        Instant sohbetEsik = Instant.now().minusSeconds(gunSaniye(sohbetAy));
        LocalDateTime gorevEsik = LocalDateTime.now().minusMonths(Math.max(1, gorevAy));
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("sohbetAy", sohbetAy);
        m.put("gorevAy", gorevAy);
        m.put("sohbetMesaj", sohbetMesajRepository.countByOlusturmaTarihiBefore(sohbetEsik));
        m.put("sohbetSahipsizDosya", sohbetDosyaRepository.countByMesajIdIsNullAndOlusturmaTarihiBefore(sohbetEsik));
        m.put("kapanmisGorev", calismaGorevRepository.countByDurumInAndGuncellemeTarihiBefore(
                KAPANMIS_GOREV_DURUMLARI, gorevEsik));
        return m;
    }

    /** Suresi dolan sohbet ve gorev verilerini fiziksel dosyalariyla birlikte siler. */
    @Transactional
    public Map<String, Object> temizle() {
        Instant sohbetEsik = Instant.now().minusSeconds(gunSaniye(sohbetAy));
        LocalDateTime gorevEsik = LocalDateTime.now().minusMonths(Math.max(1, gorevAy));

        Temizlik sayac = new Temizlik();
        sohbetTemizle(sohbetEsik, sayac);
        gorevTemizle(gorevEsik, sayac);

        Map<String, Object> m = new LinkedHashMap<>();
        m.put("sohbetMesaj", sayac.sohbetMesaj);
        m.put("sohbetDosya", sayac.sohbetDosya);
        m.put("gorev", sayac.gorev);
        m.put("gorevEk", sayac.gorevEk);
        m.put("atlananGorev", sayac.atlananGorev);
        if (sayac.toplam() > 0) {
            log.info("Dosya saklama temizligi: {} sohbet mesaji, {} sohbet dosyasi, {} gorev, {} gorev eki silindi ({} gorev atlandi)",
                    sayac.sohbetMesaj, sayac.sohbetDosya, sayac.gorev, sayac.gorevEk, sayac.atlananGorev);
        }
        return m;
    }

    private void sohbetTemizle(Instant esik, Temizlik sayac) {
        long sonId = 0L;
        while (true) {
            List<SohbetMesaj> mesajlar = sohbetMesajRepository
                    .findTop500ByOlusturmaTarihiBeforeAndIdGreaterThanOrderByIdAsc(esik, sonId);
            if (mesajlar == null || mesajlar.isEmpty()) break;
            for (SohbetMesaj mesaj : mesajlar) {
                sonId = mesaj.getId();
                Set<String> urlSet = new HashSet<>();
                for (SohbetDosya d : sohbetDosyaRepository.findByMesajId(mesaj.getId())) {
                    if (d.getDosyaUrl() != null && !d.getDosyaUrl().isBlank()) urlSet.add(d.getDosyaUrl());
                }
                if (mesaj.getDosyaUrl() != null && !mesaj.getDosyaUrl().isBlank()) urlSet.add(mesaj.getDosyaUrl());
                for (String url : urlSet) {
                    sohbetDosyaService.urlFizikselSil(mesaj.getSirketId(), url);
                }
                sohbetDosyaRepository.deleteByMesajId(mesaj.getId());
                sohbetMesajBaglantiRepository.deleteByMesajId(mesaj.getId());
                sohbetSabitlemeRepository.deleteByMesajId(mesaj.getId());
                sohbetMesajRepository.delete(mesaj);
                sayac.sohbetMesaj++;
                sayac.sohbetDosya += urlSet.size();
            }
            if (mesajlar.size() < 500) break;
        }

        // Mesaja baglanmamis veya mesaji silinmis eski dosya kayitlari.
        long dosyaId = 0L;
        while (true) {
            List<SohbetDosya> dosyalar = sohbetDosyaRepository
                    .findTop500ByMesajIdIsNullAndOlusturmaTarihiBeforeAndIdGreaterThanOrderByIdAsc(esik, dosyaId);
            if (dosyalar == null || dosyalar.isEmpty()) break;
            for (SohbetDosya d : dosyalar) {
                dosyaId = d.getId();
                sohbetDosyaService.dosyaFizikselSil(d);
                sohbetDosyaRepository.delete(d);
                sayac.sohbetDosya++;
            }
            if (dosyalar.size() < 500) break;
        }
    }

    private void gorevTemizle(LocalDateTime esik, Temizlik sayac) {
        long sonId = 0L;
        while (true) {
            List<CalismaGorev> gorevler = calismaGorevRepository
                    .findTop200ByDurumInAndGuncellemeTarihiBeforeAndIdGreaterThanOrderByIdAsc(
                            KAPANMIS_GOREV_DURUMLARI, esik, sonId);
            if (gorevler == null || gorevler.isEmpty()) break;
            for (CalismaGorev g : gorevler) {
                sonId = g.getId();
                boolean altGorevVar = calismaGorevRepository.countBySirketIdAndUstGorevId(g.getSirketId(), g.getId()) > 0;
                boolean tekrarKokReferansiVar = calismaGorevRepository.countBySirketIdAndTekrarKokId(g.getSirketId(), g.getId()) > 0;
                if (altGorevVar || Boolean.TRUE.equals(g.getTekrarKok()) || tekrarKokReferansiVar) {
                    sayac.atlananGorev++;
                    continue;
                }
                List<GorevEk> ekler = gorevEkRepository
                        .findBySirketIdAndGorevIdOrderByOlusturmaTarihiDescIdDesc(g.getSirketId(), g.getId());
                for (GorevEk ek : ekler) {
                    try { dosyaDepolama.sil("gorev-ekleri/s" + g.getSirketId(), ek.getDepolamaAdi()); } catch (Exception ignored) { }
                    sayac.gorevEk++;
                }
                gorevEkRepository.deleteBySirketIdAndGorevId(g.getSirketId(), g.getId());
                gorevYorumRepository.deleteBySirketIdAndGorevId(g.getSirketId(), g.getId());
                gorevKontrolMaddesiRepository.deleteBySirketIdAndGorevId(g.getSirketId(), g.getId());
                gorevAtananRepository.deleteBySirketIdAndGorevId(g.getSirketId(), g.getId());
                gorevBagimliligiRepository.deleteBySirketIdAndGorevId(g.getSirketId(), g.getId());
                gorevBagimliligiRepository.deleteBySirketIdAndOncesiGorevId(g.getSirketId(), g.getId());
                gorevGecmisRepository.deleteBySirketIdAndGorevId(g.getSirketId(), g.getId());
                calismaGorevRepository.delete(g);
                sayac.gorev++;
            }
            if (gorevler.size() < 200) break;
        }
    }

    private static long gunSaniye(int ay) {
        return Math.max(1, ay) * 30L * 24L * 3600L;
    }

    private static final class Temizlik {
        int sohbetMesaj;
        int sohbetDosya;
        int gorev;
        int gorevEk;
        int atlananGorev;

        int toplam() {
            return sohbetMesaj + sohbetDosya + gorev + gorevEk;
        }
    }
}
