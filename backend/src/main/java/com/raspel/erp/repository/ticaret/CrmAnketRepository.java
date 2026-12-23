package com.raspel.erp.repository.ticaret;

import com.raspel.erp.entity.ticaret.CrmAnket;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CrmAnketRepository extends JpaRepository<CrmAnket, Long> {
    List<CrmAnket> findBySirketIdOrderByOlusturmaTarihiDesc(Long sirketId);

    Optional<CrmAnket> findByIdAndSirketId(Long id, Long sirketId);
}
