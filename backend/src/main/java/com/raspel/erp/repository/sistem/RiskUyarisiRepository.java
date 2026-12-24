package com.raspel.erp.repository.sistem;

import com.raspel.erp.entity.sistem.RiskUyarisi;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface RiskUyarisiRepository extends JpaRepository<RiskUyarisi, Long> {
    List<RiskUyarisi> findTop200BySirketIdOrderByOlusturmaTarihiDescIdDesc(Long sirketId);
    List<RiskUyarisi> findTop200BySirketIdAndDurumOrderByOlusturmaTarihiDescIdDesc(Long sirketId, String durum);
    Optional<RiskUyarisi> findByIdAndSirketId(Long id, Long sirketId);
    boolean existsBySirketIdAndKuralKoduAndKaynakTurAndKaynakId(Long sirketId, String kuralKodu, String kaynakTur, String kaynakId);
    long countBySirketIdAndDurum(Long sirketId, String durum);
}
