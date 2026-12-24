package com.raspel.erp.service.ticaret;

import com.raspel.erp.config.TenantChecker;
import com.raspel.erp.dto.ticaret.CrmFiyatGecmisDTO;
import com.raspel.erp.entity.envanter.Stok;
import com.raspel.erp.entity.sistem.Kullanici;
import com.raspel.erp.entity.ticaret.CrmFiyatGecmis;
import com.raspel.erp.repository.envanter.StokRepository;
import com.raspel.erp.repository.sistem.KullaniciRepository;
import com.raspel.erp.repository.ticaret.CrmFiyatGecmisRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/** Cariye ozel fiyat degisikliklerini denetim izi olarak kaydeder ve listeler. */
@Service
@RequiredArgsConstructor
public class CrmFiyatGecmisService {

    private final CrmFiyatGecmisRepository fiyatGecmisRepository;
    private final StokRepository stokRepository;
    private final KullaniciRepository kullaniciRepository;
    private final TenantChecker tenantChecker;

    @Transactional
    public void kaydet(Long sirketId, Long cariHesapId, Long cariFiyatId, Long stokId,
                       BigDecimal eskiFiyat, BigDecimal yeniFiyat, Long kullaniciId,
                       String kaynak, String aciklama) {
        if (sirketId == null || cariHesapId == null) return;
        if (eskiFiyat != null && yeniFiyat != null && eskiFiyat.compareTo(yeniFiyat) == 0) return;
        fiyatGecmisRepository.save(CrmFiyatGecmis.builder()
                .sirketId(sirketId)
                .cariHesapId(cariHesapId)
                .cariFiyatId(cariFiyatId)
                .stokId(stokId)
                .eskiFiyat(eskiFiyat)
                .yeniFiyat(yeniFiyat)
                .kaynak(kaynak != null ? kaynak : "MANUEL")
                .aciklama(aciklama)
                .degistirenKullaniciId(kullaniciId != null ? kullaniciId : tenantChecker.getCurrentKullaniciId())
                .build());
    }

    @Transactional(readOnly = true)
    public List<CrmFiyatGecmisDTO> gecmis(Long sirketId, Long cariHesapId, Long stokId, Integer limit) {
        int boyut = (limit == null || limit <= 0) ? 50 : Math.min(limit, 200);
        List<CrmFiyatGecmis> liste = stokId != null
                ? fiyatGecmisRepository.findBySirketIdAndCariHesapIdAndStokIdOrderByDegisimTarihiDescIdDesc(
                        sirketId, cariHesapId, stokId, PageRequest.of(0, boyut))
                : fiyatGecmisRepository.findBySirketIdAndCariHesapIdOrderByDegisimTarihiDescIdDesc(
                        sirketId, cariHesapId, PageRequest.of(0, boyut));
        if (liste == null || liste.isEmpty()) return List.of();
        Set<Long> stokIdleri = new HashSet<>();
        Set<Long> kullaniciIdleri = new HashSet<>();
        for (CrmFiyatGecmis g : liste) {
            if (g.getStokId() != null) stokIdleri.add(g.getStokId());
            if (g.getDegistirenKullaniciId() != null) kullaniciIdleri.add(g.getDegistirenKullaniciId());
        }
        Map<Long, String> stokAdlari = new HashMap<>();
        for (Stok s : stokRepository.findAllById(stokIdleri)) stokAdlari.put(s.getId(), s.getAd());
        Map<Long, String> kullaniciAdlari = new HashMap<>();
        for (Kullanici k : kullaniciRepository.findAllById(kullaniciIdleri)) kullaniciAdlari.put(k.getId(), k.getDisplayName());
        return liste.stream().map(g -> CrmFiyatGecmisDTO.builder()
                .id(g.getId())
                .cariHesapId(g.getCariHesapId())
                .stokId(g.getStokId())
                .urunAd(g.getStokId() != null ? stokAdlari.get(g.getStokId()) : null)
                .eskiFiyat(g.getEskiFiyat())
                .yeniFiyat(g.getYeniFiyat())
                .degisimTarihi(g.getDegisimTarihi())
                .degistirenKullaniciId(g.getDegistirenKullaniciId())
                .degistirenKullaniciAd(g.getDegistirenKullaniciId() != null
                        ? kullaniciAdlari.get(g.getDegistirenKullaniciId()) : null)
                .kaynak(g.getKaynak())
                .aciklama(g.getAciklama())
                .build()).toList();
    }
}
