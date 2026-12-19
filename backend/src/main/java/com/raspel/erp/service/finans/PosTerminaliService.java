package com.raspel.erp.service.finans;

import com.raspel.erp.dto.finans.PosOzetDTO;
import com.raspel.erp.dto.finans.PosTerminaliDTO;
import com.raspel.erp.entity.finans.Banka;
import com.raspel.erp.entity.finans.Hareket;
import com.raspel.erp.entity.finans.PosTerminali;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.exception.ResourceNotFoundException;
import com.raspel.erp.repository.finans.BankaRepository;
import com.raspel.erp.repository.finans.HareketRepository;
import com.raspel.erp.repository.finans.PosTerminaliRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class PosTerminaliService {

    private final PosTerminaliRepository posRepository;
    private final BankaRepository bankaRepository;
    private final HareketRepository hareketRepository;
    private final com.raspel.erp.config.TenantChecker tenantChecker;

    @Transactional(readOnly = true)
    public List<PosTerminaliDTO> liste(Long sirketId) {
        return liste(sirketId, null);
    }

    @Transactional(readOnly = true)
    public List<PosTerminaliDTO> liste(Long sirketId, Long subeId) {
        List<PosTerminali> liste = subeId == null
                ? posRepository.findBySirketIdOrderByAd(sirketId)
                : posRepository.findBySirketIdAndSubeIdOrderByAd(sirketId, subeId);
        return liste.stream().map(this::toDTO).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<PosTerminaliDTO> aktif(Long sirketId) {
        return aktif(sirketId, null);
    }

    @Transactional(readOnly = true)
    public List<PosTerminaliDTO> aktif(Long sirketId, Long subeId) {
        List<PosTerminali> liste = subeId == null
                ? posRepository.findBySirketIdAndAktifTrueOrderByAd(sirketId)
                : posRepository.findBySirketIdAndSubeIdAndAktifTrueOrderByAd(sirketId, subeId);
        return liste.stream().map(this::toDTO).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public PosTerminaliDTO getir(Long id) {
        PosTerminali p = posRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("POS Terminali", id));
        tenantChecker.check(p.getSirketId(), "POS Terminali");
        return toDTO(p);
    }

    @Transactional
    public PosTerminaliDTO olustur(PosTerminaliDTO dto, Long sirketId) {
        if (dto.getAd() == null || dto.getAd().isBlank()) {
            throw new BusinessException("POS terminali adı boş olamaz");
        }
        PosTerminali p = PosTerminali.builder()
                .sirketId(sirketId)
                .subeId(dto.getSubeId())
                .ad(dto.getAd().trim())
                .bankaId(dto.getBankaId())
                .komisyonOrani(dto.getKomisyonOrani() != null ? dto.getKomisyonOrani() : BigDecimal.ZERO)
                .aktif(dto.getAktif() != null ? dto.getAktif() : true)
                .build();
        return toDTO(posRepository.save(p));
    }

    @Transactional
    public PosTerminaliDTO guncelle(Long id, PosTerminaliDTO dto, Long sirketId) {
        PosTerminali p = posRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("POS Terminali", id));
        tenantChecker.check(p.getSirketId(), "POS Terminali");
        if (dto.getAd() != null && !dto.getAd().isBlank()) p.setAd(dto.getAd().trim());
        if (dto.getBankaId() != null) p.setBankaId(dto.getBankaId());
        if (dto.getKomisyonOrani() != null) p.setKomisyonOrani(dto.getKomisyonOrani());
        if (dto.getAktif() != null) p.setAktif(dto.getAktif());
        return toDTO(posRepository.save(p));
    }

    @Transactional
    public void sil(Long id, Long sirketId) {
        PosTerminali p = posRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("POS Terminali", id));
        tenantChecker.check(p.getSirketId(), "POS Terminali");
        posRepository.delete(p);
    }

    @Transactional(readOnly = true)
    public List<PosOzetDTO> ozet(Long sirketId) {
        return ozet(sirketId, null);
    }

    @Transactional(readOnly = true)
    public List<PosOzetDTO> ozet(Long sirketId, Long subeId) {
        LocalDate bugun = LocalDate.now();
        List<PosTerminali> terminaller = subeId == null
                ? posRepository.findBySirketIdOrderByAd(sirketId)
                : posRepository.findBySirketIdAndSubeIdOrderByAd(sirketId, subeId);
        return terminaller.stream()
                .map(p -> {
                    List<Hareket> hareketler = hareketRepository
                            .findBySirketIdAndPosTerminaliIdOrderByHareketTarihiDesc(sirketId, p.getId());
                    BigDecimal bugunTutar = hareketler.stream()
                            .filter(h -> bugun.equals(h.getHareketTarihi()))
                            .map(h -> h.getTutar() != null ? h.getTutar() : BigDecimal.ZERO)
                            .reduce(BigDecimal.ZERO, BigDecimal::add);
                    BigDecimal bugunKomisyon = hareketler.stream()
                            .filter(h -> bugun.equals(h.getHareketTarihi()))
                            .map(h -> h.getKomisyonTutar() != null ? h.getKomisyonTutar() : BigDecimal.ZERO)
                            .reduce(BigDecimal.ZERO, BigDecimal::add);
                    BigDecimal toplamTutar = hareketler.stream()
                            .map(h -> h.getTutar() != null ? h.getTutar() : BigDecimal.ZERO)
                            .reduce(BigDecimal.ZERO, BigDecimal::add);
                    BigDecimal toplamKomisyon = hareketler.stream()
                            .map(h -> h.getKomisyonTutar() != null ? h.getKomisyonTutar() : BigDecimal.ZERO)
                            .reduce(BigDecimal.ZERO, BigDecimal::add);
                    return PosOzetDTO.builder()
                            .posId(p.getId())
                            .posAd(p.getAd())
                            .bankaAd(bankaAd(p.getBankaId()))
                            .bugunTutar(bugunTutar)
                            .bugunKomisyon(bugunKomisyon)
                            .toplamTutar(toplamTutar)
                            .toplamKomisyon(toplamKomisyon)
                            .build();
                }).collect(Collectors.toList());
    }

    private String bankaAd(Long bankaId) {
        if (bankaId == null) return null;
        return bankaRepository.findById(bankaId).map(Banka::getAd).orElse(null);
    }

    /**
     * Bir POS terminalinden hangi cariden ne kadar çekildiğini döndürür.
     */
    @Transactional(readOnly = true)
    public List<Map<String, Object>> musteriDetay(Long sirketId, Long posId) {
        Map<Long, BigDecimal> toplamlar = new LinkedHashMap<>();
        Map<Long, String> adlar = new LinkedHashMap<>();
        for (Hareket h : hareketRepository.findBySirketIdAndPosTerminaliIdOrderByHareketTarihiDesc(sirketId, posId)) {
            if (h.getCariHesap() == null) continue;
            Long cid = h.getCariHesap().getId();
            toplamlar.merge(cid, h.getTutar() != null ? h.getTutar() : BigDecimal.ZERO, BigDecimal::add);
            adlar.putIfAbsent(cid, h.getCariHesap().getAd());
        }
        return toplamlar.entrySet().stream()
                .map(e -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("cariId", e.getKey());
                    m.put("cariAd", adlar.get(e.getKey()));
                    m.put("toplamTutar", e.getValue());
                    return m;
                })
                .collect(Collectors.toList());
    }

    private PosTerminaliDTO toDTO(PosTerminali p) {
        return PosTerminaliDTO.builder()
                .id(p.getId())
                .sirketId(p.getSirketId())
                .subeId(p.getSubeId())
                .ad(p.getAd())
                .bankaId(p.getBankaId())
                .bankaAd(bankaAd(p.getBankaId()))
                .komisyonOrani(p.getKomisyonOrani())
                .aktif(p.getAktif())
                .build();
    }
}
