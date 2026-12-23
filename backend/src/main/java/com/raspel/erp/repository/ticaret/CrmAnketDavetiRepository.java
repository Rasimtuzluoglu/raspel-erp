package com.raspel.erp.repository.ticaret;

import com.raspel.erp.entity.ticaret.CrmAnketDaveti;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CrmAnketDavetiRepository extends JpaRepository<CrmAnketDaveti, Long> {
    Optional<CrmAnketDaveti> findByTokenHash(String tokenHash);

    List<CrmAnketDaveti> findBySirketIdAndCariHesapIdOrderByOlusturmaTarihiDesc(Long sirketId, Long cariHesapId);

    long countByAnketIdAndDurum(Long anketId, String durum);
}
