package com.raspel.erp.repository.ticaret;

import com.raspel.erp.entity.ticaret.CrmFiyatGecmis;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CrmFiyatGecmisRepository extends JpaRepository<CrmFiyatGecmis, Long> {
    List<CrmFiyatGecmis> findBySirketIdAndCariHesapIdOrderByDegisimTarihiDescIdDesc(
            Long sirketId, Long cariHesapId, Pageable pageable);

    List<CrmFiyatGecmis> findBySirketIdAndCariHesapIdAndStokIdOrderByDegisimTarihiDescIdDesc(
            Long sirketId, Long cariHesapId, Long stokId, Pageable pageable);
}
