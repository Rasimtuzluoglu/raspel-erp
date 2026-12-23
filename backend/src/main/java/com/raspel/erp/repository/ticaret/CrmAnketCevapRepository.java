package com.raspel.erp.repository.ticaret;

import com.raspel.erp.entity.ticaret.CrmAnketCevap;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CrmAnketCevapRepository extends JpaRepository<CrmAnketCevap, Long> {
    Optional<CrmAnketCevap> findByDavetId(Long davetId);

    List<CrmAnketCevap> findBySirketIdOrderByOlusturmaTarihiDesc(Long sirketId);

    List<CrmAnketCevap> findBySirketIdAndCariHesapIdOrderByOlusturmaTarihiDesc(Long sirketId, Long cariHesapId);

    long countByAnketId(Long anketId);
}
