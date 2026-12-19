package com.raspel.erp.service.ticaret;

import com.raspel.erp.dto.ticaret.DegisimKrediDTO;
import com.raspel.erp.entity.ticaret.DegisimKredi;
import com.raspel.erp.entity.ticaret.Iade;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.repository.ticaret.DegisimKrediRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Değişim kredisi yaşam döngüsü.
 *
 * <p>Tamamlanan DEGISIM iadesi için kredi oluşturur; POS satışında müşteriye ait
 * açık kredi fatura toplamına (üst sınır kadar) mahsup edilir. İade iptalinde
 * kullanılmamış kredi iptal edilir, kullanılmış kredi iade iptaline engel olur.</p>
 */
@Service
@RequiredArgsConstructor
@Transactional
@Slf4j
public class DegisimKrediService {

    private final DegisimKrediRepository degisimKrediRepository;

    public DegisimKrediDTO olustur(Iade iade) {
        if (iade == null || iade.getId() == null || !"DEGISIM".equalsIgnoreCase(iade.getTur())) return null;
        if (iade.getTutar() == null || iade.getTutar().signum() <= 0) return null;
        DegisimKredi mevcut = degisimKrediRepository.findByIadeId(iade.getId()).orElse(null);
        if (mevcut != null) {
            if ("IPTAL".equals(mevcut.getDurum()) && nz(mevcut.getKullanilanTutar()).signum() == 0) {
                mevcut.setDurum("ACIK");
                mevcut.setKalanTutar(mevcut.getTutar());
                mevcut = degisimKrediRepository.save(mevcut);
            }
            return dto(mevcut);
        }
        BigDecimal tutar = iade.getTutar().max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
        if (tutar.signum() <= 0) return null;
        DegisimKredi kredi = DegisimKredi.builder()
                .sirketId(iade.getSirketId())
                .cariHesapId(iade.getCariHesapId())
                .iadeId(iade.getId())
                .tutar(tutar)
                .kullanilanTutar(BigDecimal.ZERO)
                .kalanTutar(tutar)
                .durum("ACIK")
                .olusturmaTarihi(LocalDateTime.now())
                .guncellemeTarihi(LocalDateTime.now())
                .build();
        DegisimKredi kaydedilen = degisimKrediRepository.save(kredi);
        log.info("Degisim kredisi olusturuldu: id={}, iadeId={}, tutar={}", kaydedilen.getId(), iade.getId(), tutar);
        return dto(kaydedilen);
    }

    public void iptalEt(Iade iade) {
        if (iade == null || iade.getId() == null) return;
        DegisimKredi kredi = degisimKrediRepository.findByIadeId(iade.getId()).orElse(null);
        if (kredi == null || !"ACIK".equals(kredi.getDurum())) return;
        if (nz(kredi.getKullanilanTutar()).signum() > 0) {
            throw new BusinessException("DEGISIM_KREDI_KULLANILDI",
                    "Değişim kredisi kullanılmış olduğu için iade iptal edilemez");
        }
        kredi.setDurum("IPTAL");
        kredi.setGuncellemeTarihi(LocalDateTime.now());
        degisimKrediRepository.save(kredi);
    }

    /** POS satışında krediyi (kalan ve üst sınır kadar) kullanır. */
    public DegisimKrediDTO kullan(Long krediId, Long cariHesapId, Long sirketId, BigDecimal ustSinir) {
        if (krediId == null) return null;
        DegisimKredi kredi = degisimKrediRepository.findByIdForUpdate(krediId)
                .orElseThrow(() -> new BusinessException("DEGISIM_KREDI_YOK", "Değişim kredisi bulunamadı"));
        if (sirketId != null && !sirketId.equals(kredi.getSirketId())) {
            throw new BusinessException("DEGISIM_KREDI_YOK", "Değişim kredisi bulunamadı");
        }
        if (cariHesapId == null || (kredi.getCariHesapId() != null && !kredi.getCariHesapId().equals(cariHesapId))) {
            throw new BusinessException("DEGISIM_KREDI_GECERSIZ", "Değişim kredisi seçili müşteriye ait değil");
        }
        if (!"ACIK".equals(kredi.getDurum())) {
            throw new BusinessException("DEGISIM_KREDI_KAPALI", "Değişim kredisi kullanılabilir durumda değil");
        }
        BigDecimal kalan = nz(kredi.getKalanTutar());
        BigDecimal sinir = ustSinir == null ? kalan : ustSinir.max(BigDecimal.ZERO);
        BigDecimal uygulanan = kalan.min(sinir).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
        if (uygulanan.signum() <= 0) {
            DegisimKrediDTO bos = dto(kredi);
            bos.setUygulananTutar(BigDecimal.ZERO);
            return bos;
        }
        kredi.setKullanilanTutar(nz(kredi.getKullanilanTutar()).add(uygulanan).setScale(2, RoundingMode.HALF_UP));
        BigDecimal yeniKalan = kalan.subtract(uygulanan).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
        kredi.setKalanTutar(yeniKalan);
        if (yeniKalan.signum() == 0) kredi.setDurum("KAPALI");
        kredi.setGuncellemeTarihi(LocalDateTime.now());
        DegisimKrediDTO sonuc = dto(degisimKrediRepository.save(kredi));
        sonuc.setUygulananTutar(uygulanan);
        return sonuc;
    }

    /** Fatura iptalinde kullanılan krediyi geri yükler. */
    public DegisimKrediDTO kullanimiGeriAl(Long krediId, BigDecimal tutar) {
        if (krediId == null || tutar == null || tutar.signum() <= 0) return null;
        DegisimKredi kredi = degisimKrediRepository.findByIdForUpdate(krediId)
                .orElseThrow(() -> new BusinessException("DEGISIM_KREDI_YOK", "Değişim kredisi bulunamadı"));
        BigDecimal kullanilan = nz(kredi.getKullanilanTutar());
        BigDecimal geri = tutar.min(kullanilan).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
        if (geri.signum() <= 0) return dto(kredi);
        kredi.setKullanilanTutar(kullanilan.subtract(geri).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP));
        BigDecimal yeniKalan = nz(kredi.getKalanTutar()).add(geri).min(kredi.getTutar())
                .setScale(2, RoundingMode.HALF_UP);
        kredi.setKalanTutar(yeniKalan);
        if (yeniKalan.signum() > 0 && "KAPALI".equals(kredi.getDurum())) kredi.setDurum("ACIK");
        kredi.setGuncellemeTarihi(LocalDateTime.now());
        return dto(degisimKrediRepository.save(kredi));
    }

    @Transactional(readOnly = true)
    public List<DegisimKrediDTO> acikKrediler(Long sirketId, Long cariHesapId) {
        if (sirketId == null) return List.of();
        List<DegisimKredi> liste = cariHesapId != null
                ? degisimKrediRepository.findBySirketIdAndCariHesapIdAndDurumAndKalanTutarGreaterThanOrderByOlusturmaTarihiAscIdAsc(
                        sirketId, cariHesapId, "ACIK", BigDecimal.ZERO)
                : degisimKrediRepository.findBySirketIdAndDurumOrderByOlusturmaTarihiAscIdAsc(sirketId, "ACIK");
        return liste.stream().map(this::dto).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<DegisimKrediDTO> krediler(Long sirketId, Long cariHesapId) {
        if (sirketId == null) return List.of();
        List<DegisimKredi> liste = cariHesapId != null
                ? degisimKrediRepository.findBySirketIdAndCariHesapIdOrderByOlusturmaTarihiDescIdDesc(sirketId, cariHesapId)
                : degisimKrediRepository.findBySirketIdOrderByOlusturmaTarihiDescIdDesc(sirketId);
        return liste.stream().map(this::dto).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public DegisimKrediDTO iadeIleGetir(Long iadeId, Long sirketId) {
        if (iadeId == null) return null;
        DegisimKredi kredi = degisimKrediRepository.findByIadeId(iadeId).orElse(null);
        if (kredi == null) return null;
        if (sirketId != null && !sirketId.equals(kredi.getSirketId())) return null;
        return dto(kredi);
    }

    private DegisimKrediDTO dto(DegisimKredi k) {
        return DegisimKrediDTO.builder()
                .id(k.getId()).sirketId(k.getSirketId()).cariHesapId(k.getCariHesapId())
                .iadeId(k.getIadeId()).tutar(k.getTutar())
                .kullanilanTutar(nz(k.getKullanilanTutar())).kalanTutar(nz(k.getKalanTutar()))
                .durum(k.getDurum()).olusturmaTarihi(k.getOlusturmaTarihi())
                .guncellemeTarihi(k.getGuncellemeTarihi()).build();
    }

    private static BigDecimal nz(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v;
    }
}
