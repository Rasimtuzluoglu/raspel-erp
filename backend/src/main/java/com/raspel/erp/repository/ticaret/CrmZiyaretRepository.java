package com.raspel.erp.repository.ticaret;

import com.raspel.erp.entity.ticaret.CrmZiyaret;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CrmZiyaretRepository extends JpaRepository<CrmZiyaret, Long> {
    List<CrmZiyaret> findBySirketIdOrderByPlanlananTarihAsc(Long sirketId);

    List<CrmZiyaret> findBySirketIdAndCariHesapIdOrderByPlanlananTarihDesc(Long sirketId, Long cariHesapId);

    Optional<CrmZiyaret> findByIdAndSirketId(Long id, Long sirketId);
}
