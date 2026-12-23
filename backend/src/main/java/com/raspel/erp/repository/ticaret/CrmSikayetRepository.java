package com.raspel.erp.repository.ticaret;

import com.raspel.erp.entity.ticaret.CrmSikayet;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CrmSikayetRepository extends JpaRepository<CrmSikayet, Long> {
    List<CrmSikayet> findBySirketIdOrderByAcilisTarihiDesc(Long sirketId);

    List<CrmSikayet> findBySirketIdAndCariHesapIdOrderByAcilisTarihiDesc(Long sirketId, Long cariHesapId);

    Optional<CrmSikayet> findByIdAndSirketId(Long id, Long sirketId);
}
