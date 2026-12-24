package com.raspel.erp.service.sistem;

import com.raspel.erp.dto.sistem.SohbetOdaDTO;
import com.raspel.erp.entity.calisma.CalismaGorev;
import com.raspel.erp.entity.finans.CariHesap;
import com.raspel.erp.entity.muhasebe.Irsaliye;
import com.raspel.erp.entity.sistem.SohbetOda;
import com.raspel.erp.entity.sistem.SohbetOdaUye;
import com.raspel.erp.entity.ticaret.Fatura;
import com.raspel.erp.entity.ticaret.Siparis;
import com.raspel.erp.entity.ticaret.Teklif;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.exception.ResourceNotFoundException;
import com.raspel.erp.repository.calisma.CalismaGorevRepository;
import com.raspel.erp.repository.finans.CariHesapRepository;
import com.raspel.erp.repository.muhasebe.IrsaliyeRepository;
import com.raspel.erp.repository.sistem.SohbetOdaRepository;
import com.raspel.erp.repository.sistem.SohbetOdaUyeRepository;
import com.raspel.erp.repository.ticaret.FaturaRepository;
import com.raspel.erp.repository.ticaret.SiparisRepository;
import com.raspel.erp.repository.ticaret.TeklifRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * Fatura, cari hesap (musteri), siparis, teklif ve irsaliye kayitlarina
 * bagli sohbet odalarini bulur/olusturur ve etiketlerini cozer.
 */
@Service
@RequiredArgsConstructor
public class SohbetBaglamService {

    public record KonuBilgisi(String etiket, String url) {}

    private final SohbetOdaRepository odaRepository;
    private final SohbetOdaUyeRepository uyeRepository;
    private final SohbetOdaService odaService;
    private final SohbetErisimService erisimService;
    private final FaturaRepository faturaRepository;
    private final CariHesapRepository cariHesapRepository;
    private final SiparisRepository siparisRepository;
    private final TeklifRepository teklifRepository;
    private final IrsaliyeRepository irsaliyeRepository;
    private final CalismaGorevRepository calismaGorevRepository;

    @Transactional
    public SohbetOdaDTO konuOdasiOlusturVeyaBul(String tur, Long kayitId, Long sirketId, Long kullaniciId) {
        if (sirketId == null || kullaniciId == null) {
            throw new BusinessException("Bu konuya erisim yetkiniz yok");
        }
        String normalize = tur == null ? "" : tur.trim().toUpperCase();
        if (!List.of("FATURA", "CARI_HESAP", "SIPARIS", "TEKLIF", "IRSALIYE", "GOREV").contains(normalize)) {
            throw new BusinessException("Gecersiz sohbet konusu: " + tur);
        }
        if (kayitId == null) throw new BusinessException("Konu kaydi belirtilmedi");
        if (!erisimService.konuYetkisiVar(kullaniciId, normalize)) {
            throw new BusinessException("Bu konuya erisim yetkiniz yok");
        }
        KonuBilgisi bilgi = konuBilgisi(normalize, kayitId, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Konu kaydi", kayitId));

        Optional<SohbetOda> mevcut = odaRepository.findBySirketIdAndBaglamTuruAndBaglamId(sirketId, normalize, kayitId);
        SohbetOda oda;
        if (mevcut.isPresent()) {
            oda = mevcut.get();
            if (!uyeRepository.existsByOdaIdAndKullaniciId(oda.getId(), kullaniciId)) {
                if (oda.isOzel()) {
                    throw new BusinessException("Bu kanal ozel; yonetici sizi eklemeli");
                }
                uyeRepository.save(SohbetOdaUye.builder()
                        .odaId(oda.getId()).kullaniciId(kullaniciId).rol("MEMBER").build());
            }
        } else {
            String ad = bilgi.etiket();
            if (ad.length() > 100) ad = ad.substring(0, 100);
            oda = odaRepository.save(SohbetOda.builder()
                    .sirketId(sirketId)
                    .ad(ad)
                    .aciklama("Konuya bağlı sohbet")
                    .olusturanKullaniciId(kullaniciId)
                    .ozel(false)
                    .tur("KONU")
                    .baglamTuru(normalize)
                    .baglamId(kayitId)
                    .build());
            uyeRepository.save(SohbetOdaUye.builder()
                    .odaId(oda.getId()).kullaniciId(kullaniciId).rol("OWNER").build());
        }
        SohbetOdaDTO dto = odaService.odaDtoGetir(oda.getId(), sirketId, kullaniciId);
        dto.setBaglamTuru(normalize);
        dto.setBaglamId(kayitId);
        dto.setBaglamEtiket(bilgi.etiket());
        dto.setBaglamUrl(bilgi.url());
        return dto;
    }

    /** Oda DTO listesindeki baglam etiket/URL alanlarini doldurur. */
    public void etiketleriDoldur(List<SohbetOdaDTO> odalar) {
        if (odalar == null || odalar.isEmpty()) return;
        for (SohbetOdaDTO dto : odalar) {
            if (dto == null || dto.getBaglamTuru() == null || dto.getBaglamId() == null) continue;
            if (dto.getBaglamEtiket() != null) continue;
            konuBilgisi(dto.getBaglamTuru(), dto.getBaglamId(), dto.getSirketId()).ifPresentOrElse(b -> {
                dto.setBaglamEtiket(b.etiket());
                dto.setBaglamUrl(b.url());
            }, () -> {
                dto.setBaglamEtiket("Kayit #" + dto.getBaglamId());
                dto.setBaglamUrl(null);
            });
        }
    }

    private Optional<KonuBilgisi> konuBilgisi(String tur, Long id, Long sirketId) {
        if (tur == null || id == null) return Optional.empty();
        return switch (tur.trim().toUpperCase()) {
            case "FATURA" -> {
                Fatura f = faturaRepository.findById(id).orElse(null);
                if (f == null || !ayniSirket(f.getSirketId(), sirketId)) yield Optional.empty();
                yield Optional.of(new KonuBilgisi("Fatura #" + f.getFaturaNumarasi(), "/faturalar/" + id));
            }
            case "CARI_HESAP" -> {
                CariHesap c = cariHesapRepository.findById(id).orElse(null);
                if (c == null || !ayniSirket(c.getSirketId(), sirketId)) yield Optional.empty();
                yield Optional.of(new KonuBilgisi("Cari: " + c.getAd(), "/cari-hesaplar?cariId=" + id));
            }
            case "SIPARIS" -> {
                Siparis s = siparisRepository.findById(id).orElse(null);
                if (s == null || !ayniSirket(s.getSirketId(), sirketId)) yield Optional.empty();
                yield Optional.of(new KonuBilgisi("Sipariş #" + s.getSiparisNo(), "/siparisler?siparisId=" + id));
            }
            case "TEKLIF" -> {
                Teklif t = teklifRepository.findById(id).orElse(null);
                if (t == null || !ayniSirket(t.getSirketId(), sirketId)) yield Optional.empty();
                yield Optional.of(new KonuBilgisi("Teklif #" + t.getTeklifNo(), "/teklifler?teklifId=" + id));
            }
            case "IRSALIYE" -> {
                Irsaliye i = irsaliyeRepository.findById(id).orElse(null);
                if (i == null || !ayniSirket(i.getSirketId(), sirketId)) yield Optional.empty();
                yield Optional.of(new KonuBilgisi("İrsaliye #" + i.getIrsaliyeNo(), "/irsaliyeler?irsaliyeId=" + id));
            }
            case "GOREV" -> {
                CalismaGorev g = calismaGorevRepository.findByIdAndSirketId(id, sirketId).orElse(null);
                if (g == null) yield Optional.empty();
                String baslik = g.getBaslik() != null && g.getBaslik().length() > 60 ? g.getBaslik().substring(0, 57) + "..." : g.getBaslik();
                yield Optional.of(new KonuBilgisi("Görev #" + id + ": " + baslik, "/calisma?gorevId=" + id));
            }
            default -> Optional.empty();
        };
    }

    private boolean ayniSirket(Long kayitSirketId, Long sirketId) {
        if (sirketId == null) return false;
        return kayitSirketId == null || sirketId.equals(kayitSirketId);
    }
}
